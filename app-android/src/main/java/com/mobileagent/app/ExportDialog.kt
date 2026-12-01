package com.mobileagent.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * 导出模块：把消息内容导出为 TXT / Markdown / PDF / DOCX。
 * - TXT/MD：原文 UTF-8
 * - PDF：系统 PdfDocument + StaticLayout 分页（A4），按 Markdown 块级结构排版，零三方依赖
 * - DOCX：手写最小 OOXML（本质是 zip 包），Word/WPS 可直接打开
 */

/** 一次导出请求：title 用于建议文件名与 PDF 标题 */
data class ExportRequest(val title: String, val content: String)

val EXPORT_FORMATS = listOf("md" to "MD", "txt" to "TXT", "pdf" to "PDF", "docx" to "DOCX")

fun exportMime(fmt: String) = when (fmt) {
    "txt" -> "text/plain"
    "pdf" -> "application/pdf"
    "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    else -> "text/markdown"
}

fun exportFileName(req: ExportRequest, fmt: String): String {
    val base = req.title.replace(Regex("[\\\\/:*?\"<>|\\n\\r\\t]"), "").trim().take(24).ifBlank { "言岁AI" }
    return "$base.$fmt"
}

/** 生成导出文件字节；任何一步失败向上抛，由调用方统一提示 */
fun exportBytes(fmt: String, content: String): ByteArray = when (fmt) {
    "pdf" -> buildPdf(content)
    "docx" -> buildDocx(content)
    else -> content.toByteArray(Charsets.UTF_8)
}

// ---------- 内容结构化：轻量 Markdown 块级解析（导出排版用） ----------

private sealed class ExpBlock {
    class Heading(val level: Int, val text: String) : ExpBlock()
    class Para(val text: String) : ExpBlock()
    class Code(val lines: List<String>) : ExpBlock()
    class Item(val marker: String, val text: String) : ExpBlock()
    class Hr : ExpBlock()
}

/** 行内符号剥除：**粗**、*斜*、`码` → 纯文本（PDF/DOCX 无富文本引擎，去符号保内容） */
private fun stripInline(s: String): String = s
    .replace(Regex("\\*\\*(.+?)\\*\\*"), "$1")
    .replace(Regex("(?<!\\*)\\*(?![\\s*])([^*]+?)\\*"), "$1")
    .replace(Regex("`([^`]*)`"), "$1")

private fun expBlocks(src: String): List<ExpBlock> {
    val blocks = mutableListOf<ExpBlock>()
    val lines = src.replace("\r\n", "\n").split('\n')
    var i = 0
    while (i < lines.size) {
        val t = lines[i].trim()
        when {
            t.startsWith("```") -> {
                i++
                val code = mutableListOf<String>()
                while (i < lines.size && !lines[i].trim().endsWith("```")) { code.add(lines[i]); i++ }
                if (i < lines.size) i++
                blocks.add(ExpBlock.Code(code))
            }
            Regex("^(#{1,4})\\s+(.*)").matches(t) -> {
                val m = Regex("^(#{1,4})\\s+(.*)").find(t)!!
                blocks.add(ExpBlock.Heading(m.groupValues[1].length, m.groupValues[2].trim()))
                i++
            }
            t.length >= 3 && (t.all { it == '-' } || t.all { it == '*' } || t.all { it == '_' }) -> {
                blocks.add(ExpBlock.Hr()); i++
            }
            Regex("^(?:[-*•]\\s+|\\d{1,3}[.、)]\\s+)(.*)").matches(t) -> {
                val m = Regex("^(?:([-*•])\\s+|(\\d{1,3}[.、)])\\s+)(.*)").find(t)!!
                val marker = m.groupValues[1]?.takeIf { it.isNotBlank() } ?: (m.groupValues[2] + " ")
                blocks.add(ExpBlock.Item(marker, m.groupValues[3]))
                i++
            }
            t.isEmpty() -> i++
            else -> { blocks.add(ExpBlock.Para(stripInline(t))); i++ }
        }
    }
    return blocks
}

// ---------- PDF ----------

private fun buildPdf(content: String): ByteArray {
    val doc = android.graphics.pdf.PdfDocument()
    val pageW = 595; val pageH = 842; val margin = 48f
    val body = android.text.TextPaint().apply {
        textSize = 11f; color = 0xFF222222.toInt(); isAntiAlias = true
    }
    val codePaint = android.text.TextPaint().apply {
        textSize = 9f; color = 0xFF444444.toInt(); isAntiAlias = true
        typeface = android.graphics.Typeface.MONOSPACE
    }
    val hrPaint = android.text.TextPaint().apply {
        textSize = 11f; color = 0xFF999999.toInt(); isAntiAlias = true
    }
    fun headingPaint(level: Int) = android.text.TextPaint().apply {
        textSize = when (level) { 1 -> 17f; 2 -> 14f; else -> 12f }
        color = 0xFF111111.toInt(); isAntiAlias = true; isFakeBoldText = true
    }
    var pageNo = 0
    var page = doc.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
    var canvas = page.canvas
    var y = margin
    pageNo = 1
    fun newPage() {
        doc.finishPage(page)
        pageNo++
        page = doc.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(pageW, pageH, pageNo).create())
        canvas = page.canvas
        y = margin
    }
    fun ensure(h: Float) { if (y + h > pageH - margin) newPage() }
    fun draw(text: String, paint: android.text.TextPaint, gap: Float = 6f) {
        val width = (pageW - 2 * margin).toInt()
        val layout = android.text.StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width)
            .setLineSpacing(0f, 1.25f).build()
        ensure(layout.height.toFloat())
        canvas.save()
        canvas.translate(margin, y)
        layout.draw(canvas)
        canvas.restore()
        y += layout.height + gap
    }
    expBlocks(content).forEach { b ->
        when (b) {
            is ExpBlock.Heading -> { ensure(30f); y += 6f; draw(b.text, headingPaint(b.level), 8f) }
            is ExpBlock.Para -> draw(b.text, body)
            is ExpBlock.Item -> draw("${b.marker} ${stripInline(b.text)}", body, 3f)
            is ExpBlock.Code -> b.lines.forEach { draw(it.ifBlank { " " }, codePaint, 2f) }
            is ExpBlock.Hr -> draw("――――――――――――", hrPaint, 8f)
        }
    }
    doc.finishPage(page)
    val out = ByteArrayOutputStream()
    doc.writeTo(out)
    doc.close()
    return out.toByteArray()
}

