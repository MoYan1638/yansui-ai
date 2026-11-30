package com.mobileagent.app

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 模型预设：全部为国内可直连端点（或本机），零谷歌依赖。
 * provider 用于归档各家 API Key —— 同一家换模型不用重填 Key。
 */
data class ModelPreset(
    val provider: String,
    val name: String,
    val baseUrl: String,
    val model: String,
    val desc: String,
    val window: String,
    val badges: List<String> = emptyList(),
    val vision: Boolean = false, // 是否支持图片输入（多模态）
)

/** 按 baseUrl 反推 Key 归属的厂商（切换模型时复用 Key） */
fun providerKeyOf(baseUrl: String): String {
    val u = baseUrl.lowercase()
    return when {
        u.contains("deepseek") -> "deepseek"
        u.contains("moonshot") || u.contains("kimi") -> "moonshot"
        u.contains("bigmodel") || u.contains("zhipu") -> "zhipu"
        u.contains("dashscope") || u.contains("aliyun") -> "qwen"
        u.contains("minimax") -> "minimax"
        u.contains("siliconflow") -> "siliconflow"
        else -> u.removePrefix("https://").removePrefix("http://").substringBefore('/')
    }
}

/** 供应商展示名，用于选择列表分组小标题 */
fun providerLabel(provider: String): String = when (provider) {
    "deepseek" -> "DeepSeek"
    "moonshot" -> "Kimi"
    "zhipu" -> "智谱 GLM"
    "qwen" -> "通义千问"
    "minimax" -> "MiniMax"
    "siliconflow" -> "硅基流动"
    else -> provider
}

object ModelPresets {
    // 按供应商分组排列：同一家换模型不用重填 Key，聚在一起更好找
    val all = listOf(
        // DeepSeek
        ModelPreset(
            provider = "deepseek", name = "DeepSeek-V3.2",
            baseUrl = "https://api.deepseek.com/v1", model = "deepseek-chat",
            desc = "通用对话 + 工具调用，便宜够用", window = "128K",
            badges = listOf("推荐", "低价")
        ),
        ModelPreset(
            provider = "deepseek", name = "DeepSeek-R1",
            baseUrl = "https://api.deepseek.com/v1", model = "deepseek-reasoner",
            desc = "先思考再回答，慢一点但更稳", window = "128K",
            badges = listOf("推理")
        ),
        ModelPreset(
            provider = "deepseek", name = "DeepSeek-V4 Flash",
            baseUrl = "https://api.deepseek.com/v1", model = "deepseek-v4-flash",
            desc = "新一代旗舰，比 V3 更快更便宜", window = "128K",
            badges = listOf("新", "低价")
        ),
        ModelPreset(
            provider = "deepseek", name = "DeepSeek-V4 Vision",
            baseUrl = "https://api.deepseek.com/v1", model = "deepseek-v4-flash-vision-exp",
            desc = "DeepSeek 视觉版，截图文档都能读", window = "128K",
            badges = listOf("新"), vision = true
        ),
        // Kimi
        ModelPreset(
            provider = "moonshot", name = "Kimi K2",
            baseUrl = "https://api.moonshot.cn/v1", model = "kimi-k2-0905-preview",
            desc = "长文与代码，原生多模态可看图", window = "256K",
            badges = listOf("长上下文"), vision = true
        ),
        ModelPreset(
            provider = "moonshot", name = "Kimi K2.7",
            baseUrl = "https://api.moonshot.cn/v1", model = "kimi-k2.7-code",
            desc = "看图写代码都强，长上下文", window = "256K",
            badges = listOf("长上下文"), vision = true
        ),
        // 智谱 GLM
        ModelPreset(
            provider = "zhipu", name = "GLM-4.6",
            baseUrl = "https://open.bigmodel.cn/api/paas/v4", model = "glm-4.6",
            desc = "中文理解强，工具调用稳定", window = "128K"
        ),
        ModelPreset(
            provider = "zhipu", name = "GLM-5.1",
            baseUrl = "https://open.bigmodel.cn/api/paas/v4", model = "glm-5.1",
            desc = "智谱最新旗舰", window = "128K",
            badges = listOf("新")
        ),
        ModelPreset(
            provider = "zhipu", name = "GLM-4.7",
            baseUrl = "https://open.bigmodel.cn/api/paas/v4", model = "glm-4.7",
            desc = "日常够用，性价比高", window = "128K",
            badges = listOf("低价")
        ),
        ModelPreset(
            provider = "zhipu", name = "GLM-4.6V",
            baseUrl = "https://open.bigmodel.cn/api/paas/v4", model = "glm-4.6v",
            desc = "智谱视觉版，截图 / 文档 / 图表都能读", window = "128K",
            vision = true
        ),
        ModelPreset(
            provider = "zhipu", name = "GLM-4.6V Flash",
            baseUrl = "https://open.bigmodel.cn/api/paas/v4", model = "glm-4.6v-flash",
            desc = "智谱视觉版，轻快够用", window = "128K",
            vision = true
        ),
        // 通义千问
        ModelPreset(
            provider = "qwen", name = "通义千问 Plus",
            baseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1", model = "qwen-plus",
            desc = "阿里云节点，国内延迟低", window = "128K"
        ),
        ModelPreset(
            provider = "qwen", name = "通义千问 Flash",
            baseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1", model = "qwen3.8-flash",
            desc = "响应快、延迟低，适合闲聊", window = "256K",
            badges = listOf("快", "低价")
        ),
        ModelPreset(
            provider = "qwen", name = "通义 VL",
            baseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1", model = "qwen-vl-max",
            desc = "阿里视觉版，图片理解稳定", window = "32K",
            vision = true
        ),
        ModelPreset(
            provider = "qwen", name = "通义 VL Flash",
            baseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1", model = "qwen3-vl-flash",
            desc = "阿里新一代视觉，快且稳", window = "256K",
            badges = listOf("新"), vision = true
        ),
        // MiniMax
        ModelPreset(
            provider = "minimax", name = "MiniMax-M3",
            baseUrl = "https://api.minimaxi.com/v1", model = "MiniMax-M3",
            desc = "百万字超长上下文，读长文档", window = "1M",
            badges = listOf("长上下文")
        ),
        ModelPreset(
            provider = "minimax", name = "MiniMax M2",
            baseUrl = "https://api.minimaxi.com/v1", model = "MiniMax-M2",
            desc = "多模态与语音见长", window = "200K",
            vision = true
        ),
        // 硅基流动
        ModelPreset(
            provider = "siliconflow", name = "硅基流动",
            baseUrl = "https://api.siliconflow.cn/v1", model = "deepseek-ai/DeepSeek-V3",
            desc = "聚合平台，一个 Key 调用上百款模型；模型名可在设置页自由改", window = "64K",
            badges = listOf("聚合")
        ),
        ModelPreset(
            provider = "siliconflow", name = "硅基流动 · VL",
            baseUrl = "https://api.siliconflow.cn/v1", model = "Qwen/Qwen2.5-VL-72B-Instruct",
            desc = "聚合平台视觉模型，一个 Key 直接看图", window = "32K",
            badges = listOf("聚合"), vision = true
        ),
        ModelPreset(
            provider = "siliconflow", name = "硅基流动 · Qwen3-VL",
            baseUrl = "https://api.siliconflow.cn/v1", model = "Qwen/Qwen3-VL-8B-Instruct",
            desc = "聚合平台视觉，轻量省额度", window = "32K",
            badges = listOf("聚合"), vision = true
        ),
    )

