package com.mobileagent.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.util.Calendar

/**
 * 主动生活功能（自研，不引第三方）：
 * - 每周相处回顾：每周日 20:00 用 Agent 汇总本周对话生成回顾，通知用户并存档
 */


// ==================== 每周相处回顾 ====================

object WeeklyRecapStore {

    private fun file(context: Context) =
        java.io.File(context.filesDir, "data/weekly-recap.json")

    /** 开关状态（默认关）；回顾存档在 data/memory/weekly.md */
    fun enabled(context: Context): Boolean = runCatching {
        val f = file(context)
        if (!f.exists()) return false
        Json.parseToJsonElement(f.readText()).jsonObject["enabled"]?.jsonPrimitive?.booleanOrNull ?: false
    }.getOrDefault(false)

    fun setEnabled(context: Context, on: Boolean) {
        runCatching {
            file(context).parentFile?.mkdirs()
            file(context).writeText(buildJsonObject { put("enabled", on) }.toString())
        }
        if (on) WeeklyRecapScheduler.scheduleNext(context)
    }
}

object WeeklyRecapScheduler {
    private const val RECAP_HOUR = 20  // 周日晚上 8 点
    private const val REQUEST_CODE = 30200

    private fun pendingIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, REQUEST_CODE,
        Intent(context, WeeklyRecapReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    /** 排下一个周日晚 */
    fun scheduleNext(context: Context) {
        if (!WeeklyRecapStore.enabled(context)) return
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, RECAP_HOUR)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        // 周日 = Calendar.SUNDAY(1)；滚到下一个周日
        do { cal.add(Calendar.DAY_OF_YEAR, 1) } while (cal.get(Calendar.DAY_OF_WEEK) != Calendar.SUNDAY)
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pendingIntent(context))
    }

    fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(pendingIntent(context))
    }
}

class WeeklyRecapReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!WeeklyRecapStore.enabled(context)) return
        // 生成回顾要跑模型（几分钟级）：走前台服务保活，与定时任务同一套保活链路
        val inWhitelist = try {
            (context.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager)
                ?.isIgnoringBatteryOptimizations(context.packageName) == true
        } catch (e: Exception) { false }

        if (Build.VERSION.SDK_INT < 31 || inWhitelist) {
            try {
                val svc = Intent(context, AgentTaskService::class.java)
                    .putExtra(CronScheduler.EXTRA_TASK_ID, "weekly")
                    .putExtra(AgentTaskService.EXTRA_KIND, AgentTaskService.KIND_WEEKLY)
                androidx.core.content.ContextCompat.startForegroundService(context, svc)
            } catch (e: Exception) {
                // 前台服务被拒：跳过本周，下周再试（绝不崩进程）
            }
        }
        WeeklyRecapScheduler.scheduleNext(context)
    }
}

object ProactiveNotifier {
    /** focusSection：通知点击后落到的设置页区块（-1 = 不指定）；focusChat：落到会话页 */
    fun notify(context: Context, title: String, text: String, focusSection: Int = -1, focusChat: Boolean = false) {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) return
        val nm = context.getSystemService(android.app.NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                android.app.NotificationChannel("proactive", "主动提醒", android.app.NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val intent = Intent(context, MainActivity::class.java)
        if (focusChat) intent.putExtra(MainActivity.EXTRA_FOCUS_CHAT, true)
        else if (focusSection >= 0) intent.putExtra(MainActivity.EXTRA_FOCUS_SECTION, focusSection)
        val pi = PendingIntent.getActivity(
            context, 1,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(context, "proactive")
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        nm.notify(title.hashCode(), n)
    }
}
