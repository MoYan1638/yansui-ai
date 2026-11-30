package com.mobileagent.app

import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

/**
 * Shizuku 门控（M4）：可选的命令行通道。
 * 原则：只建议不强制——未装/未授权时引擎用普通模式照常工作，run_command 会礼貌拒绝并给替代建议。
 */
object ShizukuGate {
    const val REQUEST_CODE = 1001

    /** Shizuku 服务是否在运行（已安装且 Binder 活着） */
    fun ping(): Boolean = runCatching { Shizuku.pingBinder() }.getOrDefault(false)

    /** 是否已授权 */
    fun granted(): Boolean = runCatching {
        ping() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    /** 请求授权（弹 Shizuku 授权框，结果异步） */
    fun requestPermission() {
        runCatching { Shizuku.requestPermission(REQUEST_CODE) }
    }

    /**
     * 经 Shizuku 执行命令（须在后台线程调用）。
     * workdir 参数作废：shell 用户（uid 2000）无权访问 App 私有目录
     * （/data/user/0/<pkg>/files 对 shell 是 Permission denied，真机已验证），
     * 传私有目录会导致 newProcess 直接抛 IO 异常 → 表现为「已授权却工具执行异常」。
     * 统一用 shell 可访问的 /sdcard 作为工作目录。
     */
    fun run(cmd: String, workdir: String?): String = try {
        val p = Shizuku.newProcess(arrayOf("sh", "-c", cmd), null, "/sdcard")
        val finished = p.waitFor(60, java.util.concurrent.TimeUnit.SECONDS)
        val output = p.inputStream.readBytes().toString(Charsets.UTF_8).take(4000)
        val err = p.errorStream.readBytes().toString(Charsets.UTF_8).take(500)
        val suffix = if (err.isNotBlank()) "\n[stderr] $err" else ""
        if (finished) "退出码 ${p.exitValue()}\n$output$suffix"
        else { p.destroyForcibly(); "命令超时（60s），已终止" }
    } catch (e: Exception) {
        throw com.mobileagent.core.ToolException(
            "Shizuku 命令执行失败：${e.javaClass.simpleName}: ${e.message}。" +
            "若提示 Permission denied，多为命令访问了受限路径；请换 /sdcard 下的路径重试，或改用文件/HTTP 工具"
        )
    }
}
