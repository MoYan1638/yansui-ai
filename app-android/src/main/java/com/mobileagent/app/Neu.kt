package com.mobileagent.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 材质库 2.0：玻璃拟态为主、新拟态为辅。
 *
 * - glassPanel：内容卡片材质（玻璃拟态）。半透明渐变 + 斜向柔光 + 棱边高光描边，无投影——
 *   白底上 shadow 抗锯齿边缘会渗 hairline 灰线（历史踩坑），分层全靠材质本身。
 * - neuRaised：凸起控件（新拟态）。同色系底 + 左上受光/右下背光的双光影。
 * - neuInset：凹陷控件（新拟态）。同色系底 + 光影反转（左上背光/右下受光）。
 * 夜间两者都弱化：夜里靠玻璃分层，新拟态只保留一点浮起感。
 */

/** 玻璃拟态内容卡片：不透明度比导航玻璃高（正文可读性优先），保留棱边高光与柔光走向。
 *  tint 非空时改为强调色玻璃（如用户气泡），填充与棱边都染强调色。 */
@Composable
fun Modifier.glassPanel(shape: Shape = RoundedCornerShape(UiRadius.Large), tint: Color? = null): Modifier {
    val dark = isSystemInDarkTheme()
    val fillTop = tint?.copy(alpha = PanelGlass.fillTop(dark)) ?: Color.White.copy(alpha = PanelGlass.fillTop(dark))
    val fillBottom = tint?.copy(alpha = PanelGlass.fillBottom(dark)) ?: Color.White.copy(alpha = PanelGlass.fillBottom(dark))
    val fill = Brush.verticalGradient(listOf(fillTop, fillBottom))
    // 棱边：上亮下暗（玻璃厚度感）
    val edge = Brush.verticalGradient(
        listOf(
            (tint ?: Color.White).copy(alpha = PanelGlass.edgeTop(dark)),
            (tint ?: Color.White).copy(alpha = PanelGlass.edgeBottom(dark))
        )
    )
    // 顶部窄高光（方案第十二节 · 面板玻璃分级）：上沿一道柔光渐隐，玻璃"切口反光"
    val sheenPx = with(LocalDensity.current) { PanelGlass.topSheenHeight.toPx() }
    val topSheen = Brush.verticalGradient(
        0f to (tint ?: Color.White).copy(alpha = PanelGlass.topSheen(dark)),
        1f to Color.Transparent,
        startY = 0f,
        endY = sheenPx
    )
    return this
        .clip(shape)
        .background(fill)
        .drawBehind { drawRect(topSheen) }
        .border(1.dp, edge, shape)
}

/**
 * 新拟态凸起：底色与页面同族（白天 surfaceContainerLowest 系），
 * 外阴影沉底 + 渐变描边（左上受光亮边、右下背光暗边）+ 顶部柔光。
 */
@Composable
fun Modifier.neuRaised(shape: Shape = RoundedCornerShape(UiRadius.Medium)): Modifier {
    val dark = isSystemInDarkTheme()
    val base = MaterialTheme.colorScheme.surfaceContainerLowest
    val shadowColor = if (dark) Color.Black.copy(alpha = 0.45f)
                      else Color(0xFF9BA396).copy(alpha = 0.40f)
    val edge = if (dark) {
        Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.10f), Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.30f))
        )
    } else {
        Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.95f), Color.Transparent, Color.Transparent, Color(0xFFA8AFA2).copy(alpha = 0.55f))
        )
    }
    val topSheen = if (dark) Color.White.copy(alpha = 0.045f) else Color.White.copy(alpha = 0.55f)
    return this
        .shadow(elevation = 5.dp, shape = shape, clip = false, ambientColor = shadowColor, spotColor = shadowColor)
        .clip(shape)
        .background(base)
        .drawBehind {
            drawRect(Brush.verticalGradient(listOf(topSheen, Color.Transparent), startY = 0f, endY = size.height * 0.5f))
        }
        .border(1.dp, edge, shape)
}

/**
 * 新拟态凹陷：光影反转——左上暗、右下亮，视觉上"沉进去"。
 * 输入框、嵌入控件用。
 */
@Composable
fun Modifier.neuInset(shape: Shape = RoundedCornerShape(UiRadius.Medium)): Modifier {
    val dark = isSystemInDarkTheme()
    val base = if (dark) MaterialTheme.colorScheme.surfaceContainerLow
               else MaterialTheme.colorScheme.surfaceContainerHigh
    val edge = if (dark) {
        Brush.linearGradient(
            listOf(Color.Black.copy(alpha = 0.40f), Color.Transparent, Color.Transparent, Color.White.copy(alpha = 0.08f))
        )
    } else {
        Brush.linearGradient(
            listOf(Color(0xFF9BA396).copy(alpha = 0.50f), Color.Transparent, Color.Transparent, Color.White.copy(alpha = 0.90f))
        )
    }
    // 上缘内侧暗渐变：凹陷的"深度"主要靠它
    val insetDepth = if (dark) Color.Black.copy(alpha = 0.22f) else Color(0xFFA8AFA2).copy(alpha = 0.28f)
    return this
        .clip(shape)
        .background(base)
        .drawBehind {
            drawRect(Brush.verticalGradient(listOf(insetDepth, Color.Transparent), startY = 0f, endY = size.height * 0.45f))
        }
        .border(1.dp, edge, shape)
}

// ---------- 语义组件 ----------

/** 玻璃卡片容器（内容区主材质） */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(UiRadius.Large),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .glassPanel(shape)
            .padding(16.dp),
        content = content
    )
}

/** 新拟态小圆钮：圆形凸起 + 居中图标；触控目标 44dp 起（移动端适配） */
@Composable
fun NeuIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 44.dp,
    iconSize: Dp = 20.dp,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    shape: Shape = CircleShape
) {
    Box(
        modifier = modifier
            .size(sizeDp)
            .neuRaised(shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/** 新拟态凹陷输入容器：把输入内容"嵌"进面板里 */
@Composable
fun NeuInsetField(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .neuInset(RoundedCornerShape(UiRadius.Medium))
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .defaultMinSize(minHeight = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}
