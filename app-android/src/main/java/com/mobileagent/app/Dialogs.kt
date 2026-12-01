package com.mobileagent.app

import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 全局触点记录：MainActivity 根布局监听每次按下，AppDialog 弹出时读取，
 * 实现"从点击位置弹出"的锚点缩放动画（scale+fade 的 transformOrigin 指向触点方向）。
 */
object LastTapScreen {
    var positionPx by mutableStateOf(Offset.Zero)
}

/**
 * 通用按压反馈：按下时轻微缩小、松手回弹，替代"点了跟没点一样"的裸点击。
 * 用 interactionSource 驱动，不额外消费点击；同 package 下各页可直接 `.pressScale(onClick)` 复用。
 */
@Composable
fun Modifier.pressScale(onClick: () -> Unit, scale: Float = 0.975f): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) scale else 1f, tween(MotionDur.FAST, easing = AppEasing), label = "press")
    return this
        .graphicsLayer { scaleX = s; scaleY = s }
        .clickable(interactionSource = src, indication = null, onClick = onClick)
}

/**
 * 统一样式的弹窗：圆角 24dp + 描边 + 阴影，标题加粗、正文留白、按钮右下成组。
 * 替代 Material 默认 AlertDialog（大白方块 + 裸文字按钮），与 App 的卡片语言一致。
 * 参数与 M3 AlertDialog 对齐（title/text/confirmButton/dismissButton），调用处可整体平移。
 * 入场弹性弹出（低阻尼弹簧回弹，带轻微过冲）+ 遮罩同步淡入，关闭反向收起；确认类按钮由调用方直接改状态关闭，不走退场。
 * glass=true 开启毛玻璃确认框：系统级窗口背景模糊（API 31+，真模糊背后页面）+ 半透明卡片。
 */
