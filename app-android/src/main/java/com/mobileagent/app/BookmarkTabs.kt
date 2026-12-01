package com.mobileagent.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.min
import kotlin.math.sqrt

/**
 * 书页叠放式双页签容器（模型页「纯文本 / 多模态」切换）。
 *
 * 视觉语言：选中项所在的那半是一张「前景页」，它与下方内容面板是同一张纸，
 * 页签那侧不是直角也不是圆角，而是「圆弧 → 斜切 → 圆弧」的翻页边；
 * 未选中那半是另一张「底层页」，整页连续、被前景页压住，
 * 只从页面外侧露出一条窄边——视角上是两页纸叠着，一页盖住另一页。
 *
 * 实现要点：
 * - 两个状态各自是一份**完整、固定**的书页路径（页签在左 / 页签在右），
 *   不做端点坐标镜像——镜像必须整条轮廓跟着翻，只翻端点会得到「页签还在老位置」的怪形状。
 * - 底层页用整页圆角矩形绘制（页签头在前景页下面本来就看不见），
 *   这样它露出的那条窄边从顶边一路贯通到底，不会在标签下沿断出缺口。
 * - 切换时两张完整的页交叉淡入淡出，不做形状变形，避免中间态破形。
 * - 斜切两端用「控制点落在拐点」的二次贝塞尔做圆角，进入/离开切线沿两边，天然相切无折角。
 * - 点击热区 indication = null，去掉默认水波纹在矩形上裁出的深色块。
 * - 进度只在 graphicsLayer 中读取，不触发重组。
 */
@Composable
fun BookmarkTabPage(
    firstLabel: String,
    secondLabel: String,
    secondSelected: Boolean,
    onSelect: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val dark = isSystemInDarkTheme()
    val color = MaterialTheme.colorScheme
    val frontFill = color.surfaceContainerLowest
    // 底层页只比前景页沉半档，避免露出区像贴了块灰片
    val backFill = if (dark) color.surfaceContainer else color.surfaceContainerLow
    val frontEdge = if (dark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.92f)
    val backEdge = color.outline.copy(alpha = if (dark) 0.5f else 0.34f)

    // 切换进度：0 = 第一项，1 = 第二项。只在 draw 阶段读取，不触发重组。
    val progress = animateFloatAsState(
        targetValue = if (secondSelected) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "tabProgress"
    )

    val firstColor by animateColorAsState(
        targetValue = if (!secondSelected) color.primary else color.onSurfaceVariant,
        animationSpec = tween(220), label = "firstColor"
    )
    val secondColor by animateColorAsState(
        targetValue = if (secondSelected) color.primary else color.onSurfaceVariant,
        animationSpec = tween(220), label = "secondColor"
    )

    Box(modifier = modifier) {
        // 第一项的那张书页（页签在左）
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { alpha = 1f - progress.value }
        ) {
            drawTabScene(this, second = false, frontFill, backFill, frontEdge, backEdge)
        }
        // 第二项的那张书页（页签在右），与上面交叉淡入淡出
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { alpha = progress.value }
        ) {
            drawTabScene(this, second = true, frontFill, backFill, frontEdge, backEdge)
        }

        // 顶部两个等宽点击热区 + 文字（不参与形变，只换颜色/字重）
        Row(modifier = Modifier.fillMaxWidth().height(TAB_H)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(TAB_H)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(false) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    firstLabel,
                    fontSize = 14.sp,
                    fontWeight = if (!secondSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = firstColor
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(TAB_H)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(true) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    secondLabel,
                    fontSize = 14.sp,
                    fontWeight = if (secondSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = secondColor
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = TAB_H + 6.dp,
                    start = 12.dp + if (secondSelected) 12.dp else 0.dp,
                    end = 12.dp + if (secondSelected) 0.dp else 12.dp,
                    bottom = 8.dp
                ),
            content = content
        )
    }
}

private val TAB_H = 42.dp

