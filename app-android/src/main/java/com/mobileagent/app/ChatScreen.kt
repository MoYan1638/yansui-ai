package com.mobileagent.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.util.Base64
import com.mobileagent.core.WebReader
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.isRenderEffectSupported
import com.kyant.shapes.Capsule
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 会话流条目：用户气泡 / Agent 气泡 / 工具执行卡片（原型三态）/ meta 行 */
private sealed interface ChatItem {
    /** 用户气泡；imageFiles=已发图缩略图文件路径（落盘持久，重启后仍显示）；files=随消息发出的附件文件名（内容不落盘） */
    data class User(val text: String, val quote: String? = null, val imageFiles: List<String> = emptyList(), val files: List<String> = emptyList()) : ChatItem
    data class Agent(val text: String, val stopIcon: Boolean = false) : ChatItem // stopIcon=「已停止生成」系统状态行，显示 Stop 矢量图标
    data class Meta(val rounds: Int, val maxRounds: Int, val tokens: Int, val skills: Int) : ChatItem
    /** 会话分隔：新话题开始处（旧记录保留在上方） */
    data class Divider(val label: String) : ChatItem
    data class Tool(
        val id: Int,
        val name: String,
        val args: String,
        val running: Boolean,
        val ok: Boolean,
        val result: String,
        val pending: Boolean = false // 待确认态（敏感操作，用户弹窗决定中）
    ) : ChatItem
}

// ---------- 多模态发图：解码缩放 + 压缩为 JPEG base64（OpenAI 兼容多模态协议） ----------

/** 待发送的一张图：原 Uri + 异步解码出的缩略图；failed=三层解码都失败（UI 标“解码失败”） */
private data class PendingImage(val uri: Uri, val thumb: Bitmap? = null, val failed: Boolean = false)

/** 待发送文本附件：选中即读入内存（≤200KB 文本类文件），随下一条消息发出 */
private data class PendingFile(val name: String, val content: String)

/** 单次最多带几张图，避免一次选满相册把请求撑爆 */
private const val MAX_PENDING_IMAGES = 9

/** 解码图片并缩到 maxDim 以内；三层兜底：BitmapFactory → ImageDecoder（HEIF/特殊格式）→ MediaStore 缩略图（云图占位）；全败返回 null */
private fun decodeScaledBitmap(ctx: Context, uri: Uri, maxDim: Int): Bitmap? {
    // ① BitmapFactory：本地常规图最快路径
    runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth > 0 && bounds.outHeight > 0) {
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxDim) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            if (bmp != null) {
                val longest = maxOf(bmp.width, bmp.height)
                if (longest <= maxDim) return bmp
                val scale = maxDim.toFloat() / longest
                return Bitmap.createScaledBitmap(
                    bmp, (bmp.width * scale).toInt().coerceAtLeast(1), (bmp.height * scale).toInt().coerceAtLeast(1), true
                )
            }
        }
    }
    // ② ImageDecoder：HEIF/宽色域等特殊格式；软件位图避免 HARDWARE 位图无法压 JPEG
    runCatching {
        if (android.os.Build.VERSION.SDK_INT >= 28) {
            val src = ImageDecoder.createSource(ctx.contentResolver, uri)
            return ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val longest = maxOf(info.size.width, info.size.height)
                if (longest > maxDim) {
                    val scale = maxDim.toFloat() / longest
                    decoder.setTargetSize(
                        (info.size.width * scale).toInt().coerceAtLeast(1),
                        (info.size.height * scale).toInt().coerceAtLeast(1)
                    )
                }
            }
        }
    }
    // ③ MediaStore 缩略图：云相册占位图（本地无原图但媒体库有小图也能出）
    runCatching {
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            return ctx.contentResolver.loadThumbnail(uri, android.util.Size(maxDim, maxDim), null)
        }
    }
    return null
}

/** 图片 → JPEG base64（发送用，最长边 1280px / 质量 80，控制 token 与体积） */
private fun imageToBase64(ctx: Context, uri: Uri): String? = runCatching {
    val bmp = decodeScaledBitmap(ctx, uri, 1280) ?: return null
    val out = java.io.ByteArrayOutputStream()
    bmp.compress(Bitmap.CompressFormat.JPEG, 80, out)
    Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}.getOrNull()

/** 已发图缩略图落盘目录（会话流里存路径，重启后历史气泡仍能显示） */
private fun thumbDir(ctx: Context): java.io.File =
    java.io.File(ctx.filesDir, "img_cache").apply { mkdirs() }

/** 缩略图写文件（JPEG q72，320px 约 20~40KB）；超过 300 张自动清最旧的 100 张 */
/** 通用图片落盘：prefix 区分缩略图(t)与高清预览图(f)，供全屏预览按命名约定反查 */
private fun writeImageFile(ctx: Context, bmp: Bitmap, turnId: Long, index: Int, prefix: String, quality: Int): String? = runCatching {
    val f = java.io.File(thumbDir(ctx), "${prefix}${turnId}_$index.jpg")
    f.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, quality, it) }
    thumbDir(ctx).listFiles()?.sortedBy { it.name }?.takeIf { it.size > 300 }?.take(100)?.forEach { it.delete() }
    f.absolutePath
}.getOrNull()

private fun writeThumbFile(ctx: Context, bmp: Bitmap, turnId: Long, index: Int) =
    writeImageFile(ctx, bmp, turnId, index, "t", 72)

/** 高清预览图：全屏查看用，写入失败不影响发送 */
private fun writeFullFile(ctx: Context, bmp: Bitmap, turnId: Long, index: Int) =
    writeImageFile(ctx, bmp, turnId, index, "f", 88)

/** 由缩略图路径反查同轮次的高清预览图；不存在（旧消息/写入失败）则回退缩略图 */
private fun fullPreviewPath(thumbPath: String): String = runCatching {
    val f = java.io.File(thumbPath)
    val full = java.io.File(f.parent, f.name.replaceFirst("t", "f"))
    if (full.exists()) full.absolutePath else thumbPath
}.getOrDefault(thumbPath)

/** 跳到列表真正尽头：scrollToItem 只把目标条目顶边对齐视口顶，末条比屏高时还得续滚完剩余内容 */
private suspend fun LazyListState.snapToChatEnd(lastIndex: Int) {
    scrollToItem(lastIndex)
    var guard = 0
    while (canScrollForward && guard++ < 30) {
        scrollBy(layoutInfo.viewportEndOffset.coerceAtLeast(600).toFloat())
    }
}

// ---------- 长按菜单（参照豆包形态：贴气泡浮出的卡片＝图标快捷行 + 竖排列表，危险项红字垫底） ----------

/** 让菜单贴住气泡：优先浮在上方，空间不足翻到下方；用户气泡右对齐、AI 气泡左对齐 */
private class BubbleMenuPosition(private val alignEnd: Boolean) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val gap = 8
        var y = anchorBounds.top - popupContentSize.height - gap
        if (y < gap) y = anchorBounds.bottom + gap
        if (y + popupContentSize.height > windowSize.height - gap) {
            y = (windowSize.height - popupContentSize.height - gap).coerceAtLeast(gap)
        }
        val x = (if (alignEnd) anchorBounds.right - popupContentSize.width else anchorBounds.left)
            .coerceIn(gap, (windowSize.width - popupContentSize.width - gap).coerceAtLeast(gap))
        return IntOffset(x, y)
    }
}

@Composable
private fun QuickAction(icon: ImageVector, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(UiRadius.Small))
            .clickable(onClick = onClick)
            .padding(vertical = UiSpacing.S),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(3.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MenuRow(icon: ImageVector, label: String, danger: Boolean = false, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = UiSpacing.L, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(UiSpacing.S))
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun MenuDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    )
}

// ---------- 动效 ----------

/** 新条目入场：淡入 + 上滑（只用于本轮新增，恢复的历史记录不重放） */
@Composable
private fun Enter(animated: Boolean, content: @Composable () -> Unit) {
    if (!animated) {
        content()
        return
    }
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        t.animateTo(1f, tween(MotionDur.STD, easing = AppEasing))
    }
    Box(
        modifier = Modifier.graphicsLayer {
            alpha = t.value
            translationY = (1f - t.value) * 28f
        }
    ) { content() }
}

/** 思考中：三个圆点依次呼吸 */
@Composable
private fun ThinkingDots() {
    val transition = rememberInfiniteTransition(label = "thinking")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing)),
        label = "phase"
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        repeat(3) { i ->
            val d = ((phase - i) % 3 + 3) % 3
            val lit = if (d < 1f) 1f - d else 0f
            Box(
                modifier = Modifier
                    .padding(horizontal = 2.5.dp)
                    .size(6.dp)
                    .graphicsLayer { alpha = 0.22f + 0.78f * lit }
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
            )
        }
        Spacer(Modifier.width(7.dp))
    }
}

// ---------- 气泡（原型：AI 描边左尖角 / 用户 accent 底右尖角；长按浮出操作菜单） ----------

