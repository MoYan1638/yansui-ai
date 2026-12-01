package com.mobileagent.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder

/**
 * 对话轮后台保活（V3）：一轮对话进行中挂前台服务（低优先级常驻通知「正在生成回复」），
 * 进程保持前台优先级，切后台多久都不会被系统冻结/杀掉，HTTP 请求不会因冻结超时。
 * 轮次结束由 ChatTurnGuard.end() 停掉。
 *
 * 与 AgentTaskService 同款保活思路，但对话轮生命周期由 UI 层 begin/end 驱动。
 */
class ChatTurnService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        // Android 要求 startForegroundService 后数秒内调用 startForeground；
        // Android 14+ 声明了 foregroundServiceType 必须用带 type 的签名（与 AgentTaskService 一致）
        androidx.core.app.ServiceCompat.startForeground(
            this, NOTIF_ID, runningNotification(),
            android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        )
        return START_NOT_STICKY
    }

    private fun runningNotification(): android.app.Notification {
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(
                NotificationChannel(CHANNEL_RUNNING, "生成回复中", NotificationManager.IMPORTANCE_LOW)
            )
        }
        return androidx.core.app.NotificationCompat.Builder(this, CHANNEL_RUNNING)
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle("言岁AI · 正在生成回复")
            .setContentText("切到后台也不会中断，完成后会通知你")
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val CHANNEL_RUNNING = "chat_turn_running"
        private const val NOTIF_ID = 2027
        private const val ACTION_STOP = "com.yansui.app.STOP_CHAT_TURN"

        /** 轮次开始：挂前台服务（Activity 在前台调用，不受后台启动限制；被系统拒绝时静默降级为无保活） */
        fun begin(context: Context) {
            runCatching {
                androidx.core.content.ContextCompat.startForegroundService(
                    context, Intent(context, ChatTurnService::class.java)
                )
            }
        }

        /** 轮次结束：停服务（stopService 不受后台启动限制） */
        fun end(context: Context) {
            runCatching { context.stopService(Intent(context, ChatTurnService::class.java)) }
        }
    }
}
