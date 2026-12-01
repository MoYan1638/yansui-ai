package com.mobileagent.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * 档位抽屉（10 种高级交互 ①②③⑤⑥⑦）：
 * ① 从底部滑入（不是屏幕中间放大）——抽屉与弹窗的核心区别；
 * ② 半屏档位停住，露出底层页面，感知"没离开原页面"；
 * ③ 拖到全屏档位时圆角收小、抓手淡出、内容顶到状态栏——同一面板扩展，不是新页面；
 * ⑤ 入场"先微起再落下"：低阻尼弹簧带过冲；
 * ⑥ 拖拽关闭结合速度——慢拖回弹、快甩直接关闭；
 * ⑦ 松手吸附最近档位（half/full），档位间只是过渡不停留。
 *
 * 性能要点：
 * - 拖动期间用 dragY（普通 state）直接跟手，graphicsLayer 内读取 → 不重组、不启动协程；
 * - 展开进度 progress 只在 graphicsLayer / drawBehind 的绘制 lambda 内计算，不进组件主体，
 *   避免每帧重组把整张模型列表重建一遍；
 * - 拖拽手势只挂在顶部抓手区，不抢内部列表的 verticalScroll。
 */
@Composable
fun SwipeUpSheet(
    onDismiss: () -> Unit,
    startHalf: Boolean = true,
    // ⑨ 页面模式：抽屉内容延伸成页时升到全屏档、抓手隐藏（配合上层编辑弹窗形成"同一面板扩展"）
    pageMode: Boolean = false,
    onExpandChange: ((Boolean) -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val reduce = rememberReducedMotion()
    val scope = rememberCoroutineScope()
    // ⑧ 嵌套层级：本抽屉已在栈中，若 depth>=2 说明其上又叠了弹窗 → 自身后退、缩小、变暗
    DisposableEffect(Unit) {
        OverlayStack.enter()
        onDispose { OverlayStack.exit() }
    }
    val nested = OverlayStack.depth >= 2
    val config = LocalConfiguration.current
    val density = LocalDensity.current
    val screenH = with(density) { config.screenHeightDp.dp.toPx() }
    val dark = isSystemInDarkTheme()
    // drawBehind 的 lambda 不是 Composable，颜色必须在主体里取好再传进去
    val sheetColor = if (dark) MaterialTheme.colorScheme.surfaceContainerLow
                     else MaterialTheme.colorScheme.surfaceContainerLowest

    // 两个档位：半屏露出底层、全屏顶到状态栏下方；内容自然高度超过档位则内部滚动
    val halfHeight = screenH * 0.62f
    val fullHeight = screenH * 0.94f
    var targetHeight by remember { mutableFloatStateOf(if (startHalf) halfHeight else fullHeight) }
    var isFull by remember { mutableStateOf(!startHalf) }
    // 用户是否手动升过全屏：pageMode 撤销时据此决定要不要退回半屏
    var manualFull by remember { mutableStateOf(!startHalf) }

    // 位移：面板顶部的 y 坐标（0 = 顶到屏幕顶）；档位 y = screenH - height
    val panelY = remember { Animatable(screenH) }
    // 拖动期间直接写这个普通 state（非 suspend、零协程），NaN 表示未拖动、由 panelY 驱动
    var dragY by remember { mutableFloatStateOf(Float.NaN) }
    var initialized by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }

    // 展开进度只在绘制 lambda 内调用，读的是绘制瞬间的 y，不触发组件主体重组
    fun progressOf(y: Float): Float = ((screenH - y).coerceIn(0f, screenH) / fullHeight).coerceIn(0f, 1f)
    fun drawnY(): Float = if (dragY.isNaN()) panelY.value else dragY

    // 入场：先冲过目标一点点再落下（低阻尼弹簧过冲），模拟"拖拽拉出"的质感
    LaunchedEffect(Unit) {
        initialized = true
        val target = screenH - targetHeight
        if (reduce) panelY.snapTo(target)
        else panelY.animateTo(target, spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow))
    }
    // ⑨ 页面模式：进入编辑页升全屏；退出编辑页且非用户手动展开时退回半屏
    LaunchedEffect(pageMode) {
        if (pageMode) {
            isFull = true
            manualFull = false
            targetHeight = fullHeight
        } else if (!manualFull) {
            isFull = false
            targetHeight = halfHeight
        }
    }
    // 档位切换：随目标高度变化平滑过渡
    LaunchedEffect(targetHeight) {
        if (!initialized) return@LaunchedEffect
        val target = screenH - targetHeight
        if (reduce) panelY.snapTo(target)
        else panelY.animateTo(target, spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow))
        onExpandChange?.invoke(isFull)
    }

    fun closeSheet() {
        if (closing) return
        closing = true
        scope.launch {
            if (!reduce) panelY.animateTo(screenH, ExitSpring)
            onDismiss()
        }
    }

    // 手势结束：把拖动终点交给 Animatable，再按速度/距离决定关闭、升档、降档或回弹
    fun settle(settledY: Float, velocity: Float) {
        scope.launch {
            panelY.snapTo(settledY)
            dragY = Float.NaN
            val halfY = screenH - halfHeight
            val fullY = screenH - fullHeight
            when {
                velocity > 900f -> { // ⑥ 快速下甩：直接关闭
                    closing = true
                    if (!reduce) panelY.animateTo(screenH, ExitSpring)
                    onDismiss()
                }
                velocity < -900f -> { // 快速上甩：直接全屏
                    isFull = true
                    manualFull = true
                    targetHeight = fullHeight
                }
                settledY > halfY + (screenH - halfY) * 0.45f -> { // 慢拖且拉出半屏很多：关闭
                    closing = true
                    if (!reduce) panelY.animateTo(screenH, ExitSpring)
                    onDismiss()
                }
                else -> { // ⑦ 吸附最近档位；同档位内回弹归位
                    val toFull = abs(settledY - fullY) < abs(settledY - halfY)
                    manualFull = toFull
                    if (toFull != isFull) {
                        isFull = toFull
                        targetHeight = if (toFull) fullHeight else halfHeight
                    } else {
                        panelY.animateTo(
                            screenH - targetHeight,
                            spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
                        )
                    }
                }
            }
        }
    }

    // 背景模糊已迁移到底层页面自身（MainActivity 的 renderEffect），这里不再开窗口级 blurBehind——
    // 窗口级模糊在拖动时每帧 invalidate 会把底层渲染成空块（用户反馈"拖动时下面空的"）。
    // 窗口 dim 置 0，层次感交给自绘遮罩 + 底层 renderEffect。

    Dialog(
        onDismissRequest = { closeSheet() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // 遮罩随展开度加深：drawBehind 内计算进度，只重绘不重组
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawRect(Color.Black.copy(alpha = 0.46f * progressOf(drawnY())))
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { closeSheet() }
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = (config.screenWidthDp.coerceAtMost(480)).dp)
                    // 关键修复：面板高度实时 = 屏幕高 − 顶边位置，底边永远贴屏幕底。
                    // 上滑时顶边升高、面板随之"长高"露出更多内容，不再整块平移导致下面空一块。
                    // 高度在 layout 阶段读 dragY（非重组），避免每帧重建整张列表。
                    .layout { measurable, constraints ->
                        val y = drawnY().coerceIn(0f, screenH)
                        val h = (screenH - y).toInt().coerceAtLeast(0)
                        val placeable = measurable.measure(constraints.copy(minHeight = h, maxHeight = h))
                        layout(placeable.width, h) { placeable.place(0, y.toInt()) }
                    }
                    .graphicsLayer {
                        val p = progressOf(drawnY())
                        // ⑧ 上层又叠弹窗时，本抽屉后退缩小变暗
                        val back = if (nested) 1f else 0f
                        val s = 1f - 0.06f * back
                        scaleX = s
                        scaleY = s
                        alpha = 1f - 0.28f * back
                        // ③ 圆角随展开度插值：半屏大圆角 → 全屏收小（裁剪在绘制层完成，不重组）
                        clip = true
                        shape = RoundedCornerShape(topStart = (28f - 18f * p).dp, topEnd = (28f - 18f * p).dp)
                    }
                    .drawBehind { drawRect(sheetColor) },
                content = {
                    // 抓手区：拖拽手势只挂这里，不抢内部列表的滚动
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .pointerInput(Unit) {
                                val velocityTracker = VelocityTracker()
                                detectVerticalDragGestures(
                                    onDragStart = { velocityTracker.resetTracking() },
                                    onDragEnd = {
                                        if (closing) return@detectVerticalDragGestures
                                        val velocity = velocityTracker.calculateVelocity().y // px/s，向下为正
                                        val settled = if (dragY.isNaN()) panelY.value else dragY
                                        settle(settled, velocity)
                                    },
                                    onDragCancel = {
                                        dragY = Float.NaN
                                        scope.launch { panelY.animateTo(screenH - targetHeight, OverlaySpring) }
                                    }
                                ) { change, dragAmount ->
                                    change.consume()
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    val minY = screenH - fullHeight
                                    val base = if (dragY.isNaN()) panelY.value else dragY
                                    dragY = (base + dragAmount).coerceIn(minY, screenH)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(38.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .graphicsLayer {
                                    alpha = 1f - 0.85f * progressOf(drawnY())
                                }
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f))
                        )
                    }
                    // 内容区：滚动由调用方自行管理（如模型列表自带 verticalScroll）
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) { content() }
                }
            )
        }
    }
}
