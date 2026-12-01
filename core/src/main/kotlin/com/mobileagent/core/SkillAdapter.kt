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
        Regex("""\bpython3?\s+\S""", RegexOption.IGNORE_CASE) to
            "正文用 Python 跑脚本：本机已内置 Python 3.13 运行时（含 Pillow 图像处理），用 run_python 工具执行（script 传技能内脚本路径，或直接给 code 内联执行）；run_command 里没有 python 命令",
        Regex("""\bnode\s+\S""", RegexOption.IGNORE_CASE) to
            "正文用 Node.js 跑脚本：设备未预装 Node，无法直接运行；改用等价的纯文本/HTTP 方式，或向用户说明",
        Regex("""\b(npm|yarn|pnpm)\s""", RegexOption.IGNORE_CASE) to
            "npm/yarn/pnpm 装依赖不可用：设备上没有这些包管理器",
        Regex("""(?i)\bpip3?\s+install""") to
            "不可 pip install：Python 环境是构建期预打包的（标准库 + requests/pyyaml/bs4），运行时装不了新库；缺库时改用标准库等效实现或向用户说明",
        Regex("""\bgit\s+(clone|pull|push|checkout)""", RegexOption.IGNORE_CASE) to
            "git 在设备上通常不存在：clone 类需求改用 fetch_url 下载 zip 再解压（run_command 里 curl/unzip）",
        Regex("""C:\\|/Users/\w|/home/\w|(?<![\w/])~/""") to
            "正文里的桌面绝对路径（C:\\、/Users/、~/ 等）在设备上不存在；用 /sdcard 或应用工作区相对路径",
        Regex("""(?i)open\s+https?://|browser|浏览器""") to
            "设备上没有可编程控制的桌面浏览器：链接交给用户点击，或用 fetch_url 抓正文"
    )

    /** 硬伤特征：技能核心依赖设备完全没有的能力，无法用等效方法替代（Python 已内置，不再算硬伤） */
    private val hardPatterns = listOf(
        Regex("""\bnode\s+\S""", RegexOption.IGNORE_CASE) to "Node.js 运行时",
        Regex("""\b(npm|yarn|pnpm)\s+(install|run|i\b)""", RegexOption.IGNORE_CASE) to "包管理器安装依赖",
        Regex("""(?i)(playwright|puppeteer|selenium|pyautogui)""") to "浏览器/GUI 自动化",
        Regex("""\bdocker\s+(run|build|compose)""", RegexOption.IGNORE_CASE) to "Docker",
        Regex("""(?i)启动(本地)?服务|监听端口|localhost:\d+""") to "本地服务/端口监听"
    )

    /** 单技能适配说明（无命中返回 null） */
    fun notesFor(skill: Skill): String? {
        val hits = patternNotes.mapNotNull { (re, note) -> if (re.containsMatchIn(skill.body)) note else null }
        if (hits.isEmpty()) return null
        val hard = hardLimits(skill)
        val sb = StringBuilder("【移动端适配 · ${skill.name}】\n")
        hits.forEach { sb.append("- ").append(it).append('\n') }
        if (hard.isNotEmpty())
            sb.append("- 上述能力本机完全没有且无等效替代：若任务核心依赖它们，直接向用户说明无法完成及原因，不要硬做或假装已完成\n")
        return sb.toString().trimEnd()
    }

    /** 全局移动端能力说明：只要注入了第三方（非内置）技能就给一段，让模型先建立正确的环境认知 */
    fun globalNote(): String =
        "【移动端适配】上述第三方技能多为桌面环境编写，按本机真实能力执行，做不到就换等效方法或向用户说明：\n" +
        "- 有内置 Python 3.13（run_python 工具：script 传脚本路径或 code 内联执行，含标准库与 requests/pyyaml/bs4/Pillow，单次限 60 秒）；无 Node、无 pip install\n" +
        "- run_command 里可直接用内置工具 jq（JSON 处理）和 curl（HTTP，支持 https）；fetch_url 仍在需要正文提取时优先\n" +
        "- 无桌面 GUI/可编程浏览器；命令用 run_command（会请用户确认，经 Shizuku 以 shell 身份运行，工作目录 /sdcard，只能访问 shell 可读路径）\n" +
        "- read_file/write_file 仅限应用沙箱工作区；/sdcard 的文件经 run_command 访问\n" +
        "- 网络请求用 fetch_url；未预装的运行时（node 等）不要硬跑"

    /** 硬伤列表：命中的桌面依赖名（为空表示没有无法替代的依赖） */
    fun hardLimits(skill: Skill): List<String> =
        hardPatterns.mapNotNull { (re, label) -> if (re.containsMatchIn(skill.body)) label else null }

    /** 安装时的兼容性结论：给 UI 的安装结果/确认提示用 */
    fun compatSummary(skill: Skill): String? {
        val hard = hardLimits(skill)
        if (hard.isEmpty()) return null
        return "⚠️ 兼容性提示：该技能依赖设备上没有的能力（${hard.joinToString("、")}），核心功能可能无法在手机上运行，仅建议降级/参考使用"
    }
}