@Composable
fun AppDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    // 正文槽是 ColumnScope：与 M3 AlertDialog 语义一致，多个兄弟节点会竖排而不是叠放
    // （曾因 Box 语义让教程弹窗的介绍文字和列表重叠，v0.9.22 修复的根治）
    text: (@Composable ColumnScope.() -> Unit)? = null,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    properties: DialogProperties = DialogProperties(),
    glass: Boolean = false,
) {
    var closing by remember { mutableStateOf(false) }
    val reduce = rememberReducedMotion()
    // 层级登记：打开时压栈，卸载时出栈（根布局据此让底层退后、下层浮层据此后退）
    DisposableEffect(Unit) {
        OverlayStack.enter()
        onDispose { OverlayStack.exit() }
    }
    // 锚点弹性弹出：进度 0→1 驱动 scale/alpha，缩放原点指向触发点击的位置——从哪点、从哪长出来
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (reduce) progress.snapTo(1f) else progress.animateTo(1f, OverlaySpring)
    }
    // 退场反向播完再真正通知调用方移除，避免弹窗"啪"地一下消失
    LaunchedEffect(closing) {
        if (closing) {
            if (reduce) progress.snapTo(0f) else progress.animateTo(0f, ExitSpring)
            onDismissRequest()
        }
    }
    fun requestClose() {
        if (!closing) closing = true
    }

    // 毛玻璃：给 Dialog 窗口开系统级背景模糊（Android 12+）；与半透明卡片叠加成磨砂玻璃
    val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
    LaunchedEffect(glass) {
        if (!glass || dialogWindow == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return@LaunchedEffect
        // 用 LayoutParams 字段设置（setBlurBehindRadius 在部分 compileSdk 不可见）；dim 收敛让背后模糊透出来
        val lp = dialogWindow.attributes
        lp.dimAmount = 0.16f
        lp.blurBehindRadius = 26
        lp.flags = lp.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
        dialogWindow.attributes = lp
    }

    // 窗口固定全屏（不再随内容自适应）：Compose Dialog 的 wrap-content 窗口在内容
    // 入场/超高时会错位（右下角卡一下再上来，矮高弹窗都会中招）；全屏窗口 + Box 居中从根上消灭定位问题
    Dialog(
        onDismissRequest = { requestClose() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val config = LocalConfiguration.current
        // 自定义遮罩：随入场进度渐显；毛玻璃框用更淡的遮罩（系统 dim 已接管，避免叠太黑）
        val dimAlpha = if (glass) 0.12f else 0.32f
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = dimAlpha * progress.value.coerceIn(0f, 1f)))
                // 全屏窗口没有"窗口外"，点空白关闭自己监听
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { requestClose() }
                .padding(horizontal = 22.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                // 毛玻璃框：半透明卡片 + 棱边高光描边，透出背后被系统模糊的页面
                color = if (glass) MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.82f)
                        else MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(
                    1.dp,
                    if (glass) Color.White.copy(alpha = if (isSystemInDarkTheme()) 0.14f else 0.75f)
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)
                ),
                shadowElevation = if (glass) 0.dp else 18.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
                    // 超高内容封顶（屏高 84%），内部正文滚动，标题/按钮固定不滚走
                    .heightIn(max = (config.screenHeightDp * 0.84f).dp)
                    // 吃掉弹窗内的点击，防穿透到遮罩误关
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { }
                    .graphicsLayer {
                    val p = progress.value
                    val tap = LastTapScreen.positionPx
                    val screenW = config.screenWidthDp * density
                    val screenH = config.screenHeightDp * density
                    val w = size.width.takeIf { it > 0f } ?: screenW
                    val h = size.height.takeIf { it > 0f } ?: screenH
                    // 触点相对弹窗的归一化位置作为缩放原点；截到 0~1 内，方向感不变且不会弹出屏外
                    val ox = ((tap.x - (screenW - w) / 2f) / w).coerceIn(0f, 1f)
                    val oy = ((tap.y - (screenH - h) / 2f) / h).coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin(ox, oy)
                    // 弹性弹簧会过冲：scale 让它弹过头（回弹手感），alpha 必须夹在 0..1 否则渲染异常
                    val s = 0.7f + 0.3f * p
                    scaleX = s
                    scaleY = s
                    alpha = p.coerceIn(0f, 1f)
                }
        ) {
                Column(Modifier.padding(horizontal = 24.dp, vertical = 24.dp)) {
                    // 标题加粗加大（M3 弹窗的标题槽自带 headline 样式，自绘后要补上）
                    CompositionLocalProvider(LocalTextStyle provides MaterialTheme.typography.titleLarge) {
                        title()
                    }
                    if (text != null) {
                        Spacer(Modifier.height(14.dp))
                        // 正文槽：超高时自己滚动（weight fill=false 在封顶 Column 里拿到剩余空间）；
                        // 内部再包一层 Column 落实“竖排”语义，调用处直接写兄弟节点即可
                        Box(
                            Modifier
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState())
                        ) {
                            CompositionLocalProvider(LocalTextStyle provides MaterialTheme.typography.bodyMedium) {
                                Column { text() }
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        dismissButton?.invoke()
                        confirmButton.invoke()
                    }
                }
            }
        }
    }
}

/** 弹窗主按钮：实心强调胶囊（danger=true 时用失败色），42dp 触控高、按下有 pressScale */
@Composable
fun DialogPrimary(
    text: String,
    enabled: Boolean = true,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val bg = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val fg = if (danger) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary
    Box(
        modifier = Modifier
            .pressScale(onClick = onClick, scale = 0.96f)
            .clip(RoundedCornerShape(UiRadius.Small))
            .background(bg)
            .defaultMinSize(minHeight = 42.dp)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = fg,
            modifier = Modifier.alpha(if (enabled) 1f else 0.45f)
        )
    }
}

/** 弹窗次按钮：新拟态凹陷幽灵按钮，弱化不抢戏 */
@Composable
fun DialogGhost(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .neuInset(RoundedCornerShape(UiRadius.Small))
            .clickable(enabled = enabled, onClick = onClick)
            .defaultMinSize(minHeight = 42.dp)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.alpha(if (enabled) 1f else 0.45f)
        )
    }
}

