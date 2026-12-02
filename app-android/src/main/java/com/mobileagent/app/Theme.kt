package com.mobileagent.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 视觉体系 2.0（玻璃拟态为主 + 新拟态为辅）：
 * - 夜间 = 玻璃拟态主导：深炭黑底 + 半透明层次 + 电光青，卡片靠"透"和"浮"分层
 * - 白天 = 新拟态主导：暖灰白同色系底 + 双光影起伏 + 信号绿，控件靠"凹凸"分层
 * 强调色延续上一版（降半档饱和），玻璃折射下耐看。
 */

// 强调色
val AccentDark = Color(0xFF35B4C0)   // 电光青
val AccentLight = Color(0xFF42B273)  // 信号绿

// 夜间中性色：深炭黑打底，卡片层只比背景亮一点点（夜间玻璃感靠半透明+棱边高光，不靠色差硬分层）
private val DarkBg = Color(0xFF0C0E11)
private val DarkSurface = Color(0xFF14171C)
private val DarkSurfaceHigh = Color(0xFF1B2027)
private val DarkText = Color(0xFFE9ECEF)
private val DarkTextDim = Color(0xFF97A0AB)

// 白天中性色：暖灰白同色系（新拟态要求控件与背景同色，靠光影而不是色相分层）
private val LightBg = Color(0xFFE8EAE4)
private val LightSurface = Color(0xFFEFF1EB)
private val LightSurfaceHigh = Color(0xFFE2E4DD)
private val LightText = Color(0xFF1B1D1A)
private val LightTextDim = Color(0xFF6C7068)

/** 字体层级：标题补字重、正文放松行高，让信息有主次（玻璃区文字用显式字号，不受影响） */
private val AppTypography = Typography(
    titleLarge = Typography().titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = Typography().titleMedium.copy(fontWeight = FontWeight.SemiBold),
    titleSmall = Typography().titleSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
    bodyLarge = Typography().bodyLarge.copy(lineHeight = 24.sp),
    bodyMedium = Typography().bodyMedium.copy(lineHeight = 22.sp),
    bodySmall = Typography().bodySmall.copy(lineHeight = 18.sp),
    labelLarge = Typography().labelLarge.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp),
    labelMedium = Typography().labelMedium.copy(letterSpacing = 0.2.sp)
)

/**
 * 形状方案：玻璃/新拟态语言都偏"圆润饱满"，档位整体上调一档；
 * 显式写了 RoundedCornerShape 的组件不受影响。
 */
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private val DarkScheme = darkColorScheme(
    primary = AccentDark,
    onPrimary = Color(0xFF002022),
    primaryContainer = Color(0xFF14454A),
    onPrimaryContainer = Color(0xFFB8E9EE),
    secondaryContainer = Color(0xFF1B2027),
    onSecondaryContainer = Color(0xFFC4C9CF),
    error = Color(0xFFE05A5A),
    onError = Color(0xFF2E0F0C),
    errorContainer = Color(0xFF571F1B),
    onErrorContainer = Color(0xFFF1B7B3),
    background = DarkBg,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkTextDim,
    surfaceContainerLowest = Color(0xFF101318),
    surfaceContainerLow = Color(0xFF12151A),
    surfaceContainer = Color(0xFF171B21),
    surfaceContainerHigh = Color(0xFF1D222A),
    surfaceContainerHighest = Color(0xFF242A32),
    outline = Color(0xFF3A414B),
    outlineVariant = Color(0xFF242A32)
)

private val LightScheme = lightColorScheme(
    primary = AccentLight,
    onPrimary = Color(0xFF00220F),
    primaryContainer = Color(0xFFDCF1E3),
    onPrimaryContainer = Color(0xFF00391F),
    secondaryContainer = Color(0xFFEFF1EB),
    onSecondaryContainer = Color(0xFF4A4E52),
    error = Color(0xFFC63A31),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF7D9D6),
    onErrorContainer = Color(0xFF5C1A15),
    background = LightBg,
    onBackground = LightText,
    surface = LightSurface,
    onSurface = LightText,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightTextDim,
    surfaceContainerLowest = Color(0xFFF7F8F4),
    surfaceContainerLow = Color(0xFFF1F2EC),
    surfaceContainer = Color(0xFFEAECe6),
    surfaceContainerHigh = Color(0xFFE2E4DE),
    surfaceContainerHighest = Color(0xFFDBDDD7),
    outline = Color(0xFFD3D5CF),
    outlineVariant = Color(0xFFDFE1DB)
)