/** 历史搜索命中片段：query 出现处用主色底高亮（大小写不敏感，与 searchSessions 匹配口径一致） */
@Composable
private fun HighlightSnippet(
    text: String,
    query: String,
    style: androidx.compose.ui.text.TextStyle,
    baseColor: Color,
) {
    val q = query.trim()
    val hi = MaterialTheme.colorScheme.primary.copy(alpha = 0.32f)
    val styled = remember(text, q, hi) {
        buildAnnotatedString {
            if (q.isEmpty()) { append(text); return@buildAnnotatedString }
            val lower = text.lowercase()
            val ql = q.lowercase()
            var i = 0
            while (i < text.length) {
                val hit = lower.indexOf(ql, i)
                if (hit < 0) { append(text.substring(i)); break }
                if (hit > i) append(text.substring(i, hit))
                withStyle(SpanStyle(background = hi)) { append(text.substring(hit, hit + q.length)) }
                i = hit + q.length
            }
        }
    }
    Text(styled, style = style, color = baseColor)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Bubble(
    text: String,
    isUser: Boolean,
    quote: String? = null,
    thumbs: List<String> = emptyList(),
    files: List<String> = emptyList(),
    onThumbTap: (String) -> Unit = {},
    markdown: Boolean = false,
    menuOpen: Boolean = false,
    onLongPress: () -> Unit = {},
    onDismissMenu: () -> Unit = {},
    menu: @Composable () -> Unit = {},
) {
    val menuPosition = remember(isUser) { BubbleMenuPosition(alignEnd = isUser) }
    val haptics = LocalHapticFeedback.current
    // 气泡宽度按屏宽比例（不再写死 320dp）：大屏小屏都舒展，仍留边距不顶满
    val maxBubbleWidth = LocalConfiguration.current.screenWidthDp.dp * 0.82f
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        // 玻璃拟态气泡：AI 白玻璃，用户强调色玻璃；无投影（白底 shadow 渗灰线），分层靠材质
        Box(
            modifier = Modifier
                .widthIn(max = maxBubbleWidth)
                .glassPanel(
                    RoundedCornerShape(
                        topStart = if (isUser) 18.dp else 6.dp,
                        topEnd = if (isUser) 6.dp else 18.dp,
                        bottomStart = 18.dp,
                        bottomEnd = 18.dp
                    ),
                    tint = if (isUser) MaterialTheme.colorScheme.primary else null
                )
                .combinedClickable(
                    onClick = { onDismissMenu() },
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongPress()
                    }
                )
        ) {
            Column {
                // 引用上文（追问时挂的引用）：左侧竖条 + 灰色小字，最多两行
                if (!quote.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                                RoundedCornerShape(UiRadius.Small)
                            )
                            .padding(UiSpacing.S),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(14.dp)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
                        )
                        Spacer(Modifier.width(UiSpacing.S))
                        Text(
                            quote,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                }
                // 已发图缩略图行：引用条之下、文字之上
                if (thumbs.isNotEmpty()) {
                    Row(
                        modifier = Modifier.padding(start = 15.dp, end = 15.dp, top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        thumbs.take(4).forEach { SentThumb(it, onClick = { onThumbTap(it) }) }
                    }
                }
                // 已发附件：文件名胶囊，点击无效仅展示（内容已随消息入上下文）
                if (files.isNotEmpty()) {
                    Row(
                        modifier = Modifier.padding(start = UiSpacing.M, end = UiSpacing.M, top = if (thumbs.isNotEmpty()) 6.dp else 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        files.take(3).forEach { fn ->
                            Surface(
                                shape = RoundedCornerShape(UiRadius.Small),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .widthIn(max = 180.dp)
                                        .padding(horizontal = UiSpacing.S, vertical = UiSpacing.XS),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Description,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        fn,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                if (markdown) {
                    // AI 回复：轻量 Markdown 可视化（加粗/标题/列表/代码块/分割线等）
                    MarkdownText(
                        text,
                        modifier = Modifier.padding(
                            horizontal = UiSpacing.M,
                            vertical = if (thumbs.isNotEmpty()) 8.dp else 12.dp
                        )
                    )
                } else {
                    Text(
                        text,
                        modifier = Modifier.padding(
                            horizontal = UiSpacing.M,
                            vertical = if (thumbs.isNotEmpty()) 8.dp else 12.dp
                        ),
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 23.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
        if (menuOpen) {
            Popup(popupPositionProvider = menuPosition, onDismissRequest = onDismissMenu) {
                // 浮层入场：淡入 + 从气泡方向缩放弹出
                val t = remember { Animatable(0f) }
                LaunchedEffect(Unit) {
                    t.animateTo(1f, tween(MotionDur.QUICK, easing = AppEasing))
                }
                Surface(
                    shape = RoundedCornerShape(UiRadius.Medium),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .width(210.dp)
                        .graphicsLayer {
                            alpha = t.value
                            val s = 0.9f + 0.1f * t.value
                            scaleX = s
                            scaleY = s
                            transformOrigin = TransformOrigin(0.5f, 0.5f)
                        }
                ) {
                    Column(modifier = Modifier.padding(vertical = 6.dp)) { menu() }
                }
            }
        }
    }
}

/** 已发图缩略图：从落盘文件异步解码（文件被系统清了就显示占位块，不炸） */
@Composable
private fun SentThumb(path: String, size: Dp = 84.dp, onClick: () -> Unit = {}) {
    var bmp by remember(path) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(path) {
        bmp = withContext(Dispatchers.IO) { runCatching { BitmapFactory.decodeFile(path) }.getOrNull() }
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(UiRadius.Small))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            // 点击全屏预览（长按穿透给气泡菜单，不吃掉 long-press）
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        bmp?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = "已发送图片",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

// ---------- 已发图片全屏预览（黑底沉浸 + 双指缩放/拖动，点按关闭） ----------

@Composable
private fun ImagePreviewDialog(path: String, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        var bmp by remember(path) { mutableStateOf<Bitmap?>(null) }
        // 优先加载同轮次的高清预览图（f 前缀），旧消息/未生成时回退缩略图
        val loadPath = remember(path) { fullPreviewPath(path) }
        LaunchedEffect(loadPath) {
            bmp = withContext(Dispatchers.IO) { runCatching { BitmapFactory.decodeFile(loadPath) }.getOrNull() }
            // 点开时高清版可能还在后台落盘：先显缩略图，稍后重查一次，有就无缝换高清
            if (loadPath == path) {
                delay(1200)
                val fp = fullPreviewPath(path)
                if (fp != path) {
                    val hi = withContext(Dispatchers.IO) { runCatching { BitmapFactory.decodeFile(fp) }.getOrNull() }
                    if (hi != null) bmp = hi
                }
            }
        }
        // 入场淡入
        val enter = remember { Animatable(0f) }
        LaunchedEffect(Unit) { enter.animateTo(1f, tween(MotionDur.STD, easing = AppEasing)) }
        var scale by remember(path) { mutableStateOf(1f) }
        var offset by remember(path) { mutableStateOf(Offset.Zero) }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f * enter.value))
                // 双指缩放 + 单指拖动（放大后）；点按关闭交给 clickable
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 5f)
                        offset = if (scale > 1f) offset + pan else Offset.Zero
                        if (scale <= 1f) offset = Offset.Zero
                    }
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            bmp?.let {
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = "图片预览",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = enter.value
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        }
                )
            } ?: CircularProgressIndicator(color = Color.White.copy(alpha = 0.6f))
        }
    }
}

// ---------- 轻量 Markdown 渲染（AI 回复：标题/加粗/斜体/行内码/代码块/列表/引用/分割线） ----------

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class ListItem(val marker: String, val text: String) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class Code(val code: String, val lang: String) : MdBlock
    /** 轻量表格：表头 + 数据行（列宽均分，不做列对齐测量） */
    data class Table(val header: List<String>, val rows: List<List<String>>) : MdBlock
    object Hr : MdBlock
}

/** 块级解析：不追求全量 spec，覆盖模型回复常见的 90% 场景，解析失败原文展示不炸 */
private fun parseMarkdown(src: String): List<MdBlock> = runCatching {
    val blocks = mutableListOf<MdBlock>()
    val lines = src.replace("\r\n", "\n").split('\n')
    val para = StringBuilder()
    fun flushPara() {
        val t = para.toString().trim()
        if (t.isNotEmpty()) blocks.add(MdBlock.Paragraph(t))
        para.clear()
    }
    val headingRe = Regex("^(#{1,4})\\s+(.*)")
    val listRe = Regex("^(?:[-*•]\\s+|\\d{1,3}[.、)]\\s+)(.*)")
    val orderRe = Regex("^\\d{1,3}[.、)]")
    val quoteRe = Regex("^>\\s?(.*)")
    var i = 0
    while (i < lines.size) {
        val trimmed = lines[i].trim()
        when {
            trimmed.startsWith("```") -> {
                flushPara()
                val lang = trimmed.removePrefix("```").trim().take(24)
                i++
                val code = StringBuilder()
                while (i < lines.size && !lines[i].trim().endsWith("```")) {
                    code.appendLine(lines[i]); i++
                }
                if (i < lines.size) i++ // 吃掉收尾 ```
                blocks.add(MdBlock.Code(code.toString().trimEnd(), lang))
            }
            headingRe.matches(trimmed) -> {
                flushPara()
                val m = headingRe.find(trimmed)!!
                blocks.add(MdBlock.Heading(m.groupValues[1].length, m.groupValues[2].trim()))
                i++
            }
            trimmed.length >= 3 && (trimmed.all { it == '-' } || trimmed.all { it == '*' } || trimmed.all { it == '_' }) -> {
                flushPara()
                blocks.add(MdBlock.Hr)
                i++
            }
            quoteRe.matches(trimmed) -> {
                flushPara()
                val q = StringBuilder(quoteRe.find(trimmed)!!.groupValues[1])
                i++
                while (i < lines.size && quoteRe.matches(lines[i].trim())) {
                    q.append('\n').append(quoteRe.find(lines[i].trim())!!.groupValues[1]); i++
                }
                blocks.add(MdBlock.Quote(q.toString()))
            }
            trimmed.startsWith("|") && trimmed.endsWith("|") && trimmed.count { it == '|' } >= 2 -> {
                // 表格：首行表头，第二行 |---|---| 分隔线，后续数据行；不像表格的竖线行落回段落
                val sepRe = Regex("^\\|?[\\s:|-]*\\|?$")
                val next = lines.getOrNull(i + 1)?.trim() ?: ""
                if (next.contains('-') && sepRe.matches(next)) {
                    flushPara()
                    fun cells(line: String) = line.trim().trim('|').split('|').map { it.trim() }
                    val header = cells(trimmed)
                    i += 2
                    val rows = mutableListOf<List<String>>()
                    while (i < lines.size) {
                        val l = lines[i].trim()
                        if (!l.startsWith("|")) break
                        rows.add(cells(l)); i++
                    }
                    blocks.add(MdBlock.Table(header, rows))
                } else {
                    if (para.isNotEmpty()) para.append('\n')
                    para.append(trimmed)
                    i++
                }
            }
            listRe.matches(trimmed) -> {
                flushPara()
                val marker = if (orderRe.containsMatchIn(trimmed)) orderRe.find(trimmed)!!.value else "•"
                blocks.add(MdBlock.ListItem(marker, listRe.find(trimmed)!!.groupValues[1]))
                i++
            }
            trimmed.isEmpty() -> { flushPara(); i++ }
            else -> {
                if (para.isNotEmpty()) para.append('\n')
                para.append(trimmed)
                i++
            }
        }
    }
    flushPara()
    blocks
}.getOrDefault(listOf(MdBlock.Paragraph(src)))