// ---------- DOCX（最小 OOXML：zip 内三个 XML 文件，Word/WPS 均可打开） ----------

private fun xmlEscape(s: String) = s
    .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    .replace("\"", "&quot;").replace("'", "&apos;")

private fun docxPara(runs: String, spacing: Int = 120): String =
    "<w:p><w:pPr><w:spacing w:after=\"$spacing\"/></w:pPr>$runs</w:p>"

private fun docxRun(text: String, bold: Boolean = false, sizeHalfPt: Int = 21, mono: Boolean = false): String {
    val props = buildString {
        append("<w:rPr>")
        if (mono) append("<w:rFonts w:ascii=\"Courier New\" w:hAnsi=\"Courier New\"/>")
        if (bold) append("<w:b/>")
        append("<w:sz w:val=\"$sizeHalfPt\"/><w:szCs w:val=\"$sizeHalfPt\"/>")
        append("</w:rPr>")
    }
    return "<w:r>$props<w:t xml:space=\"preserve\">${xmlEscape(text)}</w:t></w:r>"
}

private fun buildDocx(content: String): ByteArray {
    val paras = StringBuilder()
    expBlocks(content).forEach { b ->
        when (b) {
            is ExpBlock.Heading -> {
                val sz = when (b.level) { 1 -> 32; 2 -> 26; else -> 24 }
                paras.append(docxPara(docxRun(b.text, bold = true, sizeHalfPt = sz), spacing = 160))
            }
            is ExpBlock.Para -> paras.append(docxPara(docxRun(b.text)))
            is ExpBlock.Item -> paras.append(docxPara(docxRun("${b.marker} ${stripInline(b.text)}"), spacing = 60))
            is ExpBlock.Code -> b.lines.forEach {
                paras.append(docxPara(docxRun(it.ifBlank { " " }, sizeHalfPt = 18, mono = true), spacing = 40))
            }
            is ExpBlock.Hr -> paras.append(docxPara(docxRun("――――――――――――")))
        }
    }
    if (paras.isEmpty()) paras.append(docxPara(docxRun("（空内容）")))
    val document = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>$paras
<w:sectPr><w:pgSz w:w="11906" w:h="16838"/></w:sectPr></w:body></w:document>"""
    val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/></Types>"""
    val rels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/></Relationships>"""
    val out = ByteArrayOutputStream()
    ZipOutputStream(out).use { zip ->
        zip.putNextEntry(ZipEntry("[Content_Types].xml")); zip.write(contentTypes.toByteArray(Charsets.UTF_8)); zip.closeEntry()
        zip.putNextEntry(ZipEntry("_rels/.rels")); zip.write(rels.toByteArray(Charsets.UTF_8)); zip.closeEntry()
        zip.putNextEntry(ZipEntry("word/document.xml")); zip.write(document.toByteArray(Charsets.UTF_8)); zip.closeEntry()
    }
    return out.toByteArray()
}

// ---------- 导出面板：格式选择 + 内容预览 + 说明 ----------

@Composable
fun ExportDialog(
    req: ExportRequest,
    busy: Boolean,
    onDismiss: () -> Unit,
    onExport: (String) -> Unit
) {
    var fmt by remember(req) { mutableStateOf("md") }
    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text("导出为文件") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // 格式选择：未选新拟态凸起、选中强调色玻璃，同宽等高对齐
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EXPORT_FORMATS.forEach { (key, label) ->
                        val selected = fmt == key
                        Box(
                            modifier = Modifier
                                .then(
                                    if (selected) Modifier.glassPanel(
                                        RoundedCornerShape(UiRadius.Medium),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    else Modifier.neuRaised(RoundedCornerShape(UiRadius.Medium))
                                )
                                .clickable { fmt = key }
                        ) {
                            Text(
                                label,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
                // 内容预览：新拟态凹陷，内容"嵌"进面板
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neuInset(RoundedCornerShape(UiRadius.Medium))
                ) {
                    Text(
                        req.content.take(1200) + if (req.content.length > 1200) "\n…（预览前 1200 字，共 ${req.content.length} 字）" else "",
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .heightIn(max = 220.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp)
                    )
                }
                Text(
                    "保存时在系统对话框中选择位置；文件已存在时由系统提示是否替换。",
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            DialogPrimary(if (busy) "导出中…" else "保存", enabled = !busy) { onExport(fmt) }
        },
        dismissButton = {
            DialogGhost("取消", enabled = !busy) { onDismiss() }
        }
    )
}