    /** 顶栏展示名：命中预设用预设名；否则在自定义供应商里按模型名找自定义片名；都没有就原样显示模型 id */
    fun displayName(model: String?, customProviders: List<com.mobileagent.app.CustomProvider> = emptyList()): String {
        if (model == null) return "暂未选择模型"
        all.firstOrNull { it.model == model }?.let { return it.name }
        customProviders.firstOrNull { it.model == model }?.let { return it.name }
        return model
    }
}

// ---------- 模型选择弹层 ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelPickerSheet(
    engine: AgentEngine,
    currentModel: String?,
    onDismiss: () -> Unit,
    onSwitched: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    var askKeyFor by remember { mutableStateOf<ModelPreset?>(null) }
    var showCustom by remember { mutableStateOf(false) }
    // 纯文本 / 多模态 分段切换：默认跟随当前模型的能力
    var visionOnly by remember { mutableStateOf(ModelPresets.all.firstOrNull { it.model == currentModel }?.vision == true) }
    val shown = ModelPresets.all.filter { it.vision == visionOnly }
    // 已保存的自定义供应商：主页选择器同步展示（和设置页同一份存储）
    val customList = remember { engine.listCustomProviders() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    fun pick(p: ModelPreset) {
        if (engine.keyFor(p.provider).isNullOrBlank()) {
            askKeyFor = p
        } else if (engine.switchModel(p)) {
            onSwitched()
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("选择模型", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.weight(1f))
                Text(
                    "${shown.size} 个" + if (customList.isEmpty()) "" else " · ${customList.size} 个自定义",
                    style = MonoStyle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(6.dp))

            // 纯文本 / 多模态 切换
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !visionOnly,
                    onClick = { visionOnly = false },
                    label = { Text("纯文本") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    )
                )
                FilterChip(
                    selected = visionOnly,
                    onClick = { visionOnly = true },
                    label = { Text("多模态") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
            Spacer(Modifier.height(8.dp))

            // 按供应商分组，组间加小标题（分段后同厂商的行仍相邻，不跨段插入）
            shown.forEachIndexed { index, p ->
                val newGroup = index == 0 || shown[index - 1].provider != p.provider
                if (newGroup) {
                    Text(
                        providerLabel(p.provider),
                        style = MonoStyle,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = if (index == 0) 4.dp else 12.dp)
                    )
                }
                ModelRow(
                    preset = p,
                    selected = p.model == currentModel,
                    onClick = { pick(p) }
                )
            }

            // 已保存的自定义接口：一键切回，无需重新填参数
            if (customList.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Text(
                    "自定义",
                    style = MonoStyle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
                customList.forEach { cp ->
                    val selected = cp.model == currentModel
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .background(
                                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                else Color.Transparent,
                                shape = RoundedCornerShape(UiRadius.Medium)
                            )
                            .pressScale(onClick = {
                                // Key 已在保存时按厂商存好（可为空，本地接口）；直接切配置
                                val k = engine.keyFor(providerKeyOf(cp.baseUrl)) ?: ""
                                engine.saveConfig(cp.baseUrl, k, cp.model, engine.config?.maxRounds ?: com.mobileagent.core.ModelConfig.DEFAULT_MAX_ROUNDS)
                                onSwitched()
                                onDismiss()
                            })
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(
                                    brush = Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f),
                                            MaterialTheme.colorScheme.surfaceVariant
                                        )
                                    ),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "编辑模型", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(cp.name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                cp.model,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selected) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = "当前",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Spacer(Modifier.width(18.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pressScale(onClick = { showCustom = true })
                    .padding(horizontal = 6.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Edit, contentDescription = "配置自定义模型", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("配置自定义模型", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "自填接口地址 / 模型名 / Key，任意 OpenAI 兼容服务",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            TextButton(
                onClick = { onDismiss(); onOpenSettings() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("在设置页管理 · 支持微调模型名", style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(6.dp))
        }
    }

    // 首次连某家厂商：补 Key
    askKeyFor?.let { p ->
        ApiKeyDialog(
            preset = p,
            onDismiss = { askKeyFor = null },
            onConfirm = { key ->
                if (engine.switchModel(p, key)) {
                    askKeyFor = null
                    onSwitched()
                    onDismiss()
                }
            }
        )
    }

    if (showCustom) {
        CustomModelDialog(
            engine = engine,
            onDismiss = { showCustom = false },
            onSaved = { showCustom = false; onSwitched(); onDismiss() }
        )
    }
}

@Composable
private fun ModelRow(preset: ModelPreset, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .background(
                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color.Transparent,
                shape = RoundedCornerShape(UiRadius.Medium)
            )
            .pressScale(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(
                    brush = Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                            MaterialTheme.colorScheme.surfaceVariant
                        )
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                preset.name.take(1),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(preset.name, style = MaterialTheme.typography.bodyLarge)
                preset.badges.forEach { b ->
                    Spacer(Modifier.width(6.dp))
                    Badge(b, highlighted = b == "推荐" || b == "离线")
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                preset.desc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            preset.window,
            style = MonoStyle,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (selected) {
            Spacer(Modifier.width(6.dp))
            Icon(
                Icons.Filled.Check,
                contentDescription = "当前",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        } else {
            Spacer(Modifier.width(24.dp))
        }
    }
}

@Composable
private fun Badge(text: String, highlighted: Boolean) {
    val color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = Modifier
            .border(0.5.dp, color.copy(alpha = 0.35f), RoundedCornerShape(UiRadius.Small))
            .padding(horizontal = 5.dp, vertical = 1.dp)
    ) {
        Text(text, style = MonoStyle, fontSize = 9.sp, color = color)
    }
}

@Composable
private fun ApiKeyDialog(preset: ModelPreset, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var key by remember { mutableStateOf("") }
    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text("连接 ${preset.name}") },
        text = {
            Column {
                Text(
                    "该模型需要 ${preset.provider} 的 API Key，填一次即可（换同家模型不用再填）。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = key,
                    onValueChange = { key = it },
                    label = { Text("API Key") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(UiRadius.Medium),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )
                Spacer(Modifier.height(8.dp))
                Text(preset.baseUrl, style = MonoStyle, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(key) }, enabled = key.isNotBlank()) { Text("连接") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@Composable
private fun CustomModelDialog(engine: AgentEngine, onDismiss: () -> Unit, onSaved: () -> Unit) {
    var baseUrl by remember { mutableStateOf(engine.config?.baseUrl ?: "") }
    var model by remember { mutableStateOf(engine.config?.model ?: "") }
    var key by remember { mutableStateOf(engine.config?.apiKey ?: "") }

    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text("自定义模型") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = baseUrl, onValueChange = { baseUrl = it },
                    label = { Text("接口地址（OpenAI 兼容）") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(UiRadius.Medium)
                )
                OutlinedTextField(
                    value = model, onValueChange = { model = it },
                    label = { Text("模型名") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(UiRadius.Medium)
                )
                OutlinedTextField(
                    value = key, onValueChange = { key = it },
                    label = { Text("API Key（本地模型等可留空）") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(UiRadius.Medium)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    engine.setProviderKey(providerKeyOf(baseUrl), key)
                    engine.saveConfig(baseUrl, key, model, engine.config?.maxRounds ?: com.mobileagent.core.ModelConfig.DEFAULT_MAX_ROUNDS)
                    onSaved()
                },
                enabled = baseUrl.isNotBlank() && model.isNotBlank()
            ) { Text("保存并使用") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