/** 行内渲染：**加粗** / *斜体* / `行内码`；未闭合的符号原样保留 */
private fun inlineMarkdown(s: String, codeBg: Color, codeFg: Color): AnnotatedString {
    val b = AnnotatedString.Builder()
    var i = 0
    while (i < s.length) {
        when {
            s.startsWith("**", i) -> {
                val end = s.indexOf("**", i + 2)
                if (end > i + 2) {
                    b.pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                    b.append(s.substring(i + 2, end))
                    b.pop()
                    i = end + 2
                } else { b.append("**"); i += 2 }
            }
            s[i] == '`' -> {
                val end = s.indexOf('`', i + 1)
                if (end > i + 1) {
                    b.pushStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = codeBg, color = codeFg))
                    b.append(s.substring(i + 1, end))
                    b.pop()
                    i = end + 1
                } else { b.append('`'); i++ }
            }
            s[i] == '*' -> {
                val end = s.indexOf('*', i + 1)
                if (end > i + 1 && s.substring(i + 1, end).none { it == ' ' }) {
                    b.pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    b.append(s.substring(i + 1, end))
                    b.pop()
                    i = end + 1
                } else { b.append('*'); i++ }
            }
            else -> { b.append(s[i]); i++ }
        }
    }
    return b.toAnnotatedString()
}

@Composable
private fun MarkdownText(text: String, modifier: Modifier = Modifier) {
    val blocks = remember(text) { parseMarkdown(text) }
    val codeBg = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val codeFg = MaterialTheme.colorScheme.onSurface
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        blocks.forEach { b ->
            when (b) {
                is MdBlock.Heading -> Text(
                    inlineMarkdown(b.text, codeBg, codeFg),
                    style = when (b.level) {
                        1 -> MaterialTheme.typography.titleLarge
                        2 -> MaterialTheme.typography.titleMedium
                        else -> MaterialTheme.typography.titleSmall
                    }.copy(lineHeight = 26.sp),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                is MdBlock.Paragraph -> Text(
                    inlineMarkdown(b.text, codeBg, codeFg),
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 23.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )
                is MdBlock.ListItem -> Row {
                    Text(
                        b.marker + " ",
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 23.sp),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        inlineMarkdown(b.text, codeBg, codeFg),
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 23.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                is MdBlock.Quote -> Surface(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                    shape = RoundedCornerShape(UiRadius.Small)
                ) {
                    Text(
                        inlineMarkdown(b.text, codeBg, codeFg),
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                is MdBlock.Code -> {
                    // 代码块：语言标签 + 一键复制；代码区横向滚动不折行
                    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
                    var copied by remember(b.code) { mutableStateOf(false) }
                    LaunchedEffect(copied) {
                        if (copied) { kotlinx.coroutines.delay(1500); copied = false }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(UiRadius.Small))
                            .background(codeBg)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 4.dp, top = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                b.lang.ifBlank { "代码" },
                                style = MonoStyle,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                if (copied) "✓ 已复制" else "复制",
                                fontSize = 11.sp,
                                style = MonoStyle,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        clipboard.setText(AnnotatedString(b.code))
                                        copied = true
                                    }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                        Text(
                            b.code,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.5.sp,
                            lineHeight = 19.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
                is MdBlock.Table -> {
                    // 表格：均分列宽，表头加粗，行间细分隔线
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(UiRadius.Small))
                            .background(codeBg)
                    ) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)) {
                            b.header.forEach { h ->
                                Text(
                                    inlineMarkdown(h, codeBg, codeFg),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f))
                        b.rows.forEachIndexed { ri, row ->
                            if (ri > 0) HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f))
                            Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)) {
                                row.forEach { c ->
                                    Text(
                                        inlineMarkdown(c, codeBg, codeFg),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
                MdBlock.Hr -> HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
                )
            }
        }
    }
}

/**
 * 从 SkillHub 的「帮我下载并安装这个SKILL:<链接>」这类提示词里提取 zip 下载链接。
 * 只接管同时满足「含 SKILL」+「含安装」+「链接是 /download/ 或 .zip」的消息，避免把普通「读链接」误判成安装。
 */
private fun detectSkillZipUrl(text: String): String? {
    val t = text.trim()
    if (!t.contains("SKILL", ignoreCase = true)) return null
    if (!t.contains("安装") && !t.contains("install", ignoreCase = true)) return null
    val url = Regex("https?://[^\\s，。,)）\\]】\"']+").find(t)?.value
        ?.trimEnd('.', ',', '。', '，', ')', '）', ']', '】', '"', '\'')
        ?: return null
    val lower = url.lowercase()
    return url.takeIf { lower.contains("/download/") || lower.endsWith(".zip") }
}

/** 附加抽屉行：图标 + 文案，占满整行可点 */
@Composable
private fun AttachDrawerRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = UiSpacing.M, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(UiSpacing.S))
        Text(
            label,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

// ---------- 话题分隔（新话题开始处；上方旧记录保留可回看） ----------

@Composable
private fun SessionDivider(label: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
        )
        Text(
            "  $label  ",
            style = MonoStyle,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
        )
    }
}

// ---------- 工具执行卡片（原型三态：执行中 spinner / 完成 dot / 失败红点；点头部折叠） ----------

/** 聊天页渲染行：普通条目 / 连续工具折叠组 */
private sealed interface DisplayRow {
    data class One(val idx: Int, val item: ChatItem) : DisplayRow
    data class Group(val entries: List<Pair<Int, ChatItem.Tool>>) : DisplayRow
}

/** 连续 ≥3 个已结束的工具卡片收纳成一张组卡；执行中/待确认的保持独立展示不打折 */
private fun buildDisplayRows(items: List<ChatItem>): List<DisplayRow> {
    val out = mutableListOf<DisplayRow>()
    var buf = mutableListOf<Pair<Int, ChatItem.Tool>>()
    fun flush() {
        if (buf.isEmpty()) return
        if (buf.size >= 3) out.add(DisplayRow.Group(buf.toList()))
        else buf.forEach { out.add(DisplayRow.One(it.first, it.second)) }
        buf.clear()
    }
    items.forEachIndexed { i, it ->
        if (it is ChatItem.Tool) {
            if (it.running || it.pending) {
                flush()
                out.add(DisplayRow.One(i, it))
            } else buf.add(i to it)
        } else {
            flush()
            out.add(DisplayRow.One(i, it))
        }
    }
    flush()
    return out
}

/**
 * 折叠组卡：「工具执行 ×N · 全部完成/X 失败」，点开逐条展开原卡片（内层卡片默认仍折叠）。
 * 轮次结束全部落定后自动收纳，屏幕不再被满屏工具卡刷爆。
 */
