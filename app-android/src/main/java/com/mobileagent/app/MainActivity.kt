package com.mobileagent.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

class MainActivity : ComponentActivity() {

    private val engine by lazy { AgentEngine(this) }

    /** 系统分享进来的内容暂存区：ChatScreen 首帧/重开会取走并清空 */
    object ShareInbound {
        var text: String? = null
        var imageUri: android.net.Uri? = null
    }

    private fun consumeShare(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        when (intent.type?.substringBefore('/')) {
            "text" -> {
                val body = intent.getStringExtra(Intent.EXTRA_TEXT)
                    ?: intent.getStringExtra(Intent.EXTRA_SUBJECT) ?: return
                ShareInbound.text = body
            }
            "image" -> {
                @Suppress("DEPRECATION")
                val uri = intent.getParcelableExtra<android.net.Uri>(Intent.EXTRA_STREAM) ?: return
                ShareInbound.imageUri = uri
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        consumeShare(intent)
        enableEdgeToEdge()
        engine.initialize()
        // 启动即清理历史遗留的下载任务与「下载完成」通知：点通知会重开安装器，
        // 必须在主界面（不进设置页）也生效，否则「更新好了还一直弹安装」
        AppUpdater.clearFinishedTasks(this, AppUpdater.currentVersion(this))
        AppUpdater.clearStaleApk(this)
        CronScheduler.scheduleAll(this) // 重启/重排主动任务（Octop restart-safe 思想的手机端实现）
        WeeklyRecapScheduler.scheduleNext(this) // 每周回顾（开关关闭时内部直接跳过）
        setContent {
            MobileAgentTheme {
                // 启动短动画：盖在最上层，播完淡出交棒（底层内容提前组合好，无白屏闪烁）
                var showSplash by remember { mutableStateOf(true) }
                // 无配置 → 四步引导（原型 onboarding）；已有配置 → 直接主框架
                var configured by remember { mutableStateOf(engine.config != null) }
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            // 全局触点记录：所有弹窗"从点击位置弹出"的锚点来源（父层 Initial pass 先于子级收到 down）
                            val down = awaitFirstDown(requireUnconsumed = false)
                            LastTapScreen.positionPx = down.position
                        }
                    }
                ) {
                    if (configured) AppScaffold(engine) else OnboardingScreen(engine) { configured = true }
                    if (showSplash) SplashOverlay(onFinished = { showSplash = false })
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        consumeShare(intent) // singleTask：热启动时分享也从这里进
    }
}
