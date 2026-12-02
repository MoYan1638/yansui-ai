package com.mobileagent.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.Offset
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.res.painterResource
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.graphics.asImageBitmap
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import kotlin.math.abs
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.isRenderEffectSupported
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import com.mobileagent.core.Skill
import java.io.File
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** 方案动效规范的标准缓动曲线（定义在 Motion.kt） */

/** 设置页分类导航元数据：标题 + 副标题（顺序即主页入口顺序） */
/** 列表错峰入场（M1）：alpha 0→1 + 6dp 轻微上移，按 index 延迟 40ms；只动 opacity/translationY（合成层）；
 *  首播不重播（MotionPlayed 登记，切走再回来不重播）；系统「移除动画」时跳过 */
@Composable
private fun StaggerIn(index: Int, playKey: String = "home", content: @Composable () -> Unit) {
    val reduced = rememberReducedMotion()
    val play = remember(reduced) { MotionPlayed.shouldPlay(playKey) && !reduced }
    val alpha = remember { Animatable(if (play) 0f else 1f) }
    val shift = remember { Animatable(if (play) 1f else 0f) }
    if (play) {
        LaunchedEffect(Unit) {
            val spec = tween<Float>(MotionStagger.DURATION_MS, easing = AppEasing)
            launch {
                delay(index * MotionStagger.STEP_MS)
                alpha.animateTo(1f, spec)
            }
            launch {
                delay(index * MotionStagger.STEP_MS)
                shift.animateTo(0f, spec)
            }
        }
    }
    Box(Modifier.graphicsLayer {
        this.alpha = alpha.value
        translationY = 6.dp.toPx() * shift.value
    }) { content() }
}

private val settingsSections = listOf(
    "模型与接口" to "供应商、API Key、接口地址",
    "对话与记忆" to "新会话、清空记录、人设与记忆",
    "数据与备份" to "导出备份、从备份恢复",
    "系统与权限" to "电池白名单、Shizuku 命令行",
    "自动化" to "定时任务、每周回顾",
    "软件更新" to "应用更新、技能更新"
)

// ---------- 通用小组件（原型样式还原） ----------

@Composable
private fun SectionLabel(text: String, help: String? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 10.dp)
    ) {
        Text(
            text,
            style = MonoStyle,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (help != null) {
            // 标题右侧小问号：点击弹窗解释，正文区不再铺说明文字
            var showHelp by remember { mutableStateOf(false) }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { showHelp = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.HelpOutline, contentDescription = "帮助", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
            }
            if (showHelp) {
                AppDialog(
                    onDismissRequest = { showHelp = false },
                    title = { Text(text) },
                    text = {
                        Text(
                            help,
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 19.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    confirmButton = {
                        DialogPrimary("知道了") { showHelp = false }
                    }
                )
            }
        }
    }
}

/** 设置页分区卡片：玻璃拟态主材质——半透明渐变 + 棱边高光，靠材质分层不靠描边线框 */
@Composable
private fun SettingsCard(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassPanel(RoundedCornerShape(UiRadius.Large))
            .padding(16.dp),
        content = content
    )
}

@Composable
private fun TagChip(text: String, dim: Boolean = false, accent: Boolean = false) {
    val color = when {
        accent -> MaterialTheme.colorScheme.primary
        dim -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.primary
    }
    // 凹陷铭牌感（新拟态辅助）：技术标签像刻进面板里。
    // 固定高度 + 垂直居中 + 显式 lineHeight：MonoStyle 等宽字体无中文字形，
    // 中文会回退到系统中文字体（行高更大），靠内容撑高会导致中/英文 chip 高度不一致。
    Box(
        modifier = Modifier
            .neuInset(RoundedCornerShape(UiRadius.Small))
            .height(22.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text,
            style = MonoStyle.copy(lineHeight = 14.sp),
            fontSize = 12.sp,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
    }
}

@Composable
fun Field(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    singleLine: Boolean = false,
    hint: String? = null,
    masked: Boolean = false,
) {
    // 掩码显示（可切换）：回显明文密钥易被截图/旁人窥视，默认打码
    var reveal by remember { mutableStateOf(false) }
    Column {
        Text(
            label,
            style = MonoStyle,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        // 新拟态凹陷输入框：内容"嵌"进面板，聚焦时描边亮起强调色
        var focused by remember { mutableStateOf(false) }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .neuInset(RoundedCornerShape(UiRadius.Medium))
                .border(
                    1.dp,
                    if (focused) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                    else androidx.compose.ui.graphics.Color.Transparent,
                    RoundedCornerShape(UiRadius.Medium)
                )
                .defaultMinSize(minHeight = 50.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = singleLine,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                visualTransformation = if (masked && !reveal) androidx.compose.ui.text.input.PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
                cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 13.dp)
                    .onFocusChanged { focused = it.isFocused }
            )
            if (masked) {
                Text(
                    if (reveal) "隐藏" else "显示",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clickable { reveal = !reveal }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
        if (hint != null) {
            Text(
                hint,
                style = MaterialTheme.typography.bodySmall,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 3.dp)
            )
        }
    }
}

/** 主框架：三页切换（会话/技能/设置），shared-axis 转场；底部导航悬浮在页面上层 */
@Composable
fun AppScaffold(engine: AgentEngine) {
    val navScope = rememberCoroutineScope()

    // 液态玻璃：页面层录进 backdrop，底部导航实时模糊/折射页面内容；API<31 无 RenderEffect 回退渐变玻璃
    val realGlass = isRenderEffectSupported()
    val pageBackdrop = rememberLayerBackdrop()
    val navInset = 86.dp // 导航胶囊占用的高度，页面内容预留，避免被盖住

    // 设置详情页状态上提到这里：底部导航轻点"设置"也要能触发回主页，导航栏必须摸得到这个状态
    var settingsSection by rememberSaveable { mutableIntStateOf(-1) }

    // HorizontalPager：页面是真实横滑的，导航拖拽/点按/页面滑动都驱动同一个 pagerState，
    // 所以拖导航时整页跟手，反过来滑页面时导航透镜也会跟着走
    val pagerState = rememberPagerState(pageCount = { 3 })

    // 技能页成为当前页时重扫技能目录：聊天里装技能/SkillHub zip 安装/love-companion 热更新后，
    // 切过来立即反映，不再需要重装或杀进程
    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage == 1) engine.refreshSkills()
    }

    // 通知深链（V3）：点任务/回顾通知直接落到对应设置区块，点回复通知回会话页；消费后置空
    LaunchedEffect(DeepLink.pendingFocusSection) {
        DeepLink.pendingFocusSection?.let { target ->
            settingsSection = target
            navScope.launch { pagerState.scrollToPage(2) }
            DeepLink.pendingFocusSection = null
        }
    }
    LaunchedEffect(DeepLink.pendingFocusChat) {
        if (DeepLink.pendingFocusChat) {
            DeepLink.pendingFocusChat = false
            navScope.launch { pagerState.scrollToPage(0) }
        }
    }

    // 页面底色带一层极淡的强调色晕染（底部最浓）：柔光玻璃需要"有东西可折"，纯平色玻璃会显脏
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appBackgroundBrush())
            .systemBarsPadding()
    ) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 2, // 三页常驻：保住聊天列表位置，backdrop 也不会缺内容
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(pageBackdrop)
                // 关键：底色要画在 backdrop 层「里面」，玻璃才采得到不透明像素
                .background(appBackgroundBrush())
        ) { t ->
            when (t) {
                0 -> ChatScreen(engine, bottomInset = navInset, onOpenSettings = {
                    navScope.launch { pagerState.animateScrollToPage(2) }
                })
                1 -> SkillsScreen(engine, bottomInset = navInset)
                else -> SettingsScreen(
                    engine,
                    bottomInset = navInset,
                    section = settingsSection,
                    onSectionChange = { settingsSection = it }
                )
            }
        }

        GlassNavBar(
            tab = pagerState.currentPage,
            pagerState = pagerState,
            backdrop = pageBackdrop,
            realGlass = realGlass,
            modifier = Modifier.align(Alignment.BottomCenter),
            onSelect = { idx -> navScope.launch { pagerState.animateScrollToPage(idx) } },
            onTabTap = { idx ->
                // 轻点已选中的"设置"：在详情页时回主页；其余 Tab 轻点已选中项无操作。
                // 长按滑动/页面横滑不走这条路径，详情页保持原样
                if (idx == 2 && settingsSection >= 0) settingsSection = -1
            }
        )
    }
}

/** 底部导航：真液态玻璃胶囊 + 滑动跟随透镜指示器；API<31 无 RenderEffect 回退渐变玻璃 */
@Composable
private fun GlassNavBar(
    tab: Int,
    pagerState: PagerState,
    backdrop: Backdrop,
    realGlass: Boolean,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit,
    onTabTap: (Int) -> Unit = {}
) {
    if (realGlass) LiquidNavBar(tab, pagerState, backdrop, modifier, onTabTap)
    else GlassNavBarFallback(tab, modifier, onSelect, onTabTap)
}

/** 回退：悬浮柔光玻璃胶囊（API<31 无 RenderEffect 用渐变玻璃，选中项内嵌磨砂小胶囊） */
@Composable
private fun GlassNavBarFallback(tab: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit, onTabTap: (Int) -> Unit = {}) {
    val dark = isSystemInDarkTheme()
    val haptics = LocalHapticFeedback.current
    val items = listOf(
        Triple("会话", Icons.Filled.Home, 0),
        Triple("技能", Icons.AutoMirrored.Filled.List, 1),
        Triple("设置", Icons.Filled.Settings, 2)
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 10.dp)
            .glass(shape = RoundedCornerShape(26.dp), elevation = 18.dp)
            .padding(vertical = 5.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { (label, icon, idx) ->
            val selected = tab == idx
            val sel by animateFloatAsState(
                targetValue = if (selected) 1f else 0f,
                animationSpec = tween(MotionDur.STD, easing = AppEasing),
                label = "navSel$idx"
            )
            val tint by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = tween(MotionDur.STD, easing = AppEasing),
                label = "navTint$idx"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable {
                        if (!selected) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(idx)
                        } else {
                            onTabTap(idx)
                        }
                    }
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                // 选中态：内部磨砂胶囊，向外一层强调色柔光
                if (sel > 0.01f) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .padding(horizontal = 9.dp)
                            .graphicsLayer {
                                alpha = sel
                                scaleX = 0.90f + 0.10f * sel
                                scaleY = 0.90f + 0.10f * sel
                            }
                            .shadow(
                                elevation = 6.dp,
                                shape = RoundedCornerShape(UiRadius.Large),
                                clip = false,
                                ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            )
                            .clip(RoundedCornerShape(UiRadius.Large))
                            .background(
                                if (dark) Color.White.copy(alpha = 0.11f)
                                else Color.White.copy(alpha = 0.90f)
                            )
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        icon,
                        contentDescription = label,
                        tint = tint,
                        modifier = Modifier
                            .size(21.dp)
                            .graphicsLayer {
                                scaleX = 1f + 0.06f * sel
                                scaleY = 1f + 0.06f * sel
                            }
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        label,
                        fontSize = 12.sp,
                        color = tint,
                        fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
                    )
                }
            }
        }
    }
}