@Composable
private fun ToolGroupCard(entries: List<Pair<Int, ChatItem.Tool>>) {
    var open by remember { mutableStateOf(false) }
    val failCount = entries.count { !it.second.ok }
    Box(
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .glassPanel(RoundedCornerShape(UiRadius.Medium))
    ) {
        Column(modifier = Modifier.animateContentSize(tween(MotionDur.STD, easing = AppEasing))) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { open = !open }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(
                            if (failCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            CircleShape
                        )
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    "工具执行 ×${entries.size}",
                    style = MonoStyle,
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    if (failCount > 0) "$failCount 项失败" else "全部完成",
                    style = MonoStyle,
                    fontSize = 12.sp,
                    color = if (failCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    if (open) "▾" else "▸",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
            if (open) {
                Column(
                    modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    entries.forEach { (_, t) -> ToolCard(t) }
                }
            }
        }
    }
}

@Composable
private fun ToolCard(item: ChatItem.Tool) {
    var open by remember { mutableStateOf(item.pending) } // 默认折叠，点头部展开看 result
    // 本轮对话结束（工具执行完成）自动折叠；需要回看 result 再点头部展开
    LaunchedEffect(item.running, item.pending) {
        if (!item.running && !item.pending) open = false
    }
    val statusText = when {
        item.pending -> "待确认"
        item.running -> "执行中"
        item.ok -> "完成"
        item.result.contains("拒绝") -> "已拒绝"
        else -> "失败"
    }
    val statusColor = when {
        item.pending -> MaterialTheme.colorScheme.error
        item.running -> MaterialTheme.colorScheme.onSurfaceVariant
        item.ok -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.error
    }

    Box(
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .glassPanel(RoundedCornerShape(UiRadius.Medium))
    ) {
        Column(modifier = Modifier.animateContentSize(tween(MotionDur.STD, easing = AppEasing))) {
            // 头部：状态 + 工具名 + 参数省略 + chevron
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { open = !open }
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (item.running && !item.pending) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(11.dp),
                        strokeWidth = 1.5.dp,
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Spacer(Modifier.width(5.dp))
                } else if (item.pending) {
                    // 待确认：红点呼吸提醒
                    val pulse = rememberInfiniteTransition(label = "pulse")
                    val p by pulse.animateFloat(
                        initialValue = 0.35f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(tween(650, easing = LinearEasing), RepeatMode.Reverse),
                        label = "p"
                    )
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .graphicsLayer { alpha = p }
                            .background(statusColor, CircleShape)
                    )
                    Spacer(Modifier.width(5.dp))
                } else {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(statusColor, CircleShape)
                    )
                    Spacer(Modifier.width(5.dp))
                }
                Text(statusText, style = MonoStyle, fontSize = 12.sp, color = statusColor)
                Spacer(Modifier.width(9.dp))
                Text(item.name, style = MonoStyle, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.width(6.dp))
                Text(
                    item.args.take(48),
                    style = MonoStyle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    if (open) "▾" else "▸",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
            // 展开：status / result 键值
            if (open) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Text(
                        "status  $statusText",
                        style = MonoStyle,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "result  " + item.result.ifBlank { "…" },
                        style = MonoStyle,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatScreen(
    engine: AgentEngine,
    modifier: Modifier = Modifier,
    bottomInset: Dp = 0.dp, // 底部导航胶囊占用高度：输入条抬到导航上方，消息从导航玻璃下滑过
    onOpenSettings: () -> Unit = {},
) {
    val items = remember { mutableStateListOf<ChatItem>() }

    // 键盘弹起时底部导航胶囊被键盘顶掉，navInset 不该再预留，否则输入区会被多抬 86dp；
    // 但收键盘时若让 86dp 自己补一段动画，它会比 imePadding 的收缩慢半拍 →
    // 输入条先掉进导航栏再弹回来（真机 0.8.89 复现）。
    // 所以不再用「布尔 + 补间」，而是拿实时 IME 高度算：input = max(navInset - ime, 0)，
    // 总占位 = imePadding + input = max(ime, navInset)，与键盘动画严格同曲线、单调不回落。
    // 附加「＋」抽屉开关：提升到这一层，消息区才能在单击时收起抽屉（不拦滚动）
    var attachOpen by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    val densityRef = LocalDensity.current
    val imeBottom = with(densityRef) { WindowInsets.ime.getBottom(this).toDp() }
    val inputBottomInset = (bottomInset - imeBottom).coerceAtLeast(0.dp)

    // 从显示流恢复完整对话（含历史话题分隔；手机杀后台/退出重开后记录仍在）
    val listState = rememberLazyListState() // 提前声明：恢复历史后要直接跳底
    val scope = rememberCoroutineScope()
    // 历史搜索命中后主页列表的跳转定位：指向命中的 items 下标，对应行高亮几秒后自动消退
    var mainJumpIdx by remember { mutableStateOf(-1) }
    LaunchedEffect(mainJumpIdx) {
        if (mainJumpIdx >= 0) { delay(6000); mainJumpIdx = -1 }
    }
    val seenSize = remember { mutableStateOf(0) }
    val enterAnimIdx = remember { mutableStateListOf<Int>() } // 只给本轮新增的条目播入场动画
    LaunchedEffect(engine) {
        if (items.isEmpty()) {
            engine.streamEntries().forEach { e ->
                when (e.tag) {
                    "divider" -> items += ChatItem.Divider(e.content)
                    "user" -> items += ChatItem.User(e.content, e.quote, e.images)
                    "assistant" -> items += ChatItem.Agent(e.content)
                    "tool" -> items += ChatItem.Tool(
                        id = items.size,
                        name = e.content,
                        args = e.args,
                        running = false,
                        ok = e.ok,
                        result = e.result
                    )
                }
            }
        }
        seenSize.value = items.size // 恢复的历史不重放入场动画
        // 恢复历史后直接跳到底部（animate 会从第一条一路滚下来，中间/顶部停留很久）
        if (items.isNotEmpty()) {
            listState.snapToChatEnd(items.size - 1)
            // 缩略图/Markdown 等异步加载会陆续改变条目高度，落位后再校正一次
            delay(400)
            if (items.isNotEmpty() && !listState.isScrollInProgress && listState.canScrollForward) {
                listState.snapToChatEnd(items.size - 1)
            }
        }
    }

    var input by remember { mutableStateOf("") }
    var running by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var viewingSession by remember { mutableStateOf<AgentEngine.SessionInfo?>(null) }
    // 历史搜索：query 非空时跨归档会话全文检索；命中后跳转目标消息下标（-1 = 普通从列表进入）
    var historyQuery by remember { mutableStateOf("") }
    var historyResults by remember { mutableStateOf<List<AgentEngine.SessionHit>>(emptyList()) }
    var historySearching by remember { mutableStateOf(false) }
    var viewingJumpIdx by remember { mutableStateOf(-1) }
    var currentModel by remember { mutableStateOf(engine.config?.model) }
    var pendingConfirm by remember { mutableStateOf<Pair<String, (Boolean) -> Unit>?>(null) }
    var menuIdx by remember { mutableStateOf(-1) } // 长按浮出菜单的 items 下标（-1 无）
    var quotedText by remember { mutableStateOf<String?>(null) } // 追问引用的上文（输入框中显为引用条）
    var clearTarget by remember { mutableStateOf(-1) } // 「清除」待确认的 items 下标
    var previewPath by remember { mutableStateOf<String?>(null) } // 全屏图片预览的文件路径
    var exportReq by remember { mutableStateOf<ExportRequest?>(null) } // 导出面板当前请求（单条或整段对话）
    var exportBusy by remember { mutableStateOf(false) } // 导出写入中（防重复点击）
    var stopping by remember { mutableStateOf(false) } // 用户点了停止，等当前轮收尾
    var streamText by remember { mutableStateOf("") }   // 当前轮 SSE 增量文本（P2 流式输出）
    var streaming by remember { mutableStateOf(false) } // 正在流式接收正文（与工具执行阶段区分）
    var lastTurnPrompt by remember { mutableStateOf<String?>(null) } // 上一轮纯文本 prompt（重新生成用）
    var skillOffer by remember { mutableStateOf<String?>(null) } // 分享内容疑似 SKILL.md，待确认保存为技能
    var skillUrlOffer by remember { mutableStateOf<String?>(null) } // SkillHub 安装提示词里的 zip 下载链接，待确认下载安装
    var skillInstallStage by remember { mutableStateOf<String?>(null) } // 安装阶段（可视化进度）
    var skillInstallFrac by remember { mutableStateOf<Float?>(null) } // 下载分数（0..1，null=不确定）
    // 多模态：待发送的图片列表（Uri + 缩略图），随下一条消息发出，发出即清
    var pendingImages by remember { mutableStateOf<List<PendingImage>>(emptyList()) }
    var pendingFiles by remember { mutableStateOf<List<PendingFile>>(emptyList()) }
    val main = remember { Handler(Looper.getMainLooper()) }
    val ctxRef = LocalContext.current
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    fun toast(msg: String) {
        // 顶部下滑 Banner 替代 Toast：不打断输入、可点按收起
        AppBanner.show(msg)
    }

    // 导出：生成字节 → 写入 SAF 选中的 Uri；重名由系统对话框处理，失败 toast 具体原因
    fun doExport(uri: Uri?, fmt: String, req: ExportRequest) {
        if (uri == null) { toast("已取消导出"); return }
        exportBusy = true
        Thread {
            val r = runCatching {
                val bytes = exportBytes(fmt, req.content)
                ctxRef.contentResolver.openOutputStream(uri, "wt")?.use { it.write(bytes) }
                    ?: error("无法打开保存位置")
                bytes.size
            }
            main.post {
                exportBusy = false
                exportReq = null
                r.fold(
                    { size -> toast("已保存为 ${fmt.uppercase()}（$size 字节）") },
                    { toast("导出失败：${it.message ?: "未知错误"}") }
                )
            }
        }.start()
    }

    // 追问挂上引用后直接聚焦输入框、弹键盘
    LaunchedEffect(quotedText) {
        if (quotedText != null) {
            runCatching { focusRequester.requestFocus() }
            keyboard?.show()
        }
    }
    val clipboard = ctxRef.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager

    // 图片选择：SAF 系统多选（免存储权限）；选中后异步解码缩略图供预览
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) {
            val room = (MAX_PENDING_IMAGES - pendingImages.size).coerceAtLeast(0)
            val added = uris.distinctBy { it.toString() }.take(room).map { PendingImage(it) }
            if (added.isNotEmpty()) pendingImages = pendingImages + added
            added.forEach { pi ->
                Thread {
                    val thumb = runCatching { decodeScaledBitmap(ctxRef, pi.uri, 320) }.getOrNull()
                    main.post {
                        pendingImages = pendingImages.map {
                            if (it.uri == pi.uri) it.copy(thumb = thumb, failed = thumb == null) else it
                        }
                    }
                }.start()
            }
        }
    }

    // 文件选择：SAF 单选任意文件，仅收文本类（≤200KB）；二进制（PDF/图片等）明确拒绝
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            Thread {
                fun readBack(): Pair<String, Pair<String, String?>>? = runCatching {
                    val name = ctxRef.contentResolver.query(uri, null, null, null, null)?.use { c ->
                        val idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                        if (c.moveToFirst() && idx >= 0) c.getString(idx) else "附件"
                    } ?: "附件"
                    val bytes = ctxRef.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: return@runCatching "FAIL" to (name to null)
                    if (bytes.size > 200_000) return@runCatching "TOO_BIG" to (name to null)
                    val text = String(bytes, Charsets.UTF_8)
                    // 二进制检测：控制字符（除换行制表）/ 替换符占比过高视为非文本
                    val controls = text.count { (it < ' ' && it !in "\n\r\t") || it == '\uFFFD' }
                    if (text.isNotEmpty() && controls * 100 > text.length * 5) {
                        return@runCatching "BINARY" to (name to null)
                    }
                    "OK" to (name to text)
                }.getOrNull()
                val result = readBack()
                main.post {
                    val (status, meta) = (result ?: ("FAIL" to ("附件" to null)))
                    val (name, content) = meta
                    when (status) {
                        "FAIL" -> toast("文件读取失败")
                        "TOO_BIG" -> toast("「$name」超过 200KB，请精简后再发")
                        "BINARY" -> toast("「$name」不是文本文件（PDF/图片等暂不支持）")
                        else -> {
                            if (pendingFiles.size >= 3) toast("最多同时附 3 个文件")
                            else pendingFiles = pendingFiles + PendingFile(name, content ?: "")
                        }
                    }
                }
            }.start()
        }
    }

    // 液态玻璃：页面内容录进 backdrop，玻璃条实时模糊/折射它；API<31 无 RenderEffect，回退渐变玻璃
    val darkTheme = isSystemInDarkTheme()
    val realGlass = isRenderEffectSupported()
    val backdrop = rememberLayerBackdrop()

    // 导出启动器：CreateDocument 的 MIME 在构造时固定，每种格式各一个（建议文件名在 launch 时传）
    val exportTxtLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        exportReq?.let { doExport(uri, "txt", it) }
    }
    val exportMdLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { uri ->
        exportReq?.let { doExport(uri, "md", it) }
    }
    val exportPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        exportReq?.let { doExport(uri, "pdf", it) }
    }
    val exportDocxLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.wordprocessingml.document")) { uri ->
        exportReq?.let { doExport(uri, "docx", it) }
    }
    fun launchExport(fmt: String) {
        val req = exportReq ?: return
        val name = exportFileName(req, fmt)
        when (fmt) {
            "txt" -> exportTxtLauncher.launch(name)
            "pdf" -> exportPdfLauncher.launch(name)
            "docx" -> exportDocxLauncher.launch(name)
            else -> exportMdLauncher.launch(name)
        }
    }

    // 运行确认桥：工具链敏感操作 → 弹确认对话框（原型待确认卡片态）
    DisposableEffect(engine) {
        engine.onConfirmRequest = { cmd, respond ->
            // 标记最后一张执行中卡片为「待确认」
            val idx = items.indexOfLast { it is ChatItem.Tool && it.running }
            if (idx >= 0) {
                val t = items[idx] as ChatItem.Tool
                items[idx] = t.copy(pending = true)
            }
            pendingConfirm = cmd to respond
        }
        // 确认超时（120 秒未响应）：撤掉还挂着的弹窗，卡片标成失败，别让用户事后点「同意」落空
        engine.onConfirmExpired = { _ ->
            pendingConfirm = null
            val idx = items.indexOfLast { it is ChatItem.Tool && it.pending }
            if (idx >= 0) {
                val t = items[idx] as ChatItem.Tool
                items[idx] = t.copy(pending = false, ok = false, result = "确认超时（120 秒未响应），已按拒绝处理")
            }
        }
        onDispose {
            engine.onConfirmRequest = null
            engine.onConfirmExpired = null
            engine.onChatsCleared = null
        }
    }

    // 设置页「清空对话」后，同步清掉内存气泡流
    DisposableEffect(engine) {
        engine.onChatsCleared = { items.clear() }
        onDispose { engine.onChatsCleared = null }
    }

    // 新条目自动滚到底部；本轮新增的条目标记入场动画
    LaunchedEffect(items.size) {
        if (items.size > seenSize.value) {
            for (i in seenSize.value until items.size) enterAnimIdx.add(i)
        } else if (items.size < seenSize.value) {
            enterAnimIdx.clear() // 删除/清空后下标失效，不再播
        }
        seenSize.value = items.size
        if (items.isNotEmpty()) {
            listState.animateScrollToItem(items.size - 1)
            // 新消息若是长回复，动画只到它顶边，续滚到真正尽头
            var guard = 0
            while (listState.canScrollForward && guard++ < 30) {
                listState.scrollBy(listState.layoutInfo.viewportEndOffset.coerceAtLeast(600).toFloat())
            }
        }
        menuIdx = -1 // 列表结构变化时收起长按菜单，避免下标错位
    }

    fun shareText(content: String) {
        val i = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, content)
        }
        runCatching { ctxRef.startActivity(Intent.createChooser(i, "分享消息")) }
    }

    /** 删除显示流里的这条消息（工具卡片/Meta 行不入流，无需处理） */
    fun streamIndexOf(idx: Int) = items.take(idx).count {
        it is ChatItem.User || it is ChatItem.Agent || it is ChatItem.Divider || it is ChatItem.Tool
    }

    fun deleteItem(idx: Int) {
        if (engine.deleteStreamEntry(streamIndexOf(idx))) items.removeAt(idx) else toast("任务执行中，稍后再试")
    }

    /** 清除：显示流 + 模型上下文一起忘掉 */
    fun clearItem(idx: Int) {
        if (engine.clearStreamEntry(streamIndexOf(idx))) items.removeAt(idx) else toast("任务执行中，稍后再试")
    }

    /** 开新话题：当前对话归档进历史，上下文重置，界面上方旧记录保留 */
    fun startNewTopic() {
        if (running) return
        if (engine.startNewSession() == null) return // 执行中，拒绝
        if (items.isEmpty() || items.last() is ChatItem.Divider) return
        items += ChatItem.Divider("新话题 · 上次对话已存入历史")
    }

    /** 执行一轮对话（发送与重新生成共用）：engine.send + 工具卡片/收尾回调。
     *  轮次期间挂 ChatTurnService 前台服务保活，切后台不被冻结/杀；
     *  结束时若在后台（AppState.resumed=false）推送回复完成通知，点通知深链回会话页 */
    fun launchTurn(prompt: String, imgB64s: List<String>) {
        running = true
        streaming = false
        streamText = ""
        var toolSeq = 0
        val appCtx = ctxRef.applicationContext
        ChatTurnService.begin(appCtx)
        Thread {
            try {
            engine.send(
                input = prompt,
                imageBase64s = imgB64s,
                onToolStart = { name, args ->
                    main.post {
                        items += ChatItem.Tool(++toolSeq, name, args.take(60), running = true, ok = true, result = "")
                    }
                },
                onToolCall = { name, args, result ->
                    main.post {
                        val idx = items.indexOfLast { it is ChatItem.Tool && it.running }
                        if (idx >= 0) {
                            val t = items[idx] as ChatItem.Tool
                            val ok = !result.startsWith("工具执行失败") && !result.startsWith("工具执行异常")
                            items[idx] = t.copy(running = false, pending = false, ok = ok, result = result.take(600))
                            engine.appendTool(name, args, result, ok) // 执行记录入显示流
                        }
                    }
                },
                onStreamStart = {
                    main.post {
                        streamText = ""
                        streaming = true
                    }
                },
                onToken = { piece ->
                    main.post { streamText += piece }
                },
                onDone = { reply, rounds, tin, tout ->
                    main.post {
                        streaming = false
                        streamText = ""
                        items += ChatItem.Agent(reply)
                        items += ChatItem.Meta(
                            rounds = rounds,
                            maxRounds = engine.config?.maxRounds ?: com.mobileagent.core.ModelConfig.DEFAULT_MAX_ROUNDS,
                            tokens = tin + tout,
                            skills = engine.skills.count { engine.isSkillEnabled(it.name) }
                        )
                        engine.endTurn(reply) // 助手回复收尾入流
                        running = false
                        stopping = false
                        // 后台完成通知：不在前台时推一条，点通知直接回会话页
                        if (!AppState.resumed) {
                            ProactiveNotifier.notify(
                                appCtx, "● 回复完成",
                                reply.take(200),
                                focusChat = true
                            )
                        }
                    }
                },
                onFailed = { msg ->
                    main.post {
                        streaming = false
                        streamText = ""
                        if (msg == "已停止生成") {
                            items += ChatItem.Agent("已停止生成", stopIcon = true)
                            engine.endTurn("（已停止生成）")
                        } else {
                            items += ChatItem.Agent("⚠ 出错了：$msg")
                            engine.endTurn("⚠ 出错了：$msg")
                        }
                        running = false
                        stopping = false
                    }
                }
            )
            } finally {
                ChatTurnService.end(appCtx) // 无论如何轮次收尾就撤保活（onDone/onFailed 在同线程同步回调后才到这）
            }
        }.start()
    }

    /** 重新生成上一轮：撤掉 AI 回复与 Meta（工具卡片保留属历史记录），原 prompt 重发；仅纯文本轮支持 */
    fun regenerate() {
        val p = lastTurnPrompt ?: return
        if (running) return
        while (items.isNotEmpty() && (items.last() is ChatItem.Meta || items.last() is ChatItem.Agent)) {
            items.removeAt(items.lastIndex)
        }
        engine.popLastAssistant()
        launchTurn(p, emptyList())
    }

    fun send() {
        val text = input.trim()
        // 「复制 Prompt」安装法：整条消息是 SKILL.md 技能包（front-matter 开头 + name: 字段）
        // 时拦截发送 → 弹「保存为技能」确认；不想装可点「仅粘贴」留在输入框
        if (text.startsWith("---") && text.contains(Regex("(?m)^name:\\s*\\S+"))) {
            skillOffer = text
            return
        }
        // SkillHub「帮我下载并安装这个SKILL:<zip链接>」：提示词不是 SKILL.md 全文、而是下载链接，
        // 以前会漏给模型自己下载解压→二进制读不了报「工具执行异常」。这里识别出 zip 链接直接由 App 接管安装。
        detectSkillZipUrl(text)?.let { skillUrlOffer = it; return }
        val imgs = pendingImages
        val files = pendingFiles
        val links = WebReader.extractUrls(text)
        val hasImage = imgs.isNotEmpty()
        val hasFile = files.isNotEmpty()
        val hasLink = links.isNotEmpty()
        if ((text.isEmpty() && !hasImage && !hasFile) || running) return
        if (currentModel == null) { showPicker = true; return } // 未连接模型：先把选模型弹层弹出来
        val quote = quotedText?.trim()?.takeIf { it.isNotBlank() }
        val imgTag = if (imgs.size > 1) "[图片×${imgs.size}]" else "[图片]"
        val fileTag = if (files.size > 1) "[文件×${files.size}]" else if (files.isNotEmpty()) "[文件] ${files[0].name}" else ""
        val linkTag = if (links.size > 1) "[链接×${links.size}]" else "[链接]"
        // 气泡显示：附件名/图片数/链接数 + 用户文字；附件全文不进气泡（太长），只随 prompt 发给模型
        val tags = listOfNotNull(imgTag.takeIf { hasImage }, fileTag.takeIf { hasFile }, linkTag.takeIf { hasLink })
        val displayText = when {
            text.isNotEmpty() -> (tags + text).joinToString(" ")
            tags.isNotEmpty() -> tags.joinToString(" ")
            else -> text
        }
        // 引用上文时给模型带上出处；纯发图无文字时给个默认指令
        val imageHint = if (imgs.size > 1) "帮我看看这些图片" else "帮我看看这张图片"
        val baseText = text.ifBlank { if (hasFile) "请阅读我附上的文件" else imageHint }
        val prompt = if (quote == null) baseText
            else "（引用上文：${quote.take(500)}）\n\n${baseText}"
        // 附件全文拼在 prompt 尾部，用围栏包住防格式冲突；模型读完按用户指令处理
        val fileBlock = files.joinToString("\n\n") { f -> "【附件文件：${f.name}】\n<file>\n${f.content}\n</file>" }
        val basePrompt = if (hasFile) "$prompt\n\n以下是随消息附上的文件内容：\n$fileBlock" else prompt
        // 链接正文在后台线程抓取后拼到 basePrompt 尾部（见下方 Thread），主线程不阻塞
        input = ""
        quotedText = null
        // 已解码出的缩略图立刻落盘：气泡显示 + 会话流持久（重启后历史里图仍在）
        val turnId = System.currentTimeMillis()
        val thumbFiles = imgs.mapIndexed { i, pi ->
            pi.thumb?.let { writeThumbFile(ctxRef, it, turnId, i) }
        }
        val imageFiles = thumbFiles.filterNotNull()
        pendingImages = emptyList()
        pendingFiles = emptyList()
        running = true
        items += ChatItem.User(displayText, quote, imageFiles, files.map { it.name })
        val userItemIdx = items.lastIndex
        engine.beginTurn(displayText, quote, imageFiles) // 用户消息先入显示流，工具卡片随后按序追加（重启后可回看）
        // 重新生成只支持纯文本轮：带图轮的 base64 回完已被剥离，重发会缺图
        // （链接正文在后台抓取后回填 lastTurnPrompt，见下方 Thread）
        Thread {
            // 图片压缩放发送线程：主线程只管 UI；解码失败的那张自动跳过
            val imgB64s = imgs.mapNotNull { imageToBase64(ctxRef, it.uri) }
            // 高清预览图落盘（最长边 2048 / JPEG 88）：全屏预览用，不阻塞 UI，失败不影响发送
            imgs.forEachIndexed { i, pi ->
                runCatching {
                    decodeScaledBitmap(ctxRef, pi.uri, 2048)?.let { writeFullFile(ctxRef, it, turnId, i) }
                }
            }
            // 主线程没解出缩略图的，这里用三层兜底再试一次（成功就补写文件并回填气泡）
            imgs.forEachIndexed { i, pi ->
                if (thumbFiles[i] == null) {
                    val retry = runCatching { decodeScaledBitmap(ctxRef, pi.uri, 320) }.getOrNull()
                    if (retry != null) {
                        val path = writeThumbFile(ctxRef, retry, turnId, i)
                        runCatching {
                            decodeScaledBitmap(ctxRef, pi.uri, 2048)?.let { writeFullFile(ctxRef, it, turnId, i) }
                        }
                        if (path != null) main.post {
                            (items.getOrNull(userItemIdx) as? ChatItem.User)?.let { u ->
                                items[userItemIdx] = u.copy(imageFiles = u.imageFiles + path)
                            }
                            engine.appendUserImages(listOf(path))
                        }
                    }
                }
            }
            if (imgs.isNotEmpty() && imgB64s.isEmpty()) {
                // 全部图都解不出来（云图占位/格式不支持）：明说，不让用户以为图发出去了
                main.post { items += ChatItem.Agent("⚠ 附带的图片没能读取（可能是云相册原图未下载到本机），本次只发送了文字。可先在相册里打开该图再重试。") }
            }
            // 链接正文：后台抓取（不阻塞主线程），与文件附件同样拼在 prompt 尾部
            var finalPrompt = basePrompt
            if (hasLink) {
                var ok = 0
                val linkBlock = links.joinToString("\n\n") { url ->
                    val body = runCatching { WebReader.fetchReadable(url) }
                    if (body.isSuccess) {
                        ok++
                        "【网页正文：$url】\n<web>\n${body.getOrThrow()}\n</web>"
                    } else {
                        "【网页：$url】\n（自动抓取失败：${body.exceptionOrNull()?.message ?: "未知错误"}；模型可改用 fetch_url 再试，或请用户粘贴正文）"
                    }
                }
                finalPrompt = "$basePrompt\n\n以下是消息中链接的网页正文（已自动抓取）：\n$linkBlock"
                if (ok == 0) main.post { toast("链接正文没能自动抓到，已把链接交给模型尝试读取") }
            }
            main.post { if (imgs.isEmpty()) lastTurnPrompt = finalPrompt }
            launchTurn(finalPrompt, imgB64s)
        }.start()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // 顶栏（左上角「＋」开新话题；右侧：历史入口 + 模型徽章）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 开新话题：归档当前对话 + 新上下文（旧记录留在对话流里）；保留文字标签，别只剩一个孤零零的＋
            Box(
                modifier = Modifier
                    .neuRaised(RoundedCornerShape(UiRadius.Small))
                    .defaultMinSize(minHeight = 34.dp)
                    .clickable(enabled = !running) { startNewTopic() },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = null,
                        tint = if (running) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(UiSpacing.XS))
                    Text(
                        "新会话",
                        fontSize = 12.sp,
                        color = if (running) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            // 历史会话（归档的旧对话，只读回看）——紧跟新会话成左侧按钮组，不悬在屏幕中间
            Box(
                modifier = Modifier
                    .neuRaised(RoundedCornerShape(UiRadius.Small))
                    .defaultMinSize(minHeight = 34.dp)
                    .clickable { showHistory = true },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "历史",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            // 模型徽章：点击弹出选模型层
            Box(
                modifier = Modifier
                    .neuRaised(RoundedCornerShape(UiRadius.Small))
                    .defaultMinSize(minHeight = 34.dp)
                    .clickable { showPicker = true },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    ModelPresets.displayName(currentModel, engine.listCustomProviders()),
                    style = MonoStyle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // 消息区：消息从底部玻璃条下方滚过，被渐隐遮罩收口，才有“透过玻璃”的观感
        // 注意：不能用 remember(items) 缓存 buildDisplayRows 结果——items 是 mutableStateListOf，
        // 引用永不变，缓存永不失效，列表会定格在首次组合的空结果（曾导致聊天记录整个不显示）。
        // 只能每次重组直接重算；若以后需要优化，用 items.toList() 作 key（按内容相等比较）
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
                // 输入条玻璃的采样层：底色必须入层，否则模糊到透明区，玻璃发灰
                .background(appBackgroundBrush())
                // 抽屉开着时单击收起抽屉；detectTapGestures 不拦拖动，聊天记录照常滚动
                .pointerInput(attachOpen) {
                    if (attachOpen) detectTapGestures { attachOpen = false }
                },
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 150.dp + inputBottomInset),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (items.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("●", color = MaterialTheme.colorScheme.primary, fontSize = 28.sp)
                        if (currentModel == null) {
                            // 首次使用：不挡路，直接在会话页引导选模型
                            Text(
                                "还没有连接模型",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "点右上角徽章选一个内置模型，填一次 Key 就能开跑",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = { showPicker = true },
                                shape = RoundedCornerShape(UiRadius.Small)
                            ) { Text("选择模型") }
                        } else {
                            Text(
                                "引擎就绪，派个任务试试",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "已启用 ${engine.skills.count { engine.isSkillEnabled(it.name) }} 个技能",
                                style = MonoStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            itemsIndexed(
                buildDisplayRows(items),
                // 稳定 key：以原始 items 下标为锚，分组形态变化（工具卡合拆）不会打乱行身份；
                // 追加/尾部删除时键稳定，仅列表中段删除时整体平移（与位置键等效）
                key = { _, row ->
                    when (row) {
                        is DisplayRow.One -> "r${row.idx}"
                        is DisplayRow.Group -> row.entries.joinToString("-") { "t${it.first}" }
                    }
                }
            ) { _, row ->
                // 搜索命中高亮：mainJumpIdx 指向命中的 items 下标，对应行加主色淡底
                val hitRow = when (row) {
                    is DisplayRow.One -> row.idx == mainJumpIdx
                    is DisplayRow.Group -> row.entries.any { it.first == mainJumpIdx }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (hitRow) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent,
                            RoundedCornerShape(UiRadius.Medium)
                        )
                ) {
                if (row is DisplayRow.Group) {
                    Enter(false) { ToolGroupCard(row.entries) }
                } else {
                    val one = row as DisplayRow.One
                    val idx = one.idx
                    val m = one.item
                // 长按菜单内容：图标快捷行（复制/追问）+ 竖排列表（新话题继续/分享/删除）
                val menuBody: @Composable () -> Unit = {
                    val content = when (m) {
                        is ChatItem.User -> m.text
                        is ChatItem.Agent -> m.text
                        else -> ""
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        QuickAction(Icons.Default.ContentCopy, "复制", Modifier.weight(1f)) {
                            clipboard.setPrimaryClip(ClipData.newPlainText("message", content))
                            toast("已复制")
                            menuIdx = -1
                        }
                        QuickAction(Icons.AutoMirrored.Filled.Reply, "追问", Modifier.weight(1f)) {
                            quotedText = content
                            toast("已引用该条，输入你的追问")
                            menuIdx = -1
                        }
                    }
                    MenuDivider()
                    MenuRow(Icons.Default.Add, "在新话题中继续") {
                        startNewTopic()
                        input = content.take(400)
                        toast("已开新话题，内容已填入")
                        menuIdx = -1
                    }
                    MenuRow(Icons.Default.Share, "分享") {
                        shareText(content)
                        menuIdx = -1
                    }
                    MenuRow(Icons.Default.Upload, "导出为文件") {
                        exportReq = ExportRequest(
                            title = content.lineSequence().firstOrNull()?.take(16) ?: "导出",
                            content = content
                        )
                        menuIdx = -1
                    }
                    MenuDivider()
                    MenuRow(Icons.Default.Close, "删除（仅对话页）", danger = true) {
                        deleteItem(idx)
                        menuIdx = -1
                    }
                    MenuRow(Icons.Default.DeleteSweep, "清除（含上下文）", danger = true) {
                        clearTarget = idx
                        menuIdx = -1
                    }
                }
                when (m) {
                    is ChatItem.Tool -> Enter(idx in enterAnimIdx) { ToolCard(m) }
                    is ChatItem.Divider -> Enter(idx in enterAnimIdx) { SessionDivider(m.label) }
                    is ChatItem.User -> Enter(idx in enterAnimIdx) {
                        Bubble(
                            text = m.text,
                            isUser = true,
                            quote = m.quote,
                            thumbs = m.imageFiles,
                            files = m.files,
                            onThumbTap = { previewPath = it },
                            menuOpen = menuIdx == idx,
                            onLongPress = { menuIdx = idx },
                            onDismissMenu = { menuIdx = -1 },
                            menu = menuBody
                        )
                    }
                    is ChatItem.Agent -> Enter(idx in enterAnimIdx) {
                        if (m.stopIcon) {
                            // 系统状态行：Stop 矢量图标 + 文字，不再用 ⏹ 字符塞进气泡
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    Icons.Default.Stop, contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    m.text,
                                    style = MonoStyle,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Bubble(
                                text = m.text,
                                isUser = false,
                                markdown = true,
                                menuOpen = menuIdx == idx,
                                onLongPress = { menuIdx = idx },
                                onDismissMenu = { menuIdx = -1 },
                                menu = menuBody
                            )
                        }
                    }
                    is ChatItem.Meta -> Enter(idx in enterAnimIdx) {
                        // 末条 Meta 才能重新生成（纯文本轮）；生成中不显示
                        val canRegen = idx == items.lastIndex && lastTurnPrompt != null && !running
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "轮次 ${m.rounds} · ${m.tokens} tokens",
                                style = MonoStyle,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (canRegen) {
                                Text(
                                    "  ↻ 重新生成",
                                    style = MonoStyle,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) { regenerate() }
                                )
                            }
                        }
                    }
                }
            }
            }
            }
            if (running) {
                item {
                    if (streaming && streamText.isNotBlank()) {
                        // SSE 流式：正文逐字进入临时气泡；结束时 onDone 用正式 Bubble 替换
                        Column {
                            Bubble(text = streamText, isUser = false)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ThinkingDots()
                                Text(
                                    "生成中",
                                    style = MonoStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ThinkingDots()
                            Text(
                                "思考中",
                                style = MonoStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 底部渐隐遮罩：仅回退玻璃（无模糊能力）需要它收口；真玻璃下导航/输入条自带模糊，
        // 消息要一路滑进导航玻璃里才有效果，遮罩必须去掉
        if (!realGlass) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(168.dp + inputBottomInset)
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.60f to MaterialTheme.colorScheme.background.copy(alpha = 0.82f),
                            1.0f to MaterialTheme.colorScheme.background
                        )
                    )
            )
        }

        // 顶部渐隐幕布（与技能页同款）：列表顶端画的就是 appBackgroundBrush，
        // 渐变从这里开始，所以幕布基色取渐变顶端色与背景严丝合缝、无接缝。
        // contentPadding.top(24dp) == 幕布高，静止时首条消息完整在幕布下方；
        // 上滚时消息被底色逐渐覆盖、到顶端完全融入背景。
        val curtainTop = if (isSystemInDarkTheme()) BgTopDark else BgTopLight
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(24.dp)
                .background(
                    Brush.verticalGradient(
                        0f to curtainTop,
                        0.4f to curtainTop.copy(alpha = 0.72f),
                        0.75f to curtainTop.copy(alpha = 0.3f),
                        1f to Color.Transparent
                    )
                )
        )

        // 抽屉开着时点消息区任意处收起：直接在 LazyColumn 上监听单击，
        // 不能盖透明遮罩（遮罩会把整个消息区盖成 hit 目标，滚动全被吃掉，真机反馈）

        // 输入栏：悬浮柔光玻璃胶囊（原型：input-chip + 方形 accent 发送键）
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, bottom = 8.dp + inputBottomInset),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            // 待发送图片：独立胶囊，不再挤在输入框外壳里；多张缩略图横向排列，各自可删
            AnimatedVisibility(
                visible = pendingImages.isNotEmpty(),
                enter = fadeIn(tween(MotionDur.QUICK)) + expandVertically(tween(MotionDur.STD, easing = AppEasing)),
                exit = fadeOut(tween(MotionDur.FAST)) + shrinkVertically(tween(MotionDur.STD, easing = AppEasing))
            ) {
                Surface(
                    shape = RoundedCornerShape(UiRadius.Large),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            pendingImages.forEach { pi ->
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(UiRadius.Small))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    if (pi.thumb != null) {
                                        Image(
                                            bitmap = pi.thumb.asImageBitmap(),
                                            contentDescription = "待发送图片",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else if (pi.failed) {
                                        // 三层解码全失败：明说原因，不再无声灰块
                                        Text(
                                            "无法读取",
                                            fontSize = 8.sp,
                                            lineHeight = 9.sp,
                                            color = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.align(Alignment.Center).padding(horizontal = 3.dp)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.55f))
                                            .clickable {
                                                pendingImages = pendingImages.filterNot { it.uri == pi.uri }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "移除图片", tint = Color.White, modifier = Modifier.size(10.dp))
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "${pendingImages.size} 张",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { pendingImages = emptyList() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "清空图片", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(12.dp))
                        }
                    }
                }
            }
            // 待发送文件附件：文件名胶囊横排，各自可删
            AnimatedVisibility(
                visible = pendingFiles.isNotEmpty(),
                enter = fadeIn(tween(MotionDur.QUICK)) + expandVertically(tween(MotionDur.STD, easing = AppEasing)),
                exit = fadeOut(tween(MotionDur.FAST)) + shrinkVertically(tween(MotionDur.STD, easing = AppEasing))
            ) {
                Surface(
                    shape = RoundedCornerShape(UiRadius.Large),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            pendingFiles.forEach { pf ->
                                Surface(
                                    shape = RoundedCornerShape(UiRadius.Small),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Description,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            pf.name,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 160.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "移除文件",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clickable { pendingFiles = pendingFiles.filterNot { it.name == pf.name } }
                                                .padding(3.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "${pendingFiles.size} 个",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            // 附件「＋」抽屉：必须放在输入胶囊玻璃**之外**，作为独立浮起的小卡片。
            // 之前放在玻璃胶囊内部，抽屉一开 Capsule 被撑高成一大团玻璃、把输入栏整个吞掉（真机复现）。
            AnimatedVisibility(
                visible = attachOpen,
                enter = fadeIn(tween(MotionDur.QUICK)) + expandVertically(tween(MotionDur.STD, easing = AppEasing)),
                exit = fadeOut(tween(MotionDur.FAST)) + shrinkVertically(tween(MotionDur.STD, easing = AppEasing))
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .padding(start = 12.dp, top = 2.dp, bottom = 10.dp)
                            .width(190.dp)
                            .then(
                                if (realGlass) {
                                    Modifier.drawBackdrop(
                                        backdrop = backdrop,
                                        // 与输入栏玻璃完全同参数（shape/effects/surface），观感统一
                                        shape = { RoundedCornerShape(22.dp) },
                                        effects = {
                                            vibrancy()
                                            blur(14.dp.toPx())
                                            lens(18.dp.toPx(), 18.dp.toPx())
                                        },
                                        onDrawSurface = {
                                            drawRect(GlassTint.inputSurface(darkTheme))
                                        }
                                    )
                                } else {
                                    Modifier.glass(shape = RoundedCornerShape(22.dp), elevation = 16.dp)
                                }
                            )
                    ) {
                        AttachDrawerRow(Icons.Default.Photo, "发送图片") {
                            attachOpen = false
                            imagePicker.launch("image/*")
                        }
                        AttachDrawerRow(Icons.Default.Description, "发送文件") {
                            attachOpen = false
                            filePicker.launch("*/*")
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (realGlass) {
                            Modifier.drawBackdrop(
                                backdrop = backdrop,
                                // 单行用胶囊；有引用条时框被撑高，胶囊圆弧会随高度膨胀把内容挤出弧线，
                                // 改用固定圆角矩形（图片已拆成独立胶囊，不再撑高这里）
                                shape = {
                                    if (quotedText == null) Capsule()
                                    else RoundedCornerShape(22.dp)
                                },
                                effects = {
                                    vibrancy()
                                    blur(14.dp.toPx())
                                    lens(18.dp.toPx(), 18.dp.toPx())
                                },
                                onDrawSurface = {
                                    drawRect(
                                        if (darkTheme) Color(0xFF121418).copy(alpha = 0.30f)
                                        else Color.White.copy(alpha = 0.40f)
                                    )
                                }
                            )
                        } else {
                            Modifier.glass(shape = RoundedCornerShape(22.dp), elevation = 16.dp)
                        }
                    )
            ) {
            // 追问时挂的引用：上方给两个快捷追问（学豆包：解释一下 / 详细展开）；随引用条一起滑入滑出
            var lastQuote by remember { mutableStateOf("") }
            quotedText?.let { lastQuote = it }
            AnimatedVisibility(
                visible = quotedText != null,
                enter = fadeIn(tween(MotionDur.QUICK)) + expandVertically(tween(MotionDur.STD, easing = AppEasing)),
                exit = fadeOut(tween(MotionDur.FAST)) + shrinkVertically(tween(MotionDur.STD, easing = AppEasing))
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 9.dp, bottom = 1.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("解释一下", "详细展开").forEach { s ->
                        Surface(
                            onClick = { input = s },
                            shape = RoundedCornerShape(UiRadius.Medium),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f))
                        ) {
                            Text(
                                "$s →",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
            Box(modifier = Modifier.fillMaxWidth()) {
                Column {
                    // 引用条：被引用的上文 + × 取消引用；滑入滑出动画
                    AnimatedVisibility(
                        visible = quotedText != null,
                        enter = fadeIn(tween(MotionDur.QUICK)) + expandVertically(tween(MotionDur.STD, easing = AppEasing)),
                        exit = fadeOut(tween(MotionDur.FAST)) + shrinkVertically(tween(MotionDur.STD, easing = AppEasing))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, top = 10.dp, end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(14.dp)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                lastQuote,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { quotedText = null },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "取消引用", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(12.dp))
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 12.dp, top = 8.dp)
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                        )
                    }
                    // 附加「＋」抽屉：仍走内联布局（跟输入条一起被 imePadding 平滑推拉，收键盘不跳变），
                    // 但视觉做成独立浮起的小卡片：靠左、受限宽度、与输入栏留空隙，回到"弹窗抽屉"观感。
                    // 点「＋」保留输入法：用户偏好键盘开着直接选附件，这里不再清焦点/收键盘。
                    // 抽屉跟着输入条一起被键盘顶起，浮在输入栏上方。
                    Row(
                        modifier = Modifier.padding(start = 10.dp, top = 4.dp, bottom = 4.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 附加「＋」：点开贴按钮向上弹的小抽屉，聚合发图/发文件两个入口
                        // 附加「＋」：点开贴按钮向上弹的小抽屉，聚合发图/发文件两个入口（新拟态凸起圆钮）
                        Box(
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .neuRaised(CircleShape)
                                .clickable(enabled = !running) { attachOpen = !attachOpen }
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = "附件",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(horizontal = 11.dp, vertical = 10.dp)
                                    .size(18.dp)
                            )
                        }
                    BasicTextField(
                        value = input,
                        onValueChange = { input = it },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        maxLines = 4,
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (input.isEmpty()) {
                                    Text(
                                        "发消息，或描述一个任务",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                inner()
                            }
                        }
                    )
                    // 发送键：操作态→生成中→完成的连续状态过渡（M10）
                    val sendInteraction = remember { MutableInteractionSource() }
                    val sendPressed by sendInteraction.collectIsPressedAsState()
                    val sendScale by animateFloatAsState(
                        if (sendPressed) 0.88f else 1f,
                        animationSpec = tween(MotionDur.FAST, easing = AppEasing), label = "sendScale"
                    )
                    val sendActive = !running && (input.isNotBlank() || pendingImages.isNotEmpty() || pendingFiles.isNotEmpty())
                    val sendBg by animateColorAsState(
                        targetValue = if (sendActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        animationSpec = tween(MotionDur.STD, easing = AppEasing), label = "sendBg"
                    )
                    val sendFg by animateColorAsState(
                        targetValue = if (sendActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(MotionDur.STD, easing = AppEasing), label = "sendFg"
                    )
                    val sendGlow by animateFloatAsState(
                        targetValue = if (sendActive) 9f else 0f,
                        animationSpec = tween(MotionDur.STD, easing = AppEasing), label = "sendGlow"
                    )
                    val sendIconFade by animateFloatAsState(
                        targetValue = if (running) 1f else 0f,
                        animationSpec = tween(MotionDur.STD, easing = AppEasing), label = "sendIconFade"
                    )
                    Surface(
                        onClick = {
                            if (running) {
                                stopping = true
                                engine.cancelTurn()
                            } else send()
                        },
                        enabled = sendActive || running,
                        interactionSource = sendInteraction,
                        shape = RoundedCornerShape(UiRadius.Small),
                        color = sendBg,
                        modifier = Modifier
                            .padding(4.dp)
                            .shadow(
                                elevation = sendGlow.dp,
                                shape = RoundedCornerShape(UiRadius.Small),
                                clip = false,
                                ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                            )
                            .graphicsLayer {
                                scaleX = sendScale
                                scaleY = sendScale
                            }
                    ) {
                        Box(
                            modifier = Modifier.size(width = 30.dp, height = 26.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Send,
                                contentDescription = "发送",
                                tint = sendFg,
                                modifier = Modifier
                                    .size(18.dp)
                                    .graphicsLayer { alpha = 1f - sendIconFade }
                            )
                            Icon(
                                Icons.Default.Stop,
                                contentDescription = "停止生成",
                                tint = sendFg,
                                modifier = Modifier
                                    .size(14.dp)
                                    .graphicsLayer { alpha = sendIconFade }
                            )
                        }
                    }
                    }
                }
            }
            }
        }
        }
    }

    // skillOffer 弹窗在下方：复制 Prompt 安装法（粘贴技能全文发送）与它共用

    if (skillOffer != null) {
        val body = skillOffer!!
        val skillName = Regex("(?m)^name:\\s*(.+)$").find(body)?.groupValues?.get(1)?.trim()?.take(40) ?: "新技能"
        AppDialog(
            onDismissRequest = { skillOffer = null },
            title = { Text("保存为技能？") },
            text = {
                Text(
                    "检测到输入框内容像是技能包「$skillName」。保存后会出现在 Skill 库中，可随时开关使用；选择「仅粘贴」则原样留在输入框。"
                )
            },
            confirmButton = {
                DialogPrimary("保存为技能") {
                    if (engine.installSkill(skillName, body)) toast("技能「$skillName」已保存")
                    else toast("保存失败，请重试")
                    skillOffer = null
                }
            },
            dismissButton = {
                DialogGhost("仅粘贴") {
                    input = body
                    skillOffer = null
                }
            }
        )
    }

    // SkillHub 安装提示词：确认后由 App 下载 zip 并解压安装（不再交给模型调工具，避免二进制读取异常）
    if (skillUrlOffer != null) {
        val url = skillUrlOffer!!
        val installing = skillInstallStage != null
        AppDialog(
            onDismissRequest = { if (!installing) skillUrlOffer = null },
            title = { Text(if (installing) "正在安装技能" else "安装技能？") },
            text = {
                Column {
                    if (!installing) {
                        Text(
                            "检测到技能安装链接：\n$url\n\n将自动下载并安装，装好后到 Skill 库打开开关即可使用（重名会覆盖）。"
                        )
                    } else {
                        Text(
                            skillInstallStage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(8.dp))
                        val frac = skillInstallFrac
                        if (frac != null) {
                            LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth())
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = {
                if (!installing) {
                    DialogPrimary("下载并安装") {
                        skillInstallStage = "连接服务器"
                        skillInstallFrac = null
                        Thread {
                            val r = engine.installSkillFromUrl(url) { stage, frac ->
                                skillInstallStage = stage
                                skillInstallFrac = frac
                            }
                            main.post {
                                skillInstallStage = null
                                toast(r.getOrNull() ?: "安装失败：${r.exceptionOrNull()?.message ?: "未知错误"}")
                                if (r.isSuccess) skillUrlOffer = null
                            }
                        }.start()
                    }
                }
            },
            dismissButton = {
                if (!installing) {
                    DialogGhost("取消") { skillUrlOffer = null }
                }
            }
        )
    }

    if (showPicker) {
        ModelPickerSheet(
            engine = engine,
            currentModel = currentModel,
            onDismiss = { showPicker = false },
            onSwitched = { currentModel = engine.config?.model },
            onOpenSettings = onOpenSettings
        )
    }

    // 历史搜索（原「历史会话」列表升级）：输入关键词跨归档会话全文检索，命中可跳转到对应消息
    if (showHistory) {
        val sessions = remember(showHistory) { engine.archivedSessions() }
        LaunchedEffect(historyQuery) {
            if (historyQuery.isBlank()) {
                historyResults = emptyList(); historySearching = false; return@LaunchedEffect
            }
            historySearching = true
            delay(250) // 防抖：连续输入只在停顿后检索
            historyResults = withContext(Dispatchers.Default) {
                // 当前对话只算最后一条分隔线之后的消息（真正的当前话题）：
                // 分隔线之前的旧话题虽留在显示流里，但它们已是归档会话，交给归档检索，否则重复且标签误导
                val q = historyQuery.trim()
                val cur = mutableListOf<AgentEngine.SessionHit>()
                val topicStart = items.indexOfLast { it is ChatItem.Divider } + 1
                val curInfo = AgentEngine.SessionInfo(
                    "current", "当前对话",
                    items.drop(topicStart).count { it is ChatItem.User }, "现在"
                )
                for (i in topicStart until items.size) {
                    val role: String; val text: String
                    when (val it = items[i]) {
                        is ChatItem.User -> { role = "user"; text = it.text }
                        is ChatItem.Agent -> { role = "agent"; text = it.text }
                        else -> continue
                    }
                    val sn = engine.hitSnippet(text, q) ?: continue
                    cur.add(AgentEngine.SessionHit(curInfo, i, role, sn, text))
                }
                cur + engine.searchSessions(historyQuery)
            }
            historySearching = false
        }
        AppDialog(
            onDismissRequest = { showHistory = false },
            title = { Text("历史搜索") },
            text = {
                // 搜索框：新拟态凹陷，与技能页同款
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neuInset(RoundedCornerShape(UiRadius.Medium))
                ) {
                    BasicTextField(
                        value = historyQuery,
                        onValueChange = { historyQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
                        singleLine = true,
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (historyQuery.isEmpty()) {
                                    Text(
                                        "搜索历史对话内容",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                inner()
                            }
                        }
                    )
                }
                Spacer(Modifier.height(10.dp))
                when {
                    // 空查询：回退到原会话列表，浏览照旧
                    historyQuery.isBlank() -> {
                        if (sessions.isEmpty()) {
                            Text(
                                "还没有历史会话。点右上角「＋」开新话题时，当前对话会归档到这里。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.heightIn(max = 340.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(sessions, key = { it.id }) { s ->
                                    Surface(
                                        onClick = { viewingSession = s; viewingJumpIdx = -1; showHistory = false },
                                        shape = RoundedCornerShape(UiRadius.Small),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp)) {
                                            Text(
                                                s.title.ifBlank { "（空会话）" },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                "${s.timeLabel} · ${s.count} 轮对话",
                                                style = MonoStyle,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    historySearching -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("搜索中…", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    historyResults.isEmpty() -> {
                        Text(
                            "没有找到包含「${historyQuery.trim()}」的历史消息",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 14.dp)
                        )
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 340.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(
                                historyResults,
                                key = { "${it.session.id}#${it.msgIndex}" }
                            ) { h ->
                                Surface(
                                    onClick = {
                                        showHistory = false
                                        // 主页显示流保留了全部历史话题记录（含归档内容）：优先定位到主页当前对话里那条消息
                                        val itemIdx = items.indexOfFirst {
                                            (it is ChatItem.User && it.text == h.full) || (it is ChatItem.Agent && it.text == h.full)
                                        }
                                        if (itemIdx >= 0) {
                                            val rowIdx = buildDisplayRows(items).indexOfFirst { row ->
                                                when (row) {
                                                    is DisplayRow.One -> row.idx == itemIdx
                                                    is DisplayRow.Group -> row.entries.any { it.first == itemIdx }
                                                }
                                            }
                                            mainJumpIdx = itemIdx
                                            if (rowIdx >= 0) scope.launch { listState.animateScrollToItem(rowIdx) }
                                        } else {
                                            // 极端情况：显示流被清理，主页找不到原文 → 回退打开归档只读视图
                                            viewingSession = h.session; viewingJumpIdx = h.msgIndex
                                        }
                                    },
                                    shape = RoundedCornerShape(UiRadius.Small),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                h.session.title.ifBlank { "（空会话）" },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                h.session.timeLabel,
                                                style = MonoStyle,
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        HighlightSnippet(
                                            text = (if (h.role == "user") "我：" else "AI：") + h.snippet,
                                            query = historyQuery,
                                            style = MaterialTheme.typography.bodySmall,
                                            baseColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                DialogPrimary("关闭") { showHistory = false }
            }
        )
    }

    // 查看某条历史会话（只读；从搜索命中进入时定位并高亮目标消息）
    viewingSession?.let { s ->
        val msgs = remember(s.id) { engine.sessionChat(s.id) }
        val viewListState = rememberLazyListState()
        LaunchedEffect(s.id, viewingJumpIdx) {
            if (viewingJumpIdx in 1 until msgs.size) {
                // 命中定位：先滚到目标前一条，让目标消息不出现在列表最顶端被裁感
                runCatching { viewListState.scrollToItem(viewingJumpIdx - 1) }
            }
        }
        AppDialog(
            onDismissRequest = { viewingSession = null; viewingJumpIdx = -1 },
            title = {
                Text(
                    s.title.ifBlank { "（空会话）" },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                LazyColumn(
                    state = viewListState,
                    modifier = Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(msgs, key = { i, _ -> "m$i" }) { idx, (role, content) ->
                        val matched = idx == viewingJumpIdx
                        Surface(
                            shape = RoundedCornerShape(UiRadius.Small),
                            color = if (matched) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) else Color.Transparent,
                            border = if (matched) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) else null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Bubble(content, isUser = role == "user")
                        }
                    }
                }
            },
            confirmButton = {
                DialogPrimary("关闭") { viewingSession = null; viewingJumpIdx = -1 }
            }
        )
    }

    // 导出面板：格式选择 + 预览 + 保存（SAF 由 launchExport 接管）
    exportReq?.let { req ->
        ExportDialog(
            req = req,
            busy = exportBusy,
            onDismiss = { if (!exportBusy) exportReq = null },
            onExport = { fmt -> launchExport(fmt) }
        )
    }

    // 已发图片全屏预览：黑底 + 双指缩放/拖动，点按任意处关闭
    previewPath?.let { path ->
        ImagePreviewDialog(path = path, onDismiss = { previewPath = null })
    }

    // 「清除（含上下文）」确认：不可恢复，明确告知后果
    clearTarget.takeIf { it >= 0 }?.let { idx ->
        AppDialog(
            glass = true,
            onDismissRequest = { clearTarget = -1 },
            title = { Text("清除这条消息？") },
            text = {
                Text(
                    "将从对话页移除，并让模型彻底忘记这段上下文。此操作不可恢复；如需保留，请选「删除（仅对话页）」。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                DialogPrimary("清除", danger = true) { clearItem(idx); clearTarget = -1 }
            },
            dismissButton = {
                DialogGhost("取消") { clearTarget = -1 }
            }
        )
    }

    // 敏感操作确认（原型：允许执行 / 拒绝）
    pendingConfirm?.let { (cmd, respond) ->
        AppDialog(
            onDismissRequest = { respond(false); pendingConfirm = null },
            title = { Text("敏感操作待确认") },
            text = {
                Column {
                    Text(
                        "Agent 请求执行以下命令：",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(UiRadius.Small),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            cmd,
                            style = MonoStyle,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "命令可能影响系统状态且不可逆，请确认后再允许。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                DialogPrimary("允许执行") { respond(true); pendingConfirm = null }
            },
            dismissButton = {
                DialogGhost("拒绝") { respond(false); pendingConfirm = null }
            }
        )
    }
}
