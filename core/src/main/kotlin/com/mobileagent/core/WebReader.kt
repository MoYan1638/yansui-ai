package com.mobileagent.core

import java.net.HttpURLConnection
import java.net.URI
import java.nio.charset.Charset

/**
 * 网址正文抓取（纯 JVM/Kotlin，HttpURLConnection，无第三方依赖，Android 全版本可用）。
 * 供两条链路复用：
 *  1) App 层 ChatScreen.send()：用户消息里贴了链接，后台抓取正文拼进 prompt
 *  2) core 工具 fetch_url：模型在对话中主动读用户给的链接
 *
 * 设计取舍：不引 Jsoup（core 是桌面/移动共用的轻量内核），用正则做「够用就好」的清洗——
 * 去脚本样式导航、优先 article/main/body、标签转换行、实体解码、压缩空白、限长。
 * 对 SSR 的资讯/博客/文档页效果良好；纯 JS 渲染的 SPA 只能拿到骨架，抓不到会明确报错让上层降级。
 */
object WebReader {

    /** 单页最多读取的字节数，防止超大响应把内存吃满 */
    private const val MAX_BYTES = 3 * 1024 * 1024
    /** 喂给模型的正文上限（字符），超出截断并标注 */
    private const val MAX_CHARS = 12_000
    private const val CONNECT_TIMEOUT = 12_000
    private const val READ_TIMEOUT = 15_000

    private val URL_RE = Regex("""https?://[^\s<>"'）】》]+""", RegexOption.IGNORE_CASE)
    private val CHARSET_RE = Regex("""(?i)charset\s*=\s*["']?([\w-]+)""")

    /** 提取文本中的 http(s) 链接，去重、去尾随标点、最多 5 个（防一条消息塞一堆链接拖慢发送） */
    fun extractUrls(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        return URL_RE.findAll(text)
            .map { it.value.trimEnd('.', ',', ';', '!', '?', '。', '，', '；', '！', '？', ')', '）', '】', '》') }
            .filter { it.length > 12 } // 过滤 http://a 这类明显无效串
            .distinct()
            .take(5)
            .toList()
    }

    /**
     * 抓取网页正文。抛异常表示「抓不到/解析失败」，由调用方决定如何降级。
     * @return 形如「标题：xxx\n链接：xxx\n\n正文...」的干净文本
     */
    fun fetchReadable(rawUrl: String): String {
        val url = rawUrl.trim()
        if (!url.startsWith("http://", true) && !url.startsWith("https://", true))
            throw IllegalArgumentException("只支持 http/https 链接")

        val conn = URI.create(url).toURL().openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "GET"
            conn.connectTimeout = CONNECT_TIMEOUT
            conn.readTimeout = READ_TIMEOUT
            conn.instanceFollowRedirects = true
            //  defeats 大部分「拒绝 curl/未知 UA」的站点；保持普通浏览器 UA，不做伪装绕登录
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120 Mobile Safari/537.36")
            conn.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")

            val code = conn.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")

            val contentType = conn.contentType.orEmpty()
            val bytes = conn.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                while (total < MAX_BYTES) {
                    val n = input.read(buf, 0, minOf(buf.size, MAX_BYTES - total))
                    if (n < 0) break
                    out.write(buf, 0, n)
                    total += n
                }
                out.toByteArray()
            }

            // 编码：Content-Type 优先，其次 HTML 里的 <meta charset>，最后 UTF-8
            val declared = CHARSET_RE.find(contentType)?.groupValues?.get(1)
                ?: CHARSET_RE.find(String(bytes, 0, minOf(bytes.size, 4096), Charsets.ISO_8859_1))?.groupValues?.get(1)
            val charset = runCatching { declared?.let { Charset.forName(it) } }.getOrNull() ?: Charsets.UTF_8
            val html = String(bytes, charset)

            return htmlToText(html, url)
        } finally {
            conn.disconnect()
        }
    }

    private fun htmlToText(html: String, url: String): String {
        val title = Regex("""(?is)<title[^>]*>(.*?)</title>""").find(html)
            ?.groupValues?.get(1)?.let { decodeEntities(stripTags(it)).trim() }?.take(120)

        // 1) 删掉噪音块（含其内部文本）
        var s = html
        s = Regex("""(?is)<(script|style|noscript|svg|iframe|nav|footer|header|form|template)\b[^>]*>.*?</\1>""")
            .replace(s, " ")
        s = Regex("""(?s)<!--.*?-->""").replace(s, " ")

        // 2) 优先取正文容器：article > main > body，取不到再退回全文
        val scoped = Regex("""(?is)<article\b[^>]*>(.*?)</article>""").find(s)?.groupValues?.get(1)
            ?: Regex("""(?is)<main\b[^>]*>(.*?)</main>""").find(s)?.groupValues?.get(1)
            ?: Regex("""(?is)<body\b[^>]*>(.*?)</body>""").find(s)?.groupValues?.get(1)
            ?: s

        // 3) 块级标签/换行标签 → 换行，其余标签 → 空格
        var t = Regex("""(?i)<br\s*/?>|</(p|div|li|ul|ol|h[1-6]|tr|section|article|blockquote|pre)\s*>""")
            .replace(scoped, "\n")
        t = Regex("""(?s)<[^>]+>""").replace(t, " ")

        // 4) 实体解码 + 空白规整
        t = decodeEntities(t)
        t = t.lines()
            .map { it.replace(Regex("""[\t\u00A0 ]{2,}"""), " ").trim() }
            .filter { it.isNotBlank() }
            .joinToString("\n")
            .replace(Regex("""\n{3,}"""), "\n\n")
            .trim()

        if (t.isBlank()) throw IllegalStateException("页面没有可提取的正文（可能是需要 JS 渲染的站点）")

        val head = buildString {
            if (!title.isNullOrBlank()) append("标题：$title\n")
            append("链接：$url\n\n")
        }
        val body = if (t.length > MAX_CHARS) t.take(MAX_CHARS) + "\n…[正文过长已截断]" else t
        return head + body
    }

    private fun stripTags(s: String): String = Regex("""(?s)<[^>]+>""").replace(s, "")

    private fun decodeEntities(s: String): String {
        val named = mapOf(
            "nbsp" to " ", "amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"",
            "apos" to "'", "mdash" to "—", "ndash" to "–", "hellip" to "…",
            "middot" to "·", "copy" to "©", "reg" to "®", "trade" to "™",
            "ldquo" to "“", "rdquo" to "”", "lsquo" to "‘", "rsquo" to "’"
        )
        var out = Regex("""&#(\d+);""").replace(s) { m ->
            runCatching { m.groupValues[1].toInt().let { Char(it).toString() } }.getOrDefault(m.value)
        }
        out = Regex("""(?i)&#x([0-9a-f]+);""").replace(out) { m ->
            runCatching { m.groupValues[1].toInt(16).let { Char(it).toString() } }.getOrDefault(m.value)
        }
        out = Regex("""&([a-zA-Z]+);""").replace(out) { m ->
            named[m.groupValues[1].lowercase()] ?: m.value
        }
        return out
    }
}
