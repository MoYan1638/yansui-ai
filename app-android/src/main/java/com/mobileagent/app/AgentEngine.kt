package com.mobileagent.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.mobileagent.core.AgentLoop
import com.mobileagent.core.BuiltinTools
import com.mobileagent.core.MemoryStore
import com.mobileagent.core.ModelClient
import com.mobileagent.core.ModelConfig
import com.mobileagent.core.Skill
import com.mobileagent.core.SkillLoader
import com.mobileagent.core.SkillAdapter
import com.mobileagent.core.readTextCompat
import com.mobileagent.core.appendTextCompat
import com.mobileagent.core.writeTextCompat
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import kotlin.io.path.createDirectories
import java.util.concurrent.atomic.AtomicBoolean

/** 用户自定义供应商：保存后成为可选片，持久化在 data/custom-providers.json；Key 仍在 keys.json 加密 */
data class CustomProvider(val name: String, val baseUrl: String, val model: String)

/**
 * App 侧引擎封装：把 core 的 AgentLoop 接到 Android 上。
 * - 技能包随 APK 打包（assets/skills/），首次启动提取到 filesDir，之后每次启动覆盖刷新
 *   （用户数据在 data/ 下，不在 skills/ 下，覆盖安全）
 * - 文件/记忆工具沙箱 = 应用私有目录；run_command 在移动端一律拒绝（无 cmd.exe，也绝不该有）
 * - 会话检查点落盘 data/history.json，重启后恢复（模型上下文与界面气泡流同步重建）
 */
