package com.mobileagent.core

import java.nio.file.Files
import java.nio.file.Path

/**
 * 结构化长期记忆（P2）：旧版 memory.md 是一串 `- 事实` 行，只能追加，
 * 重复/被新事实覆盖的旧条目会无限累积。这里在纯文本格式上做轻量结构化：
 * - 条目带可选分类标签 `分类|内容`（模型写 memory_write 时可带 category）；
 * - append 时按「分类+正文规范化」去重，已存在则视为更新而非重复追加；
 * - update 时按分类+正文前缀替换旧条目（新事实覆盖旧事实）；
 * - 兼容旧文件：没有 `|` 的行当默认分类，原样保留，不破坏已有记忆。
 *
 * 仍是可读的 markdown 文本，AgentLoop 的记忆索引、memory_read 全文读取都照旧工作。
 */
object MemoryStore {

    const val DEFAULT_CATEGORY = "一般"
    private const val SEP = "|"

    data class Entry(val category: String, val content: String) {
        /** 落盘形式：分类|内容（一般分类省略前缀，保持旧文件格式不变） */
        fun serialize(): String = if (category == DEFAULT_CATEGORY) "- $content"
                                  else "- $category$SEP$content"
    }

    /** 读所有条目，兼容三种历史写法：`- 事实` / `事实` / `- 分类|事实` */
    fun read(path: Path): List<Entry> {
        if (!Files.exists(path)) return emptyList()
        val text = runCatching { path.readTextCompat() }.getOrDefault("")
        return text.lineSequence().map { it.trim() }
            .filter { it.isNotBlank() }
            .map { raw ->
                val body = raw.removePrefix("- ").removePrefix("-").trim()
                val sep = body.indexOf(SEP)
                if (sep > 0) {
                    val cat = body.substring(0, sep).trim()
                    val content = body.substring(sep + 1).trim()
                    if (cat.isNotBlank() && content.isNotBlank()) Entry(cat, content)
                    else Entry(DEFAULT_CATEGORY, body)
                } else Entry(DEFAULT_CATEGORY, body)
            }.toList()
    }

    fun write(path: Path, entries: List<Entry>) {
        path.parent?.let { Files.createDirectories(it) }
        path.writeTextCompat(entries.joinToString("\n") { it.serialize() } + "\n")
    }

    /** 规范化：去空白、去标点差异，用于去重/匹配 key */
    private fun key(e: Entry): String =
        (e.category + SEP + e.content).replace(Regex("""[\s　]+"""), "").lowercase()

    /**
     * 追加一条：同 key 已存在则更新（覆盖），否则新增。
     * 返回 "added" / "updated" / "skipped"。
     */
    fun append(path: Path, category: String, content: String): String {
        val entry = Entry(category.trim().ifBlank { DEFAULT_CATEGORY }, content.trim())
        if (entry.content.isBlank()) return "skipped"
        val entries = read(path).toMutableList()
        val k = key(entry)
        val idx = entries.indexOfFirst { key(it) == k }
        return if (idx >= 0) {
            entries[idx] = entry
            write(path, entries)
            "updated"
        } else {
            entries.add(entry)
            write(path, entries)
            "added"
        }
    }

    /**
     * 更新：按分类（可空=全部）与正文前缀匹配旧条目并替换其正文；无匹配则追加。
     * 用于"新事实覆盖旧事实"——例如同一分类下关于同一主题的两条记忆合并。
     */
    fun update(path: Path, category: String?, matchPrefix: String, newContent: String): String {
        val entries = read(path).toMutableList()
        val cat = category?.trim()?.takeIf { it.isNotBlank() }
        val prefix = matchPrefix.trim()
        val idx = entries.indexOfFirst { e ->
            (cat == null || e.category == cat) &&
                (prefix.isEmpty() || e.content.startsWith(prefix, ignoreCase = true))
        }
        val newEntry = Entry(cat ?: DEFAULT_CATEGORY, newContent.trim())
        return if (idx >= 0 && newEntry.content.isNotBlank()) {
            entries[idx] = newEntry
            write(path, entries)
            "updated"
        } else if (newEntry.content.isNotBlank()) {
            entries.add(newEntry)
            write(path, entries)
            "added"
        } else "skipped"
    }

    /** 按分类删除条目（过期清理）；返回删除条数 */
    fun removeByCategory(path: Path, category: String): Int {
        val entries = read(path)
        val kept = entries.filterNot { it.category == category }
        val removed = entries.size - kept.size
        if (removed > 0) write(path, kept)
        return removed
    }

    /** 保留每个分类下最多 limit 条，更早的丢弃（过期/防无限累积）；返回丢弃条数 */
    fun trim(path: Path, perCategory: Int = 30): Int {
        val entries = read(path)
        val kept = entries.groupBy { it.category }
            .flatMap { (_, list) -> list.takeLast(perCategory) }
            // 保持原顺序：按在原文中的位置排
            .let { keep -> entries.filter { e -> keep.any { k -> key(k) == key(e) } } }
        val dropped = entries.size - kept.size
        if (dropped > 0) write(path, kept)
        return dropped
    }
}