/** 液态玻璃滑动跟随导航（按 AndroidLiquidGlass 官方 LiquidBottomTabs 简化；页面跟随由 PagerState 驱动） */
@Composable
private fun LiquidNavBar(
    tab: Int,
    pagerState: PagerState,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    onTabTap: (Int) -> Unit = {}
) {
    val dark = isSystemInDarkTheme()
    val haptics = LocalHapticFeedback.current
    val accent = MaterialTheme.colorScheme.primary
    // 玻璃底色：给模糊结果铺一层薄底，与页面同族色
    val containerColor = GlassTint.navContainer(dark)
    val items = listOf(
        Triple("会话", Icons.Filled.Home, 0),
        Triple("技能", Icons.AutoMirrored.Filled.List, 1),
        Triple("设置", Icons.Filled.Settings, 2)
    )

    BoxWithConstraints(
        modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 10.dp)
    ) {
        val density = LocalDensity.current
        val tabs = items.size
        val tabWidth = with(density) { (constraints.maxWidth.toFloat() - 8.dp.toPx()) / tabs }

        // 指示器位置由 PagerState 驱动：currentPage + offsetFraction 就是连续页码，
        // 拖导航、滑页面、点按切页三条路径都汇到同一状态，不会打架

        // 长按跟随手指：按下时指示器贴着手指走，同时整页 Pager 实时跟手；松手就近停靠
        val navScope = rememberCoroutineScope()
        var pressing by remember { mutableStateOf(false) }
        val fingerX = remember { mutableFloatStateOf(0f) }

        fun pagePosAt(x: Float, width: Float): Float =
            ((x - tabWidth / 2f) / tabWidth).coerceIn(0f, (tabs - 1).toFloat())

        // 强调色图层：录进独立 backdrop，被指示器透镜折射后呈强调色
        val tabsBackdrop = rememberLayerBackdrop()
        val indicatorBackdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop)

        // ① 外层玻璃胶囊：实时模糊折射页面内容；高光+内阴影定义棱边——
        //    背后是纯色时（聊天页静止、设置页空白）没有内容可模糊，全靠这道棱边才看得出是玻璃
        Row(
            modifier = Modifier
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { Capsule() },
                    effects = {
                        vibrancy()
                        blur(8.dp.toPx())
                        lens(24.dp.toPx(), 24.dp.toPx())
                    },
                    highlight = { Highlight.Default },
                    shadow = { Shadow.Default },
                    innerShadow = { InnerShadow(radius = 4.dp, alpha = 0.30f) },
                    onDrawSurface = { drawRect(containerColor) }
                )
                .height(64.dp)
                .fillMaxWidth()
                .padding(4.dp)
                .pointerInput(tabs) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        pressing = true
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        fingerX.floatValue = down.position.x.coerceIn(0f, size.width.toFloat())
                        var lastIdx = pagerState.currentPage
                        var scrollJob: Job? = null
                        // 轻点/拖拽区分：累计移动量不超过 touchSlop 算轻点——
                        // 轻点已选中 Tab 时触发 onTabTap（设置详情页回主页用），拖拽/滑动不走这条路
                        val slop = viewConfiguration.touchSlop
                        var moved = 0f
                        var lastX = down.position.x
                        drag(down.id) { change ->
                            moved += abs(change.position.x - lastX)
                            lastX = change.position.x
                            fingerX.floatValue = change.position.x.coerceIn(0f, size.width.toFloat())
                            change.consume()
                            // 整页实时跟手：把手指位置换算成连续页码，直接驱动 Pager
                            val pos = pagePosAt(fingerX.floatValue, size.width.toFloat())
                            val idx = pos.toInt()
                            if (idx != lastIdx) {
                                lastIdx = idx
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            val frac = pos - idx
                            scrollJob?.cancel()
                            scrollJob = navScope.launch {
                                if (frac <= 0.5f || idx + 1 >= tabs) pagerState.scrollToPage(idx, frac.coerceAtMost(0.5f))
                                else pagerState.scrollToPage(idx + 1, frac - 1f)
                            }
                        }
                        // 松手就近停靠：Pager 自带动画滑到最近页，指示器跟着同一状态走，无缝交接
                        val pos = pagePosAt(fingerX.floatValue, size.width.toFloat())
                        val idx = (pos + 0.5f).toInt().coerceIn(0, tabs - 1)
                        pressing = false
                        navScope.launch {
                            if (moved <= slop && idx == pagerState.currentPage) {
                                // 轻点已选中 Tab（不切页）；轻点其他 Tab 照常切换
                                onTabTap(idx)
                            } else {
                                pagerState.animateScrollToPage(idx)
                            }
                        }
                    }
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { (label, icon, idx) ->
                val selected = tab == idx
                val tint by animateColorAsState(
                    targetValue = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(MotionDur.STD, easing = AppEasing),
                    label = "navTint$idx"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
                        Spacer(Modifier.height(2.dp))
                        Text(
                            label,
                            fontSize = 12.sp,
                            color = tint,
                            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
                        )
                    }
                }
            }
        }

        // ② 隐藏的强调色同款图层（不显示、只录进 backdrop 供透镜取样）：
        //    alpha 在 layerBackdrop 外层 → 记录的是全色内容；染色 graphicsLayer 在内层 → 记录的是染色后内容
        //    图标和文字都要录——指示器盖在真实标签上方，透镜里必须画得出文字，否则滑到哪哪的标题就被玻璃吃掉
        Row(
            modifier = Modifier
                .alpha(0f)
                .layerBackdrop(tabsBackdrop)
                .height(64.dp)
                .fillMaxWidth()
                .padding(4.dp)
                .graphicsLayer(colorFilter = ColorFilter.tint(accent)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { (label, icon, _) ->
                Box(
                    modifier = Modifier.weight(1f).padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(icon, contentDescription = null, tint = Color.Black, modifier = Modifier.size(21.dp))
                        Spacer(Modifier.height(2.dp))
                        Text(label, fontSize = 12.sp, color = Color.Black, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        // ③ 滑动跟随的玻璃透镜指示器：折射外层玻璃 + 强调色图标层，带色散、高光与内阴影
        Box(
            modifier = Modifier
                // 外层胶囊有 4dp 内边距，内容区在 4~60dp；指示器 56dp 高，默认顶格摆放会顶到
                // 胶囊上沿（偏高 4dp，视觉上气泡上浮、文字贴底边），下移 4dp 正好落回内容区
                .offset(y = 4.dp)
                .padding(horizontal = 4.dp)
                .graphicsLayer {
                    // 按住时贴手指走；其余时刻跟随 Pager 实际位置（页面滑动也带着透镜走）
                    translationX =
                        if (pressing) (fingerX.floatValue - tabWidth / 2f)
                            .coerceIn(0f, tabWidth * (tabs - 1))
                        else (pagerState.currentPage + pagerState.currentPageOffsetFraction) * tabWidth
                }
                .drawBackdrop(
                    backdrop = indicatorBackdrop,
                    shape = { Capsule() },
                    effects = {
                        lens(10.dp.toPx(), 14.dp.toPx(), chromaticAberration = true)
                    },
                    highlight = { Highlight.Default },
                    shadow = { Shadow.Default },
                    innerShadow = { InnerShadow(radius = 6.dp, alpha = 0.5f) },
                    onDrawSurface = {
                        drawRect(if (dark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f))
                    }
                )
                .height(56.dp)
                .fillMaxWidth(1f / tabs)
        )
    }
}

// ---------- 首启引导（原型 onboarding.html：4 步流程） ----------

@Composable
fun OnboardingScreen(engine: AgentEngine, onDone: () -> Unit) {
    var step by rememberSaveable { mutableIntStateOf(1) }
    // 步骤3 的状态（纯 API 接入）
    var baseUrl by remember { mutableStateOf("https://api.deepseek.com/v1") }
    var model by remember { mutableStateOf("deepseek-chat") }
    var apiKey by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var testResult by remember { mutableStateOf<String?>(null) }
    var showGuide by remember { mutableStateOf(false) }

    // API 开通指引弹窗（「先建一个」入口）
    if (showGuide) {
        ApiGuideDialog(onDismiss = { showGuide = false })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .padding(horizontal = 28.dp)
    ) {
        // 顶部：跳过 + 步骤 dots
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(Modifier.weight(1f))
            if (step < 3) TextButton(onClick = onDone) { Text("跳过") }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            repeat(3) { i ->
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(if (step == i + 1) 8.dp else 6.dp)
                        .background(
                            if (step == i + 1) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline,
                            CircleShape
                        )
                )
            }
        }
        Spacer(Modifier.weight(1f))

        AnimatedContent(
            targetState = step,
            transitionSpec = {
                (fadeIn(tween(MotionDur.STD, easing = AppEasing)) +
                 slideInHorizontally(tween(MotionDur.STD, easing = AppEasing)) { it / 6 }) togetherWith
                (fadeOut(tween(MotionDur.QUICK)))
            },
            label = "onboarding"
        ) { s ->
            when (s) {
                1 -> OnboardingCover()
                2 -> Column {
                    Text("STEP 2/3 · 选择模型 API", style = MonoStyle, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    Text("填入接入信息", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "密钥只保存在应用私有目录，不上传、不进任何云端。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(20.dp))
                    Field("BASE URL", baseUrl, {
                        baseUrl = it
                        model = if (it.contains("11434")) "qwen3:8b" else "deepseek-chat"
                        testResult = null
                    }, singleLine = true)
                    Spacer(Modifier.height(10.dp))
                    Field("MODEL", model, { model = it; testResult = null }, singleLine = true)
                    Spacer(Modifier.height(10.dp))
                    Field("API KEY", apiKey, { apiKey = it; error = null; testResult = null }, singleLine = true,
                        hint = "任意 OpenAI 兼容接口均可；不需要密钥的接口（如本地模型）可留空")
                    testResult?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(it, style = MonoStyle, fontSize = 12.sp,
                            color = if (it.startsWith("●")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                    }
                    error?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(Modifier.height(10.dp))
                    TextButton(onClick = { showGuide = true }) {
                        Text("还没有 API Key？先建一个")
                        Spacer(Modifier.width(3.dp))
                        Icon(Icons.Default.OpenInNew, contentDescription = "打开建 Key 教程", modifier = Modifier.size(15.dp))
                    }
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = {
                            testResult = "测试中…"
                                val cfg = com.mobileagent.core.ModelConfig(
                                    baseUrl = baseUrl.trim().trimEnd('/'), apiKey = apiKey, model = model,
                                    family = "openai", maxRounds = 1, compressRatio = 0.7
                                )
                                Thread {
                                    val r = try {
                                        com.mobileagent.core.ModelClient(cfg).chat(
                                            listOf(buildJsonObject {
                                                put("role", JsonPrimitive("user"))
                                                put("content", JsonPrimitive("hi"))
                                            }),
                                            emptyList()
                                        )
                                        "● 测试连接：通过 · $model"
                                    } catch (e: Exception) {
                                        "测试失败：${e.message?.take(120)}"
                                    }
                                    testResult = r
                                }.start()
                        },
                        enabled = baseUrl.isNotBlank() && model.isNotBlank(),
                        shape = RoundedCornerShape(UiRadius.Small)
                    ) { Text("测试连接") }
                }
                else -> OnboardingPerms()
            }
        }

        Spacer(Modifier.weight(1f))

        // 底部导航：上一步 / 下一步
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (step > 1) {
                OutlinedButton(onClick = { step-- }, shape = RoundedCornerShape(UiRadius.Small)) { Text("上一步") }
            } else Spacer(Modifier.width(1.dp))
            Button(
                onClick = {
                    when (step) {
                        2 -> {
                            if (baseUrl.isBlank() || model.isBlank()) {
                                error = "接口地址和模型名必填；API Key 可留空（本地模型等不需要密钥的接口）"
                            } else step = 3
                        }
                        3 -> {
                            engine.saveConfig(baseUrl, apiKey, model)
                            onDone()
                        }
                        else -> step++
                    }
                },
                shape = RoundedCornerShape(UiRadius.Small)
            ) { Text(if (step == 3) "完成并进入" else "下一步") }
        }
        Spacer(Modifier.height(18.dp))
    }
}

/** 步骤1 · 封面 */
@Composable
private fun OnboardingCover() {
    val blink = rememberInfiniteTransition(label = "cursor")
    val cursorAlpha by blink.animateFloat(
        initialValue = 1f, targetValue = 0.15f,
        animationSpec = infiniteRepeatable(tween(520)), label = "blink"
    )
    Column {
        Text("STEP 1/3 · 欢迎", style = MonoStyle, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(10.dp))
        Row {
            Text(">", style = MonoStyle, fontSize = 40.sp, color = MaterialTheme.colorScheme.primary)
            Text(
                "▍",
                style = MonoStyle,
                fontSize = 40.sp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.alpha(cursorAlpha)
            )
        }
        Text("言岁AI", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(6.dp))
        Text("言赴岁安 · 让AI常伴", style = MonoStyle, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(10.dp))
        Text(
            "不止是聊天。你说任务，它调工具跑完——查资料、读写文件、调接口，全程可见每一步执行。",
            style = MaterialTheme.typography.bodyMedium,
            lineHeight = 24.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(22.dp))
        Text("SKILLS", style = MonoStyle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            "内置 love-companion · 恋人伴侣陪伴",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 4.dp)
        )
        Spacer(Modifier.height(22.dp))
        Text(
            "引导共 3 步 · 选模型 API → 权限说明 → 完成 · 约 1 分钟",
            style = MonoStyle,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** API 供应商开通指引（引导步骤2 与设置页共用） */
private data class ApiGuide(
    val name: String,
    val url: String,
    val steps: String,
    val tip: String,
    val recommended: Boolean = false
)

private val apiGuides = listOf(
    ApiGuide(
        "DeepSeek", "https://platform.deepseek.com",
        "① 注册账号并充值（10 元起，能用很久）\n② 左侧「API keys」→「创建 API key」\n③ 复制 Key（只显示一次，记得保存）",
        "deepseek-chat 便宜够用，工具调用稳", recommended = true
    ),
    ApiGuide(
        "硅基流动", "https://cloud.siliconflow.cn",
        "① 注册（送免费额度）\n② 「API 密钥」→「新建 API 密钥」",
        "一个 Key 聚合多款开源模型"
    ),
    ApiGuide(
        "智谱 GLM", "https://open.bigmodel.cn",
        "① 注册并实名 → 控制台\n② 「API 密钥」→ 创建",
        "中文理解强，新用户有免费额度"
    ),
    ApiGuide(
        "Kimi · 月之暗面", "https://platform.moonshot.cn",
        "① 注册 →「API Key 管理」→ 新建\n② 充值后可用",
        "长上下文大"
    ),
    ApiGuide(
        "通义千问 · 阿里云", "https://bailian.console.aliyun.com",
        "① 开通百炼服务\n② 「API-KEY」→ 创建",
        "国内延迟低，新用户有免费额度"
    ),
    ApiGuide(
        "MiniMax", "https://platform.minimaxi.com",
        "① 注册 →「接口密钥」→ 创建",
        "多模态与语音见长"
    ),
)

/** 在应用内浏览器打开官网（不跳系统浏览器）；失败时兜底到外部浏览器 */
private fun openUrl(ctx: android.content.Context, url: String) {
    runCatching {
        BrowserActivity.start(ctx, url)
    }.onFailure {
        runCatching {
            ctx.startActivity(
                android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}

/** API 开通指引弹窗：引导页「先建一个」与设置页共用 */
@Composable
private fun ApiGuideDialog(onDismiss: () -> Unit) {
    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text("API Key · 开通教程") },
        text = {
            // AppDialog 的正文槽是 Box（子组件叠放），必须用 Column 竖排，
            // 否则介绍文字和平台列表重叠、文字从卡片缝隙里漏出来
            Column {
                Text(
                    "Agent 需要「OpenAI 兼容」的模型 API（跑在云端，手机零负担）。选一家平台建 Key，回来填入即可；已有任意兼容接口的，直接填自定义。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
                // 高度封顶（屏幕高 55%）：教程内容很长，不封顶会把 Dialog 窗口撑出屏幕，
                // 弹出时窗口先错位到右下角再回正（"卡一下再上来"）；封顶后窗口正常居中，列表内部滚动
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.55f).dp)
                ) {
                    apiGuides.forEach { g -> item { ApiProviderCard(g) } }
                    item { CustomApiCard() }
                }
            }
        },
        confirmButton = { DialogPrimary("关闭") { onDismiss() } }
    )
}

/** 自定义 API 卡片：已有的任意 OpenAI 兼容接口都能接，不局限于内置名单 */
@Composable
private fun CustomApiCard() {
    Surface(
        shape = RoundedCornerShape(UiRadius.Medium),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("自定义 API", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.width(8.dp))
                TagChip("已有 Key 就用这个")
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "已有任意兼容 OpenAI 协议的接口都能接——包括上面没列到的平台、聚合中转站、公司内网网关。",
                style = MaterialTheme.typography.bodySmall,
                lineHeight = 19.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "下一步直接填：BASE URL（如 https://你的域名/v1）+ MODEL + API KEY；接口需支持 /chat/completions。之后也能在会话页「配置自定义模型」或设置页随时改。",
                style = MaterialTheme.typography.bodySmall,
                lineHeight = 19.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ApiProviderCard(g: ApiGuide) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    Surface(
        shape = RoundedCornerShape(UiRadius.Medium),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(g.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                if (g.recommended) {
                    Spacer(Modifier.width(8.dp))
                    TagChip("推荐")
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                g.steps,
                style = MaterialTheme.typography.bodySmall,
                lineHeight = 19.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    g.tip,
                    style = MonoStyle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable { openUrl(ctx, g.url) }
                        .padding(4.dp)
                ) {
                    Text(
                        "打开官网",
                        style = MonoStyle,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(3.dp))
                    Icon(
                        Icons.Default.OpenInNew, contentDescription = "打开官网",
                        tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

/** 步骤4 · 权限清单 + 完成 */
@Composable
private fun OnboardingPerms() {
    Column {
        Text("STEP 3/3 · 权限", style = MonoStyle, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        Text("基础权限清单", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(4.dp))
        Text(
            "Agent 跑任务需要的最小权限；拒绝后相关功能自动停用。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(20.dp))
        PermRow("网络访问", "调用模型 API 与 HTTP 工具")
        PermRow("文件读写", "限定在应用私有目录内，出目录逐次确认")
        PermRow("电池白名单", "防止长任务被系统杀后台（可选，稍后在系统设置里开）")
        Spacer(Modifier.height(16.dp))
        Surface(
            shape = RoundedCornerShape(UiRadius.Medium),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
        ) {
            Text(
                "不会索要：通讯录、位置、相机、麦克风。命令行等敏感能力在移动端默认关闭。",
                style = MaterialTheme.typography.bodySmall,
                lineHeight = 20.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

@Composable
private fun PermRow(name: String, desc: String) {
    Row(modifier = Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape)
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text(name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ---------- 技能页（原型 skills.html：搜索 / 分类 / 开关 / 授权 chips） ----------

private val GateMark = "【合规闸门】"

/**
 * 按技能正文特征计算授权标签：正文里引用了什么工具就显示什么（高亮），
 * 一个工具都没引用显示「纯对话」。不再用写死的一组标签——那是摆设。
 * 返回 (标签, 是否高亮)；命令行标签文字随 Shizuku 解锁状态变化。
 */
private fun permChips(body: String, shizukuReady: Boolean): List<Pair<String, Boolean>> {
    fun used(vararg patterns: String) = patterns.any { Regex(it, RegexOption.IGNORE_CASE).containsMatchIn(body) }
    val out = mutableListOf<Pair<String, Boolean>>()
    // 只认明确的工具调用特征（read_file/write_file/fetch_url/...），普通词（保存/接口/网页）不算——否则又成摆设
    if (used("read_file", "write_file")) out += "文件读写" to true
    if (used("fetch_url", "\\bcurl\\b", "http_post", "http_get")) out += "HTTP" to true
    if (used("run_python", "python3?", "\\.py\\b")) out += "Python" to true
    if (used("memory_(read|write)", "长期记忆")) out += "记忆" to true
    if (used("run_command", "\\bshell\\b", "命令行", "\\badb\\b"))
        out += (if (shizukuReady) "命令行·就绪" else "命令行·需解锁") to shizukuReady
    if (out.isEmpty()) out += "纯对话 · 不调用工具" to false
    return out
}

/** 运行环境 Popover 的锚点中心（窗口坐标），由 chip 的 onGloballyPositioned 写入，浮层据此算缩放原点 */
object PopoverAnchor {
    var centerX by mutableStateOf(0f)
    var centerY by mutableStateOf(0f)
}

/** 让浮层贴住锚点右上角下方展开：右对齐锚点右边缘，优先下方、空间不足翻上方 */
private class TopRightPopupPosition : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val gap = 8
        var y = anchorBounds.bottom + gap
        if (y + popupContentSize.height > windowSize.height - gap) {
            y = (anchorBounds.top - popupContentSize.height - gap).coerceAtLeast(gap)
        }
        val x = (anchorBounds.right - popupContentSize.width)
            .coerceIn(gap, (windowSize.width - popupContentSize.width - gap).coerceAtLeast(gap))
        return IntOffset(x, y)
    }
}

/** 环境浮层分区标题 */
@Composable
private fun EnvSectionLabel(text: String, color: Color) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        color = color
    )
}

/** 环境浮层条目：状态图标 + 文本，悬挂对齐 */
@Composable
private fun EnvItemRow(icon: ImageVector, tint: Color, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.padding(top = 2.dp).size(13.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 17.sp
        )
    }
}

@Composable
fun SkillsScreen(engine: AgentEngine, bottomInset: Dp = 0.dp) {
    // 直接订阅 engine.skills（Compose State）：安装/删除/热更新/重扫目录后实时刷新，不再是一次性快照
    val skills = engine.skills
    // 从后台/其他页面返回时重扫目录：技能文件可能被热更新或外部改动
    var skillsResumeTick by remember { mutableIntStateOf(0) }
    val lifeCtx = androidx.compose.ui.platform.LocalContext.current
    DisposableEffect(Unit) {
        val owner = lifeCtx as? androidx.lifecycle.LifecycleOwner
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) skillsResumeTick++
        }
        owner?.lifecycle?.addObserver(observer)
        onDispose { owner?.lifecycle?.removeObserver(observer) }
    }
    LaunchedEffect(skillsResumeTick) {
        if (skillsResumeTick > 0) engine.refreshSkills()
    }
    var query by remember { mutableStateOf("") }
    var confirmSkill by remember { mutableStateOf<Skill?>(null) }
    var showTutor by remember { mutableStateOf(false) } // SkillHub 安装教程弹窗
    var deleteSkillTarget by remember { mutableStateOf<Skill?>(null) } // 长按卡片弹删除确认
    var version by remember { mutableIntStateOf(0) } // 开关切换后强制刷新计数

    // Shizuku 授权状态 chip：ON_RESUME 时重算（从设置页/系统授权返回自动变绿）
    val skCtx = androidx.compose.ui.platform.LocalContext.current
    var shizukuTick by remember { mutableIntStateOf(0) }
    androidx.compose.runtime.DisposableEffect(skCtx) {
        val owner = skCtx as? androidx.lifecycle.LifecycleOwner
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) shizukuTick++
        }
        owner?.lifecycle?.addObserver(observer)
        onDispose { owner?.lifecycle?.removeObserver(observer) }
    }
    val shizukuReady = remember(shizukuTick) { ShizukuGate.granted() }

    fun effectiveEnabled(skill: Skill) =
        engine.isSkillEnabled(skill.name) && !skill.body.startsWith(GateMark)

    val shown = skills
        .filter {
            query.isBlank() || it.name.contains(query, true) || it.description.contains(query, true)
        }
        // 内置技能（love-companion 等）置顶；组内保持原顺序（sortedWith 是稳定排序）
        .sortedWith(compareByDescending { it.name in engine.builtinSkills })
    val enabledCount = skills.count { effectiveEnabled(it) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        // 运行环境入口：收在标题行右上角的紧凑 chip，点开从右上角弹出玻璃浮层
        var showEnv by remember { mutableStateOf(false) }
        var envClosing by remember { mutableStateOf(false) }
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Skill 库", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.width(10.dp))
            Text(
                "已启用 $enabledCount / ${skills.size}",
                style = MonoStyle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.weight(1f))
            Surface(
                onClick = {
                    if (showEnv) envClosing = true
                    else { envClosing = false; showEnv = true }
                },
                shape = RoundedCornerShape(UiRadius.Small),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier.onGloballyPositioned { c ->
                    val b = c.boundsInWindow()
                    PopoverAnchor.centerX = b.left + b.width / 2f
                    PopoverAnchor.centerY = b.top + b.height / 2f
                }
            ) {
                Row(
                    Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "运行环境",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    // 详情浮层（弹窗语言 ④ Popover）：以触发 chip 为共享元素锚点，从按钮位置放大长出、关闭缩回按钮
                    if (showEnv) {
                        val envReduce = rememberReducedMotion()
                        Popup(
                            popupPositionProvider = TopRightPopupPosition(),
                            onDismissRequest = { envClosing = true },
                            properties = PopupProperties(focusable = true)
                        ) {
                            val envAnim = remember { Animatable(0f) }
                            // 浮层在窗口中的位置 + 自身尺寸；用来把锚点中心换算成浮层内的缩放原点
                            var popLeft by remember { mutableStateOf(0f) }
                            var popTop by remember { mutableStateOf(0f) }
                            var popW by remember { mutableStateOf(1f) }
                            var popH by remember { mutableStateOf(1f) }
                            LaunchedEffect(envClosing) {
                                if (envClosing) {
                                    if (envReduce) envAnim.snapTo(0f)
                                    else envAnim.animateTo(0f, ExitSpring)
                                    showEnv = false
                                    envClosing = false
                                } else {
                                    if (envReduce) envAnim.snapTo(1f)
                                    else envAnim.animateTo(1f, OverlaySpring)
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .width(300.dp)
                                    .onGloballyPositioned { c ->
                                        val b = c.boundsInWindow()
                                        popLeft = b.left
                                        popTop = b.top
                                        popW = b.width.coerceAtLeast(1f)
                                        popH = b.height.coerceAtLeast(1f)
                                    }
                                    .graphicsLayer {
                                        // 缩放原点指向触发按钮中心 → 视觉上"从按钮长出来/缩回去"
                                        val ox = ((PopoverAnchor.centerX - popLeft) / popW).coerceIn(0f, 1f)
                                        val oy = ((PopoverAnchor.centerY - popTop) / popH).coerceIn(0f, 1f)
                                        transformOrigin = TransformOrigin(ox, oy)
                                        alpha = envAnim.value.coerceIn(0f, 1f)
                                        val t = 0.82f + 0.18f * envAnim.value
                                        scaleX = t
                                        scaleY = t
                                    }
                                    // 实色卡片：与其他卡片同款 surface 白底 + outline 描边，观感统一
                                    // 不加 shadow：抗锯齿边缘会在底边渗出淡灰线，白底下尤其明显，层次靠描边区分
                                    .clip(RoundedCornerShape(22.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                            ) {
                                Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.Info,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            "本机运行环境",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    HorizontalDivider(
                                        Modifier.padding(vertical = 10.dp),
                                        thickness = 0.5.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    )
                                    EnvSectionLabel("可直接运行", MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.height(6.dp))
                                    EnvItemRow(
                                        Icons.Default.Check, MaterialTheme.colorScheme.primary,
                                        "Python 3.13（标准库 + requests / pyyaml / beautifulsoup4 / Pillow），技能里的 Python 脚本由 AI 自动执行"
                                    )
                                    Spacer(Modifier.height(5.dp))
                                    EnvItemRow(
                                        Icons.Default.Check, MaterialTheme.colorScheme.primary,
                                        "jq、curl（AI 执行命令时可直接调用）"
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    EnvSectionLabel("无法运行 · 装前注意", MaterialTheme.colorScheme.error)
                                    Spacer(Modifier.height(6.dp))
                                    EnvItemRow(Icons.Default.Close, MaterialTheme.colorScheme.error, "Node.js / npm 生态")
                                    Spacer(Modifier.height(5.dp))
                                    EnvItemRow(Icons.Default.Close, MaterialTheme.colorScheme.error, "浏览器自动化（playwright / puppeteer / selenium）")
                                    Spacer(Modifier.height(5.dp))
                                    EnvItemRow(Icons.Default.Close, MaterialTheme.colorScheme.error, "Docker、本地端口服务")
                                    Spacer(Modifier.height(5.dp))
                                    EnvItemRow(Icons.Default.Close, MaterialTheme.colorScheme.error, "运行时 pip install（缺库的技能会提示缺什么）")
                                }
                            }
                        }
                    }
                }
            }
        }
        // 技能市场入口（SkillHub）：内置浏览器浏览第三方技能；复制 Prompt / 系统分享两种安装法
        Surface(
            onClick = { BrowserActivity.start(skCtx, "https://www.skillhub.cn/skills") },
            shape = RoundedCornerShape(UiRadius.Medium),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
        ) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.ShoppingBag,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "技能市场 · SkillHub",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
                Text(
                    "两万多个第三方技能，点进入浏览挑选",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        // 安装教程入口：让新用户能自己走通「复制 Prompt」安装法
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.MenuBook,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "怎么把 SkillHub 的技能装进来？",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clickable { showTutor = true }
                    .padding(vertical = 4.dp)
            )
        }
        // 本地 zip 导入：SkillHub 下载的 zip / 别处拿到的技能包，不走聊天 Prompt 直接装（带可视化安装进度）
        val zipScope = rememberCoroutineScope()
        var zipMsg by remember { mutableStateOf<String?>(null) }
        var installStage by remember { mutableStateOf<String?>(null) }
        var installFrac by remember { mutableStateOf<Float?>(null) }
        val zipLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.GetContent()
        ) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            zipMsg = null
            zipScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                zipMsg = runCatching {
                    val bytes = skCtx.contentResolver.openInputStream(uri)!!.use { it.readBytes() }
                    val fallback = (uri.lastPathSegment ?: "").substringAfterLast('/').removeSuffix(".zip")
                    engine.installSkillZipBytes(bytes, fallback) { stage, frac ->
                        installStage = stage
                        installFrac = frac
                    }.getOrElse { e -> e.message ?: "安装失败" }
                }.getOrElse { e -> "读取文件失败：${e.message}" }
                installStage = null
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Archive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "从 zip 导入技能包（本地文件）",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clickable { zipLauncher.launch("*/*") }
                    .padding(vertical = 4.dp)
            )
        }
        if (installStage != null) {
            // 安装中：阶段文字 + 进度条（下载阶段有真实分数，本地阶段不确定进度）
            Surface(
                shape = RoundedCornerShape(UiRadius.Medium),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.06f),
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Text(
                        "正在安装技能 · $installStage",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(6.dp))
                    val frac = installFrac
                    if (frac != null) {
                        LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth())
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        } else zipMsg?.let { msg ->
            Text(
                msg,
                style = MaterialTheme.typography.bodySmall,
                color = if (msg.contains("已安装")) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
            )
        }
        if (showTutor) {
            AppDialog(
                onDismissRequest = { showTutor = false },
                title = { Text("安装第三方技能教程") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "在 SkillHub 打开想装的技能详情页 → 点「复制 Prompt」→ 回到言岁AI，粘贴到聊天输入框 → 点发送 → 弹出「保存为技能」确认即可。\n\n也可以直接下载技能 zip 后用上方「从 zip 导入技能包」安装。\n\n删除已装技能：长按技能卡片弹确认框（内置技能不可删）。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "安装后到 Skill 库列表里打开开关即可使用；重名安装会覆盖旧版本。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    DialogPrimary("知道了") { showTutor = false }
                }
            )
        }
        // 搜索框：新拟态凹陷，输入内容"嵌"进面板
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .neuInset(RoundedCornerShape(UiRadius.Medium))
        ) {
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
                singleLine = true,
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                "搜索 skill 名称或用途",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        inner()
                    }
                }
            )
        }
        // 搜索框与渐隐幕布之间留一段干净的底色间隔：渐隐在间隔下方才开始，
        // 滚动时内容在贴近搜索框之前就完全消失，不会贴到搜索栏边上。
        Spacer(Modifier.height(10.dp))
        val listState = androidx.compose.foundation.lazy.rememberLazyListState()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 20.dp, bottom = 12.dp + bottomInset)
            ) {
            items(shown, key = { it.name }) { skill ->
                val gated = skill.body.startsWith(GateMark)
                val switched = version >= 0 && engine.isSkillEnabled(skill.name) && !gated
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassPanel(RoundedCornerShape(UiRadius.Medium))
                ) {
                    Column(
                        Modifier
                            .padding(14.dp)
                            // 长按卡片删除已装技能；内置技能（含 love-companion）不可删，直接提示
                            .combinedClickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onLongClick = {
                                    if (skill.name in engine.builtinSkills) {
                                        AppBanner.show("内置技能不可删除，如不需要在卡片上关闭开关即可")
                                    } else {
                                        deleteSkillTarget = skill
                                    }
                                },
                                onClick = {}
                            )
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                skill.name,
                                style = MonoStyle,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                // 名字占满剩余宽度并自动换行：开关/标签全部顶到卡片最右侧，不再跟在文字后面
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            // 分类标签只保留 love-companion：其余技能的 category 多为缺省的「陪伴」，没有信息量还挤宽度
                            if (skill.name == "love-companion") {
                                TagChip(skill.category.ifBlank { "陪伴" }, dim = true)
                                Spacer(Modifier.width(4.dp))
                            }
                            if (skill.name in engine.builtinSkills) {
                                TagChip("内置", accent = true)
                            } else {
                                TagChip("自定义", dim = true)
                            }
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = switched,
                                // gate 未确认：先走合规弹窗；确认后自动开
                                onCheckedChange = { want ->
                                    if (gated) {
                                        if (want) confirmSkill = skill
                                    } else {
                                        engine.setSkillEnabled(skill.name, want)
                                        version++
                                    }
                                }
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        // 描述默认折叠 3 行：底部渐隐 + 右侧小箭头展开全文（部分技能描述极长，整段铺开会淹没卡片）
                        SkillDescription(skill.name, skill.description)
                        Spacer(Modifier.height(10.dp))
                        // 授权 chips 用 FlowRow：窄屏放不下自动换行，不再横向溢出
                        androidx.compose.foundation.layout.FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "工具授权",
                                style = MonoStyle,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            // 按技能正文特征动态生成：只显示该技能真正会用到的工作能力（全绿=正文里引用了）
                            permChips(skill.body, shizukuReady).forEach { (label, on) ->
                                TagChip(label, accent = on, dim = !on)
                            }
                        } // FlowRow
                } // Column（卡片内容）
                } // Surface
            } // items
            } // LazyColumn

            // 渐隐幕布：按幕布在整屏中的实际位置，从页面底色渐变插值出本处底色。
            // 固定取顶端色会与本处底色差 2~3 级，大面积纯色上就是一条隐约的直线；
            // 按位置取色后幕布顶边与背景完全同色，无接缝。端点色取自 Theme.kt 公共常量。
            val darkNow = isSystemInDarkTheme()
            val bgTop = if (darkNow) BgTopDark else BgTopLight
            val bgBottom = if (darkNow) BgBottomDark else BgBottomLight
            val screenH = with(LocalDensity.current) {
                LocalConfiguration.current.screenHeightDp.dp.toPx()
            }
            var curtainY by remember { mutableFloatStateOf(0f) }
            val curtainBase = lerp(bgTop, bgBottom, (curtainY / screenH).coerceIn(0f, 1f))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
                    .align(Alignment.TopCenter)
                    .onGloballyPositioned { curtainY = it.positionInRoot().y }
                    .drawBehind {
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to curtainBase,
                                0.4f to curtainBase.copy(alpha = 0.72f),
                                0.75f to curtainBase.copy(alpha = 0.3f),
                                1f to curtainBase.copy(alpha = 0f)
                            )
                        )
                    }
            )
        } // 渐隐容器 Box
    } // 页面根 Column

    // 合规确认弹窗（闸门启用唯一入口）
    confirmSkill?.let { skill ->
        AppDialog(
            onDismissRequest = { confirmSkill = null },
            title = { Text("合规确认") },
            text = {
                Text("启用「${skill.name}」前需确认：我已年满 18 周岁。\n\n该技能包含拟人化陪伴内容，依据《人工智能拟人化互动服务管理暂行办法》需要完成成年确认后才会注入人设。")
            },
            confirmButton = {
                DialogPrimary("我已满 18 周岁，启用") {
                    engine.enableGatedSkill(skill.name) // 写 gate 确认字段
                    engine.setSkillEnabled(skill.name, true) // 开关联动打开
                    version++
                    confirmSkill = null
                }
            },
            dismissButton = {
                DialogGhost("取消") { confirmSkill = null }
            }
        )
    }

    // 删除技能确认（长按卡片触发；内置技能在引擎侧拒绝，不进这个弹窗）
    deleteSkillTarget?.let { skill ->
        AppDialog(
            glass = true,
            onDismissRequest = { deleteSkillTarget = null },
            title = { Text("删除技能") },
            text = {
                Text("删除「${skill.name}」？技能目录（含附加文件）会被一并移除，此操作不可恢复。\n\n长按技能卡片随时可以再调出这个弹窗。")
            },
            confirmButton = {
                DialogPrimary("删除", danger = true) {
                    val ok = engine.deleteSkill(skill.name)
                    version++
                    deleteSkillTarget = null
                    // 删除无论成败都给反馈：成功列表会少一张卡，但用户常在列表底部操作，
                    // 卡片消失的位置未必在视野里，没有提示就像"点了没反应"
                    AppBanner.show(
                        if (ok) "已删除「${skill.name}」"
                        else "删除失败：任务执行中不可删除，或技能目录已不存在"
                    )
                }
            },
            dismissButton = {
                DialogGhost("取消") { deleteSkillTarget = null }
            }
        )
    }
}

