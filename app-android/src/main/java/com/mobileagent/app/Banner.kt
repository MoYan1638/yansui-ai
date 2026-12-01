package com.mobileagent.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * 底部上浮通知 Banner（弹窗语言 ⑤）：从屏幕底部（底部导航栏上方）弹簧上浮进入，停留约 2.6 秒后落下。
 * 全局单例状态——任何页面调用 AppBanner.show(...) 即可，BannerHost 挂在根布局最上层。
 * 轻量提示替代 Toast：不打断操作、可点按提前收起。
 */
object AppBanner {
    var message by mutableStateOf<String?>(null)
        private set
    var serial by mutableStateOf(0)
        private set

    fun show(text: String) {
        message = text
        serial++
    }

    fun dismiss() {
        message = null
    }
}

/** 底部上浮的弹性规格（slide 动画用 IntOffset 位移） */
private val BannerSpring = spring<IntOffset>(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)

@Composable
fun BannerHost() {
    val msg = AppBanner.message
    val serial = AppBanner.serial
    val reduce = rememberReducedMotion()

    AnimatedVisibility(
        visible = msg != null,
        enter = if (reduce) fadeIn(tween(0)) else fadeIn(tween(MotionDur.QUICK)) + slideInVertically(BannerSpring) { it },
        exit = if (reduce) fadeOut(tween(0)) else fadeOut(tween(MotionDur.FAST)) + slideOutVertically(BannerSpring) { it },
        modifier = Modifier.fillMaxWidth()
    ) {
        val text = msg ?: ""
        // 每次新消息重置计时：停留 2.6 秒后自动收起；点按可提前收起
        LaunchedEffect(serial) {
            delay(2600)
            AppBanner.dismiss()
        }
        val dark = isSystemInDarkTheme()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // 提示放屏幕下方：让开系统导航条 + 底部标签栏（约 64dp），停驻在导航栏上方，不挡顶部标题也不压状态栏
                .navigationBarsPadding()
                .padding(bottom = 72.dp)
                .padding(horizontal = 14.dp, vertical = 6.dp)
                .shadow(10.dp, RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (dark) MaterialTheme.colorScheme.surfaceContainerHigh
                    else MaterialTheme.colorScheme.surface
                )
                .clickable { AppBanner.dismiss() }
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(android.R.drawable.stat_notify_chat),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
