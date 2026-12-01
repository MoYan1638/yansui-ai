package com.mobileagent.app

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/**
 * 浮层层级栈（10 种交互 ④⑧）：任意弹窗/抽屉打开即 enter、关闭即 exit。
 * - 根布局读 depth>0 → 底层页面轻微缩小退后（④ 背景退后）
 * - 抽屉读 depth>=2 → 自身后退、缩小、变暗（⑧ 嵌套抽屉）
 */
object OverlayStack {
    var depth by mutableIntStateOf(0)
        private set
    fun enter() { depth++ }
    fun exit() { if (depth > 0) depth-- }
}

/**
 * 全局动效令牌（UI 方案 V2）：
 * - 曲线只有一条：AppEasing（标准缓出），全 App 不再出现第二曲线
 * - 时长收敛四档：快 120ms / 常规 150-180ms / 标准 220-260ms / 强调 260-300ms
 *   具体取值：FAST=120（按压、微状态） QUICK=150（小型展开淡入淡出）
 *             STD=220（常规内容过渡） EMPH=280（页面级/大面积转场）
 * - reduced-motion：跟随系统「移除动画」（动画缩放为 0 时不动）
 */
val AppEasing = CubicBezierEasing(0.22f, 0.8f, 0.3f, 1f)

/** 时长四档（毫秒） */
object MotionDur {
    const val FAST = 120
    const val QUICK = 150
    const val STD = 220
    const val EMPH = 280
}

/**
 * 弹窗/浮层弹性弹簧（5 种弹窗语言统一用）：
 * - 入场 OverlaySpring：低阻尼轻微回弹（pop 一下），用于 Modal 弹出、Banner 下滑、Popover 放大、Sheet 上滑
 * - 退场 ExitSpring：临界阻尼无过冲，避免关闭时反弹显得拖沓
 * reduced-motion 时调用方用 tween(0) 跳过即可。
 */
val OverlaySpring = spring<Float>(dampingRatio = 0.74f, stiffness = Spring.StiffnessMediumLow)
val ExitSpring = spring<Float>(dampingRatio = 1f, stiffness = Spring.StiffnessMedium)

/** 错峰入场延迟步长与单条时长 */
object MotionStagger {
    const val STEP_MS = 40L
    const val DURATION_MS = 260
}

/** 系统开了「移除动画」（过渡/动画缩放为 0）时返回 true，调用方应跳过或瞬时完成动画 */
@Composable
fun rememberReducedMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember {
        runCatching {
            val transition = Settings.Global.getFloat(
                resolver, Settings.Global.TRANSITION_ANIMATION_SCALE, 1f
            )
            val animator = Settings.Global.getFloat(
                resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f
            )
            transition == 0f || animator == 0f
        }.getOrDefault(false)
    }
}

/**
 * 「首播不重播」登记处：页面级入场动画只在 App 进程内第一次进入该页面时播放，
 * 切走再回来不再重播。key 用页面/组件名。
 */
object MotionPlayed {
    private val played = HashSet<String>()

    /** 返回该 key 是否应播放入场动画（首次 true，之后 false） */
    fun shouldPlay(key: String): Boolean = synchronized(played) { played.add(key) }
}
