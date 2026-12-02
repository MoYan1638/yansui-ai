package com.mobileagent.core

import kotlinx.serialization.json.*
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories

/**
 * 模型配置（对应自研方案 12.4 的 JSON 字段定案；JVM 阶段 key 落在本地 data/ 目录，
 * Android 阶段改为只存 Keystore 别名，本结构不变）
 */
data class ModelConfig(
    val baseUrl: String,      // OpenAI 兼容端点，不含 /chat/completions
    val apiKey: String,
    val model: String,
    val family: String,       // 按模型家族挂提示词模板
    val maxRounds: Int,       // 有界循环轮数上限（方案四道兜底之一）
    val compressRatio: Double // 上下文压缩触发阈值
) {
    companion object {
        /** 有界循环默认轮数：15 轮对长任务偏短（规划器还占 1 轮），提到 40；上限见 App 层 coerceIn */
        const val DEFAULT_MAX_ROUNDS = 40

        /** apiKey 变换钩子：App 层注入 Keystore 加密/解密，core 保持纯 JVM 无 Android 依赖；默认透传（明文） */
        fun load(
            path: Path,
            decryptApiKey: (String) -> String = { it }
        ): ModelConfig? = try {
            val obj = Json.parseToJsonElement(path.readTextCompat()).jsonObject
            ModelConfig(
                baseUrl = obj["baseUrl"]!!.jsonPrimitive.content.trimEnd('/'),
                apiKey = decryptApiKey(obj["apiKey"]!!.jsonPrimitive.content),
                model = obj["model"]!!.jsonPrimitive.content,
                family = (obj["family"] ?: JsonPrimitive("openai-generic")).jsonPrimitive.content,
                maxRounds = (obj["maxRounds"] ?: JsonPrimitive(DEFAULT_MAX_ROUNDS)).jsonPrimitive.int,
                compressRatio = (obj["compressRatio"] ?: JsonPrimitive(0.70)).jsonPrimitive.double
            )
        } catch (e: Exception) {
            null
        }

        /** 持久化配置（App 设置页/首启引导写回用）；encryptApiKey 注入后 apiKey 落盘为密文 */
        fun save(
            path: Path,
            c: ModelConfig,
            encryptApiKey: (String) -> String = { it }
        ) {
            path.parent?.createDirectories()
            path.writeTextCompat(buildJsonObject {
                put("baseUrl", c.baseUrl)
                put("apiKey", encryptApiKey(c.apiKey))
                put("model", c.model)
                put("family", c.family)
                put("maxRounds", c.maxRounds)
                put("compressRatio", c.compressRatio)
            }.toString())
        }
    }
}

/** retryable=true 表示网络抖动/限流/服务端错误这类可自动重试的失败；false 表示 Key/参数类硬错误 */
class ModelException(
    message: String,
    val httpCode: Int? = null,
    val retryable: Boolean = false
) : Exception(message)

/**
 * 模型适配层：统一走 OpenAI 兼容协议（chat/completions + tool calling），
 * 零 SDK 依赖。HTTP 用 HttpURLConnection —— JVM 与 Android 全版本通用
 * （教训：java.net.http.HttpClient 是桌面 JVM 专属 API，Android 上直接 NoClassDefFoundError）。
 * 各家 API 与 Ollama/LM Studio 均吃这一个口。
 *
 * 可靠性（V3）：网络抖动 / 429 / 5xx 自动重试（指数退避 1s→2s→4s，最多 3 次）；
 * 错误统一分类成人话（Key 无效 / 地址或模型名不对 / 限流额度不足 / 服务端错误 / 网络不通）。
 */
class ModelClient(private val config: ModelConfig) {

    companion object {
        /** 自动重试上限（首次之外再试 3 次），退避 1s / 2s / 4s */
        const val MAX_RETRIES = 3
        const val BACKOFF_BASE_MS = 1000L

        /** 网络抖动重试间隔上限兜底：读超时本来就长，退避别再翻太狠 */
        fun backoffMs(attempt: Int): Long = BACKOFF_BASE_MS shl (attempt - 1).coerceIn(0, 2)
    }

    /**
     * 发起一轮对话。messages 为 OpenAI 格式数组，tools 非空时带上工具 Schema。
     * 返回响应 JSON（取 choices[0].message）。可重试失败内部自动退避重试。
     */
    fun chat(messages: List<JsonElement>, tools: List<Tool>): JsonObject {
        val body = buildJsonObject {
            put("model", config.model)
            put("messages", JsonArray(messages))
            put("temperature", 0.7)
            if (tools.isNotEmpty()) {
                put("tools", JsonArray(tools.map { it.toOpenAiSchema() }))
            }
        }
        var attempt = 0
        var lastError: ModelException? = null
        while (attempt <= MAX_RETRIES) {
            if (attempt > 0) {
                try { Thread.sleep(backoffMs(attempt)) } catch (_: InterruptedException) { Thread.currentThread().interrupt() }
            }
            try {
                return doChat(body)
            } catch (e: ModelException) {
                if (!e.retryable) throw e
                lastError = e
                attempt++
            } catch (e: java.io.IOException) {
                lastError = ModelException(
                    "网络连接失败：连不上 ${config.baseUrl}（${e.message ?: e.javaClass.simpleName}），请检查网络或接口地址",
                    retryable = true
                )
                attempt++
            }
        }
        throw lastError ?: ModelException("模型调用失败（未知原因）")
    }