/** 画一整张书页场景（底层页 + 前景页）。second = false 页签在左，true 页签在右。 */
private fun drawTabScene(
    scope: DrawScope,
    second: Boolean,
    frontFill: Color,
    backFill: Color,
    frontEdge: Color,
    backEdge: Color,
) = with(scope) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return@with
    val r = 12.dp.toPx()
    val tabH = TAB_H.toPx()
    val reveal = 12.dp.toPx()
    val stroke = 1.dp.toPx()

    // 底层页：整页连续的圆角矩形，被前景页压住，只在页面外侧露出一条窄边。
    // 用整页矩形而不是「带标签头的形状」，露出的边才能从顶边贯通到底、不在标签下沿断口。
    drawRoundRect(color = backFill, cornerRadius = CornerRadius(r, r))
    drawRoundRect(
        color = backEdge,
        cornerRadius = CornerRadius(r, r),
        style = Stroke(width = stroke)
    )

    // 前景页：宽度 = 整宽 − reveal，页签在哪侧就往对侧让出这条边
    val frontW = w - reveal
    val frontLeft = if (second) reveal else 0f
    val frontPath = frontPagePath(frontW, h, r, tabH, tabOnRight = second)
    withTransform({ translate(left = frontLeft, top = 0f) }) {
        drawPath(frontPath, color = frontFill)
        drawPath(frontPath, color = frontEdge, style = Stroke(width = stroke))
    }
}

/**
 * 前景页轮廓。
 * tabOnRight = false：上边缘在左（页签在左），斜切从顶边 a 点向下右切到主体 b 点。
 * tabOnRight = true ：上边缘在右（页签在右），斜切从主体 b 点向上右切到顶边 a 点。
 * 两条端点都用「控制点 = 拐点」的二次贝塞尔收圆角，切线沿相邻两条边，G1 连续。
 */
private fun frontPagePath(
    w: Float,
    h: Float,
    r: Float,
    tabH: Float,
    tabOnRight: Boolean,
): Path {
    val half = w * 0.08f
    val c = w * 0.5f
    val a = if (tabOnRight) c + half else c - half   // 顶边上的斜切端点
    val b = if (tabOnRight) c - half else c + half   // 主体顶边上的斜切端点
    val dx = b - a
    val dy = tabH
    val len = sqrt(dx * dx + dy * dy).coerceAtLeast(0.001f)
    val ux = dx / len
    val uy = dy / len
    val ret = min(r, len * 0.42f)                   // 圆角退距，斜切很短时收小避免重叠

    return if (!tabOnRight) {
        // 页签在左：左边缘贯通整高 → 顶边向右 → 斜切 ↓右下 → 主体顶边向右 → 右/下
        Path().apply {
            moveTo(r, 0f)
            lineTo(a - ret, 0f)
            quadraticTo(a, 0f, a + ux * ret, uy * ret)
            lineTo(b - ux * ret, tabH - uy * ret)
            quadraticTo(b, tabH, b + ret, tabH)
            lineTo(w - r, tabH)
            quadraticTo(w, tabH, w, tabH + r)
            lineTo(w, h - r)
            quadraticTo(w, h, w - r, h)
            lineTo(r, h)
            quadraticTo(0f, h, 0f, h - r)
            lineTo(0f, r)
            quadraticTo(0f, 0f, r, 0f)
            close()
        }
    } else {
        // 页签在右：左边缘从主体顶边才开始 → 主体顶边向右 → 斜切 ↑右上 → 顶边向右 → 右/下
        Path().apply {
            moveTo(r, tabH)
            lineTo(b - ret, tabH)
            quadraticTo(b, tabH, b - ux * ret, tabH - uy * ret)
            lineTo(a + ux * ret, uy * ret)
            quadraticTo(a, 0f, a + ret, 0f)
            lineTo(w - r, 0f)
            quadraticTo(w, 0f, w, r)
            lineTo(w, h - r)
            quadraticTo(w, h, w - r, h)
            lineTo(r, h)
            quadraticTo(0f, h, 0f, h - r)
            lineTo(0f, tabH + r)
            quadraticTo(0f, tabH, r, tabH)
            close()
        }
    }
}
