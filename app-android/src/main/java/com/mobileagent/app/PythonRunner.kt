package com.mobileagent.app

import android.content.Context
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform

/**
 * 内置 Python 运行时桥（Chaquopy）：
 * - 惰性启动：第一次 run_python 工具调用才 Python.start()（不拖慢常规启动）
 * - 执行在调用线程内进行（Chaquopy 是进程内解释器），软超时 60s：
 *   超时后向模型返回提示并放弃等待（Python 线程为守护线程，无法强杀进程内解释器，
 *   但下一次工具调用仍可正常工作——每个调用都是独立的现场快照）
 */
object PythonRunner {

    private const val TIMEOUT_MS = 60_000L

    fun ensure(context: Context) {
        if (!Python.isStarted()) {
            Python.start(AndroidPlatform(context.applicationContext))
        }
    }

    /**
     * 执行脚本或内联代码，返回 JSON 字符串 {"code":..,"stdout":..,"stderr":..}。
     * script 与 code 二选一（script 优先）；workdir/args 可空。
     */
    fun run(script: String?, code: String?, workdir: String?, args: List<String>): String {
        val py = Python.getInstance()
        val mod = py.getModule("yansui_pyrunner")
        // callAttr 阻塞执行；放守护线程 + 有限等待做软超时
        var result: String? = null
        val worker = Thread {
            result = runCatching {
                if (script != null) {
                    mod.callAttr("run_script", script, workdir ?: "", args.toTypedArray()).toString()
                } else {
                    mod.callAttr("run_code", code ?: "", workdir ?: "", args.toTypedArray()).toString()
                }
            }.getOrElse { e ->
                """{"code":1,"stdout":"","stderr":"Python 执行器异常：${e.javaClass.simpleName}: ${e.message ?: ""}"}"""
            }
        }
        worker.isDaemon = true
        worker.start()
        worker.join(TIMEOUT_MS)
        val finished = !worker.isAlive // join 返回 Unit，用 isAlive 判断是否在限时内跑完
        val r = result
        if (!finished || r == null) {
            return """{"code":124,"stdout":"","stderr":"执行超过 ${TIMEOUT_MS / 1000} 秒被放弃（脚本可能仍在后台运行到自然结束）。请优化脚本避免死循环/长等待，或说明任务超时"}"""
        }
        return r
    }
}