    /**
     * 流式对话（P2 SSE）：逐块把正文增量交给 onDelta，供 UI 边生成边显示。
     * 返回与非流式 chat() 完全同构的 JsonObject（choices[0].message + usage），
     * 因此 AgentLoop 的工具循环无需改动即可复用。
     *
     * 兼容降级：供应商不支持 stream / 返回非 SSE 格式（httpCode==null 的解析失败），
     * 自动回退到已验证的非流式 chat()——用户只是失去逐字效果，功能不中断。
     */
    fun chatStream(
        messages: List<JsonElement>,
        tools: List<Tool>,
        onDelta: (String) -> Unit,
        onStreamStart: () -> Unit = {},
        shouldCancel: (() -> Boolean)? = null
    ): JsonObject {
        val body = buildJsonObject {
            put("model", config.model)
            put("messages", JsonArray(messages))
            put("temperature", 0.7)
            if (tools.isNotEmpty()) put("tools", JsonArray(tools.map { it.toOpenAiSchema() }))
            put("stream", true)
            put("stream_options", buildJsonObject { put("include_usage", true) })
        }
        var attempt = 0
        var lastError: ModelException? = null
        while (attempt <= MAX_RETRIES) {
            if (attempt > 0) {
                try { Thread.sleep(backoffMs(attempt)) } catch (_: InterruptedException) { Thread.currentThread().interrupt() }
            }
            try {
                // 每次尝试都从第 0 字重来：上次尝试若吐了一半再失败，UI 要先清掉那半截
                onStreamStart()
                return doChatStream(body, onDelta, shouldCancel)
            } catch (e: ModelException) {
                if (!e.retryable) {
                    // 解析失败（无 httpCode）或 HTTP 400：都可能是供应商不支持 stream/stream_options
                    // 参数（国产模型、代理转发常见）——降级试一次非流式。非流式请求不带这两个参数，
                    // 若它成功说明就是流参数问题，用户只是失去逐字效果；若它同样 400，则抛出
                    // 非流式的错误（参数/模型名类问题，文案更准）。401/403/404 是硬错误不降级。
                    if (e.httpCode == null || e.httpCode == 400) {
                        return try { chat(messages, tools) }
                               catch (ce: ModelException) { if (e.httpCode == null) throw e else throw ce }
                    }
                    throw e
                }
                lastError = e
                attempt++
            } catch (e: java.io.IOException) {
                if (shouldCancel?.invoke() == true) throw e // 用户停止：交给上层收尾
                lastError = ModelException(
                    "网络连接失败：连不上 ${config.baseUrl}（${e.message ?: e.javaClass.simpleName}），请检查网络或接口地址",
                    retryable = true
                )
                attempt++
            }
        }
        // 网络重试耗尽：最后再试一次非流式（某些代理掐 SSE 但普通 POST 能通）
        return try { chat(messages, tools) }
               catch (e: ModelException) { throw lastError ?: e }
    }

