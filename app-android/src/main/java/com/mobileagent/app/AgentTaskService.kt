package com.mobileagent.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

/**
 * 定时主动任务的前台服务。
 *
 * 手机和桌面最大的区别：App 切后台后进程随时被系统冻结/杀死。
 * 旧实现用 BroadcastReceiver.goAsync() 起线程等 6 分钟——goAsync 只有约 10 秒窗口，
 * 超时后进程优先级掉到后台，任务几乎必然被腰斩。前台服务带常驻通知，系统才不会杀。
 */
class AgentTaskService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val id = intent?.getStringExtra(CronScheduler.EXTRA_TASK_ID)
        val kind = intent?.getStringExtra(EXTRA_KIND) ?: KIND_CRON
        if (id == null) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        // Android 要求前台服务启动后立即（数秒内）调用 startForeground。
        // Android 14+(API 34) 若 Manifest 声明了 foregroundServiceType，必须用带 type 的签名，
        // 否则抛 MissingForegroundServiceTypeException；用兼容层统一处理。
        androidx.core.app.ServiceCompat.startForeground(
            this, NOTIF_ID, runningNotification(),
            android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        )

        Thread {
            if (kind == KIND_WEEKLY) executeWeeklyRecap(this) else executeTask(this, id)
            stopSelf(startId)
        }.start()
        return START_NOT_STICKY
    }

    private fun runningNotification(): android.app.Notification {
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(
                NotificationChannel(CHANNEL_RUNNING, "主动任务执行中", NotificationManager.IMPORTANCE_LOW)
            )
        }
        return NotificationCompat.Builder(this, CHANNEL_RUNNING)
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle("言岁AI · 主动任务执行中")
            .setContentText("正在后台执行，完成后会通知你")
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val CHANNEL_RUNNING = "agent_task_running"
        private const val NOTIF_ID = 2026

        const val EXTRA_KIND = "kind"
        const val KIND_CRON = "cron"
        const val KIND_WEEKLY = "weekly"

        /**
         * 执行任务本体：前台服务路径和 goAsync 兜底路径共用。
         * 独立引擎 + 临时上下文，不读写用户对话检查点，避免与 UI 会话互相覆盖。
         */
        fun executeTask(context: Context, id: String) {
            try {
                var task = CronStore.all(context).firstOrNull { it.id == id } ?: return
                if (!task.enabled) return // 停用中的任务不执行

                // 单次运行：返回 Result，失败带原因；对"生成失败"文案也判为失败
                fun runOnce(): Result<String> {
                    val engine = AgentEngine(context, ephemeralHistory = true)
                    engine.initialize()
                    val result = CompletableFuture<String>()
                    engine.send(
                        input = task.prompt,
                        onToolStart = { _, _ -> },
                        onToolCall = { _, _, _ -> },
                        onDone = { reply, _, _, _ -> result.complete(reply) },
                        onFailed = { msg -> result.completeExceptionally(RuntimeException(msg)) }
                    )
                    return try {
                        val reply = result.get(10, TimeUnit.MINUTES)
                        if (reply.startsWith("任务失败")) Result.failure(RuntimeException(reply))
                        else Result.success(reply)
                    } catch (e: Exception) {
                        Result.failure(e)
                    }
                }

                // 瞬时失败重试一次（P1）：模型抖动/网络闪断时第二次常能成功
                var outcome = runOnce()
                if (outcome.isFailure) outcome = runOnce()

                // 任务可能被停用时又被改了，重新读一次拿最新 enabled/repeat
                task = CronStore.all(context).firstOrNull { it.id == id } ?: return
                outcome.fold(
                    onSuccess = { reply ->
                        CronStore.updateResult(context, id, reply)
                        CronStore.updateRunStatus(context, id, success = true)
                        notifyTaskResult(context, "● Agent 任务完成：${task.prompt.take(20)}", reply)
                    },
                    onFailure = { e ->
                        val reason = e.message ?: e.javaClass.simpleName
                        CronStore.updateRunStatus(context, id, success = false, error = reason)
                        notifyTaskResult(context, "● Agent 任务失败：${task.prompt.take(20)}", "已重试一次仍失败：$reason")
                    }
                )
                task = CronStore.all(context).firstOrNull { it.id == id } ?: return
                if (task.repeat) CronScheduler.scheduleNext(context, task)
                else CronStore.remove(context, id) // 单次任务跑完即清
            } catch (e: Exception) {
                runCatching { CronStore.updateRunStatus(context, id, success = false, error = e.message) }
                notifyTaskResult(context, "● Agent 任务失败：${id.take(8)}", e.message ?: e.javaClass.simpleName)
            }
        }

        /**
         * 每周相处回顾：汇总近 7 天对话让 Agent 生成回顾，通知用户并存档到 data/memory/weekly.md。
         * 独立临时上下文，不碰用户正在聊的会话。
         */
        fun executeWeeklyRecap(context: Context) {
            try {
                val engine = AgentEngine(context, ephemeralHistory = true)
                engine.initialize()
                // 收集近 7 天的对话：当前上下文 + 归档会话（文件名 yyyyMMdd- 开头可按日期过滤）
                val sb = StringBuilder()
                fun feed(pairs: List<Pair<String, String>>) {
                    pairs.forEach { (r, c) ->
                        sb.append(if (r == "user") "用户: " else "AI: ").append(c.take(300)).append('\n')
                    }
                }
                feed(engine.restoredChat())
                val weekAgo = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US)
                    .format(java.util.Date(System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000))
                engine.archivedSessions()
                    .filter { it.id.substringBefore("-").replace("-", "").take(8) >= weekAgo }
                    .take(10)
                    .forEach { feed(engine.sessionChat(it.id)) }
                if (sb.isBlank()) {
                    ProactiveNotifier.notify(context, "● 每周回顾", "这一周我们还没有聊过天，下周记得来找我说说话呀。", focusSection = 4)
                    return
                }
                val prompt = "以下是你和用户最近一周的对话记录。请生成一段温暖的每周相处回顾（200 字以内），" +
                    "包含：这周聊了什么话题、用户的情绪状态变化、下次可以主动关心的事。" +
                    "用第二人称对用户说话，不要分点罗列，像朋友一样自然。\n\n对话记录：\n${sb.take(16000)}"
                val result = CompletableFuture<String>()
                engine.send(
                    input = prompt,
                    onToolStart = { _, _ -> },
                    onToolCall = { _, _, _ -> },
                    onDone = { reply, _, _, _ -> result.complete(reply) },
                    onFailed = { msg -> result.complete("回顾生成失败：$msg") }
                )
                val reply = result.get(10, TimeUnit.MINUTES)
                // 存档：追加到 data/memory/weekly.md，带日期头
                runCatching {
                    val f = java.io.File(context.filesDir, "data/memory/weekly.md")
                    f.parentFile?.mkdirs()
                    val dateLabel = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                        .format(java.util.Date())
                    f.appendText("\n## $dateLabel\n$reply\n")
                }
                ProactiveNotifier.notify(context, "● 每周回顾", reply, focusSection = 4)
            } catch (e: Exception) {
                ProactiveNotifier.notify(context, "● 每周回顾", "回顾生成失败：${e.message ?: e.javaClass.simpleName}", focusSection = 4)
            }
        }

        /** 任务结果通知：从 Receiver 搬来，前台服务和旧路径共用；点通知深链到设置页主动任务区块 */
        fun notifyTaskResult(context: Context, title: String, text: String) {
            // 只建议不强制：未授权通知权限则静默把结果写进 lastResult，不打扰
            if (Build.VERSION.SDK_INT >= 33 &&
                context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
                android.content.pm.PackageManager.PERMISSION_GRANTED
            ) return
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            if (Build.VERSION.SDK_INT >= 26) {
                nm.createNotificationChannel(
                    NotificationChannel("agent_tasks", "主动任务", NotificationManager.IMPORTANCE_DEFAULT)
                )
            }
            val pi = android.app.PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java)
                    .putExtra(MainActivity.EXTRA_FOCUS_SECTION, 4),
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            )
            val n = NotificationCompat.Builder(context, "agent_tasks")
                .setSmallIcon(android.R.drawable.stat_notify_chat)
                .setContentTitle(title)
                .setContentText(text.take(150))
                .setStyle(NotificationCompat.BigTextStyle().bigText(text.take(1500)))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()
            nm.notify(title.hashCode(), n)
        }
    }
}
