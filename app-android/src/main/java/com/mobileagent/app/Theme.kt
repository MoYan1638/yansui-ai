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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 视觉体系（方案定稿）：中性色打底 + 单强调色。
 * 夜间 = 电光青，白天 = 信号绿，仅跟随系统，不提供手动切换。
 * 强调色降了半档饱和度（色相不变）：低半档更显沉稳，玻璃折射下的观感也更耐看。
 */

// 强调色
val AccentDark = Color(0xFF35B4C0)   // 电光青（原 39C5CF 降饱和）
val AccentLight = Color(0xFF42B273)  // 信号绿（原 4FBE7D 降饱和）

// 夜间中性色：背景保持不动（玻璃采样底），卡片/气泡层与背景拉开层次让内容"浮"起来
private val DarkBg = Color(0xFF101214)
private val DarkSurface = Color(0xFF1C1F24)
private val DarkSurfaceHigh = Color(0xFF272B32)
private val DarkText = Color(0xFFE8EAED)
private val DarkTextDim = Color(0xFF9AA0A6)

// 白天中性色：背景不动（玻璃采样底），卡片纯白、次级层浅灰，形成干净三层
private val LightBg = Color(0xFFF7F7F5)
private val LightSurface = Color(0xFFFFFFFF)
private val LightSurfaceHigh = Color(0xFFF0F1EE)
private val LightText = Color(0xFF1A1C1E)
private val LightTextDim = Color(0xFF6B6F73)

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
 * 形状方案：兜底形状档位——没显式指定 shape 的 Material 组件（TextButton、菜单等）
 * 自动继承这套，整体圆角语言统一柔和；显式写了 RoundedCornerShape 的组件不受影响。
 */
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

private val DarkScheme = darkColorScheme(
    primary = AccentDark,
    onPrimary = Color(0xFF002022),
    primaryContainer = Color(0xFF14454A),      // 强调色的深底：芯片、强调卡片用它，比 primary 直出柔和
    onPrimaryContainer = Color(0xFFB8E9EE),
    secondaryContainer = Color(0xFF272B32),
    onSecondaryContainer = Color(0xFFC4C9CF),
    error = Color(0xFFE05A5A),                 // 品牌失败色（原组件私有 FailColor 收编进主题）
    onError = Color(0xFF2E0F0C),
    errorContainer = Color(0xFF571F1B),
    onErrorContainer = Color(0xFFF1B7B3),
    background = DarkBg,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkTextDim,
    surfaceContainerLowest = Color(0xFF14171A),
    surfaceContainerLow = Color(0xFF191C20),
    surfaceContainer = Color(0xFF1F2227),
    surfaceContainerHigh = Color(0xFF262A30),
    surfaceContainerHighest = Color(0xFF2C3138),
    outline = Color(0xFF3A4048),
    outlineVariant = Color(0xFF2A2E34)
)

private val LightScheme = lightColorScheme(
    primary = AccentLight,
    onPrimary = Color(0xFF00220F),
    primaryContainer = Color(0xFFDDF2E4),      // 强调色的浅底：芯片、强调卡片用它，比 primary 直出柔和
    onPrimaryContainer = Color(0xFF00391F),
    secondaryContainer = Color(0xFFF0F1EE),
    onSecondaryContainer = Color(0xFF4A4E52),
    error = Color(0xFFC63A31),                 // 浅色下加深一档：白底对比 ≥4.5:1，色相与夜间品牌失败色一致
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF7D9D6),
    onErrorContainer = Color(0xFF5C1A15),
    background = LightBg,
    onBackground = LightText,
    surface = LightSurface,
    onSurface = LightText,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightTextDim,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFAF8),
    surfaceContainer = Color(0xFFF3F3F0),
    surfaceContainerHigh = Color(0xFFECEDE9),
    surfaceContainerHighest = Color(0xFFE6E7E3),
    outline = Color(0xFFDCDCD8),
    outlineVariant = Color(0xFFE8E8E4)
)

/** 等宽字体点缀：技术信息（模型名、端点、工具调用）用 mono，正文用默认 */
val MonoStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = 12.sp,
    fontWeight = FontWeight.Normal
)

/**
 * 圆角令牌（UI 优化方案 P0）：所有非玻璃界面组件复用同一套三档。
 * 玻璃导航 / 输入栏自有圆角（22 / 26dp）不并入，保持玻璃形态独立。
 */
object UiRadius {
    val Small = 8.dp    // 标签胶囊、小按钮、输入框、附件文件胶囊、顶栏小按钮
    val Medium = 12.dp  // 工具卡片、模型行、列表条目、Skill 市场入口卡
    val Large = 16.dp   // 设置卡片、主列表卡片、弹窗主体
}

/** 间距令牌（UI 优化方案 P0）：统一到 4 的倍数档位，组件不再写零散 dp */
object UiSpacing {
    val XS = 4.dp
    val S = 8.dp
    val M = 12.dp
    val L = 16.dp
    val XL = 24.dp
}

/**
 * 页面底色：整页统一纯色，跟随明暗主题，不做渐变晕染。
 * 必须画进 layerBackdrop 内部（玻璃录制层里）——否则玻璃采样到的是透明像素，
 * 模糊后变灰，整条底栏像蒙了一层灰雾；纯色同样是不透明像素，玻璃照常能采到。
 */
@Composable
fun appBackgroundBrush(): Brush = SolidColor(MaterialTheme.colorScheme.background)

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
