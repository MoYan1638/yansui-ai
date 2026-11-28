package com.mobileagent.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.util.Calendar

/**
 * 主动生活功能（自研，不引第三方）：
 * - 纪念日提醒：每日 09:00 检查，临近/当天发通知（纯本地计算，不跑模型、零成本）
 * - 每周相处回顾：每周日 20:00 用 Agent 汇总本周对话生成回顾，通知用户并存档
 */

// ==================== 纪念日 ====================

data class Anniversary(
    val id: String,
    val name: String,
    val date: String,        // yearly=true: "MM-dd"；单次: "yyyy-MM-dd"
    val yearly: Boolean,
    val remindDays: Int      // 提前几天开始提醒
)

object AnniversaryStore {

    private fun file(context: Context) =
        java.io.File(context.filesDir, "data/anniversaries.json")

    fun all(context: Context): List<Anniversary> = runCatching {
        val f = file(context)
        if (!f.exists()) return emptyList()
        Json.parseToJsonElement(f.readText()).jsonArray.map { o ->
            val obj = o.jsonObject
            Anniversary(
                id = obj["id"]!!.jsonPrimitive.content,
                name = obj["name"]!!.jsonPrimitive.content,
                date = obj["date"]!!.jsonPrimitive.content,
                yearly = obj["yearly"]?.jsonPrimitive?.booleanOrNull ?: true,
                remindDays = obj["remindDays"]?.jsonPrimitive?.intOrNull ?: 3
            )
        }
    }.getOrDefault(emptyList())

    private fun save(context: Context, list: List<Anniversary>) {
        runCatching {
            file(context).parentFile?.mkdirs()
            file(context).writeText(buildJsonArray {
                list.forEach { a ->
                    add(buildJsonObject {
                        put("id", a.id)
                        put("name", a.name)
                        put("date", a.date)
                        put("yearly", a.yearly)
                        put("remindDays", a.remindDays)
                    })
                }
            }.toString())
        }
    }

    fun add(context: Context, name: String, date: String, yearly: Boolean, remindDays: Int): Anniversary {
        val a = Anniversary(
            id = System.currentTimeMillis().toString(),
            name = name.trim(),
            date = date.trim(),
            yearly = yearly,
            remindDays = remindDays.coerceIn(0, 30)
        )
        save(context, all(context) + a)
        return a
    }

    fun remove(context: Context, id: String) {
        save(context, all(context).filterNot { it.id == id })
    }
}

object AnniversaryCalc {

    /** 距离目标日还有几天（0 = 就是今天；负数 = 已过） */
    fun daysUntil(a: Anniversary, today: Calendar = Calendar.getInstance()): Int {
        val target = Calendar.getInstance()
        if (a.yearly) {
            // 每年重复：MM-dd，取今天或之后的下一个出现
            val parts = a.date.split("-")
            if (parts.size != 2) return Int.MAX_VALUE
            val m = parts[0].trim().toIntOrNull() ?: return Int.MAX_VALUE
            val d = parts[1].trim().toIntOrNull() ?: return Int.MAX_VALUE
            target.set(today.get(Calendar.YEAR), m - 1, d, 0, 0, 0)
            target.set(Calendar.MILLISECOND, 0)
            if (target.timeInMillis < dayStart(today).timeInMillis) {
                target.add(Calendar.YEAR, 1)
            }
        } else {
            // 单次：yyyy-MM-dd
            val parts = a.date.split("-")
            if (parts.size != 3) return Int.MAX_VALUE
            val y = parts[0].trim().toIntOrNull() ?: return Int.MAX_VALUE
            val m = parts[1].trim().toIntOrNull() ?: return Int.MAX_VALUE
            val d = parts[2].trim().toIntOrNull() ?: return Int.MAX_VALUE
            target.set(y, m - 1, d, 0, 0, 0)
            target.set(Calendar.MILLISECOND, 0)
        }
        val today0 = dayStart(today)
        return ((target.timeInMillis - today0.timeInMillis) / (24L * 60 * 60 * 1000)).toInt()
    }

    private fun dayStart(cal: Calendar): Calendar = (cal.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }

    /** 用户可读的目标日期（今年/明年） */
    fun targetLabel(a: Anniversary, today: Calendar = Calendar.getInstance()): String {
        val days = daysUntil(a, today)
        val target = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, days) }
        val label = "${target.get(Calendar.MONTH) + 1}月${target.get(Calendar.DAY_OF_MONTH)}日"
        return label
    }
}

object AnniversaryScheduler {
    private const val CHECK_HOUR = 9 // 每天上午 9 点检查
    private const val REQUEST_CODE = 30100

    private fun pendingIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, REQUEST_CODE,
        Intent(context, AnniversaryReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    /** 排下一次检查（今天 9 点已过则排明天） */
    fun scheduleNext(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, CHECK_HOUR)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= System.currentTimeMillis()) cal.add(Calendar.DAY_OF_YEAR, 1)
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pendingIntent(context))
    }

    fun check(context: Context) {
        val today = Calendar.getInstance()
        AnniversaryStore.all(context).forEach { a ->
            val days = AnniversaryCalc.daysUntil(a, today)
            if (days in 0..a.remindDays) {
                val text = when (days) {
                    0 -> "今天是${a.name}！"
                    else -> "距离${a.name}还有 $days 天（${AnniversaryCalc.targetLabel(a, today)}）"
                }
                ProactiveNotifier.notify(context, "● 纪念日提醒", text)
            }
        }
    }
}

class AnniversaryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        AnniversaryScheduler.check(context)
        AnniversaryScheduler.scheduleNext(context)
    }
}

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
    fun notify(context: Context, title: String, text: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) return
        val nm = context.getSystemService(android.app.NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                android.app.NotificationChannel("proactive", "纪念日与回顾", android.app.NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val pi = PendingIntent.getActivity(
            context, 1,
            Intent(context, MainActivity::class.java),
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