class AgentEngine(
    context: Context,
    /** 定时主动任务用：每次全新空上下文，不读写用户对话检查点，避免与 UI 会话互相覆盖 */
    private val ephemeralHistory: Boolean = false
) {

    private val appContext = context.applicationContext
    val root: Path = appContext.filesDir.toPath()
    private val skillsDir: Path = root.resolve("skills")
    val skillUpdateDir: Path get() = skillsDir // 供设置页技能热更新读取当前版本
    private val configPath: Path = root.resolve("config.json")
    private val keysPath: Path = root.resolve("keys.json")
    private val customProvidersPath: Path = root.resolve("data").resolve("custom-providers.json")
    private val skillStatePath: Path = root.resolve("data").resolve("skills-state.json")
    private val historyPath: Path = root.resolve("data").resolve("history.json")
    private val streamPath: Path = root.resolve("data").resolve("stream.json") // 对话页完整显示流（含历史话题）
    private val sessionsDir: Path = root.resolve("data").resolve("sessions") // 已归档的历史会话
    private val personaPath: Path = root.resolve("data").resolve("persona.md") // 用户自定义人设
    private val memoryDir: Path = root.resolve("data").resolve("memory")

    private val busy = AtomicBoolean(false)
    private val history = mutableListOf<JsonElement>() // 受 busy 标志保护，单任务串行
    private val stream = mutableListOf<JsonObject>()   // 对话页显示流：跨话题持久，模型上下文只跟 history
    private val providerKeys = mutableMapOf<String, String>() // 厂商 → Key，切换模型复用
    private val customProviders = mutableListOf<CustomProvider>() // 用户自定义供应商（URL/模型名），持久化
    private val disabledSkills = mutableSetOf<String>() // 技能页开关的关闭状态，持久化
    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())

    /** 运行确认桥（M4）：UI 层注册，工具链收到敏感操作时阻塞等待用户决定，超时/未接默拒 */
    var onConfirmRequest: ((command: String, respond: (Boolean) -> Unit) -> Unit)? = null

    /** 确认超时回调：UI 层把还挂着的确认弹窗撤掉，避免用户事后点「同意」落空（落空观感=先失败后同意仍失败） */
    var onConfirmExpired: ((command: String) -> Unit)? = null

    private fun askConfirm(cmd: String): Boolean {
        val handler = onConfirmRequest ?: return false
        val latch = java.util.concurrent.CountDownLatch(1)
        var granted = false
        var responded = false
        mainHandler.post { handler(cmd) { granted = it; responded = true; latch.countDown() } }
        val inTime = try {
            latch.await(120, java.util.concurrent.TimeUnit.SECONDS)
        } catch (e: InterruptedException) {
            false
        }
        if (!responded) {
            // 超时未响应：先把 UI 上挂着的弹窗撤掉，再按拒绝处理（不然用户隔了几分钟点「同意」，工具早就失败了）
            mainHandler.post { runCatching { onConfirmExpired?.invoke(cmd) } }
        }
        return inTime && granted
    }

    /** 技能列表（Compose State）：UI 直接订阅，refreshSkills/安装/删除后实时刷新，不再依赖页面重建 */
    var skills: List<Skill> by mutableStateOf(emptyList())
        private set

    /** APK 内置技能（assets/skills 下的目录），技能页用它标记「内置」 */
    val builtinSkills: Set<String> by lazy {
        appContext.assets.list("skills")?.toSet() ?: emptySet()
    }
    var config: ModelConfig? = null
        private set

    /** 启动初始化：提取技能 → 解析 → 过闸门 → 恢复会话检查点 → 读配置与状态。主线程调用一次 */
    fun initialize() {
        ShizukuGate.nativeLibDir = appContext.applicationInfo.nativeLibraryDir // 内置 curl/jq 所在目录
        extractSkillsFromAssets()
        refreshSkills()
        loadSkillState()
        loadHistory() // 手机端系统随时杀后台，会话从检查点恢复（借鉴 Octop 的 restart-safe，自研 JSON 实现）
        loadStream()  // 显示流恢复（含历史话题分隔；首次升级时从 history 迁移）
        config = ModelConfig.load(configPath) { ApiKeyVault.decrypt(it) ?: "" }
        loadKeys()
        loadCustomProviders()
        // 老配置（手填时代）把 Key 归档到厂商名下，切换模型时直接可用
        config?.let {
            if (providerKeys[providerKeyOf(it.baseUrl)].isNullOrBlank()) {
                providerKeys[providerKeyOf(it.baseUrl)] = it.apiKey
                saveKeys()
            }
        }
        // 迁移：旧版落盘的是明文 Key，这里升级为 Keystore 密文（一次写回，之后每次保存都是密文）
        config?.let {
            val plainStored = runCatching {
                val obj = Json.parseToJsonElement(configPath.readTextCompat()).jsonObject
                val k = obj["apiKey"]?.jsonPrimitive?.content ?: ""
                k.isNotBlank() && !ApiKeyVault.isEncrypted(k)
            }.getOrDefault(false)
            if (plainStored) {
                ModelConfig.save(configPath, it) { key -> ApiKeyVault.encrypt(key) ?: key }
            }
        }
        // 迁移：旧配置轮数上限 15 偏短（长任务跑一半就被截断），一次性提到新默认 40。
        // 写回后值为 40，下次不再 <=15，天然幂等；新设置页下限设为 16，用户主动调低也不会被误抬。
        config?.let {
            if (it.maxRounds <= 15) {
                val upgraded = it.copy(maxRounds = com.mobileagent.core.ModelConfig.DEFAULT_MAX_ROUNDS)
                ModelConfig.save(configPath, upgraded) { key -> ApiKeyVault.encrypt(key) ?: key }
                config = upgraded
            }
        }
    }

    fun refreshSkills() {
        // 同名技能去重（不同渠道重复安装会在不同目录留下同名 SKILL.md）；
        // UI 用 name 当 LazyColumn key，重名会直接崩溃
        skills = SkillLoader.loadAll(skillsDir).map { SkillLoader.applyGate(it, root) }.distinctBy { it.name }
    }

    /** 用户请求停止当前轮：置位 + 中断工作线程（进行中的 HTTP 请求会以异常中止） */
    @Volatile var cancelRequested = false
        private set
    private var turnThread: Thread? = null

    /** UI 调用：停止当前轮生成 */
    fun cancelTurn() {
        cancelRequested = true
        turnThread?.interrupt()
    }

    /** 移除历史末尾的 assistant 回复（重新生成用）；上下文回到用户提问后 */
    fun popLastAssistant() {
        for (i in history.indices.reversed()) {
            val o = history[i] as? JsonObject ?: continue
            if (o["role"]?.jsonPrimitive?.contentOrNull == "assistant") {
                history.removeAt(i); saveHistory(); return
            }
        }
    }

    /** 安装技能包（SKILL.md 全文，如从 SkillHub 分享而来）：写入技能目录并刷新；重名覆盖 */
    fun installSkill(name: String, body: String): Boolean = runCatching {
        val dir = skillsDir.resolve(name.replace(Regex("[\\\\/:*?\"<>|\\s]"), "_"))
        java.nio.file.Files.createDirectories(dir)
        java.nio.file.Files.writeString(dir.resolve("SKILL.md"), body)
        refreshSkills()
        true
    }.getOrDefault(false)

    /**
     * 从 SkillHub 的「帮我下载并安装这个SKILL:<链接>」zip 下载地址安装技能：
     * 下载 zip → 解压找 SKILL.md（连同 references 等附加文件按相对路径落盘）→ 写入技能目录 → 刷新。
     * 之前交给模型自己下载解压会因 zip 是二进制而报「工具执行异常」，这里由 App 直接接管。IO 线程调用。
     * onProgress：阶段名 + 可空分数（0..1，null=不确定进度），供 UI 画可视化进度条。
     * 返回 Result：成功为提示文案，失败为异常（message 给 UI 展示）。
     */
    fun installSkillFromUrl(
        url: String,
        onProgress: (stage: String, fraction: Float?) -> Unit = { _, _ -> }
    ): Result<String> = runCatching {
        require(url.startsWith("https://")) { "只支持 https 链接" }
        onProgress("连接服务器", null)
        val conn = java.net.URI.create(url).toURL().openConnection() as java.net.HttpURLConnection
        conn.connectTimeout = 30_000
        conn.readTimeout = 60_000
        conn.instanceFollowRedirects = true
        conn.setRequestProperty("User-Agent", "yansui-ai")
        val bytes = try {
            val code = conn.responseCode
            if (code !in 200..299) throw IllegalStateException("下载失败 HTTP $code")
            onProgress("下载技能包", 0f)
            val total = conn.contentLengthLong
            conn.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(16_384)
                var read = 0L
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    read += n
                    if (total > 0) onProgress("下载技能包", (read / total.toDouble()).toFloat().coerceIn(0f, 1f))
                }
                out.toByteArray()
            }
        } finally {
            conn.disconnect()
        }
        installSkillZipBytes(bytes, url.substringAfterLast('/').ifBlank { null }, onProgress).getOrThrow()
    }

    /**
     * 从本地 zip 字节安装技能（Skill 库「导入 zip」入口 / URL 安装共用解压逻辑）。
     * fallbackName：zip 里 front-matter 没有 name/slug 时用的兜底名。
     * onProgress：阶段回调（校验格式/解压写入/适配分析），进度条可视化用。
     */
    fun installSkillZipBytes(
        bytes: ByteArray,
        fallbackName: String?,
        onProgress: (stage: String, fraction: Float?) -> Unit = { _, _ -> }
    ): Result<String> = runCatching {
        onProgress("校验格式", null)
        // zip 魔数 PK\x03\x04：不是 zip 就明确告知（常见于选错文件/链接失效）
        if (bytes.size < 4 || bytes[0] != 0x50.toByte() || bytes[1] != 0x4B.toByte())
            throw IllegalStateException("所选文件不是 zip 技能包（${bytes.size} 字节）")
        // 解压：找最浅层的 SKILL.md 作为主文件，其余文件保留相对路径
        var skillMd: String? = null
        var skillMdDepth = Int.MAX_VALUE
        val others = mutableListOf<Pair<String, ByteArray>>()
        java.util.zip.ZipInputStream(java.io.ByteArrayInputStream(bytes)).use { zis ->
            var e = zis.nextEntry
            while (e != null) {
                if (!e.isDirectory) {
                    val content = zis.readBytes()
                    val parts = e.name.trimEnd('/').split('/')
                    if (parts.last() == "SKILL.md" && parts.size < skillMdDepth) {
                        skillMd = String(content, Charsets.UTF_8)
                        skillMdDepth = parts.size
                    } else {
                        others += e.name to content
                    }
                }
                zis.closeEntry()
                e = zis.nextEntry
            }
        }
        val body = skillMd ?: throw IllegalStateException("压缩包里没有 SKILL.md，无法作为技能安装")
        onProgress("解压写入", null)
        // front-matter 字段：老格式用 name:，SkillHub 新格式常用 slug:（没有则退回调用方给的兜底名）
        fun fmField(key: String) = Regex("(?m)^$key:\\s*(.+)$").find(body)
            ?.groupValues?.get(1)?.trim()?.trim('"', '\'')?.take(40)
        val name = fmField("name") ?: fmField("slug")
            ?: fallbackName?.ifBlank { null } ?: "skill_${System.currentTimeMillis()}"
        val dirName = name.replace(Regex("[\\\\/:*?\"<>|\\s]"), "_")
        val dir = skillsDir.resolve(dirName)
        Files.createDirectories(dir)
        Files.writeString(dir.resolve("SKILL.md"), body)
        var extra = 0
        for ((rawName, content) in others) {
            // 去掉与 SKILL.md 相同的顶层目录前缀（如 zh/SKILL.md → 其余 zh/xxx.md 剥成 xxx.md）
            val trimmed = if (skillMdDepth > 1) {
                val prefix = rawName.split('/').take(skillMdDepth - 1).joinToString("/") + "/"
                if (rawName.startsWith(prefix)) rawName.removePrefix(prefix) else rawName
            } else rawName
            val clean = trimmed.trimStart('/')
            if (clean.isBlank() || clean.startsWith("..")) continue
            if (clean.endsWith("CLS-Certify-Report.md")) continue // SkillHub 附带的证书报告，不是技能内容，跳过
            val target = dir.resolve(clean).normalize()
            if (!target.startsWith(dir)) continue // zip slip 防护：禁止解压逃逸出技能目录
            target.parent?.let { Files.createDirectories(it) }
            Files.write(target, content)
            extra++
        }
        // 移动端适配预检：与注入时同一套分析，提前告知该技能会附哪些适配条目
        onProgress("适配分析", null)
        val loaded = SkillLoader.loadAll(skillsDir).firstOrNull { it.name == name }
        val adaptHit = loaded?.let { SkillAdapter.notesFor(it) != null } == true
        val compat = loaded?.let { SkillAdapter.compatSummary(it) }
        refreshSkills()
        "技能「$name」已安装${if (extra > 0) "（含 $extra 个附加文件）" else ""}" +
            (if (adaptHit) "，已自动适配移动端" else "") + "，到 Skill 库打开开关即可使用" +
            (compat?.let { "\n\n$it" } ?: "")
    }

    /** 单轮任务，阻塞执行（调用方放 IO 线程）；事件经回调吐给 UI。带图时走多模态，支持一次多张 */
    fun send(
        input: String,
        imageBase64: String? = null,
        /** 多张图的 base64（优先于单张 imageBase64，兼容旧调用点） */
        imageBase64s: List<String> = emptyList(),
        onToolStart: (name: String, args: String) -> Unit,
        onToolCall: (name: String, args: String, result: String) -> Unit,
        onDone: (reply: String, rounds: Int, tokensIn: Int, tokensOut: Int) -> Unit,
        onFailed: (String) -> Unit,
        /** SSE 流式增量（P2）：非空时逐字回调，UI 边生成边显示 */
        onToken: ((String) -> Unit)? = null,
        /** 每轮流式开始：UI 清空上一条临时气泡 */
        onStreamStart: (() -> Unit)? = null,
    ) {
        val cfg = config
        if (cfg == null) { onFailed("尚未连接模型，点右上角 ⚡ 选一个"); return }
        if (!busy.compareAndSet(false, true)) { onFailed("当前有任务正在执行"); return }
        cancelRequested = false
        turnThread = Thread.currentThread()
        try {
            val active = skills.filter { it.name !in disabledSkills } // 关闭的技能不注入
            val commandRunner: ((String) -> String)? =
                // Shizuku 已授权则可用；注意 ShizukuGate.run 内部固定用 /sdcard 作工作目录
                // （shell 用户无权进 App 私有目录，传 root 会在已授权时也抛权限异常）
                if (ShizukuGate.granted()) { cmd -> ShizukuGate.run(cmd, null) } else null
            val tools = BuiltinTools(
                workspaceRoot = root,
                memoryDir = memoryDir,
                confirm = { cmd -> askConfirm(cmd) }, // 敏感操作弹 UI 确认（原型待确认卡片）；无 UI 时默拒
                commandRunner = commandRunner, // Shizuku 已授权则可用，否则拒绝并给替代建议
                pythonRunner = { script, code, workdir, args ->
                    // 内置 Python（Chaquopy）：进程内解释器，惰性启动；首次调用会花 1~2 秒初始化
                    PythonRunner.ensure(appContext)
                    PythonRunner.run(script, code, workdir, args)
                }
            )
            val loop = AgentLoop(
                client = ModelClient(cfg),
                config = cfg,
                tools = tools.all,
                skills = active,
                onToolCall = { name, args, result -> onToolCall(name, args, result) },
                onToolStart = { name, args -> onToolStart(name, args) },
                workspaceRoot = root,                       // 技能正文按需读取
                memoryFile = memoryDir.resolve("memory.md"), // 记忆索引注入
                persona = persona().takeIf { it.isNotBlank() }, // 用户自定义人设注入
                // 移动端技能自动适配：第三方技能（SkillHub zip / 自定义）注入前按正文特征附适配说明
                mobileAdapt = true,
                builtinSkillNames = builtinSkills
            )
            val imageUrls = imageBase64s.ifEmpty { imageBase64?.let { listOf(it) } ?: emptyList() }
                .filter { it.isNotBlank() }
                .map { "data:image/jpeg;base64,$it" }
            val reply = loop.run(
                input, history, imageDataUrls = imageUrls, shouldCancel = { cancelRequested },
                onToken = onToken, onStreamStart = onStreamStart
            )
            onDone(reply, loop.lastRounds, loop.lastTokensIn, loop.lastTokensOut)
        } catch (e: Exception) {
            if (cancelRequested) {
                // 悬空的 tool 结果消息用合成 assistant 兜底，上下文保持完整；对 UI 报友好文案
                history.add(buildJsonObject {
                    put("role", JsonPrimitive("assistant"))
                    put("content", JsonPrimitive("（本轮生成被用户停止）"))
                })
                onFailed("已停止生成")
            } else onFailed(e.message ?: e.javaClass.simpleName)
        } catch (e: Throwable) {
            if (cancelRequested) {
                history.add(buildJsonObject {
                    put("role", JsonPrimitive("assistant"))
                    put("content", JsonPrimitive("（本轮生成被用户停止）"))
                })
                onFailed("已停止生成")
            } else {
                // Error 级（NoClassDefFoundError 等）也要拦住：底层缺失绝不能砸掉进程
                onFailed("${e.javaClass.simpleName}: ${e.message ?: ""}")
            }
        } finally {
            busy.set(false)
            stripImagesFromHistory() // 图片只在当轮有效，回完就把 base64 从上下文剥离（省 token，检查点文件也不膨胀）
            saveHistory() // 每轮任务后落盘检查点（后台线程，文件小）
        }
    }

    /** 把历史里带多段 content（含图）的 user 消息还原成纯文本；模型已看过图，留下文字即可 */
    private fun stripImagesFromHistory() {
        for (i in history.indices) {
            val obj = history[i] as? JsonObject ?: continue
            val content = obj["content"] as? JsonArray ?: continue
            val text = content.mapNotNull { part ->
                (part as? JsonObject)?.get("text")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            }.joinToString("\n")
            history[i] = buildJsonObject {
                put("role", JsonPrimitive("user"))
                put("content", JsonPrimitive(text.ifBlank { "（图片已看过）" }))
            }
        }
    }

    /** 保存模型配置；family 按 baseUrl 自动推断 */
    fun saveConfig(baseUrl: String, apiKey: String, model: String, maxRounds: Int = com.mobileagent.core.ModelConfig.DEFAULT_MAX_ROUNDS) {
        val url = baseUrl.trim().trimEnd('/')
        val family = when {
            url.contains("deepseek") -> "deepseek"
            url.contains("minimax") -> "minimax"
            url.contains("localhost") || url.contains("127.0.0.1") -> "local"
            else -> "openai"
        }
        val cfg = ModelConfig(
            baseUrl = url,
            apiKey = apiKey.trim(),
            model = model.trim(),
            family = family,
            maxRounds = maxRounds.coerceIn(16, 60),
            compressRatio = 0.70
        )
        // 空 Key 不加密直接落盘（没 Key 就没必要造一段空密文）
        ModelConfig.save(configPath, cfg) { key -> if (key.isBlank()) key else ApiKeyVault.encrypt(key) ?: key }
        config = cfg
        if (cfg.apiKey.isBlank()) providerKeys.remove(providerKeyOf(url))
        else providerKeys[providerKeyOf(url)] = cfg.apiKey
        saveKeys()
    }

    /** 该厂商是否已存过 Key（模型选择弹窗判断要不要补填） */
    fun keyFor(provider: String): String? = providerKeys[provider]

    fun setProviderKey(provider: String, key: String) {
        // 空 Key = 该接口不需要密钥（本地 Ollama/免鉴权代理），清掉旧 Key 而不是拒绝保存
        if (key.isBlank()) providerKeys.remove(provider) else providerKeys[provider] = key.trim()
        saveKeys()
    }

    // ---- 自定义供应商：保存后成为可选片，可切换、可删除 ----

    /** 当前已保存的自定义供应商（快照，供设置页渲染片） */
    fun listCustomProviders(): List<CustomProvider> = customProviders.toList()

    /**
     * 登记/更新一个自定义供应商。同名（按 baseUrl 归一）覆盖，避免重复片。
     * 名字取域名主体或用户给定，切走再回来时片仍按 baseUrl 匹配回显。
     */
    fun upsertCustomProvider(baseUrl: String, model: String, name: String? = null) {
        val url = baseUrl.trim().trimEnd('/')
        if (url.isBlank()) return
        val label = name?.takeIf { it.isNotBlank() } ?: providerKeyOf(url)
        val idx = customProviders.indexOfFirst { it.baseUrl == url }
        if (idx >= 0) customProviders[idx] = CustomProvider(label, url, model.trim())
        else customProviders.add(CustomProvider(label, url, model.trim()))
        saveCustomProviders()
    }

    /** 删除自定义供应商，并清掉它名下保存的 Key */
    fun removeCustomProvider(baseUrl: String) {
        val url = baseUrl.trim().trimEnd('/')
        val removed = customProviders.firstOrNull { it.baseUrl == url } ?: return
        customProviders.remove(removed)
        providerKeys.remove(providerKeyOf(url))
        saveCustomProviders()
        saveKeys()
    }

    private fun loadCustomProviders() {
        if (ephemeralHistory) return
        customProviders.clear()
        if (!Files.exists(customProvidersPath)) return
        runCatching {
            val arr = Json.parseToJsonElement(customProvidersPath.readTextCompat()).jsonArray
            arr.forEach { el ->
                val o = el.jsonObject
                val url = o["baseUrl"]?.jsonPrimitive?.contentOrNull ?: return@forEach
                val model = o["model"]?.jsonPrimitive?.contentOrNull ?: ""
                val name = o["name"]?.jsonPrimitive?.contentOrNull ?: providerKeyOf(url)
                customProviders.add(CustomProvider(name, url, model))
            }
        }
    }

    private fun saveCustomProviders() {
        if (ephemeralHistory) return
        runCatching {
            val arr = JsonArray(customProviders.map { p ->
                buildJsonObject {
                    put("name", JsonPrimitive(p.name))
                    put("baseUrl", JsonPrimitive(p.baseUrl))
                    put("model", JsonPrimitive(p.model))
                }
            })
            customProvidersPath.writeTextCompat(arr.toString())
        }
    }

    /** 切到预设模型：有 Key 直接切，没 Key 由 UI 先收集（key 参数） */
    fun switchModel(preset: ModelPreset, key: String? = null): Boolean {
        val k = (key ?: providerKeys[preset.provider])?.trim()
        if (k.isNullOrBlank()) return false
        providerKeys[preset.provider] = k
        saveKeys()
        saveConfig(preset.baseUrl, k, preset.model, config?.maxRounds ?: com.mobileagent.core.ModelConfig.DEFAULT_MAX_ROUNDS)
        return true
    }

    // ---- 会话检查点（自研：OpenAI 消息数组整体 JSON 落盘，启动时恢复） ----

    private fun loadHistory() {
        if (ephemeralHistory) return // 定时任务：全新上下文，绝不读用户对话
        if (!Files.exists(historyPath)) return
        runCatching {
            val arr = Json.parseToJsonElement(historyPath.readTextCompat()).jsonArray
            history.clear()
            // 修复旧版本压缩 bug 留下的「孤儿 tool 消息」：
            // 前面没有带 tool_calls 的 assistant 时，tool 消息会被 DeepSeek 直接 400，
            // 这里加载时顺手剔除，并记录待补错的 user 消息（孤儿前面通常是压缩占位）
            val clean = mutableListOf<JsonElement>()
            // 一条 assistant 可能声明多个并行 tool_calls，后面紧跟多条 tool 结果——
            // 必须按声明数量逐条保留，不能用单个布尔（否则第 2 条起被误判为孤儿删掉，
            // 造成 assistant 有 N 个调用却只剩 1 个结果，下次请求仍会 400）。
            var pendingToolResults = 0
            for (el in arr) {
                val obj = el as? JsonObject ?: continue
                when (obj["role"]?.jsonPrimitive?.content) {
                    "assistant" -> {
                        clean.add(el)
                        pendingToolResults = obj["tool_calls"]?.jsonArray?.size ?: 0
                    }
                    "tool" -> if (pendingToolResults > 0) {
                        clean.add(el); pendingToolResults--
                    } // 否则是孤儿 tool，丢弃
                    else -> { clean.add(el); pendingToolResults = 0 }
                }
            }
            history.addAll(clean)
            if (clean.size != arr.size) saveHistory()
        }
    }

    private fun saveHistory() {
        if (ephemeralHistory) return // 定时任务：绝不写用户对话检查点
        runCatching {
            historyPath.parent?.createDirectories()
            historyPath.writeTextCompat(JsonArray(history).toString())
        }
    }

    /**
     * 从检查点恢复界面可显示的对话（user/assistant 文本消息，按顺序）。
     * 供 ChatScreen 首次组合时重建气泡流——模型上下文和界面显示保持一致。
     */
    fun restoredChat(): List<Pair<String, String>> = runCatching {
        if (!Files.exists(historyPath)) return emptyList()
        chatPairs(Json.parseToJsonElement(historyPath.readTextCompat()).jsonArray)
    }.getOrDefault(emptyList())

    /** 消息数组 → 可显示气泡（只取 user/assistant 的文本，跳过工具与系统消息） */
    private fun chatPairs(arr: JsonArray): List<Pair<String, String>> = arr.mapNotNull { el ->
        val obj = el as? JsonObject ?: return@mapNotNull null
        val role = obj["role"]?.jsonPrimitive?.content ?: return@mapNotNull null
        if (role != "user" && role != "assistant") return@mapNotNull null
        val content = (obj["content"] as? JsonPrimitive)?.takeIf { it.isString }?.content
            ?: (obj["content"] as? JsonArray)?.joinToString("\n") { part ->
                (part as? JsonObject)?.get("text")?.jsonPrimitive?.content ?: ""
            } ?: return@mapNotNull null
        if (content.isBlank()) return@mapNotNull null
        role to content
    }

    // ---- 显示流（对话页完整记录，跨话题保留；与模型上下文 history 分离） ----

    private fun msgEntry(role: String, content: String, quote: String? = null, imageFiles: List<String> = emptyList()): JsonObject = buildJsonObject {
        put("t", JsonPrimitive("m")); put("r", JsonPrimitive(role)); put("c", JsonPrimitive(content))
        if (!quote.isNullOrBlank()) put("q", JsonPrimitive(quote)) // 引用上文（追问时挂的引用条）
        if (imageFiles.isNotEmpty()) put("imgs", buildJsonArray { imageFiles.forEach { add(JsonPrimitive(it)) } }) // 已发图缩略图路径
    }

    private fun loadStream() {
        stream.clear()
        runCatching {
            if (Files.exists(streamPath)) {
                stream.addAll(Json.parseToJsonElement(streamPath.readTextCompat()).jsonArray.map { it.jsonObject })
            }
        }
        // 老版本升级迁移：有上下文检查点但显示流为空 → 把当前会话灌进显示流
        if (stream.isEmpty()) {
            val restored = restoredChat()
            if (restored.isNotEmpty()) {
                restored.forEach { (r, c) -> stream.add(msgEntry(r, c)) }
                saveStream()
            }
        }
    }

    private fun saveStream() {
        runCatching {
            streamPath.parent?.createDirectories()
            streamPath.writeTextCompat(JsonArray(stream).toString())
        }
    }

    /** 记录一轮可见对话到显示流（工具卡片不入流）；跨话题持久保留；quote = 引用的上文 */
    fun recordTurn(userText: String, replyText: String, quote: String? = null) {
        beginTurn(userText, quote)
        endTurn(replyText)
    }

    /** 新一轮开始：先把用户消息写进显示流（工具卡片随后按序插入，重启后顺序不乱） */
    /** 本轮开始：用户消息入显示流；imageFiles=已发图缩略图文件路径（重启后历史气泡仍能显示） */
    fun beginTurn(userText: String, quote: String? = null, imageFiles: List<String> = emptyList()) {
        stream.add(msgEntry("user", userText, quote, imageFiles))
        saveStream()
    }

    /** 补挂已发图缩略图到最近的用户消息（后台重试解码成功后回填用） */
    fun appendUserImages(paths: List<String>) {
        if (paths.isEmpty()) return
        for (i in stream.indices.reversed()) {
            val e = stream[i]
            if (e["t"]?.jsonPrimitive?.contentOrNull == "m" && e["r"]?.jsonPrimitive?.contentOrNull == "user") {
                val old = e["imgs"]?.jsonArray?.map { it.jsonPrimitive.content } ?: emptyList()
                stream[i] = msgEntry(
                    "user",
                    e["c"]?.jsonPrimitive?.contentOrNull ?: "",
                    e["q"]?.jsonPrimitive?.contentOrNull,
                    old + paths
                )
                saveStream()
                return
            }
        }
    }

    /** 一次工具调用完成：写进显示流（旧版只在内存里，重启就没了） */
    fun appendTool(name: String, args: String, result: String, ok: Boolean) {
        stream.add(buildJsonObject {
            put("t", JsonPrimitive("tl"))
            put("n", JsonPrimitive(name))
            put("a", JsonPrimitive(args.take(120)))
            put("ok", JsonPrimitive(ok))
            put("r", JsonPrimitive(result.take(600)))
        })
        saveStream()
    }

    /** 本轮结束：追加助手回复 */
    fun endTurn(replyText: String) {
        if (replyText.isNotBlank()) stream.add(msgEntry("assistant", replyText))
        saveStream()
    }

    /** 对话页显示流条目（tag, 内容, 引用；工具卡片额外带参数/结果） */
    data class DisplayEntry(
        val tag: String,       // divider / user / assistant / tool
        val content: String,   // 文本内容；工具条目为工具名
        val quote: String? = null,
        val args: String = "",
        val ok: Boolean = true,
        val result: String = "",
        val images: List<String> = emptyList(), // 已发图缩略图文件路径（user 条目）
    )

    /** 对话页显示流条目 */
    fun streamEntries(): List<DisplayEntry> = stream.map {
        when (it["t"]?.jsonPrimitive?.contentOrNull) {
            "d" -> DisplayEntry("divider", it["l"]?.jsonPrimitive?.contentOrNull ?: "")
            "tl" -> DisplayEntry(
                tag = "tool",
                content = it["n"]?.jsonPrimitive?.contentOrNull ?: "工具",
                args = it["a"]?.jsonPrimitive?.contentOrNull ?: "",
                ok = it["ok"]?.jsonPrimitive?.booleanOrNull ?: true,
                result = it["r"]?.jsonPrimitive?.contentOrNull ?: ""
            )
            else -> DisplayEntry(
                it["r"]?.jsonPrimitive?.contentOrNull ?: "",
                it["c"]?.jsonPrimitive?.contentOrNull ?: "",
                it["q"]?.jsonPrimitive?.contentOrNull,
                images = it["imgs"]?.jsonArray?.mapNotNull { p -> p.jsonPrimitive.contentOrNull } ?: emptyList()
            )
        }
    }

    /** 删除显示流中的一条消息（长按删除用）；只影响对话页显示，模型上下文不动 */
    fun deleteStreamEntry(index: Int): Boolean {
        if (busy.get()) return false
        if (index < 0 || index >= stream.size) return false
        stream.removeAt(index)
        saveStream()
        return true
    }

    /** 显示流第 n 条可见消息在 history 数组中的原始下标（divider 不占位） */
    private fun historySourceIndex(visibleIdx: Int): Int {
        var vi = 0
        history.forEachIndexed { i, el ->
            val obj = el as? JsonObject ?: return@forEachIndexed
            val role = obj["role"]?.jsonPrimitive?.content ?: return@forEachIndexed
            if (role != "user" && role != "assistant") return@forEachIndexed
            val content = (obj["content"] as? JsonPrimitive)?.takeIf { it.isString }?.content
                ?: (obj["content"] as? JsonArray)?.joinToString("\n") {
                    (it as? JsonObject)?.get("text")?.jsonPrimitive?.content ?: ""
                } ?: return@forEachIndexed
            if (content.isBlank()) return@forEachIndexed
            if (vi == visibleIdx) return i
            vi++
        }
        return -1
    }

    /**
     * 清除一条消息：显示流 + 模型上下文一起删（「清除」档，不可恢复）。
     * assistant 带工具调用时，把紧随其后的 tool 结果一并删掉，避免孤儿 tool 消息报错。
     */
    fun clearStreamEntry(index: Int): Boolean {
        if (busy.get()) return false
        if (index < 0 || index >= stream.size) return false
        val visibleIdx = stream.take(index).count { it["t"]?.jsonPrimitive?.contentOrNull == "m" }
        stream.removeAt(index)
        saveStream()
        runCatching {
            val src = historySourceIndex(visibleIdx)
            if (src >= 0) {
                val isToolCall = (history[src] as? JsonObject)?.get("tool_calls") != null
                history.removeAt(src)
                if (isToolCall) {
                    while (src < history.size &&
                        (history[src] as? JsonObject)?.get("role")?.jsonPrimitive?.content == "tool"
                    ) history.removeAt(src)
                }
                saveHistory()
            }
        }
        return true
    }

    // ---- 历史会话（新会话=归档旧对话 + 开新上下文，记录永不丢） ----

    /** 归档会话的摘要，供「历史」列表展示。summary 为正文摘要（可选，索引里存，列表不必读全文） */
    data class SessionInfo(
        val id: String, val title: String, val count: Int, val timeLabel: String,
        val summary: String = ""
    )

    /** 会话元数据索引文件：只存摘要字段，列表打开不再逐条解析完整 history.json */
    private val sessionIndexPath: Path = sessionsDir.resolve("_index.json")

    /** 写会话索引（全量覆盖）。sessionsDir 必须先创建 */
    private fun saveSessionIndex(list: List<SessionInfo>) {
        runCatching {
            sessionsDir.createDirectories()
            sessionIndexPath.writeTextCompat(buildJsonArray {
                list.forEach { s ->
                    add(buildJsonObject {
                        put("id", JsonPrimitive(s.id))
                        put("title", JsonPrimitive(s.title))
                        put("count", JsonPrimitive(s.count))
                        put("timeLabel", JsonPrimitive(s.timeLabel))
                        put("summary", JsonPrimitive(s.summary))
                    })
                }
            }.toString())
        }
    }

    /** 读会话索引；文件格式不对/缺字段返回 null 触发重建 */
    private fun loadSessionIndex(): List<SessionInfo>? = runCatching {
        if (!Files.exists(sessionIndexPath)) return null
        val arr = Json.parseToJsonElement(sessionIndexPath.readTextCompat()).jsonArray
        arr.map { o ->
            val obj = o.jsonObject
            SessionInfo(
                id = obj["id"]!!.jsonPrimitive.content,
                title = obj["title"]!!.jsonPrimitive.content,
                count = obj["count"]!!.jsonPrimitive.content.toIntOrNull() ?: 0,
                timeLabel = obj["timeLabel"]!!.jsonPrimitive.content,
                summary = obj["summary"]?.jsonPrimitive?.contentOrNull ?: ""
            )
        }
    }.getOrNull()

    /** 把当前上下文写进 sessions/<时间戳>.json；返回归档 id（无内容返回 null） */
    private fun archiveHistory(): String? {
        if (history.isEmpty()) return null
        return runCatching {
            sessionsDir.createDirectories()
            val fmt = java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US)
            var id = fmt.format(java.util.Date())
            var f = sessionsDir.resolve("$id.json")
            var n = 1
            while (Files.exists(f)) { id = fmt.format(java.util.Date()) + "-$n"; f = sessionsDir.resolve("$id.json"); n++ }
            f.writeTextCompat(JsonArray(history).toString())
            // 顺手把这条会话的元数据写进索引（增量追加，避免下次列表全量重扫）
            val pairs = chatPairs(JsonArray(history))
            val meta = SessionInfo(
                id = id,
                title = pairs.firstOrNull { it.first == "user" }?.second?.take(24)?.replace("\n", " ") ?: "（空会话）",
                count = pairs.count { it.first == "user" },
                timeLabel = timeLabelOf(id),
                summary = pairs.firstOrNull { it.first == "user" }?.second?.take(120)?.replace("\n", " ") ?: ""
            )
            val current = loadSessionIndex().orEmpty().toMutableList()
            current.add(0, meta)
            saveSessionIndex(current)
            sessionIndexCache = null // 索引变了，下次列表重读
            id
        }.getOrNull()
    }

    /** 从归档 id（yyyyMMdd-HHmmss[-n]）推导展示时间标签 */
    private fun timeLabelOf(rawId: String): String = rawId.take(8).let {
        if (it.length < 8) return ""
        "${it.substring(4, 6)}/${it.substring(6, 8)} " +
            rawId.substringAfter("-", "").take(4).let { t ->
                if (t.length >= 4) "${t.substring(0, 2)}:${t.substring(2, 4)}" else ""
            }
    }.trim()

    /** 历史会话列表（新的在前）。
     *  优先读 sidecar 索引 _index.json（只含摘要，不解析全文）；索引缺失或与目录不同步时
     *  才逐条解析会话文件重建一次。ids 对不上即视为失效——覆盖老安装（没有索引）与手工增删文件。 */
    private var sessionIndexCache: List<SessionInfo>? = null

    fun archivedSessions(): List<SessionInfo> = runCatching {
        if (!Files.exists(sessionsDir)) return emptyList()
        sessionIndexCache?.let { return it }
        // 目录里真实的会话 id 集合（排除索引文件本身）
        val fileIds = Files.list(sessionsDir).use { s ->
            s.map { it.fileName.toString() }
                .filter { it.endsWith(".json") && it != "_index.json" }
                .map { it.removeSuffix(".json") }
                .sorted(Comparator.reverseOrder())
                .collect(java.util.stream.Collectors.toList())
        }
        val indexed = loadSessionIndex()
        val list = if (indexed != null && indexed.map { it.id }.toSet() == fileIds.toSet()) {
            indexed.sortedByDescending { it.id }
        } else {
            // 索引缺失/不同步：解析全文重建一次，并落盘供下次直接用
            val rebuilt = fileIds.map { rawId ->
                val pairs = runCatching {
                    sessionChat(rawId)
                }.getOrDefault(emptyList())
                SessionInfo(
                    id = rawId,
                    title = pairs.firstOrNull { it.first == "user" }?.second?.take(24)?.replace("\n", " ")
                        ?: "（空会话）",
                    count = pairs.count { it.first == "user" },
                    timeLabel = timeLabelOf(rawId),
                    summary = pairs.firstOrNull { it.first == "user" }?.second?.take(120)?.replace("\n", " ") ?: ""
                )
            }
            saveSessionIndex(rebuilt)
            rebuilt
        }
        sessionIndexCache = list
        list
    }.getOrDefault(emptyList())

    /** 读取某个归档会话的可显示消息 */
    fun sessionChat(id: String): List<Pair<String, String>> = runCatching {
        val f = sessionsDir.resolve("$id.json")
        if (!Files.exists(f)) return emptyList()
        chatPairs(Json.parseToJsonElement(f.readTextCompat()).jsonArray)
    }.getOrDefault(emptyList())

    /** 历史全文搜索单条命中：所属会话 + 消息序号（供跳转定位）+ 片段文本 + 完整原文（跳主页列表匹配用） */
    data class SessionHit(
        val session: SessionInfo, val msgIndex: Int, val role: String,
        val snippet: String, val full: String
    )

    /** 命中片段截取：以首个命中位置为中心的前后上下文，约 60 字；无命中返回 null（供 UI 与引擎共用口径） */
    fun hitSnippet(content: String, q: String, ctxBefore: Int = 22, ctxAfter: Int = 38): String? {
        val idx = content.lowercase().indexOf(q.lowercase())
        if (idx < 0) return null
        val start = maxOf(0, idx - ctxBefore)
        val end = minOf(content.length, idx + q.length + ctxAfter)
        return buildString {
            if (start > 0) append("…")
            append(content.substring(start, end).replace("\n", " "))
            if (end < content.length) append("…")
        }
    }

    /**
     * 跨归档会话全文搜索（大小写不敏感）。
     * 按会话时间倒序逐条消息匹配，返回全部命中（截前 60 条防超长会话刷屏）。
     * 片段截取：以首个命中位置为中心的前后上下文，约 60 字。
     * 调用方须在后台线程（IO/Default）调用——逐会话解析 JSON，量大会卡主线程。
     */
    fun searchSessions(query: String): List<SessionHit> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val out = mutableListOf<SessionHit>()
        for (s in archivedSessions()) {
            val msgs = sessionChat(s.id)
            for ((i, pair) in msgs.withIndex()) {
                val (role, content) = pair
                val snippet = hitSnippet(content, q) ?: continue
                out.add(SessionHit(s, i, role, snippet, content))
                if (out.size >= 60) return out
            }
        }
        return out
    }

    /**
     * 新会话：当前对话归档到历史，然后清空上下文开新话题（长期记忆保留）。
     * 任务执行中返回 null。
     */
    fun startNewSession(): String? {
        if (busy.get()) return null
        val archived = archiveHistory()
        history.clear()
        runCatching { Files.deleteIfExists(historyPath) } // 检查点同步清空
        // 显示流不清空：插入话题分隔，旧记录继续留在对话页
        stream.add(buildJsonObject {
            put("t", JsonPrimitive("d")); put("l", JsonPrimitive("新话题 · 上次对话已存入历史"))
        })
        saveStream()
        return archived ?: ""
    }

    private fun loadKeys() {
        providerKeys.clear()
        if (!Files.exists(keysPath)) return
        runCatching {
            Json.parseToJsonElement(keysPath.readTextCompat()).jsonObject.forEach { (k, v) ->
                providerKeys[k] = ApiKeyVault.decrypt(v.jsonPrimitive.content) ?: ""
            }
        }
    }

    private fun saveKeys() {
        runCatching {
            keysPath.writeTextCompat(
                JsonObject(providerKeys.mapValues { (_, v) ->
                    JsonPrimitive(ApiKeyVault.encrypt(v) ?: v)
                }).toString()
            )
        }
    }

    private fun loadSkillState() {
        disabledSkills.clear()
        if (!Files.exists(skillStatePath)) return
        runCatching {
            Json.parseToJsonElement(skillStatePath.readTextCompat()).jsonObject.forEach { (k, v) ->
                if (v.jsonPrimitive.booleanOrNull == false) disabledSkills.add(k)
            }
        }
    }

    private fun saveSkillState() {
        runCatching {
            skillStatePath.parent?.createDirectories()
            skillStatePath.writeTextCompat(
                JsonObject(skills.associate { it.name to JsonPrimitive(it.name !in disabledSkills) }).toString()
            )
        }
    }

    // ---- 人设与记忆（WorkBuddy 式：用户可直接在设置页编辑） ----

    /** 当前人设文本（data/persona.md，空文件返回空串） */
    fun persona(): String = runCatching {
        if (!Files.exists(personaPath)) "" else personaPath.readTextCompat()
    }.getOrDefault("")

    /** 保存人设；下一条消息即生效（AgentLoop 每次任务重新构造） */
    fun savePersona(text: String) {
        personaPath.parent?.createDirectories()
        personaPath.writeTextCompat(text.trim())
    }

    /** 当前长期记忆全文（data/memory/memory.md） */
    fun memoryText(): String = runCatching {
        val f = memoryDir.resolve("memory.md")
        if (!Files.exists(f)) "" else f.readTextCompat()
    }.getOrDefault("")

    /** 保存长期记忆全文 */
    fun saveMemory(text: String) {
        memoryDir.createDirectories()
        memoryDir.resolve("memory.md").writeTextCompat(text.trim())
    }

    /**
     * 从历史对话提炼记忆与人设（一次性模型调用，无工具）。
     * 覆盖当前会话 + 最近 2 个归档会话；结果回调给 UI 确认后落盘。
     * 返回 false 表示忙或未连模型。
     */
    fun distillFromHistory(
        onDone: (memoryPart: String, personaPart: String) -> Unit,
        onFailed: (String) -> Unit,
    ) {
        val cfg = config
        if (cfg == null) { onFailed("尚未连接模型"); return }
        if (!busy.compareAndSet(false, true)) { onFailed("当前有任务正在执行"); return }
        Thread {
            try {
                val sb = StringBuilder()
                fun feed(pairs: List<Pair<String, String>>) {
                    pairs.takeLast(60).forEach { (r, c) ->
                        sb.append(if (r == "user") "用户: " else "AI: ").append(c.take(400)).append('\n')
                    }
                }
                feed(restoredChat())
                archivedSessions().take(2).forEach { feed(sessionChat(it.id)) }
                if (sb.isBlank()) { onFailed("还没有历史对话可提炼"); return@Thread }
                val prompt = "以下是你和用户的历史对话记录。请提炼值得长期记住的信息，输出两段（严格用这两个标题，不要多余的话）：\n" +
                    "## 记忆\n- 用户个人信息、喜好厌恶、重要日期、约定、项目背景，一行一条简洁事实（没有就写「无」）\n" +
                    "## 人设建议\n- 综合对话中用户对 AI 角色的期望，给一段 60 字以内的角色设定（性格、称呼、语气；没有则写「无」）\n\n" +
                    "对话记录：\n${sb.take(12000)}"
                val resp = ModelClient(cfg).chat(
                    listOf(buildJsonObject { put("role", JsonPrimitive("user")); put("content", JsonPrimitive(prompt)) }),
                    emptyList()
                )
                val content = (((resp["choices"]?.jsonArray?.firstOrNull() as? JsonObject)
                    ?.get("message") as? JsonObject)
                    ?.get("content") as? JsonPrimitive)?.content ?: ""
                val memPart = content.substringAfter("## 记忆", "").substringBefore("##").trim()
                val perPart = content.substringAfter("## 人设建议", "").trim()
                if (memPart.isBlank() && perPart.isBlank()) { onFailed("提炼失败，模型没给出有效内容"); return@Thread }
                onDone(memPart.removePrefix("-").trim(), perPart.trim())
            } catch (e: Exception) {
                onFailed(e.message ?: e.javaClass.simpleName)
            } catch (e: Throwable) {
                onFailed("${e.javaClass.simpleName}: ${e.message ?: ""}")
            } finally {
                busy.set(false)
            }
        }.start()
    }

    /** 把提炼结果落盘：记忆追加、人设仅在为空时写入（不覆盖用户已写的） */
    fun applyDistilled(memoryPart: String, personaPart: String) {
        if (memoryPart.isNotBlank() && memoryPart != "无") {
            // 落盘兜底：记忆文件被占用/IO 异常时不打断当前对话，本轮记忆丢弃下轮再提炼
            runCatching {
                memoryDir.createDirectories()
                val mf = memoryDir.resolve("memory.md")
                // 结构化去重：已存在的同类事实更新而非重复追加
                memoryPart.lineSequence().map { it.trim() }.filter { it.isNotBlank() }.forEach { line ->
                    val body = line.removePrefix("- ").trim()
                    val sep = body.indexOf('|')
                    if (sep > 0) MemoryStore.append(mf, body.substring(0, sep).trim(), body.substring(sep + 1).trim())
                    else MemoryStore.append(mf, "", body)
                }
                MemoryStore.trim(mf) // 每类保留最近 30 条，防无限累积
            }
        }
        if (personaPart.isNotBlank() && personaPart != "无" && persona().isBlank()) {
            runCatching { savePersona(personaPart) }
        }
    }

    /** 清空全部对话记录：当前上下文 + 显示流 + 归档会话（人设/记忆/配置/技能都不动）；执行中返回 false */
    fun clearAllChats(): Boolean {
        if (busy.get()) return false
        history.clear()
        stream.clear()
        runCatching { Files.deleteIfExists(historyPath) }
        runCatching { Files.deleteIfExists(streamPath) }
        runCatching {
            if (Files.exists(sessionsDir)) {
                val files = Files.list(sessionsDir).use { s -> s.collect(java.util.stream.Collectors.toList()) }
                files.forEach { Files.deleteIfExists(it) }
            }
        }
        sessionIndexCache = null
        onChatsCleared?.invoke()
        return true
    }

    /** 对话被清空时通知界面（ChatScreen 注册，清掉内存气泡） */
    var onChatsCleared: (() -> Unit)? = null

    // ---- 技能开关（技能页 Switch；关闭的技能不注入提示词） ----

    fun isSkillEnabled(name: String): Boolean = name !in disabledSkills

    fun setSkillEnabled(name: String, enabled: Boolean) {
        if (enabled) disabledSkills.remove(name) else disabledSkills.add(name)
        saveSkillState()
    }

    /** 删除已安装技能（含整个技能目录）；内置技能不可删（返回 false），任务执行中拒绝 */
    fun deleteSkill(name: String): Boolean {
        if (busy.get()) return false
        if (name in builtinSkills) return false // 内置随 APK 提取，删除会被启动覆盖回来；明确不可删
        val sanitized = name.replace(Regex("[\\\\/:*?\"<>|\\s]"), "_")
        // 同名技能可能存在于多个目录（不同渠道重复安装）：凡目录名匹配或 SKILL.md 的 name 匹配的全部删掉
        val targets = runCatching {
            java.nio.file.Files.list(skillsDir).use { stream ->
                stream.filter { java.nio.file.Files.isDirectory(it) }
                    .filter {
                        it.fileName.toString() == sanitized ||
                            SkillLoader.parse(it)?.name == name
                    }
                    .collect(java.util.stream.Collectors.toList())
            }
        }.getOrDefault(emptyList())
        if (targets.isEmpty()) return false
        val ok = runCatching {
            // 递归删除技能目录（含 references/ 等附加文件），从深到浅
            targets.forEach { dir ->
                java.nio.file.Files.walk(dir)
                    .sorted(java.util.Comparator.reverseOrder())
                    .forEach { java.nio.file.Files.deleteIfExists(it) }
            }
        }.isSuccess
        if (!ok) return false
        disabledSkills.remove(name) // 开关状态一并清掉
        saveSkillState()
        refreshSkills()
        return true
    }

    /** 清空长期记忆文件；任务执行中返回 false */
    fun clearMemory(): Boolean {
        if (busy.get()) return false
        val f = memoryDir.resolve("memory.md").toFile()
        return !f.exists() || f.delete()
    }

    /**
     * 启用带合规闸门的技能：把闸门字段写为 true 后重新过闸门。
     * 调用方（UI）必须先让用户显式确认年满 18 周岁。
     */
    fun enableGatedSkill(skillName: String): Boolean {
        val skill = skills.firstOrNull { it.name == skillName } ?: return false
        val gateFile = skill.dir.resolve("gate.json")
        if (!Files.exists(gateFile)) return false
        val gate = Json.parseToJsonElement(gateFile.readTextCompat()).jsonObject
        val rel = gate["setting"]?.jsonPrimitive?.content ?: return false
        val field = gate["field"]?.jsonPrimitive?.content ?: return false
        val settingsPath = root.resolve(rel).normalize()
        settingsPath.parent?.createDirectories()
        val existing: JsonObject = if (Files.exists(settingsPath))
            Json.parseToJsonElement(settingsPath.readTextCompat()).jsonObject else JsonObject(emptyMap())
        settingsPath.writeTextCompat(setDeep(existing, field.split('.'), true).toString())
        refreshSkills()
        return true
    }

    /** 深合并写嵌套 JSON 字段（合规确认 → {"合规":{"已满18周岁确认":true}}） */
    private fun setDeep(target: JsonObject, keys: List<String>, value: Boolean): JsonObject {
        if (keys.isEmpty()) return target
        if (keys.size == 1) {
            return JsonObject(target.toMutableMap().apply { put(keys[0], JsonPrimitive(value)) })
        }
        val child = (target[keys.first()] as? JsonObject) ?: JsonObject(emptyMap())
        return JsonObject(target.toMutableMap().apply { put(keys.first(), setDeep(child, keys.drop(1), value)) })
    }

    /**
     * 从 assets/skills 递归提取技能包（覆盖式，用户数据在 data/ 不受影响）。
     * 已热更新过的技能目录（有 .hotupdate.json 标记）跳过——本地更新版优先于 APK 内置版。
     */
    private fun extractSkillsFromAssets() {
        fun copy(assetPath: String, target: Path) {
            val children = appContext.assets.list(assetPath) ?: return
            if (children.isEmpty()) {
                target.parent?.createDirectories()
                appContext.assets.open(assetPath).use { input ->
                    Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING)
                }
            } else {
                for (child in children) copy("$assetPath/$child", target.resolve(child))
            }
        }
        // 顶层按技能目录跳过：热更新过的目录保持云端版本，不被 APK 内置旧版覆盖
        appContext.assets.list("skills")?.forEach { skill ->
            if (Files.exists(skillsDir.resolve(skill).resolve(".hotupdate.json"))) return@forEach
            copy("skills/$skill", skillsDir.resolve(skill))
        }
    }
}
