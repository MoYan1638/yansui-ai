package com.mobileagent.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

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
 * 入场淡入+轻微放大，关闭（点遮罩/返回键）反向淡出缩小；确认类按钮由调用方直接改状态关闭，不走退场。
 */
@Composable
fun AppDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: (@Composable () -> Unit)? = null,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    properties: DialogProperties = DialogProperties(),
) {
    var closing by remember { mutableStateOf(false) }
    // 锚点弹出：进度 0→1 驱动 scale/alpha，缩放原点指向触发点击的位置——从哪点、从哪长出来
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(MotionDur.STD, easing = AppEasing))
    }
    // 退场反向播完再真正通知调用方移除，避免弹窗"啪"地一下消失
    LaunchedEffect(closing) {
        if (closing) {
            progress.animateTo(0f, tween(MotionDur.QUICK, easing = AppEasing))
            onDismissRequest()
        }
    }
    fun requestClose() {
        if (!closing) closing = true
    }

    // 窗口固定全屏（不再随内容自适应）：Compose Dialog 的 wrap-content 窗口在内容
    // 入场/超高时会错位（右下角卡一下再上来，矮高弹窗都会中招）；全屏窗口 + Box 居中从根上消灭定位问题
    Dialog(
        onDismissRequest = { requestClose() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val config = LocalConfiguration.current
        Box(
            modifier = Modifier
                .fillMaxSize()
                // 全屏窗口没有"窗口外"，点空白关闭自己监听
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { requestClose() }
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(UiRadius.Large),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                shadowElevation = 14.dp,
                modifier = Modifier
                    .fillMaxWidth()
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
                    val s = 0.7f + 0.3f * p
                    scaleX = s
                    scaleY = s
                    alpha = p
                }
        ) {
                Column(Modifier.padding(horizontal = 24.dp, vertical = 22.dp)) {
                    // 标题加粗加大（M3 弹窗的标题槽自带 headline 样式，自绘后要补上）
                    CompositionLocalProvider(LocalTextStyle provides MaterialTheme.typography.titleLarge) {
                        title()
                    }
                    if (text != null) {
                        Spacer(Modifier.height(14.dp))
                        CompositionLocalProvider(LocalTextStyle provides MaterialTheme.typography.bodyMedium) {
                            text()
                        }
                    }
                    Spacer(Modifier.height(22.dp))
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