/**
 * 成功态按钮（10 种交互 ⑩）：完整呈现"操作完成"的反馈，而不是弹窗啪一下消失。
 * 点击后三段动画：① 文字淡出 + 按钮收成圆 ② 画布绘制对勾 ③ 收起为顶部 Banner 提示并回调关闭。
 * onConfirm 先执行业务，成功后返回 true 才播放动画；返回 false 中止（如校验失败）。
 */
@Composable
fun SuccessConfirm(
    label: String,
    enabled: Boolean = true,
    successText: String,
    onConfirm: () -> Boolean,
    onDone: () -> Unit
) {
    var phase by remember { mutableStateOf(0) } // 0 待命 1 收缩 2 对勾 3 收起
    val progress = remember { Animatable(0f) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val reduce = rememberReducedMotion()

    fun run() {
        if (!enabled || phase != 0) return
        if (!onConfirm()) return
        if (reduce) {
            AppBanner.show(successText)
            onDone()
            return
        }
        phase = 1
        scope.launch {
            // ① 文字淡出 + 按钮收成圆（宽→高）
            progress.animateTo(1f, tween(MotionDur.STD, easing = AppEasing))
            phase = 2
            kotlinx.coroutines.delay(60)
            progress.animateTo(2f, tween(MotionDur.QUICK, easing = AppEasing))
            phase = 3
            // ③ 收成顶部 Banner 提示
            AppBanner.show(successText)
            kotlinx.coroutines.delay(120)
            onDone()
        }
    }

    val p = progress.value
    // 收缩进度：0→1 段；对勾绘制进度：1→2 段
    val shrink = p.coerceIn(0f, 1f)
    val check = (p - 1f).coerceIn(0f, 1f)
    val h = 42.dp
    val startW = 96.dp
    val endW = 42.dp
    val widthDp = androidx.compose.ui.unit.lerp(startW, endW, shrink)
    val bg = MaterialTheme.colorScheme.primary
    val fg = MaterialTheme.colorScheme.onPrimary

    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = h)
            .widthIn(min = endW)
            .clip(RoundedCornerShape(UiRadius.Small))
            .background(bg)
            .height(h)
            .then(if (phase == 0 && enabled) Modifier.pressScale(onClick = { run() }, scale = 0.96f)
                  else Modifier)
            .padding(horizontal = if (shrink < 0.5f) 18.dp else 0.dp),
        contentAlignment = Alignment.Center
    ) {
        if (phase == 0 || shrink < 0.85f) {
            Text(
                label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = fg,
                modifier = Modifier.alpha(1f - shrink * 1.4f).graphicsLayer { scaleX = widthDp.value / startW.value }
            )
        } else {
            androidx.compose.foundation.Canvas(modifier = Modifier.size(24.dp)) {
                val brush = androidx.compose.ui.graphics.SolidColor(fg)
                val w = size.width
                val a = androidx.compose.ui.geometry.Offset(w * 0.18f, size.height * 0.52f)
                val b = androidx.compose.ui.geometry.Offset(w * 0.44f, size.height * 0.74f)
                val c = androidx.compose.ui.geometry.Offset(w * 0.84f, size.height * 0.26f)
                if (check > 0.02f) drawLine(
                    brush = brush,
                    start = a,
                    end = androidx.compose.ui.geometry.Offset(
                        a.x + (b.x - a.x) * (check * 2f).coerceIn(0f, 1f),
                        a.y + (b.y - a.y) * (check * 2f).coerceIn(0f, 1f)
                    ),
                    strokeWidth = 3.dp.toPx(),
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
                if (check > 0.5f) {
                    val t = ((check - 0.5f) * 2f).coerceIn(0f, 1f)
                    drawLine(
                        brush = brush,
                        start = b,
                        end = androidx.compose.ui.geometry.Offset(
                            b.x + (c.x - b.x) * t,
                            b.y + (c.y - b.y) * t
                        ),
                        strokeWidth = 3.dp.toPx(),
                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                }
            }
        }
    }
}