/**
 * 技能描述：默认折叠 3 行，底部做渐隐、右侧一个小箭头，点箭头展开全文 / 再点收起。
 *
 * 渐隐用「离屏层 + DstIn 蒙版」把文字本身擦淡，而不是往卡片上盖一块颜色——
 * 卡片是玻璃底，盖色块会露出一条色带；蒙版淡出后文字自然融进卡片底色。
 * 是否溢出用 onTextLayout 的 hasVisualOverflow 判定，短描述不会白给一个箭头。
 */
@Composable
private fun SkillDescription(name: String, description: String) {
    val full = description.ifBlank { "（无描述）" }
    var expanded by remember(name) { mutableStateOf(false) }
    var overflowing by remember(name) { mutableStateOf(false) }

    Row(verticalAlignment = Alignment.Bottom) {
        Box(
            modifier = Modifier
                .weight(1f)
                .then(
                    if (!expanded && overflowing) Modifier
                        .graphicsLayer {
                            compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                        }
                        .drawWithContent {
                            drawContent()
                            val fade = 20.dp.toPx()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0f to Color.Black,
                                    1f to Color.Transparent
                                ),
                                topLeft = androidx.compose.ui.geometry.Offset(0f, size.height - fade),
                                size = androidx.compose.ui.geometry.Size(size.width, fade),
                                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn
                            )
                        }
                    else Modifier
                )
        ) {
            Text(
                full,
                style = MaterialTheme.typography.bodySmall,
                lineHeight = 19.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (expanded) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Clip,
                onTextLayout = { r -> if (!expanded) overflowing = r.hasVisualOverflow }
            )
        }
        if (overflowing) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .clickable { expanded = !expanded },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "收起" else "展开全文",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// ---------- 设置页（原型 settings.html：接入方式 / 供应商 / 字段卡 / 参数） ----------
