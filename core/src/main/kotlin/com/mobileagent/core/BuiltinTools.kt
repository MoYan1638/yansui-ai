package com.mobileagent.core

import kotlinx.serialization.json.*
import java.net.HttpURLConnection
import java.net.URI
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import kotlin.io.path.*

/**
 * M1 内置工具集（对应方案 12.1）。
 * 文件类工具一律沙箱在 workspaceRoot 内，防止模型路径穿越乱写系统文件。
 * run_command 是敏感操作：执行前经 confirm 钩子（命令行 = y/n 询问；App 阶段 = 待确认卡片）。
 */
class BuiltinTools(
    workspaceRoot: Path,
    memoryDir: Path,
    private val confirm: (command: String) -> Boolean = { true },
    private val commandRunner: ((command: String) -> String)? = null, // 命令执行通道：桌面 JVM=本地 shell；移动端=Shizuku；未接入则拒绝
    private val pythonRunner: ((script: String?, code: String?, workdir: String?, args: List<String>) -> String)? = null
    // 内置 Python 运行时：返回 JSON {"code":..,"stdout":..,"stderr":..}；未接入则 run_python 拒绝
) {
    private val root: Path = workspaceRoot.toAbsolutePath().normalize()
    private val memoryFile: Path = memoryDir.resolve("memory.md").toAbsolutePath().normalize()

    private fun resolveInRoot(rel: String, forWrite: Boolean = false): Path {
        if (rel.isBlank()) throw ToolException("路径不能为空")
        val p = root.resolve(rel).normalize()
        if (!p.startsWith(root)) throw ToolException("路径越界：只允许访问工作区内（$root）")
        if (forWrite && p == root) throw ToolException("不能写工作区根目录本身")
        return p
    }

    val all: List<Tool> = listOf(
        object : Tool {
            override val name = "read_file"
            override val description = "读取工作区内一个文本文件的内容"
            override val usage = "path 只能是工作区内相对路径，不要拼绝对路径；读之前不确定文件是否存在可先用 list_dir 查看"
            override val parameters = """{"type":"object","properties":{"path":{"type":"string","description":"工作区内相对路径"}},"required":["path"]}"""
            override fun execute(args: JsonObject): String {
                val rel = args["path"]!!.jsonPrimitive.content
                val p = resolveInRoot(rel)
                // 文件尚未创建属于正常状态（首次使用的人设/记忆），不当错误——技能约定「不存在视为空」
                if (!Files.exists(p)) return "（文件不存在：$rel —— 视为空内容；需要时用 write_file 创建）"
                return p.readTextCompat()
            }
        },
        object : Tool {
            override val name = "write_file"
            override val description = "写入（或创建）工作区内一个文本文件，覆盖式写入"
            override val usage = "覆盖式写入：修改文件前必须先 read_file 原文，在原文基础上改，不要凭记忆重写整个文件"
            override val parameters = """{"type":"object","properties":{"path":{"type":"string","description":"工作区内相对路径"},"content":{"type":"string","description":"完整文件内容"}},"required":["path","content"]}"""
            override fun execute(args: JsonObject): String {
                val p = resolveInRoot(args["path"]!!.jsonPrimitive.content, forWrite = true)
                p.parent?.createDirectories()
                p.writeTextCompat(args["content"]!!.jsonPrimitive.content)
                return "已写入 ${p.fileName}（${Files.size(p)} 字节）"
            }
        },
        object : Tool {
            override val name = "list_dir"
            override val description = "列出工作区内某目录的文件与子目录"
            override val usage = "path 不传默认列根目录；只列一层，看子目录内容需再次调用"
            override val parameters = """{"type":"object","properties":{"path":{"type":"string","description":"工作区内相对路径，默认为根目录"}}}"""
            override fun execute(args: JsonObject): String {
                val rel = args["path"]?.jsonPrimitive?.contentOrNull ?: "."
                val p = resolveInRoot(rel)
                if (!Files.exists(p)) return "（目录不存在：$rel —— 视为空）"
                if (!Files.isDirectory(p)) throw ToolException("不是目录：$p")
                return Files.list(p).use { stream ->
                    stream.map { entry ->
                        (if (Files.isDirectory(entry)) "[目录] " else "[文件] ") + entry.fileName
                    }.toList().joinToString("\n").ifBlank { "（空目录）" }
                }
            }
        },
        object : Tool {
            override val name = "http_request"
            override val description = "发起 HTTP GET/POST 请求（用于调外部 API）"
            override val usage = "仅支持 https；POST 的 body 必须是合法 JSON 字符串；返回体超过 2000 字符会被截断，需要更多分页拉取"
            override val parameters = """{"type":"object","properties":{"url":{"type":"string","description":"完整 URL，必须 https"},"method":{"type":"string","enum":["GET","POST"]},"body":{"type":"string","description":"POST 时的请求体"}},"required":["url"]}"""
            override fun execute(args: JsonObject): String {
                val url = args["url"]!!.jsonPrimitive.content
                if (!url.startsWith("https://")) throw ToolException("只允许 https 请求")
                val method = args["method"]?.jsonPrimitive?.contentOrNull ?: "GET"
                if (method.uppercase() !in listOf("GET", "POST")) throw ToolException("不支持的方法：$method")
                // HttpURLConnection：JVM / Android 全版本通用（java.net.http 是桌面 JVM 专属）
                val conn = URI.create(url).toURL().openConnection() as HttpURLConnection
                try {
                    conn.requestMethod = method.uppercase()
                    conn.connectTimeout = 30_000
                    conn.readTimeout = 30_000
                    if (method.uppercase() == "POST") {
                        conn.doOutput = true
                        conn.setRequestProperty("Content-Type", "application/json")
                        conn.outputStream.use {
                            it.write((args["body"]?.jsonPrimitive?.contentOrNull ?: "").toByteArray(Charsets.UTF_8))
                        }
                    }
                    val code = conn.responseCode
                    val respBody = if (code in 200..299)
                        conn.inputStream.readBytes().toString(Charsets.UTF_8)
                    else
                        conn.errorStream?.readBytes()?.toString(Charsets.UTF_8) ?: ""
                    return "HTTP $code\n${respBody.take(2000)}"
                } finally {
                    conn.disconnect()
                }
            }
        },
        object : Tool {
            override val name = "fetch_url"
            override val description = "读取网页链接的正文（自动去掉广告、导航、脚本，提取文章主体）"
            override val usage = "用户给了 http(s) 链接想让你读内容时用；返回标题+正文（上限 12000 字）；纯 JS 渲染的页面可能抓不到，抓不到就照实说明，不要编造正文"
            override val parameters = """{"type":"object","properties":{"url":{"type":"string","description":"完整的 http/https URL"}},"required":["url"]}"""
            override fun execute(args: JsonObject): String {
                val url = args["url"]?.jsonPrimitive?.contentOrNull
                    ?: throw ToolException("缺少 url 参数")
                return try {
                    WebReader.fetchReadable(url)
                } catch (e: ToolException) {
                    throw e
                } catch (e: Exception) {
                    throw ToolException("网页读取失败：${e.message ?: e.javaClass.simpleName}")
                }
            }
        },
        object : Tool {
            override val name = "memory_read"
            override val description = "读取长期记忆（跨会话保存的用户信息与项目要点）"
            override val usage = "无需参数，直接调用；任务涉及用户个人偏好/历史约定时先读一次再行动。记忆条目形如「分类|事实」，分类可省略"
            override val parameters = """{"type":"object","properties":{}}"""
            override fun execute(args: JsonObject): String {
                if (!Files.exists(memoryFile)) return "（记忆为空）"
                return memoryFile.readTextCompat()
            }
        },
        object : Tool {
            override val name = "memory_write"
            override val description = "写入长期记忆。append 追加（同事实自动去重更新）；update 用新事实覆盖旧事实；remove_by_category 按分类清理；replace 整体替换（谨慎）"
            override val usage = "默认 append 一条简洁事实；同一件事有新进展用 update（category + match_prefix 定位旧条目）；别用 replace（会抹掉全部记忆）。category 可选，如 偏好/项目/健康"
            override val parameters = """{"type":"object","properties":{"mode":{"type":"string","enum":["append","update","remove_by_category","replace"]},"content":{"type":"string"},"category":{"type":"string","description":"记忆分类标签，如 偏好/项目/健康"},"match_prefix":{"type":"string","description":"update 时定位旧条目的正文前缀"}},"required":["mode","content"]}"""
            override fun execute(args: JsonObject): String {
                val mode = args["mode"]?.jsonPrimitive?.contentOrNull ?: "append"
                val category = args["category"]?.jsonPrimitive?.contentOrNull ?: ""
                when (mode) {
                    "replace" -> {
                        val content = args["content"]?.jsonPrimitive?.contentOrNull
                            ?: throw ToolException("缺少 content 参数")
                        memoryFile.parent?.let { Files.createDirectories(it) }
                        memoryFile.writeTextCompat(content)
                        return "记忆已整体替换"
                    }
                    "remove_by_category" -> {
                        // 防误删：不带 category 一律拒绝，绝不默认清「一般」分类（模型忘传参数时不至于整类记忆消失）
                        val cat = category.trim()
                        if (cat.isEmpty()) throw ToolException("缺少 category 参数：请指明要清理的分类名")
                        val n = MemoryStore.removeByCategory(memoryFile, cat)
                        return if (n > 0) "已清理分类「$cat」的 $n 条记忆" else "分类「$cat」下没有记忆条目"
                    }
                    "update" -> {
                        val content = args["content"]?.jsonPrimitive?.contentOrNull
                            ?: throw ToolException("缺少 content 参数")
                        val prefix = args["match_prefix"]?.jsonPrimitive?.contentOrNull ?: ""
                        val r = MemoryStore.update(memoryFile, category.ifBlank { null }, prefix, content)
                        return "记忆已" + if (r == "updated") "更新（覆盖旧事实）" else "追加"
                    }
                    else -> { // append：结构化去重写入
                        val content = args["content"]?.jsonPrimitive?.contentOrNull
                            ?: throw ToolException("缺少 content 参数")
                        val r = MemoryStore.append(memoryFile, category, content)
                        return "记忆已" + if (r == "updated") "更新（去重）" else "保存"
                    }
                }
            }
        },
        object : Tool {
            override val name = "run_python"
            override val description = "用本机内置的 Python 3.13 运行脚本或内联代码（第三方技能的 Python 脚本用它执行）。内置标准库与预装库（requests、yaml、bs4）；不是 shell 里的 python 命令，run_command 里没有 python"
            override val usage = "script 与 code 至少给一个：技能脚本传工作区内相对路径（如 skills/xxx/main.py），快速计算/转换直接给 code；第三方库若未预装会 ImportError，改用标准库等效实现或向用户说明；单次执行上限 60 秒，别写死循环"
            override val parameters = """{"type":"object","properties":{"script":{"type":"string","description":"工作区内脚本相对路径"},"code":{"type":"string","description":"直接执行的 Python 代码"},"args":{"type":"array","items":{"type":"string"},"description":"传给脚本的 sys.argv 参数"},"workdir":{"type":"string","description":"工作目录，工作区内相对路径，默认工作区根"}},"required":[]}"""
            override fun execute(args: JsonObject): String {
                val runner = pythonRunner
                    ?: throw ToolException("本机未接入 Python 运行时")
                val script = args["script"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }?.let {
                    resolveInRoot(it).toString()
                }
                val code = args["code"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                if (script == null && code == null) throw ToolException("script 与 code 至少给一个")
                val workdir = args["workdir"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }?.let {
                    resolveInRoot(it).toString()
                }
                val argv = (args["args"] as? JsonArray)?.mapNotNull { it.jsonPrimitive.contentOrNull } ?: emptyList()
                val raw = runner(script, code, workdir, argv)
                // 执行器返回 JSON：解析后拼成可读文本，超长截断（防止单次输出撑爆上下文）
                val obj = runCatching { Json.parseToJsonElement(raw).jsonObject }.getOrNull()
                    ?: return raw.take(6000)
                val exitCode = obj["code"]?.jsonPrimitive?.intOrNull ?: 1
                val stdout = obj["stdout"]?.jsonPrimitive?.contentOrNull ?: ""
                val stderr = obj["stderr"]?.jsonPrimitive?.contentOrNull ?: ""
                val sb = StringBuilder()
                sb.append(if (exitCode == 0) "退出码 0（成功）" else "退出码 $exitCode（失败）")
                if (stdout.isNotBlank()) sb.append("\n--- stdout ---\n").append(stdout.take(6000))
                if (stderr.isNotBlank()) sb.append("\n--- stderr ---\n").append(stderr.take(2500))
                if (stdout.length > 6000) sb.append("\n（stdout 超长已截断）")
                return sb.toString()
            }
        },
        object : Tool {
            override val name = "run_command"
            override val description = "在工作区内执行一条命令行命令（敏感操作，会先请求用户确认）；移动端经 Shizuku 执行，工作目录为 /sdcard，只能访问 shell 用户可读的路径（不要用 App 私有目录里的相对路径）"
            override val usage = "敏感操作：调用后用户会看到确认弹窗，被拒绝就换方法，不要反复重试同一命令"
            override val parameters = """{"type":"object","properties":{"command":{"type":"string","description":"要执行的命令"}},"required":["command"]}"""
            override fun execute(args: JsonObject): String {
                val cmd = args["command"]!!.jsonPrimitive.content
                if (!confirm(cmd)) throw ToolException("用户拒绝了该命令（或 120 秒未确认超时）；若用户仍需要，请重新发起并等待确认")
                val runner = commandRunner
                    ?: throw ToolException("当前设备未接入命令行通道（未安装/未授权 Shizuku）。请改用文件/HTTP 工具完成任务，或向用户说明")
                return runner(cmd)
            }
        }
    )
}
