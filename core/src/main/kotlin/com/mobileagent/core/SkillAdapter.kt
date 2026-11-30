package com.mobileagent.core

/**
 * 移动端技能自动适配层：
 * SkillHub 等第三方技能大多为桌面端 Agent（bash 常驻、node/python 运行时、GUI 浏览器、桌面绝对路径）编写，
 * 直接注入会让模型"照着做但做不了"。这里对技能正文做静态分析，自动生成一段「移动端适配」说明，
 * 在 AgentLoop 注入技能时附加在正文后——不改技能原文件、桌面端不生效（仅移动端 AgentLoop 开启）。
 */
object SkillAdapter {

    /** 正文特征 → 适配提示。特征命中才给对应条目，避免每技能都背一大段废话 */
    private val patternNotes = listOf(
        Regex("""\bnode\s+\S""", RegexOption.IGNORE_CASE) to
            "正文用 Node.js 跑脚本：设备未预装 Node，无法直接运行；改用等价的纯文本/HTTP 方式，或向用户说明",
        Regex("""\bpython3?\s+\S""", RegexOption.IGNORE_CASE) to
            "正文用 Python 跑脚本：设备未预装 Python，同样无法直接运行",
        Regex("""\b(npm|yarn|pnpm)\s""", RegexOption.IGNORE_CASE) to
            "npm/yarn/pnpm 装依赖不可用：设备上没有这些包管理器",
        Regex("""\bgit\s+(clone|pull|push|checkout)""", RegexOption.IGNORE_CASE) to
            "git 在设备上通常不存在：clone 类需求改用 fetch_url 下载 zip 再解压（run_command 里 curl/unzip）",
        Regex("""C:\\\\|/Users/\w|/home/\w|(?<![\w/])~/""") to
            "正文里的桌面绝对路径（C:\\、/Users/、~/ 等）在设备上不存在；用 /sdcard 或应用工作区相对路径",
        Regex("""(?i)open\s+https?://|browser|浏览器""") to
            "设备上没有可编程控制的桌面浏览器：链接交给用户点击，或用 fetch_url 抓正文"
    )

    /** 单技能适配说明（无命中返回 null） */
    fun notesFor(skill: Skill): String? {
        val hits = patternNotes.mapNotNull { (re, note) -> if (re.containsMatchIn(skill.body)) note else null }
        if (hits.isEmpty()) return null
        return "【移动端适配 · ${skill.name}】\n" + hits.joinToString("\n") { "- $it" }
    }

    /** 全局移动端能力说明：只要注入了第三方（非内置）技能就给一段，让模型先建立正确的环境认知 */
    fun globalNote(): String =
        "【移动端适配】上述第三方技能多为桌面环境编写，按本机真实能力执行，做不到就换等效方法或向用户说明：\n" +
        "- 无桌面 GUI/可编程浏览器；命令用 run_command（会请用户确认，经 Shizuku 以 shell 身份运行，工作目录 /sdcard，只能访问 shell 可读路径）\n" +
        "- read_file/write_file 仅限应用沙箱工作区；/sdcard 的文件经 run_command 访问\n" +
        "- 网络请求用 fetch_url；技能中未预装的运行时（node/python 等）不要硬跑"
}