/** 人设/记忆 编辑弹层（WorkBuddy 式：多行文本直接改，保存即生效） */
@Composable
private fun PersonaMemoryDialog(
    title: String,
    hint: String,
    initial: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                Text(
                    hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                // 新拟态凹陷编辑区：内容"嵌"进弹窗面板
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neuInset(RoundedCornerShape(UiRadius.Medium))
                ) {
                    BasicTextField(
                        value = text,
                        onValueChange = { text = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 180.dp, max = 340.dp)
                            .padding(14.dp),
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 21.sp
                        ),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "${text.length} 字",
                    style = MonoStyle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.End
                )
            }
        },
        confirmButton = {
            // ⑩ 成功态：保存后按钮收成圆、绘制对勾、收起为「已保存」Banner，再关闭弹窗
            SuccessConfirm(
                label = "保存",
                successText = "已保存",
                onConfirm = { onSave(text); true },
                onDone = onDismiss
            )
        },
        dismissButton = {
            DialogGhost("取消") { onDismiss() }
        }
    )
}

@Composable
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
fun SettingsScreen(
    engine: AgentEngine,
    bottomInset: Dp = 0.dp,
    section: Int = -1,
    onSectionChange: (Int) -> Unit = {}
) {
    val cfg = engine.config
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var baseUrl by remember(cfg) { mutableStateOf(cfg?.baseUrl ?: "https://api.deepseek.com/v1") }
    var model by remember(cfg) { mutableStateOf(cfg?.model ?: "deepseek-chat") }
    // Key 回到卡片里编辑：按当前供应商读写，底层仍按厂商独立加密保存
    var apiKey by remember(cfg) {
        mutableStateOf(engine.keyFor(providerKeyOf(baseUrl)) ?: cfg?.apiKey?.takeIf { it.isNotBlank() } ?: "")
    }
    var savedTip by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    // 轮数上限：默认 40，用户可调 16-60（下限 16 避开老配置迁移阈值 15）
    var maxRounds by remember(cfg) { mutableIntStateOf((cfg?.maxRounds ?: com.mobileagent.core.ModelConfig.DEFAULT_MAX_ROUNDS).coerceIn(16, 60)) }
    var showGuide by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) } // 关于面板（设置主页应用介绍卡入口）
    var customTick by remember { mutableIntStateOf(0) } // 自定义供应商增删后重建供应商片
    var confirmDelCustom by remember { mutableStateOf<String?>(null) } // 待删除的自定义供应商 baseUrl

    // 设置页分类导航：-1=主页（分类入口），0..4=各分类详情页。
    // 所有状态/effect 仍留在顶层，切页只切渲染，下载进度等后台状态不丢。
    // 详情页状态由 AppScaffold 持有（底部导航轻点"设置"要能触发回主页），这里只收参数 + 回调
    val currentSection = section
    // 详情页按系统返回键回主页，而不是退出 App
    androidx.activity.compose.BackHandler(enabled = currentSection >= 0) { onSectionChange(-1) }

    // 数据备份/恢复（导出明文 Key 随包走，换机可恢复；可选密码加密整包；UI 提示妥善保管）
    val mainHandler = remember { android.os.Handler(android.os.Looper.getMainLooper()) }
    var backupMsg by remember { mutableStateOf("") }
    var confirmRestore by remember { mutableStateOf(false) }
    var showExportPwd by remember { mutableStateOf(false) }
    var exportPwd by remember { mutableStateOf("") }
    var showRestorePwd by remember { mutableStateOf(false) }
    var restorePwd by remember { mutableStateOf("") }
    var pendingRestoreUri by remember { mutableStateOf<android.net.Uri?>(null) }

    fun runExport(uri: android.net.Uri, pwd: String?) {
        backupMsg = "正在导出…"
        Thread {
            val r = BackupManager.export(ctx, engine.root, uri, pwd)
            mainHandler.post { backupMsg = r.message }
        }.start()
    }
    fun runRestore(uri: android.net.Uri, pwd: String?) {
        backupMsg = "正在恢复…"
        Thread {
            val r = BackupManager.import(ctx, engine.root, uri, pwd)
            mainHandler.post {
                backupMsg = r.message
                if (r.ok) {
                    // 恢复后磁盘数据变了，但引擎内存还是旧的——重建 Activity 让全新引擎从盘重载
                    (ctx as? android.app.Activity)?.recreate()
                } else if (r.needsPassword) {
                    backupMsg = ""
                    showRestorePwd = true
                }
            }
        }.start()
    }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val pwd = exportPwd.takeIf { it.isNotBlank() }
        exportPwd = ""
        runExport(uri, pwd)
    }
    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        pendingRestoreUri = uri
        runRestore(uri, null)
    }

    // Shizuku（可选能力，只建议不强制）
    var shizukuTick by remember { mutableIntStateOf(0) }

    // 从系统设置页（电池白名单/通知/Shizuku 授权）返回时页面不会重组，但这些状态是读系统值的。
    // 监听 ON_RESUME 强制 +1，让下面几个状态重新计算，做到「设置完一返回就刷新」。
    var resumeTick by remember { mutableIntStateOf(0) }
    DisposableEffect(ctx) {
        val owner = ctx as? androidx.lifecycle.LifecycleOwner
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) resumeTick++
        }
        owner?.lifecycle?.addObserver(observer)
        onDispose { owner?.lifecycle?.removeObserver(observer) }
    }

    // 技能热更新（只跟踪 love-companion）
    var skillUpdState by remember { mutableStateOf("idle") } // idle/checking/available/applying/done/latest/error
    var skillUpdMsg by remember { mutableStateOf(SkillUpdater.localVersion(engine.skillUpdateDir)) }

    // 应用内检查更新（APK 本体走系统下载器，装包从 GitHub Releases 拉取，双源自动切换镜像）
    var appUpdState by remember { mutableStateOf("idle") } // idle/checking/latest/available/downloading/ready/error
    var appUpdMsg by remember { mutableStateOf("") }
    var appRelease by remember { mutableStateOf<AppUpdater.Release?>(null) }
    var appApkFile by remember { mutableStateOf<File?>(null) }
    var showAppUpd by remember { mutableStateOf(false) }
    var appDlId by remember { mutableLongStateOf(-1L) }
    var appDlProgress by remember { mutableIntStateOf(0) }
    var appDlSrcIdx by remember { mutableIntStateOf(0) } // 当前下载源：0=主源，1=备用镜像
    var autoInstalledId by remember { mutableLongStateOf(-1L) } // 已自动拉起过安装的任务 id，防广播+轮询重复弹
    val currentVer = remember { AppUpdater.currentVersion(ctx) }

    // 自动拉起安装（下载完成/恢复）：同一任务只弹一次，拉起后立刻移除下载任务与通知、清记录
    fun autoInstall(f: File, id: Long) {
        if (autoInstalledId == id) return
        autoInstalledId = id
        appApkFile = f
        appUpdState = "ready"
        showAppUpd = true
        AppUpdater.install(ctx, f)
        AppUpdater.afterInstallLaunched(ctx, id)
    }

    // 下载失败：还有备用源就自动切过去重下，全失败才提示换网络。
    // id 用于防止「完成广播」和「轮询」两条路径同时触发重复切换。
    fun onDownloadFailed(id: Long, reason: String) {
        if (id != appDlId || appUpdState != "downloading") return
        val rel = appRelease
        val next = rel?.let { AppUpdater.nextSource(appDlSrcIdx, it.urls.size) } ?: -1
        if (rel != null && next >= 0) {
            // 移除失败任务，避免同名目标文件被占用导致新任务直接失败
            runCatching {
                (ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).remove(id)
            }
            appDlSrcIdx = next
            appUpdMsg = "主下载源失败，正在切换备用源…"
            appDlId = AppUpdater.enqueueDownload(ctx, rel, next)
            appDlProgress = 0
            // 保持 downloading；appDlId 变化会让下面的轮询 effect 自动重启
        } else {
            appUpdMsg = reason
            appUpdState = "error"
        }
    }

    fun checkAppUpdate() {
        if (appUpdState == "checking" || appUpdState == "downloading") return
        appUpdState = "checking"
        Thread {
            val rel = runCatching { AppUpdater.fetch() }.getOrNull()
            when {
                rel == null -> {
                    appUpdMsg = "更新源不可达（GitHub/镜像/CDN 四个源均失败，请检查网络）"
                    appUpdState = "error"
                }
                AppUpdater.isNewer(rel.version, currentVer) -> {
                    appRelease = rel
                    appUpdState = "available"
                    showAppUpd = true
                }
                else -> appUpdState = "latest"
            }
        }.start()
    }

    // 下载完成广播：校验产物并拷进 cache 待安装
    val appDlReceiver = remember {
        object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                val id = intent?.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L) ?: return
                if (id != appDlId) return
                val f = AppUpdater.prepareInstall(ctx, id)
                if (f != null) {
                    // 直接拉起系统安装器：用户既然点了下载，就不用再多点一步
                    //（首次会先跳到「允许安装未知应用」授权页，授完再装）
                    autoInstall(f, id)
                } else {
                    onDownloadFailed(id, "下载失败或已取消")
                }
            }
        }
    }
    DisposableEffect(ctx) {
        // DownloadManager 的完成广播来自系统下载器进程，NOT_EXPORTED 会把它挡在外面——
        // 必须 EXPORTED 才收得到（广播里带 download id，收到后再查 DownloadManager 状态校验，不会被伪造）
        androidx.core.content.ContextCompat.registerReceiver(
            ctx, appDlReceiver, IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
            androidx.core.content.ContextCompat.RECEIVER_EXPORTED
        )
        onDispose { runCatching { ctx.unregisterReceiver(appDlReceiver) } }
    }

    // 进设置页时补偿一次：上次下载完成但广播没收到（页面切走/应用被杀），
    // 从 DownloadManager 记录的任务状态里恢复；已手动装过的残留也会被清理
    LaunchedEffect(Unit) {
        // 每次进设置页先清掉上次遗留的安装包（此刻安装早已结束，删除安全）
        AppUpdater.clearStaleApk(ctx)
        if (appUpdState == "idle") {
            Thread {
                val r = AppUpdater.resumeDownload(ctx, currentVer)
                if (r != null) {
                    appUpdMsg = "v${r.first} 更新包已就绪"
                    val id = ctx.getSharedPreferences(AppUpdater.PREF, android.content.Context.MODE_PRIVATE)
                        .getLong("download_id", -1L)
                    autoInstall(r.second, id)
                }
            }.start()
        }
    }

    // 下载中轮询：进度 + 任务状态。不依赖广播——广播丢了也能在 0.5s 内发现下完并拉起安装器
    LaunchedEffect(appUpdState, appDlId) {
        while (appUpdState == "downloading" && appDlId > 0) {
            val status = AppUpdater.status(ctx, appDlId)
            if (status == DownloadManager.STATUS_SUCCESSFUL) {
                val f = AppUpdater.prepareInstall(ctx, appDlId)
                if (f != null) {
                    autoInstall(f, appDlId)
                } else {
                    appUpdMsg = "更新包校验失败，请重试"
                    appUpdState = "error"
                }
                break
            } else if (status == DownloadManager.STATUS_FAILED) {
                onDownloadFailed(appDlId, "下载失败，请重试或换网络")
                break
            }
            appDlProgress = AppUpdater.progress(ctx, appDlId)
            delay(500)
        }
    }

    // 主动任务
    var tasks by remember { mutableStateOf(CronStore.all(ctx)) }
    var showAddTask by remember { mutableStateOf(false) }
    var editTask by remember { mutableStateOf<CronTask?>(null) }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    // resumeTick 变化时重读权限状态（从系统设置返回自动刷新）
    val notifGranted = remember(resumeTick) {
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
        } else true
    }

    // 供应商片：内置预设 + 用户已保存的自定义供应商 + 末尾「自定义…」新增入口。
    // 点片切换 URL/模型并带出该厂商已存的 Key。customTick 变化时重建，反映增删。
    val providers = remember(customTick) {
        val disp = mapOf(
            "deepseek" to "deepseek", "moonshot" to "kimi", "zhipu" to "智谱",
            "qwen" to "通义", "minimax" to "minimax", "siliconflow" to "硅基流动"
        )
        val builtin = ModelPresets.all.distinctBy { it.provider }.map { p ->
            (disp[p.provider] ?: p.provider) to (p.baseUrl to p.model)
        }.toMutableList()
        // 已保存的自定义供应商：按 baseUrl 匹配（与内置片同源渲染）
        engine.listCustomProviders().forEach { cp ->
            builtin.add(cp.name to (cp.baseUrl to cp.model))
        }
        builtin.toList() + listOf("自定义…" to ("" to ""))
    }
    // 已保存自定义片的 baseUrl 集合，用来给这些片显示删除按钮
    val customUrls = remember(customTick) { engine.listCustomProviders().map { it.baseUrl }.toSet() }
    // 内置厂商地址集合：保存时命中它们就不登记为自定义供应商
    val builtinUrls = remember {
        ModelPresets.all.map { it.baseUrl.trimEnd('/') }.toSet()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 14.dp)
        ) {
            if (currentSection >= 0) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { onSectionChange(-1) },
                    contentAlignment = Alignment.Center
                ) {
                    Text("‹", fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.width(10.dp))
            }
            Text(
                if (currentSection < 0) "设置" else settingsSections[currentSection].first,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        AnimatedContent(
            targetState = currentSection,
            transitionSpec = {
                if (targetState > initialState) {
                    // 推进滑动（M9）：详情页从右推入，主页同步左移让位——方向感=进入更深层级
                    (slideInHorizontally(tween(MotionDur.EMPH, easing = AppEasing)) { it } + fadeIn(tween(MotionDur.STD, easing = AppEasing))) togetherWith
                        (slideOutHorizontally(tween(MotionDur.EMPH, easing = AppEasing)) { -it / 4 } + fadeOut(tween(MotionDur.EMPH, easing = AppEasing)))
                } else {
                    // 返回：主页从左侧回位，详情页向右滑出（反向播放同参数）
                    (slideInHorizontally(tween(MotionDur.EMPH, easing = AppEasing)) { -it / 4 } + fadeIn(tween(MotionDur.STD, easing = AppEasing))) togetherWith
                        (slideOutHorizontally(tween(MotionDur.EMPH, easing = AppEasing)) { it } + fadeOut(tween(MotionDur.STD, easing = AppEasing)))
                }
            },
            label = "settingsSection"
        ) { section ->
        LazyColumn(contentPadding = PaddingValues(bottom = 20.dp + bottomInset)) {
            if (section < 0) {
                // 主页：顶部应用介绍卡（弱化样式，不抢分类焦点）
                item {
                    StaggerIn(index = 0) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassPanel(RoundedCornerShape(UiRadius.Large))
                            .pressScale(onClick = { showAbout = true })
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 用 PackageManager 拿系统渲染好的应用图标位图：R.mipmap.ic_launcher 在 API26+
                            // 解析为 AdaptiveIcon XML，painterResource 不支持、直接抛 IllegalArgumentException（v0.8.68 全量闪退的根因）
                            val appIcon = remember {
                                try {
                                    ctx.packageManager.getApplicationIcon(ctx.packageName).toBitmap()
                                } catch (_: Throwable) {
                                    null
                                }
                            }
                            if (appIcon != null) {
                                Image(
                                    bitmap = appIcon.asImageBitmap(),
                                    contentDescription = "言岁AI 图标",
                                    modifier = Modifier.size(34.dp)
                                )
                            } else {
                                Text("言", fontSize = 17.sp, color = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "言岁AI",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    // 版本号只在「关于」面板和软件更新页展示，主页卡片不再重复
                                    "言赴岁安 · 让AI常伴",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        }
                    }
                    }
                    Spacer(Modifier.height(12.dp))
                }
                // 主页：分类入口卡片
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        settingsSections.forEachIndexed { idx, (title, sub) ->
                            StaggerIn(index = idx + 1) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .glassPanel(RoundedCornerShape(UiRadius.Large))
                                    .pressScale(onClick = { onSectionChange(idx) })
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                        Spacer(Modifier.height(4.dp))
                                        Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                }
                            }
                            }
                        }
                    }
                }
            } else {
                item {
                if (section == 0) {
                // 模型与接口
                TextButton(onClick = { showGuide = true }) {
                    Icon(
                        Icons.Default.HelpOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("如何获取 API Key · 各平台开通教程", style = MaterialTheme.typography.bodySmall)
                }

                SectionLabel("供应商")
                // 片子多了会撑破一行，自动换行排布
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // 当前地址是否属于某个内置厂商；不属于时高亮「自定义…」片
                    val usingBuiltIn = providers.any { it.first.isNotBlank() && it.second.first == baseUrl }
                    providers.forEach { (name, pair) ->
                        val isAddNew = pair.first.isBlank() // 末尾「自定义…」新增入口
                        val isSavedCustom = customUrls.contains(pair.first) // 用户已保存的自定义片
                        // 只有内置片和新增入口按地址选中；已保存的自定义片自己跟自己选中，避免两个片同时亮
                        val sel = if (isAddNew) baseUrl.isBlank() || (!usingBuiltIn && !customUrls.contains(baseUrl))
                        else pair.first == baseUrl
                        Surface(
                            shape = RoundedCornerShape(UiRadius.Small),
                            color = if (sel) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                            else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            // 片内一体化：文字可点切换，自定义片尾部内嵌 × 可点删除（不再外挂一个孤立按钮）
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable {
                                    if (isAddNew) {
                                        // 新增：清空三行让用户填自己的 OpenAI 兼容接口
                                        baseUrl = ""; model = ""; apiKey = ""
                                    } else {
                                        baseUrl = pair.first; model = pair.second
                                        apiKey = engine.keyFor(providerKeyOf(pair.first)) ?: ""
                                    }
                                    savedTip = false
                                    error = null
                                }
                            ) {
                                Text(
                                    name,
                                    style = MonoStyle,
                                    fontSize = 12.sp,
                                    color = if (sel) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(
                                        start = 10.dp,
                                        end = if (isSavedCustom) 2.dp else 10.dp,
                                        top = 6.dp, bottom = 6.dp
                                    )
                                )
                                if (isSavedCustom) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clickable { confirmDelCustom = pair.first },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            "×",
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(UiRadius.Medium),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Field("BASE URL", baseUrl, { baseUrl = it; savedTip = false }, singleLine = true)
                        Spacer(Modifier.height(10.dp))
                        Field("MODEL", model, { model = it; savedTip = false }, singleLine = true)
                        Spacer(Modifier.height(10.dp))
                        Field("API KEY", apiKey, { apiKey = it; savedTip = false }, singleLine = true,
                            masked = true,
                            hint = "按厂商独立加密保存；本地模型等不需要密钥的接口可留空")
                    }
                }

                error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(14.dp))
                // 保存整行放大，好按；保存状态提示放在按钮下方，不打挤
                Button(
                    onClick = {
                        val key = apiKey.trim()
                        when {
                            baseUrl.isBlank() || model.isBlank() -> error = "接口地址和模型名都要填"
                            else -> {
                                // Key 按当前厂商存一份再落配置，切供应商回来时自动带出
                                engine.setProviderKey(providerKeyOf(baseUrl), key)
                                engine.saveConfig(baseUrl, key, model, maxRounds)
                                // 非内置地址登记为自定义供应商：保存后成为可选片，切走再回来仍能回显/切换
                                if (baseUrl.trimEnd('/') !in builtinUrls) {
                                    engine.upsertCustomProvider(baseUrl, model)
                                    customTick++
                                }
                                savedTip = true; error = null
                            }
                        }
                    },
                    shape = RoundedCornerShape(UiRadius.Small),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("保存", fontSize = 15.sp) }
                if (savedTip) {
                    Spacer(Modifier.height(6.dp))
                    // 有 Key = 已保存 · 模型名；空 Key = 保存后清掉了该接口的 Key
                    Text(
                        if (engine.config?.apiKey.isNullOrBlank()) "● 已清除该Key"
                        else "● 已保存 · ${engine.config?.model}",
                        style = MonoStyle, fontSize = 12.sp,
                        color = if (engine.config?.apiKey.isNullOrBlank()) MaterialTheme.colorScheme.secondary
                        else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(6.dp))
                } // section 0

                if (section == 1) {
                // 对话与记忆 · 会话
                SectionLabel("会话")
                SettingsCard {
                var confirmClearChats by remember { mutableStateOf(false) }
                var confirmClearChats2 by remember { mutableStateOf(false) }
                var clearAck by remember { mutableStateOf(false) }
                var confirmClearMemory by remember { mutableStateOf(false) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { engine.startNewSession() }, shape = RoundedCornerShape(UiRadius.Small)) { Text("新会话") }
                        OutlinedButton(onClick = { confirmClearChats = true }, shape = RoundedCornerShape(UiRadius.Small)) {
                            Text("清空对话", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    OutlinedButton(onClick = { confirmClearMemory = true }, shape = RoundedCornerShape(UiRadius.Small)) {
                        Text("清空长期记忆", color = MaterialTheme.colorScheme.error)
                    }
                }
                if (confirmClearMemory) {
                    AppDialog(
                        glass = true,
                        onDismissRequest = { confirmClearMemory = false },
                        title = { Text("清空长期记忆？") },
                        text = {
                            Text(
                                "将删除 Agent 跨会话记住的全部信息（喜好、约定、重要日期等），不可恢复。清空后需要重新教它。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        confirmButton = {
                            DialogPrimary("确认清空", danger = true) {
                                engine.clearMemory(); confirmClearMemory = false
                            }
                        },
                        dismissButton = {
                            DialogGhost("取消") { confirmClearMemory = false }
                        }
                    )
                }
                if (confirmClearChats) {
                    // 第一级警告：明确列出会删什么
                    AppDialog(
                        glass = true,
                        onDismissRequest = { confirmClearChats = false },
                        title = { Text("清空全部对话？") },
                        text = {
                            Text(
                                "即将删除：当前对话、全部话题记录、所有历史归档。\n\n删除后无法找回，请确认你不再需要这些记录。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        confirmButton = {
                            DialogPrimary("继续", danger = true) {
                                confirmClearChats = false
                                clearAck = false
                                confirmClearChats2 = true
                            }
                        },
                        dismissButton = {
                            DialogGhost("取消") { confirmClearChats = false }
                        }
                    )
                }
                if (confirmClearChats2) {
                    // 第二级警告：不可逆 + 必须勾选知晓才能执行
                    AppDialog(
                        glass = true,
                        onDismissRequest = { confirmClearChats2 = false },
                        title = { Text("最后确认 · 不可逆操作") },
                        text = {
                            Column {
                                Text(
                                    "此操作不可逆！所有对话记录将被永久删除，没有任何备份，事后无法恢复。",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    "仅当你确定要彻底清除全部聊天记录时才继续。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked = clearAck, onCheckedChange = { clearAck = it })
                                    Text(
                                        "我已知晓：不可逆、不可恢复",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            DialogPrimary("永久删除", danger = true, enabled = clearAck) {
                                    engine.clearAllChats()
                                    confirmClearChats2 = false
                                }
                        },
                        dismissButton = {
                            DialogGhost("取消") { confirmClearChats2 = false }
                        }
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "新会话存档当前对话并开新上下文（记录不丢，会话页「历史」可回看）；长期记忆是 Agent 跨会话保存的笔记",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                }

                // 工具轮数：全局设置（区别于本分组内按厂商独立的接口配置），挪到这里点加减即时生效
                SectionLabel("工具轮数", "Agent 单次任务最多连续调用工具的轮数。对所有模型/供应商统一生效，点加减立即保存。")
                SettingsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // contentPadding 清零：OutlinedButton 默认左右各 24dp 内边距，44dp 方形按钮里内容区被挤成 0 宽，图标整个被挤没了
                    fun adjustRounds(delta: Int) {
                        val nv = (maxRounds + delta).coerceIn(16, 60)
                        maxRounds = nv
                        // 立即落盘：按已保存的接口配置存，不带上模型卡片里尚未按「保存」的草稿
                        engine.saveConfig(
                            engine.config?.baseUrl ?: baseUrl,
                            engine.config?.apiKey ?: apiKey,
                            engine.config?.model ?: model,
                            nv
                        )
                    }
                    OutlinedButton(
                        onClick = { adjustRounds(-5) },
                        enabled = maxRounds > 16,
                        shape = RoundedCornerShape(UiRadius.Small),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "减少轮数",
                            modifier = Modifier.size(22.dp),
                            tint = if (maxRounds > 16) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                    }
                    Spacer(Modifier.width(14.dp))
                    Text("$maxRounds 轮", style = MonoStyle, fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(14.dp))
                    OutlinedButton(
                        onClick = { adjustRounds(5) },
                        enabled = maxRounds < 60,
                        shape = RoundedCornerShape(UiRadius.Small),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "增加轮数",
                            modifier = Modifier.size(22.dp),
                            tint = if (maxRounds < 60) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "轮数越多复杂任务跑得越深，但耗时与 token 消耗也越大；16-60 之间可调，步进 5",
                    fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                }

                } // section 1 (会话)

                if (section == 2) {
                // 数据与备份
                SectionLabel("数据备份")
                SettingsCard {
                    Text(
                        "导出一个备份文件，换机或重装后恢复对话、记忆、人设与设置。备份含明文 API Key，请只存在自己的设备里、不要外传；设置密码后整包加密，含 Key 也可放心存。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { exportPwd = ""; showExportPwd = true },
                            shape = RoundedCornerShape(UiRadius.Small)
                        ) { Text("导出备份") }
                        OutlinedButton(
                            onClick = { confirmRestore = true },
                            shape = RoundedCornerShape(UiRadius.Small)
                        ) { Text("从备份恢复") }
                    }
                    if (backupMsg.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(backupMsg, style = MonoStyle, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }
                if (confirmRestore) {
                    AppDialog(
                        glass = true,
                        onDismissRequest = { confirmRestore = false },
                        title = { Text("从备份恢复？") },
                        text = {
                            Text(
                                "当前对话、记忆、人设与设置会被备份文件覆盖，且不可撤销。确认已选对备份文件。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        confirmButton = {
                            DialogPrimary("选择备份文件", danger = true) {
                                confirmRestore = false
                                restoreLauncher.launch("*/*")
                            }
                        },
                        dismissButton = {
                            DialogGhost("取消") { confirmRestore = false }
                        }
                    )
                }
                // 导出密码：留空直接导出，填了则整包 AES-256-GCM 加密
                if (showExportPwd) {
                    AppDialog(
                        onDismissRequest = { showExportPwd = false },
                        title = { Text("备份加密（可选）") },
                        text = {
                            Column {
                                Text(
                                    "设置密码后备份整包加密，文件丢失/外传也不会泄露对话和 Key。密码忘了就解不开了，请记牢。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = exportPwd,
                                    onValueChange = { exportPwd = it },
                                    label = { Text("密码（留空则不加密）") },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        },
                        confirmButton = {
                            DialogPrimary("继续导出") {
                                showExportPwd = false
                                val name = "言岁AI备份-" + java.text.SimpleDateFormat(
                                    "yyyyMMdd-HHmm", java.util.Locale.US
                                ).format(java.util.Date()) + ".zip"
                                exportLauncher.launch(name)
                            }
                        },
                        dismissButton = {
                            DialogGhost("取消") { showExportPwd = false; exportPwd = "" }
                        }
                    )
                }
                // 恢复加密备份：导出时设了密码，这里输入后带密码重试
                if (showRestorePwd) {
                    AppDialog(
                        onDismissRequest = { showRestorePwd = false },
                        title = { Text("该备份已加密") },
                        text = {
                            Column {
                                Text(
                                    "这个备份导出时设置了密码，输入后才能恢复。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = restorePwd,
                                    onValueChange = { restorePwd = it },
                                    label = { Text("备份密码") },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        },
                        confirmButton = {
                            DialogPrimary("恢复") {
                                showRestorePwd = false
                                pendingRestoreUri?.let { runRestore(it, restorePwd.takeIf { p -> p.isNotBlank() }) }
                                restorePwd = ""
                            }
                        },
                        dismissButton = {
                            DialogGhost("取消") { showRestorePwd = false; restorePwd = "" }
                        }
                    )
                }

                } // section 2

                if (section == 1) {
                // 对话与记忆 · 人设与记忆
                SectionLabel("人设与记忆")
                SettingsCard {
                var editPersona by remember { mutableStateOf(false) }
                var editMemory by remember { mutableStateOf(false) }
                var distilling by remember { mutableStateOf(false) }
                var distillResult by remember { mutableStateOf<Pair<String, String>?>(null) }
                var distillError by remember { mutableStateOf<String?>(null) }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val btnPad = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                    OutlinedButton(
                        onClick = { editPersona = true },
                        shape = RoundedCornerShape(UiRadius.Small),
                        contentPadding = btnPad,
                        modifier = Modifier.weight(1f)
                    ) { Text("编辑人设", fontSize = 13.sp, maxLines = 1, softWrap = false) }
                    OutlinedButton(
                        onClick = { editMemory = true },
                        shape = RoundedCornerShape(UiRadius.Small),
                        contentPadding = btnPad,
                        modifier = Modifier.weight(1f)
                    ) { Text("编辑记忆", fontSize = 13.sp, maxLines = 1, softWrap = false) }
                    OutlinedButton(
                        onClick = {
                            distilling = true; distillError = null
                            engine.distillFromHistory(
                                onDone = { m, p -> mainHandler.post { distilling = false; distillResult = m to p } },
                                onFailed = { e -> mainHandler.post { distilling = false; distillError = e } }
                            )
                        },
                        enabled = !distilling,
                        shape = RoundedCornerShape(UiRadius.Small),
                        contentPadding = btnPad,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(modifier = Modifier.height(16.dp), contentAlignment = Alignment.Center) {
                            if (distilling) {
                                CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.5.dp)
                            } else {
                                Text("从历史提炼", fontSize = 13.sp, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
                distillError?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "人设是「她」的性格与称呼（每次对话都生效）；记忆是 Agent 跨会话保存的笔记，都可以直接改；「从历史提炼」会翻最近的对话自动总结，确认后存入",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // 提炼结果确认
                distillResult?.let { (mem, per) ->
                    AppDialog(
                        onDismissRequest = { distillResult = null },
                        title = { Text("提炼结果") },
                        text = {
                            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                                Text("记忆", style = MaterialTheme.typography.titleSmall)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    mem.ifBlank { "（无）" },
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(10.dp))
                                Text("人设建议", style = MaterialTheme.typography.titleSmall)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    per.ifBlank { "（无）" },
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (engine.persona().isNotBlank() && per.isNotBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        "已有自定义人设，人设建议不会自动覆盖，可到「编辑人设」参考手填",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            DialogPrimary("存入") {
                                engine.applyDistilled(mem, per)
                                distillResult = null
                            }
                        },
                        dismissButton = {
                            DialogGhost("丢弃") { distillResult = null }
                        }
                    )
                }

                if (editPersona) {
                    PersonaMemoryDialog(
                        title = "编辑人设",
                        hint = "写「她」是谁、什么性格、怎么称呼你。示例：她叫小岁，温柔体贴，喜欢用「宝」称呼我，说话简短带点俏皮。",
                        initial = engine.persona(),
                        onDismiss = { editPersona = false },
                        onSave = { engine.savePersona(it) }
                    )
                }
                if (editMemory) {
                    PersonaMemoryDialog(
                        title = "编辑记忆",
                        hint = "Agent 跨会话记住的事（生日、喜好、约定…），一行一条，可自由增删改。",
                        initial = engine.memoryText(),
                        onDismiss = { editMemory = false },
                        onSave = { engine.saveMemory(it) }
                    )
                }
                }
                } // section 1 (人设记忆)

                if (section == 3) {
                // 系统与权限 · 后台活跃
                SectionLabel(
                    "后台活跃",
                    "白名单可防止长任务被系统冻杀（主动消息/定时任务需要）。国产 ROM（MIUI/EMUI/ColorOS 等）还需在系统设置里单独开启：自启动、后台弹出界面、锁后台。"
                )
                SettingsCard {
                val pm = ctx.getSystemService(android.content.Context.POWER_SERVICE) as android.os.PowerManager
                // 依赖 resumeTick：从系统电池设置页返回即刷新
                val whitelisted = remember(resumeTick) { pm.isIgnoringBatteryOptimizations(ctx.packageName) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (whitelisted) "● 已在电池优化白名单" else "○ 未加入电池优化白名单",
                        style = MonoStyle,
                        fontSize = 12.sp,
                        color = if (whitelisted) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(12.dp))
                    if (!whitelisted) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    ctx.startActivity(
                                        android.content.Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                                            .setData(android.net.Uri.parse("package:${ctx.packageName}"))
                                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            },
                            shape = RoundedCornerShape(UiRadius.Small)
                        ) { Text("申请白名单") }
                    }
                }
                }

                SectionLabel("命令行通道 · Shizuku（可选）", "已解锁时 Agent 可执行系统命令（每次执行都会弹窗请你确认）；未解锁时其他功能照常，安装 Shizuku（adb 启动或无线调试激活）并回到本页授权后解锁。")
                SettingsCard {
                val shizukuState = remember(shizukuTick, resumeTick) {
                    when {
                        ShizukuGate.granted() -> "ready"
                        ShizukuGate.ping() -> "ping"
                        else -> "none"
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        when (shizukuState) {
                            "ready" -> "● 已就绪 · 命令行工具已解锁"
                            "ping" -> "○ Shizuku 运行中 · 待授权"
                            else -> "○ 未安装 Shizuku"
                        },
                        style = MonoStyle,
                        fontSize = 12.sp,
                        color = if (shizukuState == "ready") MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(12.dp))
                    if (shizukuState == "ping") {
                        OutlinedButton(
                            onClick = { ShizukuGate.requestPermission(); shizukuTick++ },
                            shape = RoundedCornerShape(UiRadius.Small)
                        ) { Text("授权") }
                    }
                }
                }

                // 系统与权限 · 隐私政策（备案要求：应用内可查看）
                SectionLabel(
                    "隐私政策",
                    "本应用收集与使用数据的完整说明：无账号系统、数据仅存本机、密钥加密保存、请求直连你自配的服务商。"
                )
                SettingsCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(UiRadius.Small))
                            .clickable { openUrl(ctx, "https://yansui.moyan06.icu/privacy.html") }
                            .padding(vertical = 10.dp, horizontal = 4.dp)
                    ) {
                        Text(
                            "查看隐私政策",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            Icons.Default.OpenInNew,
                            contentDescription = "打开隐私政策",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                } // section 3 (系统与权限：电池白名单 + Shizuku)

                if (section == 5) {
                // 软件更新 · 技能更新（与应用更新归为一类）
                SectionLabel(
                    "技能更新 · love-companion",
                    "技能内容托管在 GitHub 仓库：点「检查更新」拉取最新版替换本地文件，立即生效、无需重装 App。GitHub 不通时自动切换镜像源。"
                )
                SettingsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        when (skillUpdState) {
                            "checking" -> "○ 正在检查更新…"
                            "available" -> "● 发现新版本：$skillUpdMsg"
                            "applying" -> "○ 正在更新…"
                            "done" -> "● 已更新到 $skillUpdMsg"
                            "latest" -> "● 已是最新（$skillUpdMsg）"
                            "error" -> "× 更新失败：$skillUpdMsg"
                            else -> "● 当前版本：" + if (skillUpdMsg == "builtin") "APK 内置版" else skillUpdMsg
                        },
                        style = MonoStyle,
                        fontSize = 12.sp,
                        color = if (skillUpdState in listOf("available", "done", "latest"))
                            MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(12.dp))
                    if (skillUpdState in listOf("idle", "done", "latest", "error")) {
                        OutlinedButton(
                            onClick = {
                                skillUpdState = "checking"
                                Thread {
                                    try {
                                        val st = SkillUpdater.check(engine.skillUpdateDir)
                                        if (st.hasUpdate) {
                                            skillUpdMsg = "${st.local} → ${st.remote}"
                                            skillUpdState = "available"
                                        } else {
                                            skillUpdMsg = st.local
                                            skillUpdState = "latest"
                                        }
                                    } catch (e: Exception) {
                                        skillUpdMsg = e.message ?: "网络不可用"
                                        skillUpdState = "error"
                                    }
                                }.start()
                            },
                            shape = RoundedCornerShape(UiRadius.Small)
                        ) { Text("检查更新") }
                    }
                    if (skillUpdState == "available") {
                        OutlinedButton(
                            onClick = {
                                skillUpdState = "applying"
                                Thread {
                                    try {
                                        val v = SkillUpdater.apply(engine.skillUpdateDir)
                                        engine.refreshSkills()
                                        skillUpdMsg = v
                                        skillUpdState = "done"
                                    } catch (e: Exception) {
                                        skillUpdMsg = e.message ?: "更新失败"
                                        skillUpdState = "error"
                                    }
                                }.start()
                            },
                            shape = RoundedCornerShape(UiRadius.Small)
                        ) { Text("立即更新") }
                    }
                }
                }
                } // section 5 · 技能更新

                if (section == 4) {
                // 自动化 · 每周回顾 / 定时任务
                SectionLabel("每周回顾", "开启后每周日晚自动汇总本周对话，生成一段回顾通知你，并自动保存存档。需要电池白名单配合。")
                SettingsCard {
                var recapOn by remember { mutableStateOf(WeeklyRecapStore.enabled(ctx)) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (recapOn) "● 已开启 · 每周日 20:00" else "○ 未开启",
                        style = MonoStyle,
                        color = if (recapOn) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = recapOn, onCheckedChange = {
                        WeeklyRecapStore.setEnabled(ctx, it)
                        recapOn = it
                    })
                }
                }

                SectionLabel("主动任务（定时）", "到点后 Agent 在后台自动执行任务，结果通过通知告诉你（如：晚安问候 / 早报 / 提醒）。需要电池白名单配合。")
                SettingsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (notifGranted) "● 任务通知已开启" else "○ 未开启任务通知",
                        style = MonoStyle,
                        fontSize = 12.sp,
                        color = if (notifGranted) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    if (!notifGranted && android.os.Build.VERSION.SDK_INT >= 33) {
                        OutlinedButton(
                            onClick = { notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS) },
                            shape = RoundedCornerShape(UiRadius.Small)
                        ) { Text("开启通知") }
                    }
                }
                Spacer(Modifier.height(8.dp))
                tasks.forEach { task ->
                    Surface(
                        shape = RoundedCornerShape(UiRadius.Medium),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                task.time, style = MonoStyle, fontSize = 13.sp,
                                color = if (task.enabled) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    task.prompt,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    color = if (task.enabled) MaterialTheme.colorScheme.onSurface
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                // 上次执行状态（P1）：成功/失败 + 时间 + 错误原因
                                val statusLine = when (task.lastStatus) {
                                    "success" -> "${task.lastRunAt ?: ""} 运行成功"
                                    "fail" -> "${task.lastRunAt ?: ""} 运行失败${task.lastError?.let { "：$it" } ?: ""}"
                                    else -> null
                                }
                                if (statusLine != null) {
                                    Text(
                                        statusLine, style = MonoStyle, fontSize = 11.sp, maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                        color = if (task.lastStatus == "fail") MaterialTheme.colorScheme.error
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    task.lastResult?.let {
                                        Text(
                                            "上次：$it", style = MonoStyle, fontSize = 12.sp, maxLines = 1,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Text(
                                if (task.repeat) "每日" else "单次",
                                style = MonoStyle, fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Switch(
                                checked = task.enabled,
                                onCheckedChange = { on ->
                                    CronStore.setEnabled(ctx, task.id, on)
                                    if (on) {
                                        val fresh = CronStore.all(ctx).firstOrNull { it.id == task.id }
                                        if (fresh != null) CronScheduler.scheduleNext(ctx, fresh)
                                    } else CronScheduler.cancel(ctx, task.id)
                                    tasks = CronStore.all(ctx)
                                },
                                modifier = Modifier.size(40.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clickable { editTask = task },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "编辑任务", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clickable {
                                        CronStore.remove(ctx, task.id)
                                        CronScheduler.cancel(ctx, task.id)
                                        tasks = CronStore.all(ctx)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "删除任务", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = { showAddTask = true },
                    shape = RoundedCornerShape(UiRadius.Small),
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("添加主动任务")
                }
                }

                } // section 4 (自动化：每周回顾 + 定时任务)

                if (section == 5) {
                // 软件更新 · 应用更新（低频操作沉底）
                SectionLabel("应用更新", "更新源为 GitHub Releases（不通时自动切换镜像）。下载由系统下载器接管，完成后在本页或弹窗点「立即安装」；首次安装需在系统设置里允许本应用「安装未知应用」。")
                SettingsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        when (appUpdState) {
                            "checking" -> "○ 正在检查更新…"
                            "latest" -> "● 已是最新版本（v$currentVer）"
                            "available" -> "● 发现新版本 v${appRelease?.version}"
                            "downloading" -> "○ 下载中 $appDlProgress%"
                            "ready" -> "● 更新包就绪，待安装"
                            "error" -> "× $appUpdMsg"
                            else -> "● 当前版本 v$currentVer"
                        },
                        style = MonoStyle,
                        fontSize = 12.sp,
                        color = when {
                            appUpdState in listOf("latest", "available", "ready") -> MaterialTheme.colorScheme.primary
                            appUpdState == "error" -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.weight(1f)
                    )
                    if (appUpdState in listOf("idle", "latest", "error")) {
                        OutlinedButton(onClick = { checkAppUpdate() }, shape = RoundedCornerShape(UiRadius.Small)) {
                            Text("检查更新")
                        }
                    }
                    if (appUpdState == "available") {
                        OutlinedButton(onClick = { showAppUpd = true }, shape = RoundedCornerShape(UiRadius.Small)) {
                            Text("查看详情")
                        }
                    }
                    if (appUpdState == "ready") {
                        OutlinedButton(
                            onClick = {
                                appApkFile?.let {
                                    AppUpdater.install(ctx, it)
                                    if (appDlId > 0) AppUpdater.afterInstallLaunched(ctx, appDlId)
                                }
                            },
                            shape = RoundedCornerShape(UiRadius.Small)
                        ) { Text("立即安装") }
                    }
                }
                }
                } // section 5 · 应用更新
            }
            } // else
        }
        } // AnimatedContent

        // 删除自定义供应商确认（放在 LazyColumn 外，避免随列表滚动）
        confirmDelCustom?.let { url ->
            AppDialog(
                glass = true,
                onDismissRequest = { confirmDelCustom = null },
                title = { Text("删除自定义供应商") },
                text = {
                    Text(
                        "将移除「${providerKeyOf(url)}」这个供应商片，并删除它保存的 API Key。当前若正在使用该地址，需重新配置。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                confirmButton = {
                    DialogPrimary("删除", danger = true) {
                        engine.removeCustomProvider(url)
                        // 若正删掉的是当前使用地址，回到默认 DeepSeek
                        if (baseUrl.trimEnd('/') == url.trimEnd('/')) {
                            baseUrl = "https://api.deepseek.com/v1"; model = "deepseek-chat"; apiKey = ""
                        }
                        customTick++
                        savedTip = false
                        confirmDelCustom = null
                    }
                },
                dismissButton = {
                    DialogGhost("取消") { confirmDelCustom = null }
                }
            )
        }
    }

    // 添加主动任务对话框
    if (showAddTask) {
        var taskPrompt by remember { mutableStateOf("") }
        var taskTime by remember { mutableStateOf("08:00") }
        var taskRepeat by remember { mutableStateOf(true) }
        var taskError by remember { mutableStateOf<String?>(null) }
        AppDialog(
            onDismissRequest = { showAddTask = false },
            title = { Text("添加主动任务") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = taskPrompt, onValueChange = { taskPrompt = it },
                        label = { Text("任务描述（发给 Agent）") },
                        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(UiRadius.Medium)
                    )
                    OutlinedTextField(
                        value = taskTime, onValueChange = { taskTime = it },
                        label = { Text("触发时间（HH:mm，24 小时制）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(UiRadius.Medium)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("每天重复", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.width(12.dp))
                        Switch(checked = taskRepeat, onCheckedChange = { taskRepeat = it })
                    }
                    taskError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                DialogPrimary("添加") {
                        if (taskPrompt.isBlank()) taskError = "任务描述不能为空"
                        else if (!Regex("^([01]?\\d|2[0-3]):[0-5]\\d$").matches(taskTime.trim())) taskError = "时间格式不对，例：08:00"
                        else {
                            val task = CronStore.add(ctx, taskPrompt, taskTime, taskRepeat)
                            CronScheduler.scheduleNext(ctx, task)
                            tasks = CronStore.all(ctx)
                            showAddTask = false
                        }
                    }
            },
            dismissButton = { DialogGhost("取消") { showAddTask = false } }
        )
    }

    // 编辑主动任务对话框（V3）：预填原值，保存后重排闹钟
    editTask?.let { et ->
        var taskPrompt by remember(et.id) { mutableStateOf(et.prompt) }
        var taskTime by remember(et.id) { mutableStateOf(et.time) }
        var taskRepeat by remember(et.id) { mutableStateOf(et.repeat) }
        var taskError by remember(et.id) { mutableStateOf<String?>(null) }
        AppDialog(
            onDismissRequest = { editTask = null },
            title = { Text("编辑主动任务") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = taskPrompt, onValueChange = { taskPrompt = it },
                        label = { Text("任务描述（发给 Agent）") },
                        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(UiRadius.Medium)
                    )
                    OutlinedTextField(
                        value = taskTime, onValueChange = { taskTime = it },
                        label = { Text("触发时间（HH:mm，24 小时制）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(UiRadius.Medium)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("每天重复", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.width(12.dp))
                        Switch(checked = taskRepeat, onCheckedChange = { taskRepeat = it })
                    }
                    taskError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                DialogPrimary("保存") {
                        if (taskPrompt.isBlank()) taskError = "任务描述不能为空"
                        else if (!Regex("^([01]?\\d|2[0-3]):[0-5]\\d$").matches(taskTime.trim())) taskError = "时间格式不对，例：08:00"
                        else {
                            CronScheduler.cancel(ctx, et.id) // 时间可能变了：先取消旧闹钟再重排
                            val updated = et.copy(prompt = taskPrompt.trim(), time = taskTime.trim(), repeat = taskRepeat)
                            CronStore.update(ctx, updated)
                            CronScheduler.scheduleNext(ctx, updated)
                            tasks = CronStore.all(ctx)
                            editTask = null
                        }
                    }
            },
            dismissButton = { DialogGhost("取消") { editTask = null } }
        )
    }

    // API 开通教程（与引导页「先建一个」共用同一份指引）
    if (showGuide) {
        ApiGuideDialog(onDismiss = { showGuide = false })
    }

    // 关于面板：设置主页应用介绍卡入口
    if (showAbout) {
        AppDialog(
            onDismissRequest = { showAbout = false },
            title = { Text("关于言岁AI") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "言赴岁安 · 让AI常伴",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "把大模型装进口袋：多供应商 API、多模态看图、技能扩展与本地备份，手机零负担。",
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 20.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(2.dp))
                    // 信息键值行：标签弱化 + 值 mono，替代原来一坨散落的句子
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "版本",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(56.dp)
                        )
                        Text("v$currentVer", style = MonoStyle, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(UiRadius.Small))
                            .clickable { openUrl(ctx, "https://yansui.moyan06.icu") }
                            .padding(vertical = 2.dp)
                    ) {
                        Text(
                            "官网",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(56.dp)
                        )
                        Text("yansui.moyan06.icu", style = MonoStyle, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Default.OpenInNew, contentDescription = "打开官网", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
                    }
                    // 隐私政策（App 备案要求：应用内显著位置可查看）
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(UiRadius.Small))
                            .clickable { openUrl(ctx, "https://yansui.moyan06.icu/privacy.html") }
                            .padding(vertical = 2.dp)
                    ) {
                        Text(
                            "隐私政策",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(56.dp)
                        )
                        Text("查看", style = MonoStyle, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Default.OpenInNew, contentDescription = "查看隐私政策", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "© 2026 言岁AI",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            },
            confirmButton = {
                DialogPrimary("知道了") { showAbout = false }
            }
        )
    }

    // 应用更新弹窗：版本说明 + 下载进度 + 安装入口
    if (showAppUpd && appUpdState in listOf("available", "downloading", "ready")) {
        appRelease?.let { rel ->
            AppDialog(
                onDismissRequest = { if (appUpdState != "downloading") showAppUpd = false },
                title = { Text("发现新版本 v${rel.version}") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "当前版本 v$currentVer",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (rel.notes.isNotBlank()) {
                            Text(
                                rel.notes,
                                style = MaterialTheme.typography.bodySmall,
                                lineHeight = 19.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (appUpdState == "downloading") {
                            LinearProgressIndicator(progress = { appDlProgress / 100f })
                            Text(
                                "已下载 $appDlProgress%",
                                style = MonoStyle,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                confirmButton = {
                    when (appUpdState) {
                        "available" -> DialogPrimary("下载更新") {
                            appDlSrcIdx = 0
                            appDlId = AppUpdater.enqueueDownload(ctx, rel, 0)
                            appDlProgress = 0
                            appUpdMsg = ""
                            appUpdState = "downloading"
                        }
                        "downloading" -> DialogPrimary("下载中…", enabled = false) {}
                        "ready" -> DialogPrimary("立即安装") {
                            appApkFile?.let {
                                AppUpdater.install(ctx, it)
                                if (appDlId > 0) AppUpdater.afterInstallLaunched(ctx, appDlId)
                            }
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        if (appUpdState == "downloading") {
                            runCatching {
                                (ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).remove(appDlId)
                            }
                            appUpdState = "available"
                        } else showAppUpd = false
                    }) { Text(if (appUpdState == "downloading") "取消下载" else "以后再说") }
                }
            )
        }
    }
}
