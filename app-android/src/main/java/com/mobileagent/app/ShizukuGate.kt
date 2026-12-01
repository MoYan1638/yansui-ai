package com.mobileagent.app

import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

/**
 * Shizuku 门控（M4）：可选的命令行通道。
 * 原则：只建议不强制——未装/未授权时引擎用普通模式照常工作，run_command 会礼貌拒绝并给替代建议。
 */
object ShizukuGate {
    const val REQUEST_CODE = 1001

    /** App 原生库目录（含伪装成 .so 的内置工具二进制），由 AgentEngine 启动时注入 */
    var nativeLibDir: String? = null

    private const val TOOLS_DIR = "/data/local/tmp/yansui-tools"
    private const val TOOLS_VER = "v103"

    /**
     * 内置工具引导（幂等，首次执行时释放，之后直接加 PATH）：
     * jniLibs 里伪装成 lib*.so 的静态二进制（curl/jq）会被装到 nativeLibraryDir（shell 可读可执行），
     * 但文件名带 lib 前缀且路径深，用 shell 自身 cp 成短名+chmod，放进 /data/local/tmp（shell 可写、可执行、重启不丢）。
     */
    private fun toolBootstrap(): String {
        val nat = nativeLibDir ?: return ""
        return (
            "{ [ -x $TOOLS_DIR/.ver-$TOOLS_VER ] || { mkdir -p $TOOLS_DIR && " +
            "cp -f '$nat/libjqbin.so' $TOOLS_DIR/jq && " +
            "cp -f '$nat/libcurlbin.so' $TOOLS_DIR/curl && " +
            "chmod 755 $TOOLS_DIR/jq $TOOLS_DIR/curl && " +
            "touch $TOOLS_DIR/.ver-$TOOLS_VER; } ; } 2>/dev/null\n" +
            "export PATH=$TOOLS_DIR:\$PATH\n" +
            // Android 无 /etc/resolv.conf（musl 静态 curl 读不到 DNS）——用 DoH 兼容层补上，函数会遮蔽 PATH 查找
            "curl() { command curl --doh-url https://223.5.5.5/dns-query \"\$@\"; }"
        )
    }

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
        val boot = toolBootstrap()
        val full = if (boot.isBlank()) cmd else "$boot\n$cmd"
        val p = Shizuku.newProcess(arrayOf("sh", "-c", full), null, "/sdcard")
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