    /** 读 SSE 流并拼回完整响应对象；tool_calls 按 index 聚合分片，arguments 逐片拼接 */
    private fun doChatStream(
        body: JsonObject,
        onDelta: (String) -> Unit,
        shouldCancel: (() -> Boolean)?
    ): JsonObject {
        val conn = java.net.URI("${config.baseUrl}/chat/completions").toURL()
            .openConnection() as java.net.HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 30_000
            conn.readTimeout = 120_000
            conn.doOutput = true
            conn.setRequestProperty("Authorization", "Bearer ${config.apiKey}")
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("Accept", "text/event-stream")
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            if (code != 200) {
                val err = conn.errorStream?.readBytes()?.toString(Charsets.UTF_8) ?: ""
                throw httpError(code, err)
            }
            val content = StringBuilder()
            // index -> 可变工具调用片段（id/type/name/arguments）
            val toolCalls = LinkedHashMap<Int, MutableMap<String, String>>()
            var usage: JsonObject? = null
            var finishReason: String? = null
            val reader = conn.inputStream.bufferedReader(Charsets.UTF_8)
            while (true) {
                if (shouldCancel?.invoke() == true) throw java.io.InterruptedIOException("用户停止生成")
                val line = reader.readLine() ?: break
                if (!line.startsWith("data:")) continue
                val data = line.removePrefix("data:").trim()
                if (data == "[DONE]" || data.isEmpty()) break
                val chunk = runCatching { Json.parseToJsonElement(data).jsonObject }.getOrNull() ?: continue
                // 注意："usage": null 解析出来是 JsonNull（非空对象），?. 防不住，
                // 必须用 as? 安全强转——?.jsonObject 对 JsonNull 会抛 IllegalArgumentException
                // （0.9.33 实锤：DeepSeek 流式分块带 usage:null，秒报"Element ... is not a JsonObject"）
                (chunk["usage"] as? JsonObject)?.let { usage = it }
                val choices = chunk["choices"] as? JsonArray ?: continue
                for (c in choices) {
                    val obj = c.jsonObject
                    obj["finish_reason"]?.jsonPrimitive?.contentOrNull?.let { finishReason = it }
                    val delta = obj["delta"] as? JsonObject ?: continue
                    delta["content"]?.jsonPrimitive?.contentOrNull?.let { piece ->
                        if (piece.isNotEmpty()) { content.append(piece); onDelta(piece) }
                    }
                    (delta["tool_calls"] as? JsonArray)?.forEach { tc ->
                        val o = tc as? JsonObject ?: return@forEach
                        val idx = o["index"]?.jsonPrimitive?.intOrNull ?: 0
                        val slot = toolCalls.getOrPut(idx) { mutableMapOf() }
                        o["id"]?.jsonPrimitive?.contentOrNull?.let { slot["id"] = it }
                        o["type"]?.jsonPrimitive?.contentOrNull?.let { slot["type"] = it }
                        (o["function"] as? JsonObject)?.let { fn ->
                            fn["name"]?.jsonPrimitive?.contentOrNull?.let { slot["name"] = (slot["name"] ?: "") + it }
                            fn["arguments"]?.jsonPrimitive?.contentOrNull?.let { slot["arguments"] = (slot["arguments"] ?: "") + it }
                        }
                    }
                }
            }
            return buildJsonObject {
                put("choices", buildJsonArray {
                    add(buildJsonObject {
                        put("message", buildJsonObject {
                            put("role", JsonPrimitive("assistant"))
                            put("content", JsonPrimitive(content.toString()))
                            if (toolCalls.isNotEmpty()) {
                                put("tool_calls", buildJsonArray {
                                    toolCalls.toSortedMap().values.forEach { s ->
                                        add(buildJsonObject {
                                            put("id", JsonPrimitive(s["id"] ?: ""))
                                            put("type", JsonPrimitive(s["type"] ?: "function"))
                                            put("function", buildJsonObject {
                                                put("name", JsonPrimitive(s["name"] ?: ""))
                                                put("arguments", JsonPrimitive(s["arguments"] ?: "{}"))
                                            })
                                        })
                                    }
                                })
                            }
                        })
                        finishReason?.let { put("finish_reason", JsonPrimitive(it)) }
                    })
                })
                usage?.let { put("usage", it) }
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun doChat(body: JsonObject): JsonObject {
        val conn = java.net.URI("${config.baseUrl}/chat/completions").toURL()
            .openConnection() as java.net.HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 30_000
            conn.readTimeout = 120_000
            conn.doOutput = true
            conn.setRequestProperty("Authorization", "Bearer ${config.apiKey}")
            conn.setRequestProperty("Content-Type", "application/json")
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val respBody = if (code in 200..299)
                conn.inputStream.readBytes().toString(Charsets.UTF_8)
            else
                conn.errorStream?.readBytes()?.toString(Charsets.UTF_8) ?: ""
            if (code != 200) throw httpError(code, respBody)
            // 响应体不是 JSON 对象（代理劫持返回 HTML 等）：抛 ModelException(httpCode=null)，
            // chatStream 的降级链路才能接住并正确分类，而不是裸抛看不懂的 IllegalArgumentException
            return try { Json.parseToJsonElement(respBody).jsonObject }
            catch (e: Exception) {
                throw ModelException("接口响应不是有效 JSON（HTTP $code）：${respBody.take(200).ifBlank { "空响应体" }}")
            }
        } finally {
            conn.disconnect()
        }
    }

    /** HTTP 错误分类（V3）：retryable 只限 429 与 5xx；其余是 Key/地址/参数类硬错误，重试无意义 */
    private fun httpError(code: Int, body: String): ModelException {
        val detail = body.take(300)
        val (message, retryable) = when {
            code == 401 || code == 403 ->
                "API Key 无效或无权限（HTTP $code），请到设置页检查 Key 是否正确、是否有该模型的调用权限" to false
            code == 404 ->
                "接口地址或模型名不对（HTTP 404）：请检查 BASE URL 是否以 /v1 等正确路径结尾、模型名是否拼写正确" to false
            code == 429 ->
                "触发限流或额度不足（HTTP 429），已自动重试仍失败：稍等一会再试，或检查账户额度" to true
            code == 400 ->
                "请求被接口拒绝（HTTP 400）：${detail.ifBlank { "常见原因是模型名不存在或参数不被支持" }}" to false
            code in 500..599 ->
                "接口服务端出错（HTTP $code），已自动重试仍失败：通常是供应商临时故障，稍后再试" to true
            else ->
                "接口返回异常状态（HTTP $code）：${detail.ifBlank { "无响应体" }}" to false
        }
        return ModelException(message, httpCode = code, retryable = retryable)
    }
}
