package com.mobileagent.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer

/** 通知深链（V3）：点「主动任务/每周回顾」通知直接落到设置页的对应区块，而不是干巴巴回到主页 */
object DeepLink {
    /** 非空 = 通知点了，AppScaffold 消费后置回 null */
    var pendingFocusSection by mutableStateOf<Int?>(null)
    /** 点聊天回复通知：落到会话页 */
    var pendingFocusChat by mutableStateOf(false)
}

/** 前后台状态：onResume/onPause 维护，后台完成通知靠它判断要不要推 */
object AppState {
    var resumed by mutableStateOf(false)
}

class MainActivity : ComponentActivity() {

    private val engine by lazy { AgentEngine(this) }

    private fun consumeIntent(intent: Intent?) {
        val section = intent?.getIntExtra(EXTRA_FOCUS_SECTION, -1) ?: -1
        if (section >= 0) DeepLink.pendingFocusSection = section
        if (intent?.getBooleanExtra(EXTRA_FOCUS_CHAT, false) == true) DeepLink.pendingFocusChat = true
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        engine.initialize()
        consumeIntent(intent)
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
                    // ④ 背景退后：任意浮层打开时底层页面轻微缩小 + 模糊，营造"退到后方"的层级感
                    // 模糊直接作用在底层页面自身（renderEffect），不用 Dialog 窗口的 FLAG_BLUR_BEHIND——
                    // 后者在拖动抽屉时每帧 invalidate 窗口，模糊合成跟不上会把底层渲染成空块，还卡。
                    // renderEffect 只随 backOff 变化（开/关那一刻算一次），拖动面板时不重算。
                    val backOff by animateFloatAsState(
                        targetValue = if (OverlayStack.depth > 0) 1f else 0f,
                        animationSpec = androidx.compose.animation.core.spring(
                            dampingRatio = 0.86f,
                            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
                        ),
                        label = "backdrop"
                    )
                    val blurEnabled = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && backOff > 0.01f
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val s = 1f - 0.035f * backOff
                                scaleX = s
                                scaleY = s
                                if (blurEnabled) {
                                    val radius = 8f * backOff
                                    renderEffect = androidx.compose.ui.graphics.BlurEffect(radius, radius)
                                }
                            }
                    ) {
                        if (configured) AppScaffold(engine) else OnboardingScreen(engine) { configured = true }
                    }
                    // 底部上浮通知 Banner：贴底部导航栏上方、浮在最上层
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier
                            .align(androidx.compose.ui.Alignment.BottomCenter)
                            .fillMaxWidth()
                    ) { BannerHost() }
                    if (showSplash) SplashOverlay(onFinished = { showSplash = false })
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        consumeIntent(intent) // singleTop：App 在前台时点通知走这里
    }

    override fun onResume() {
        super.onResume()
        AppState.resumed = true
    }

    override fun onPause() {
        super.onPause()
        AppState.resumed = false
    }

    companion object {
        const val EXTRA_FOCUS_SECTION = "focus_section"
        const val EXTRA_FOCUS_CHAT = "focus_chat"
    }
}