/** 等宽字体点缀：技术信息（模型名、端点、工具调用）用 mono，正文用默认 */
val MonoStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = 12.sp,
    fontWeight = FontWeight.Normal
)

/**
 * 圆角令牌：玻璃胶囊 / 新拟态控件统一圆润语言。
 * 玻璃导航 / 输入栏自有圆角（22 / 26dp）不并入，保持玻璃形态独立。
 */
object UiRadius {
    val Small = 10.dp   // 标签胶囊、小按钮、输入框、附件文件胶囊、顶栏小按钮
    val Medium = 14.dp  // 工具卡片、模型行、列表条目、Skill 市场入口卡
    val Large = 20.dp   // 设置卡片、主列表卡片、弹窗主体
}

/** 间距令牌：统一到 4 的倍数档位，组件不再写零散 dp */
object UiSpacing {
    val XS = 4.dp
    val S = 8.dp
    val M = 12.dp
    val L = 16.dp
    val XL = 24.dp
}

/**
 * 玻璃内部叠色令牌（P1 令牌归档）：API31+ backdrop 录制层底色 + 回退玻璃基色共用，
 * 集中定义避免导航/输入栏各自硬编码漂移。glass() 内部叠色仍属豁免范围。
 */
object GlassTint {
    /** 导航胶囊 backdrop 录制层底色（模糊采样要一层不透明底，透明度随主题） */
    fun navContainer(dark: Boolean) =
        if (dark) Color(0xFF121418).copy(alpha = 0.40f)
        else Color(0xFFFAFAFA).copy(alpha = 0.46f)

    /** 输入栏/附件抽屉 backdrop 录制层底色 */
    fun inputSurface(dark: Boolean) =
        if (dark) Color(0xFF121418).copy(alpha = 0.30f)
        else Color.White.copy(alpha = 0.40f)
}

/**
 * 面板玻璃材质令牌（方案第十二节 · 面板玻璃分级）：填充/棱边/顶部柔光深浅分档。
 * 业务组件不再裸写 alpha；面板不叠加实时模糊，靠"半透明 + 顶部柔光 + 棱边"分层。
 */
object PanelGlass {
    fun fillTop(dark: Boolean) = if (dark) 0.10f else 0.72f
    fun fillBottom(dark: Boolean) = if (dark) 0.04f else 0.42f
    fun edgeTop(dark: Boolean) = if (dark) 0.22f else 0.95f
    fun edgeBottom(dark: Boolean) = if (dark) 0.04f else 0.30f
    /** 顶部窄高光：玻璃"切口反光"，深色弱、浅色强 */
    fun topSheen(dark: Boolean) = if (dark) 0.05f else 0.26f
    val topSheenHeight = 22.dp
}

/**
 * 页面底色：整页纵向微渐变（顶部微亮、底部微沉）——
 * 玻璃要"有东西可折"，纯平色玻璃会显脏；渐变是不透明像素，玻璃照常能采到。
 * 必须画进 layerBackdrop 内部（玻璃录制层里）。
 *
 * 四个端点色抽成公共常量：渐隐幕布（技能页/聊天页）按位置取色也用同一组值，
 * 集中定义避免幕布与页面渐变各自硬编码漂移出接缝。
 */
val BgTopDark = Color(0xFF0E1115)
val BgBottomDark = Color(0xFF0A0C0F)
val BgTopLight = Color(0xFFECEEE8)
val BgBottomLight = Color(0xFFE4E6DF)

@Composable
fun appBackgroundBrush(): Brush {
    val dark = isSystemInDarkTheme()
    return if (dark) {
        Brush.verticalGradient(listOf(BgTopDark, BgBottomDark))
    } else {
        Brush.verticalGradient(listOf(BgTopLight, BgBottomLight))
    }
}

@Composable
fun MobileAgentTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    MaterialTheme(
        colorScheme = if (dark) DarkScheme else LightScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
