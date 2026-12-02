# 言岁AI · 经验教训备忘

> ⚠️ **第一规则（用户已强调多次，永久置顶）**：Obsidian vault（E:\WorkBuddyData\ObsidianVault）是 AI 的专属个人长期记忆。**每个任务开始前先读 vault 相关笔记（CONTEXT.md → 项目/偏好/环境主档）加载记忆；结束后写回新经验。做前读 + 做后写，固定动作，不等提醒。** 历史教训：规则追加在文件中部读不回来 = 等于没记（落地页部署乌龙、版本状态过期两个版本等事故均因此）。

## 2026-11-30 图片预览修复（v0.8.73）：解码失败是缩略图与"模型没收到图"的共同根因
- 现象：选图后输入栏灰块无缩略图；发出后气泡只有「[图片]」占位符；模型说只收到占位标记没收到图
- 排查链：缩略图与发送走同一个 `decodeScaledBitmap` → 解码失败返回 null → UI 灰块（无声失败）+ 发送时 `mapNotNull` 把失败的图静默跳过 → 请求只有文字；模型后来 read_file 翻了会话记录文件，看到里面存的「[图片]」占位标记才那样说（显示流≠API 请求，beginTurn 只进显示流，进 API 的是 loop.run 的 prompt+image_url 多段 content）
- 修法三层兜底：BitmapFactory → **ImageDecoder**（HEIF/宽色域，`ALLOCATOR_SOFTWARE` 避免 HARDWARE 位图压 JPEG 失败）→ **MediaStore.loadThumbnail**（云相册占位图本地无原图也能出小图）
- 附带改进：已发图缩略图落盘 `filesDir/img_cache/`（>300 张清最旧 100），会话流 msgEntry 加 "imgs" 字段存路径 → **重启后历史气泡里的图仍能显示**；解码失败 UI 标「无法读取」+ 发送后明说"本次仅发送了文字"，杜绝无声失败
- 规则：**后台线程静默跳过失败项是反模式**——要么重试要么显式告知，无声灰块/无声丢图用户一定当成 bug 来报
- 坑：git index.lock 残留（turn 中断所致）→ `tasklist | grep git` 确认无进程后直接删锁文件重试

## 2026-11-30 版本规划定稿
- 用户定：**0.x 全系 = 测试调试阶段，正式发布版本号用 v1.0.0**。0.8.x 继续迭代没问题，但心里要清楚这是公测性质；什么时候功能稳定、文案齐了，一把升 v1.0.0 对外正式发布（届时落地页/App 文案可从"低调"转正式）
- 已记入 Obsidian 项目/言岁AI.md 主档

## 2026-11-30 Obsidian 库定位重申（用户指示）
- 用户明确：**本地 Obsidian 库就是 AI 的专属知识库，重要信息/结论/项目进展/代码笔记要主动记进去**——与 CONTEXT.md「任务沉淀」规则一致，且语气是加强版：不等提醒、主动整理
- **2026-12-02 补充：做前也要读**——不仅出成果后写，接任务先查相关主档/偏好/踩坑笔记拿上下文，避免重复踩坑或与已定决策冲突（本次落地页部署乌龙即因没先读"官网与Vercel部署.md"）
- 文件操作规范（同日定）：改文件一律先 Read 再 Edit/Write，禁 shell 重定向追加
- 本轮已沉淀：`项目/言岁AI.md`（主档：状态/发版流程/技术速查/对外边界/事故复盘）、`项目/言岁AI/官网与Vercel部署.md`（含 Vercel token，本库不推公开仓库所以可存密钥）、仓库台账更新至 7 个公开仓库、用户偏好补 4 条决策
- 分工再确认：MEMORY.md = 追加式原始日志（随 mobile-agent 仓库推公开，**禁放密钥**）；Obsidian vault = 分类主档 + 密钥/敏感信息存放地（仅本地）

## 2026-11-30 官网上线：yansui.moyan06.icu（Vercel）
- 落地页独立仓库 **github.com/MoYan1638/yansui-landing**（index.html + icon.png + vercel.json；`mobile-agent/landing/` 同步留档），Vercel 项目名 yansui-landing
- 域名解析：DNSPod CNAME `yansui → cname.vercel-dns.com`（不是 A 记录；A 要固定 IPv4，Vercel 靠 CNAME 路由）；证书由 Vercel 在 DNS 生效后自动签发
- 验证链：nslookup CNAME 生效 → curl -I 返回 200 → curl 页面标题/版本 API 正常（releases/latest 拉到 v0.8.72）
- 流程坑：① Vercel CLI 装了但需 `--token`（dashboard /account/tokens 生成）② `gh repo create --push` 走 https 会撞 502 代理问题，push 一律用 `ssh://git@ssh.github.com:443/...` ③ `vercel domains add` 不接项目名参数，绑项目域名用 `vercel alias set <deployment> <domain>` 或 dashboard
- **安全**：Vercel token 按 user 要求长期保留，存放于本机 `C:\Users\24447\.vercel_token`（主目录、不在任何 git 仓库内）；**严禁**把 token 本体写进 MEMORY.md 或任何会推到公开仓库的文件——只记位置指针。使用：`vercel <cmd> --token $(cat ~/.vercel_token)`（bash）/ `--token $(Get-Content C:\Users\24447\.vercel_token)`（PowerShell）

## 2026-11-30 关于面板排版：品牌语独立成行（v0.8.72）
- 用户反馈品牌语和功能介绍挤在一行又长又闷 → 拆两行：品牌语「言赴岁安 · 让AI常伴」单独一行（primary 强调色 + Medium 字重，不加句号），功能介绍「把大模型装进口袋：…」另起一行灰色正文
- 规则：**品牌语和功能介绍永远分行**，品牌语不带标点收尾、用强调色，功能介绍才用正文灰

## 2026-11-30 App 对外地址换官网（v0.8.71）
- 关于面板原「开源地址：github.com/…」替换为「官网：yansui.moyan06.icu」，点击 openUrl 直达；与落地页方案 A（不宣传 GitHub）一致
- 规则：**App 内用户可见的地址一律用官网域名**；更新链路（update.json raw/镜像）、技能热更新、APK 下载等后台 GitHub 地址是机制不是露出，保持不动
- 官网域名定稿：yansui.moyan06.icu（待部署 Cloudflare Pages）

## 2026-11-30 落地页刷新跑到详情页：浏览器 scroll restoration
- 现象：在详情区刷新页面，回到的是详情区而不是首屏顶部。不是锚点残留，是浏览器默认 `history.scrollRestoration = 'auto'`（Chrome/Edge 会记住刷新前的滚动位置）
- 修法：单屏首屏类落地页统一加 `history.scrollRestoration = 'manual'` + `window.addEventListener('load', () => window.scrollTo(0, 0))`；锚点跳转（#details）不受影响，锚点导航时手动滚动由 `html { scroll-behavior: smooth }` 接管
- 注意：file:// 本地预览同样会触发，别误判为代码 bug

## 2026-11-30 落地页布局与文案边界（love 版骨架）
- 落地页 `landing/index.html` 按用户要求重排为 love.moyan06.icu 同款骨架：无导航、满屏 100svh 垂直居中首屏 = 徽章胶囊（发光圆点）→ 大标题 → 品牌语行（关键词青色高亮）→ 功能副行 → 免责小字 → 双按钮（立即下载主按钮 + 了解详情幽灵按钮锚点平滑滚动到 #details 详情区）；下滚才是特性卡 + 模型芯片 + 页脚
- PC 端密度经两轮收紧：Logo 56px、标题 clamp(26px,3vw,32px)、间距组件同步降档——用户对 PC 大字号敏感，落地页默认就按紧凑精致做
- 对外文案边界（用户明确）：① 不提「液态玻璃」卖点 ② 不宣传 GitHub/开源（方案 A：仓库公开但低调，下载按钮背后仍走 GitHub Release + gh-proxy，页面上无任何源码入口）③ 「自带 API Key」有歧义（像附赠 Key），改说「接入你自己的 API Key」
- 品牌语定稿：「言赴岁安 · 让AI常伴」，启动页/App 介绍卡/关于面板/落地页四处统一
- 落地页标题字体**定稿：思源宋体 900（Noto Serif SC）**，字距 6px；试过站酷小薇（ZCOOL XiaoWei，伴言落地页标题同款）被否——用户觉得言岁更适合厚重方正而非文艺纤细。字体走 fonts.loli.net 镜像（国内可达）+ unicode-range 分包按需加载，CDN 挂了自动退回系统宋体

## 2026-11-30 品牌语与落地页（保持公开/方案 A）
- **品牌语定稿：「言赴岁安 · 让AI常伴」**——此前定稿写在 Splash.kt，用户提醒"你忘了之前定的吗"才想起来；已统一到设置介绍卡 + 关于面板（v0.8.70）。**规则：App 文案改前先查 Splash.kt 和 MEMORY 里的品牌资产，别再自创标语**
- **开源决策：方案 A（保持公开但低调）**——不放源码入口、不宣传 GitHub；落地页撤掉导航 GH 链接和"查看全部版本"按钮，只留下载按钮（JS 从 GitHub API 自动取最新 Release APK 直链走 gh-proxy，发新版不用改落地页）。仓库转私有会导致 gh-proxy/update.json/Release 下载全失效，不可行
- 落地页：`mobile-agent/landing/`（index.html + icon.png，零依赖纯 CSS），深色+电光青+玻璃卡片；PC 端密度收过两档（用户嫌大）；特性区只讲 3 条：无账号接自己的 Key、多模态识图、Key 加密本地优先——**规则：对外文案不提"液态玻璃界面"卖点（用户明确删卡），也不宣传 GitHub（方案 A）**
- 部署计划：Cloudflare Pages 绑 yansui.moyan06.icu（免费免备案），等用户确认 DNS 托管位置；App 内更新地址暂仍指 GitHub，未迁自有域名

## 2026-11-30 v0.8.68 全量启动闪退：painterResource 不支持 AdaptiveIcon（重大事故复盘）
- **事故**：v0.8.68 打开即闪退，所有用户不可用。根因：设置主页介绍卡 `Image(painterResource(R.mipmap.ic_launcher))`——项目有 `mipmap-anydpi-v26/ic_launcher.xml`（自适应图标 XML），painterResource 只支持 VectorDrawable/位图，遇到 AdaptiveIcon XML 抛 `IllegalArgumentException: Only VectorDrawables and rasterized asset types are supported`；HorizontalPager `beyondViewportPageCount=2` 三页常驻 → 启动即组合 SettingsScreen → 介绍卡图标加载即崩，**用户不需要进设置页也会闪退**，所以表现为"打开就闪退"
- **为什么 0.8.66/0.8.67 没炸**：用户实际上没装这两版（0.8.65 → 0.8.68），崩溃一直存在只是没被真机跑过——**发版前真机冒烟（启动+进设置页）必须做**，编译+lint 过 ≠ 能跑
- **修复**：改 `ctx.packageManager.getApplicationIcon(ctx.packageName).toBitmap()`（androidx.core 的 Drawable.toBitmap 能画 AdaptiveIcon）+ remember 缓存 + null 兜底回退"言"字；避免任何对 AdaptiveIcon 的 painterResource
- **排查路径**：电脑没 PATH adb，但 `D:\Android\Sdk\platform-tools\adb.exe` 存在（还有 scrcpy 里一份）；`adb logcat -b crash -d` 崩溃缓冲区里混着其他 App 的旧崩溃，**按时间戳过滤才能拿到本次的 FATAL 头部**（grep "FATAL EXCEPTION" + Process 名不对——包名是 com.yansui.app 而 R8 栈帧仍是 com.mobileagent.app 类名）；启动 Activity 实际是 `com.yansui.app/com.mobileagent.app.MainActivity`（applicationId 与包名不同，am start 不能猜类名，用 `cmd package resolve-activity --brief` 查）
- **验证**：adb install -r + am start + pidof 存活 + 进设置页点击 + logcat 无新崩溃；screencap 全黑是息屏/MIUI 权限，不算验证失败
- **规则**：
  - **AdaptiveIcon XML 永远不能进 painterResource**；App 内显示应用图标一律 PackageManager.getApplicationIcon().toBitmap()
  - **发版流程加一步**：assembleRelease 后 adb 直连真机安装启动冒烟（无线调试已常连），通过再传 Release
  - 用户报"闪退"第一步就抓 logcat，别靠猜

## 2026-11-30 UI 现代化整备（配色层级/圆角归档/去硬描边）
- 用户要求"全面优化 UI、告别陈旧观感"。对着代码盘点后做了 6 项，全部低风险路径（主题一处改全局 + 批量小改），编译 lint 零 Error：
  1. **配色补层级**（Theme.kt）：补齐 M3 surfaceContainerLowest/Low/Container/High/Highest（夜 14171A→2C3138 递进、昼 FFFFFF→E6E7E3）+ primaryContainer/onPrimaryContainer（夜 14454A/B8E9EE、昼 DDF2E4/00391F，芯片/强调底用）+ outline 柔化（夜 33373D→3A4048）+ outlineVariant。surfaceContainer 系列参数需要 material3 1.2+，本项目支持
  2. **强调色降半档饱和**（色相不变）：夜 39C5CF→35B4C0、昼 4FBE7D→42B273——降饱和是"高级感"最低成本杠杆；背景纯色没动（玻璃采样依赖不透明背景）
  3. **圆角五档归档**：全 App 13 种尺寸 → 8/12/16/22/胶囊 五档（映射 5/6/7/9→8、10/14→12、18→16、20→22），用 MultiEdit replace_all 按完整字符串批量替换；聊天气泡不对称圆角（多参数调用）天然不会被单参数 replace_all 误伤；保留 Glass 默认 24、导航胶囊 26、Theme token
  4. **去硬描边**：20+ 处 `BorderStroke(1.dp, outline)` 全量 → `0.5.dp + alpha 0.35f`（统一成 SettingsCard 的软描边规范）；强调描边 1dp/0.55 → 0.5dp/0.30；Glass.kt 的 1dp 棱边渐变是液态玻璃组成部分，**不归为硬描边、不动**
  5. **Shapes 兜底**：MaterialTheme(shapes = AppShapes)（extraSmall 8/small 10/medium 14/large 20/extraLarge 26）——没显式 shape 的 TextButton/菜单自动继承柔和档位；显式 RoundedCornerShape 的组件不受影响
  6. **Typography 补齐**：titleSmall(SemiBold)/bodyLarge(24sp 行高)/bodySmall(18sp)/labelLarge(Medium)/labelMedium + 去默认 letterSpacing
- 规则：**新组件圆角只用 8/12/16/22 四档 + 胶囊**；描边只用 `0.5.dp + outline.copy(alpha 0.35f)`（结构）或 `0.5.dp + primary.copy(alpha 0.30f)`（强调）两档；芯片/强调底色优先 primaryContainer 而非 primary 直出

## 2026-11-30 LiquidNavBar 透镜指示器偏高 4dp
- 用户截图反馈：选中项的液态玻璃透镜气泡比导航栏偏高。根因：外层玻璃胶囊 `height(64).padding(4)` 内容区在 4~60dp，而透镜指示器 Box（56dp 高）在 BoxWithConstraints 里默认 TopStart 顶格摆放，正好高了 4dp——气泡压到胶囊上沿、"设置"文字贴透镜底边
- 修复：指示器加 `.offset(y = 4.dp)`（offset 不影响布局尺寸，graphicsLayer translationX 照常驱动横移）
- **坑：这个位置不能用 `.align(Alignment.CenterVertically)`**——编译报 "expected Alignment, actual Alignment.Vertical"，说明该 Box 的父 scope 并非 BoxScope（BoxWithConstraints 嵌套下的 align 语义不符合预期）；另外 Screens.kt 原来没 import `foundation.layout.offset`，用了要补
- 规则：**LiquidNavBar 里 64dp 胶囊 + 4dp padding 的结构，任何新增叠加层都要记得下移/内缩 4dp 对齐内容区**

## 2026-11-30 底部导航轻点"设置"返回详情页主页（状态上提 + 轻点/拖拽区分）
- 用户需求：详情页只能点左上角返回；要"轻点底部已选中的设置也能返回"；**长按滑动和点击切换页面不碰详情页**（留在之前的页面）
- 实现（Screens.kt）：
  - **状态上提**：`settingsSection`（rememberSaveable）从 SettingsScreen 提到 AppScaffold，SettingsScreen 改收 `section: Int` + `onSectionChange: (Int)->Unit` 参数，内部 `val currentSection = section` 只读，写入点全换 `onSectionChange(...)`。底部导航才摸得到详情页状态
  - **轻点/拖拽区分**（LiquidNavBar pointerInput）：drag 循环里累计 `moved += abs(x - lastX)`，松手时 `moved <= viewConfiguration.touchSlop` 算轻点——轻点已选中 Tab 调 `onTabTap(idx)`（AppScaffold 里只对 idx==2 && settingsSection>=0 回主页），轻点其他 Tab 照常 animateScrollToPage；拖拽路径完全不变。**onTabTap 参数带默认值 `{}` 逐层透传**：GlassNavBar → LiquidNavBar / GlassNavBarFallback（fallback 里原来 `if (!selected)` else 分支补 onTabTap）
  - 滑动切页、页面横滑不触发 onTabTap → 详情页保留，符合预期
- **坑（复犯）：MultiEdit 是原子的，一条 old_string 不匹配整个调用全部不生效**——这次签名修改失败后没重查，导致后续编辑引用了不存在的参数，编译报 6 个错（含类型推理把 lambda 参数推成 String 的连锁报错）。**教训：MultiEdit 返回 Error 时逐条确认哪些没应用，别假设部分成功**
- 版本：v0.8.67 / code 103

## 2026-11-30 弹窗锚点弹出动画 + Dialog 窗口错位根因（二次修正）
- 用户截图：API 教程弹窗"弹出动画在右下角卡一下再上来"。**先误判**为内容超高所致（只加了 LazyColumn 高度封顶）；用户再报**矮弹窗（问号帮助弹窗）也错位右下** → 真正根因：**Compose Dialog 窗口是 wrap-content 随内容自适应，内容入场/超高时窗口定位漂移**，矮高都会中招。高度封顶只治超高那一半
- **确定性修复：DialogProperties(usePlatformDefaultWidth=false) 让窗口恒定全屏**，弹窗卡片自己在 `Box(fillMaxSize, contentAlignment=Center)` 里居中（外层 horizontal 20dp 控宽）——窗口不动就无从漂移，矮高通吃；Surface 上加 no-op clickable 吃掉弹窗内点击防穿透、Box 的 clickable { requestClose() } 实现点空白关闭（全屏窗口没有"窗口外"，onDismissRequest 只剩返回键路径）
- 坑：改 Dialog 内容嵌套层级（去掉 AnimatedVisibility/加 Box）时**闭合大括号数量要同步重数**，少一个 `}` 直接 Syntax error
- 锚点弹出动画（用户需求"从哪里点的从哪弹出来，由小变大由隐渐显"）：
  - **全局触点记录**：`LastTapScreen.positionPx`（Dialogs.kt object）+ MainActivity 根 Box `pointerInput { awaitEachGesture { awaitFirstDown(requireUnconsumed=false) } }`——父层 Initial pass 先收到 down，任何子级点击都会先被记录；Dialog 是独立 window 收不到主 window 触摸，弹窗内点击不更新（预期）
  - **AppDialog 动画**（去掉 AnimatedVisibility/scaleIn）：单 `Animatable progress` 驱动 graphicsLayer——scale 0.7→1、alpha 0→1（tween 240 FastOutSlowInEasing），`transformOrigin` 由触点算：ox=(tapX-(screenW-w)/2)/w 归一化后 **coerceIn(0,1)**（截到弹窗范围内，方向感不变且不会把弹窗推出屏外）；退场反向 160ms 播完再 onDismissRequest
  - 全屏窗口方案下弹窗恒居中，(screenW-w)/2 就是水平 padding，归一化公式仍成立
- 规则：**AppDialog 是全 App 唯一弹窗通道，改动画/布局只动它一处**，所有页面自动生效

## 2026-11-30 设置页 M9 推进滑动 + M1 错峰入场 + 卡片按压反馈
- 用户挂载 ui-design-system skill 要求审查优化 + 做 M9/M1。审查结论：圆角(16dp 统一)/阴影(2dp 克制)/色彩对比 v0.8.64 已合规不动；缺口是按压反馈、入场动效、方向性转场——三项全用现有公共设施实现，零新依赖
- M9 推进滑动（Screens.kt 设置切页 AnimatedContent transitionSpec）：**按 targetState > initialState 分方向**——推进时详情页从全宽右侧推入、主页 slideOut 到 -it/4 让位；返回时主页从 -it/4 回位、详情页滑出到全宽右侧。300ms AppEasing，两页同曲线
- M1 错峰入场：新增 `StaggerIn(index)` 私有 Composable（Screens.kt，settingsSections val 上方）——双 Animatable（alpha 0→1 + translationY 6dp×1→0），`delay(index*40L)` 后 `animateTo`，tween 260ms AppEasing，包在 graphicsLayer 里只动合成层；介绍卡 index=0、分类卡 index=idx+1。AnimatedContent 切页会销毁重建内容 → 回主页自动重播，无需手动触发
- 按压反馈：介绍卡和分类卡的 `clickable` 全部换成公共 `Modifier.pressScale(onClick = ...)`（Dialogs.kt 里的扩展，scale 0.975/120ms，indication=null 自绘反馈），与 ModelPicker 行为一致
- 规则：**pressScale 是全 App 统一的卡片/行按压反馈**，新加可点卡片直接用它，别再写裸 clickable；**StaggerIn 只动 opacity/translationY**，别动 alpha modifier 链上的布局属性防重排

## 2026-11-29 发送键状态切换（M10）+ 动效适用性盘点
- 用户在 moyan-skills 新建了 `motion-prompts` skill（10 条微动效 prompt，四段式提示词骨架）。问"这个 skill 现在优化能用上吗" → 对着代码盘点结论（**下次别重复分析**）：
  - 已做且不重做：M4 指示条滑动（LiquidNavBar 由 PagerState 连续页码驱动，跟手+触觉，比提示词版还高级）；M2 点击波纹（发送键 pressScale + Compose clickable 自带 ripple）
  - 不适用聊天 App：M3 骨架屏（无网络列表加载）、M6 大标题滚动联动（聊天/设置页无该结构）、M8 柱状图（无图表）、M7 弹簧拖拽（无可拖拽面板）
  - 可做：M10 状态切换（本次做）、M9 推进滑动（设置切页目前是横滑，可升级右推入+旧页左移）、M1 列表依次淡入（设置分类卡错峰入场）
- M10 实现（`ChatScreen.kt` 发送键，约 1263 行）：原来 running 时颜色/阴影瞬切、↑ 静止 → 改为 4 条 `animate*AsState`（tween 220/200 + FastOutSlowInEasing）：`sendBg`/`sendFg`（primary↔surfaceVariant）、`sendGlow`（9f↔0f 控制 shadow elevation）、`sendIconFade`（running 时 ↑ alpha 淡出、CircularProgressIndicator alpha 淡入）
- 坑：图标 crossfade 用 `graphicsLayer { alpha }` 手搓两个属性、外面套固定尺寸 Box(30×26dp)，不用 AnimatedContent——**避免切态时按钮尺寸跳动**；↑ 和 spinner 都是合成层 alpha 动画，无重排
- 规则：**状态切换动效用 animateColorAsState/animateFloatAsState 连续插值，别用 if 直接切 color/elevation**；图标 crossfade 两个 alpha 反向插值 + 固定尺寸容器最稳

## 2026-11-29 设置主页应用介绍卡 + 关于面板
- 用户："顶上总感觉差点什么，加个应用/介绍之类" → 在设置主页分类入口卡上方加一张应用介绍卡：图标 + 言岁AI + 标语「你的随身 AI 助手」+ v$currentVer，右侧 ›；点击弹关于面板（AppDialog：简介/版本/开源地址，地址用 openUrl(ctx, "https://github.com/MoYan1638/yansui-ai") 走应用内浏览器）
- 卡样式跟分类入口卡一致（Surface + BorderStroke 0.35 + elevation 2 + 16dp 圆角），文字用 bodySmall/onSurfaceVariant 弱化，不抢五个分类焦点
- 图标先用了「言」字占位，用户要求"改为应用图标" → 直接 `Image(painter = painterResource(R.mipmap.ic_launcher), contentDescription=..., modifier=Modifier.size(34.dp))`。图标资源：`app-android/src/main/res/mipmap-*/ic_launcher.png`（深色圆角方块 + 白色对话气泡 + 星芒），manifest 也引 @mipmap/ic_launcher；有 ic_launcher_round / _fg / _bg 备用
- 规则：**展示应用自身图标直接用 R.mipmap.ic_launcher，别手搓文字/字母占位**；Screens.kt 原本没 import Image/painterResource，按需补

## 2026-11-29 设置页分类导航（v0.8.65）
- 用户要设置页按分类组织：主页只显示分类入口，点进去才是该类详情页。先搭结构，视觉后面逐个优化
- 5 类：模型与接口(section0) / 对话与记忆(section1=会话+人设记忆两块) / 数据与备份(section2) / 系统与权限(section3=后台活跃+Shizuku+技能更新) / 更新与自动化(section4=应用更新+每周回顾+主动任务)
- 实现要点（**大 Composable 重构的通用手法**）：
  - 只加一个 `currentSection` (rememberSaveable, -1=主页) 控制渲染，**所有状态/effect/dialog 留在 SettingsScreen 顶层不动**——下载进度、权限刷新、备份等后台状态跨页不丢，且避免把几十个状态拆到子函数传参
  - 分区代码**不重排**，只在外层用 `if (section == N) {}` 包裹；同一类多块（对话与记忆的会话/人设记忆）用两个独立 if 同号，Compose 顺序渲染时都会显示
  - 主页/详情页用 `AnimatedContent(targetState=currentSection)` + slideInHorizontally/fadeIn 横滑切换
  - 详情页返回：`androidx.activity.compose.BackHandler(enabled = currentSection >= 0) { currentSection = -1 }` 拦截系统返回键回主页，不退出 App；顶栏另有 ‹ 返回按钮
  - 分类元数据 `settingsSections` 用 `listOf(标题 to 副标题)` 顶层 val，主页 forEachIndexed 渲染入口卡
- 坑：`rememberSaveable` + `mutableIntStateOf` 已在 Screens.kt import；BackHandler 用全限定名 `androidx.activity.compose.BackHandler` 免加 import
- 规则：**重构超大 Composable 做导航时，优先加一个 section 状态 + 条件包裹原分区，别真的把代码拆成多个函数**——状态全留顶层，改动最小、最安全、后台状态不丢

## 2026-11-29 视觉质感升级（v0.8.64）+ 待做功能方案
- 用户嫌 UI"没质感、很普通"。诊断根因：气泡/设置卡/弹窗/菜单全靠 1dp 描边撑平面块、无材质层次；字重全 Normal 无对比；圆角小且碎(4/10dp 混用)；真玻璃只在底栏/输入栏，主内容区纯色描边=两套语言拼一起
- 给了三方向（排版质感/光感玻璃/色调层次），选「排版+色调」合做，**用户明确要求保留液态玻璃**
- 关键约束：**液态玻璃组件一个字不动**（Screens.kt 的 LiquidNavBar/GlassNavBar drawBackdrop+vibrancy+blur+lens、ChatScreen.kt 输入栏 drawBackdrop、Glass.kt）；且**背景色不动**（appBackgroundBrush 是玻璃采样底，改背景=改玻璃观感），只提亮 surface 层拉色差
- 本轮改动（全在主内容区，不碰玻璃）：Theme.kt 提亮 DarkSurface(#17191D→#1C1F24)/DarkSurfaceHigh(#22252A→#272B32)、新增 AppTypography(标题 SemiBold+正文 lineHeight22)替换默认 Typography()；Bubble 去描边改 shadowElevation2dp+圆角18dp+用户气泡 alpha0.16；SettingsCard 圆角16dp+淡描边0.35alpha+shadow2dp；AppDialog 圆角22dp+淡描边+shadow18dp
- 规则：**玻璃与"普通卡片"是两套语言，做质感升级先界定哪些组件属于玻璃、坚决不动；玻璃采样背景色所以背景也不能动，靠提亮 surface 层拉层次**
- 待做功能方案（已列，用户未拍板先做哪个）：①重新生成(长按菜单，history 定位+截断重跑；带图消息因图片已剥离会退化纯文本，只对纯文本开放) ②对话搜索(历史会话弹窗加搜索框) ③字体大小(三档存本地+主题字号系数) ④设置页改分类导航(主页分类入口→二级详情页，状态留顶层防切页丢) ⑤单条对话导出(纯文本走 SAF，不做图片长截图) ⑥空会话引导卡片(示例问题点击填输入框)
- 顺序建议：先做 1/2/6（小见效快）→3/5→4（重构单独版本）。视觉先行已做(v0.8.64)，新功能按新风格长出来不返工

## 2026-11-29 决策：不上商店 / 独立激活先不搞 / 上下文压缩待做
- 用户决定：**先不上应用商店**，Shizuku 保留用于 GitHub 自分发。上商店是 Shizuku 的审核硬风险，但既然不上就不用管
- 上下文压缩：用户认可重要（省 token、防超窗口报错、防早期信息被挤出导致"忘事"）；现状只有图片剥离+字符粗估，没做自动摘要/按真实窗口算，列为待做低风险项（core 逻辑，不碰 UI）
- 独立激活（应用内自主激活）本质：App 内置 ADB 无线调试配对+连接协议，自己拉起 shell 服务，省掉装 Shizuku 和手动激活（截图方案自称"仅澎湃 OS 3 测过"）。代价：各家 ROM 无线调试行为不同=兼容性包袱、GPL 义务、与"移动端少 bug"原则冲突
- **关键澄清（用户易反复纠结）**：独立激活拉起的进程身份仍是 shell(uid 2000)，不是 App uid；权限看 uid 不看"谁启动的"。所以内置激活照样进不去 App 私有目录 `/data/user/0/<pkg>`(0700)，解决不了 error=13，也访问不了 App 数据。App 数据走自带的文件/记忆工具（App 进程内、有权限），与 shell 通道是两条独立的路——独立激活唯一收益是省装机/激活，不扩大访问范围
- 结局：用户了解收益/代价后决定**先不搞独立激活**。曾提议先做最小验证（配对+连接跑通看稳不稳），用户未采纳
- 规则：**解释权限问题先分清"谁启动的"和"以什么 uid 运行"——uid 才是权限依据**；用户对某功能反复纠结时，把"收益 vs 代价"摆清楚让他拍板，别一味劝退也别一味迎合

## 2026-11-29 多模态/视觉模型筛选（v0.8.51）
- 用户提的好设计：模型选择弹层加「纯文本 / 多模态」分段切换，比在长列表里找标记清楚得多
- 视觉模型预设复用各家已有 Key（provider 相同即可），不用用户重新申请：GLM-4.6V(zhipu)、qwen-vl-max(qwen)、Qwen2.5-VL(siliconflow)
- 坑：MultiEdit 改 import 块时 old_string 末尾若不带换行，新 import 会和下一行粘成 `widthimport` 这种编译错误——改 import 务必整块带换行替换


## 2026-11-29 弹窗统一样式（v0.8.49）
- Material3 默认 AlertDialog 观感差（大白方块+裸文字按钮），且无 border 参数难定制
- 方案：自绘 Dialog + Surface（24dp 圆角+描边+阴影），用 CompositionLocalProvider 给 title/text 槽补回 headline/body 样式
- 参数签名与 M3 AlertDialog 对齐后，全项目 sed 一行替换 19 处调用点零风险迁移


## 2026-11-29 四件套落地：纪念日/每周回顾/多模态/UI简约化（v0.8.45）
- 多模态消息的 content 是数组（[{type:text},{type:image_url}]），任何按字符串处理 content 的地方都要用 `(obj["content"] as? JsonPrimitive)` 安全转型——compressIfNeeded 里 jsonPrimitive 直接取数组会直接抛异常崩循环（chatPairs 早有处理，压缩这处漏了）
- 图片 base64 绝不能常驻上下文：只在当轮请求有效，onDone 后 finally 里把带图消息还原成纯文本再落检查点，否则 token 爆炸 + history.json 膨胀
- 发图压缩：inSampleSize 粗缩 + createScaledBitmap 精缩到 1280px / JPEG 80，图片选择用 ActivityResultContracts.GetContent（SAF 免权限）
- 纪念日提醒纯本地计算（AlarmManager 每日 09:00 + 年度日期滚动计算），不跑模型零成本；每周回顾跑模型才走 FGS 链路（复用 AgentTaskService，加 kind extra 区分）
- UI 简约化三板斧定案：长说明放标题右侧小「?」点击弹窗（用户指定形态：问号跟标题、解释走弹窗，不塞正文下方；半角问号，不用全角）、辅助字号统一 ≥12sp、气泡宽度 = 屏宽 × 0.82（不写死 dp）
- 措辞迭代：保存提示从「已清空·免鉴权模式」→「已保存·无密钥」→ 用户最终定「已清除该Key」——功能文案让用户选词，一次到位

## 2026-11-28 空 Key 支持免鉴权接口（v0.8.40，用户指出）
- 之前处处强制 Key 非空才能保存——但本地模型（Ollama/LM Studio）、免鉴权代理根本没有 Key。校验只能卡"必填项"（URL/MODEL），Key 应可选
- 空 Key 的语义 = "该接口无需密钥"：setProviderKey 空 → remove 该厂商记录；saveConfig 空 Key 不走 Keystore 加密（不造空密文）；providerKeys 同步 remove，keyFor 回显空
- 卡空 Key 的点共 5 处，改漏一处用户照样被挡：设置页保存校验、引导页下一步+测试连接按钮 enabled、自定义模型弹窗 enabled、引擎 setProviderKey。改这类校验要 grep isNotBlank/isBlank 全查
- 预设（内置云厂商）切模型仍要求 Key（switchModel 空返回 false 弹补填框），这个保留——云厂商确实需要；放开的是自定义/三行式入口

## 2026-11-28 数据备份/恢复（v0.8.39）
- 备份跨设备可用的关键：API Key 用 Android Keystore 加密，密钥绑设备/签名，密文换机后解不开。导出时必须把 Key 解密成明文随包走，恢复时用本机 Keystore 重新加密落盘（config.json 的 apiKey + keys.json 的全部 value）
- 明文 Key 进备份文件 → UI 必须明确提示"含明文 API Key、只存自己设备、不要外传"，这是安全取舍不是疏漏
- 备份走系统文件选择器 SAF（CreateDocument 建 zip / GetContent 选 zip），不需存储权限、兼容分区存储
- 防 Zip Slip：解压时 entry.name 归一化后不得 startsWith("..") 或 "/"，否则恶意包可覆盖私有目录外文件
- 恢复后磁盘变了但引擎内存还是旧的 → 必须重建 Activity（recreate）让全新 AgentEngine 从盘重载，否则界面显示的还是旧数据
- 恢复用原子写（writeTextCompat），进程被杀不留半截；manifest.json 带 format 标识 + version，防选错文件/旧包

## ⚠ 最高准则：这是手机 App，先用移动端视角审查，不要往电脑上偏（2026-11-28 用户明确要求）
## ⚠ 界面文案零术语：不向用户展示「免鉴权」「SAF」「Keystore」这类技术词，全部转成大白话（2026-11-29 用户反馈：免鉴权模式看不懂 → 改成「已清空」）
- 每次写/改/审查代码，第一步先问：手机进程随时会被冻结/杀（切后台、内存紧张、Doze、锁屏）、后台受限、网络会 WiFi↔流量切换、电量敏感、权限要运行时申请、屏幕小且触摸交互——桌面/网页里成立的做法在这里大多不成立
- 凡是从桌面/JVM/网页搬来的写法，默认当成有嫌疑，逐条按上面的移动端约束过一遍，而不是等用户提醒
- 高频踩坑点自查清单：
  - 长任务（>10s）：必须前台服务，绝不能 goAsync/普通线程（goAsync 只有约 10 秒窗口）
  - 文件落盘：必须原子写（.tmp + ATOMIC_MOVE），进程被杀不能留半截文件
  - 读系统/外部状态的 UI（电池白名单/权限/Shizuku）：挂 lifecycle ON_RESUME tick，从系统页返回要自动刷新
  - 网络：国内直连 GitHub 必失败，更新/技能下载走可用镜像 + 主源失败自动切备用
  - 后台定时：AlarmManager setAndAllowWhileIdle + 前台服务，重启后重排
  - 前台服务 Android 12+/14+ 启动限制：后台启动 FGS 会抛 ForegroundServiceStartNotAllowedException；豁免只有「精确闹钟 setExact」「电池白名单」「用户可见转换」等。setAndAllowWhileIdle 不算豁免！判断白名单走 FGS，否则 try-catch + goAsync 降级，绝不裸调
  - Manifest 声明 foregroundServiceType 后，API 34+ 的 startForeground 必须用带 type 的签名（ServiceCompat.startForeground(..., FOREGROUND_SERVICE_TYPE_DATA_SYNC)），否则 MissingForegroundServiceTypeException
  - JVM Stream.toList() 是 API 34/Java16+，minSdk 26 上老机型直接 NoSuchMethodError → 一律用 .collect(Collectors.toList())
  - Compose 里 mutableStateOf 声明必须 remember，否则重组丢状态
- 用户反复强调过这条，说明之前的审查还不够自觉——以后动手前先按此清单过一遍再写代码

## 2026-11-28 发布前 lint 体检（v0.8.33）
- `./gradlew :app-android:lintRelease` 必跑：抓到 3 个 Error 全是"桌面写法搬手机"——两处 Stream.toList()（历史列表/清空对话在 Android 8-13 崩溃）、一处 mutableStateOf 未 remember（引导页重组丢状态）
- 教训：assembleRelease 不跑 lint（只跑 lintVital），真正的 API 级别/Compose 检查要显式 lintRelease；用户要求"别等发布全是 bug"，以后每版发包前都跑一次
- warning 里多是依赖版本/图标/代码风格，可忽略；Error 才是崩溃级，必须清零

## 2026-11-27 设置页 Key 管理两坑（v0.8.21）
- 密钥字段回显必须掩码：存储加密≠显示安全，截图/旁观即泄露；Field 加 masked 参数 + 显示/隐藏切换（Visibility 图标在 icons-extended，不想加依赖就用文字按钮）
- 多厂商 Key 共存时，切换供应商必须同时换 key：`apiKey = engine.keyFor(providerKeyOf(url)) ?: ""`，否则上一家的 Key 会被保存到新厂商名下（错误绑定且实调会 401）
- Kotlin 语法坑：`trailingIcon = if (x) {{...} else null` 双大括号写法编译错，要写成 `if (x) { { ... } } else null` 分行

## 2026-11-27 技能热更新：源内容会变，下载必须校验
- 事故：用户检查更新把 love-companion 拉成了上游原版——当时远端 skills/love-companion 短暂停的是原版（另一条工作线推的 update 提交）
- 加固（SkillUpdater.kt）：①raw/mirror 请求带 `?t=<ms>` 破 CDN/镜像缓存；②SKILL.md 下载后校验头部含「移动端适配版」，否则中止且不动本地
- 规则：版本比对用 `!=` 而非大小比较，降级回移动版也能触发重装；远端同路径内容可能被多次覆盖，消费端必须做内容指纹校验

## 2026-11-27 网络：git push 被代理挡时用 GitHub API 兜底
- 现象：`git push` 持续 502/schannel 断连，但 `gh`（走 api.github.com）能通
- 兜底链路：
  - 发 release：`gh release create vX.Y.Z apk文件` 不受 git push 影响
  - 改单文件（如 update.json）：`gh api -X PUT repos/OWNER/REPO/contents/FILE -f content=<base64> -f sha=<旧sha>` 直接提交（先 `gh api .../contents/FILE --jq .sha` 取旧 sha）
  - 注意：API 提交会让本地落后远端一笔，之后 git push 会报 non-fast-forward，需先 pull --rebase；rebase 冲突通常只有 update.json（代码远端已有），`git checkout --theirs update.json && git add && git rebase --continue` 即可
  - git blobs/tree API 重建整个提交的方案在 Windows 命令行会超长且触发安全策略拦截，不要走

## 2026-11-27 液态玻璃导航：指示器盖住的内容必须在采样层里都有
- 结构：真实标签 Row 在下、透镜指示器 drawBackdrop 在上盖着画；透镜内容取自隐藏染色层（tabsBackdrop）
- 教训：隐藏染色层只录了图标、文字放了 `Text(" ")` 占位 → 指示器滑到哪，哪的标题就被玻璃盖住消失（v0.8.19 修复）
- 规则：凡是会被透镜/玻璃盖住重画的元素，隐藏采样层必须 1:1 录全套（图标+文字+字重），否则盖住即消失

## 2026-11-27 安全：API Key 加密存储
- Android Keystore 硬件密钥 + AES-256-GCM，密钥不出 TEE，备份/反编译拿不到
- 落盘格式 `enc:v1:<ivB64>:<ctB64>`；无前缀视为旧明文，读时兼容、写时升级（自动迁移）
- core 纯 Kotlin 模块不 import Android：加解密用钩子参数注入（`ModelConfig.load(path, decryptApiKey)`），实现放 App 层
- 教训：系统组件（com.android.providers.downloads）发的广播必须 RECEIVER_EXPORTED，NOT_EXPORTED 在 Android 13+ 会被拦（见 v0.8.15）

## 2026-11-28 上下文压缩丢 tool_calls → DeepSeek 400（v0.8.27）
- 事故：工具调用多次后请求全报 HTTP 400 "Messages with role 'tool' must be a response to a preceding message with 'tool_calls'"
- 根因：`AgentLoop.compressIfNeeded` 把早期 assistant 消息压成普通占位消息时丢掉 `tool_calls`，紧随其后的 tool 结果成孤儿
- 修复两处：①压缩 assistant 时保留原 `tool_calls` 字段（只压 content）；②`AgentEngine.loadHistory` 加载旧检查点时剔除前面没有 tool_calls 的孤儿 tool 消息，避免用户已损坏的会话继续报错
- 规则：OpenAI 兼容协议里 assistant(tool_calls) 与 tool(tool_call_id) 是严格配对，任何裁剪/压缩历史的操作都必须保配对

## 2026-11-28 代理只通 api.github.com 时的 push 路线
- 现象：Clash Verge 系统代理 53812，api.github.com 200 正常，但 CONNECT github.com:443 超时 → git push 502/Empty reply，gh release / API 正常
- 最稳兜底（比 Contents API 改单文件更完整）：`GIT_SSH_COMMAND="ssh -o BatchMode=yes" git push ssh://git@ssh.github.com:443/OWNER/REPO.git main:main`
  - SSH 走 443 复用 HTTPS 端口，绕开失效的 github.com CONNECT 规则
  - 首次需接受 host key（`StrictHostKeyChecking=accept-new`）
  - 本机 SSH 密钥读取会触发权限弹窗，需用户允许；被拒时当轮不要再重试
- 顺序：优先直推；不通先试 SSH 443；仍不行再用 gh release + Contents API 兜底

## 2026-11-28 更新下载"一直失败"根因 & 镜像选型（v0.8.29）
- 根因：AppUpdater.enqueueDownload 只用 release.urls.first()（GitHub 直连），国内手机直连 github release 必超时；镜像地址解析出来了却从没被使用，失败重试还是同一死地址 → "一直失败"
- 修复：①enqueueDownload 加 idx 参数；②新增 nextSource()；③Screens 加 appDlSrcIdx + onDownloadFailed(id,reason)，失败自动切下一源重下（用 id 比对防止广播与轮询双触发，切源前 remove 旧任务避免同名文件占用）；④下载按钮重置 idx=0
- 镜像实测（无代理模拟手机）：github 直连超时 0B；ghproxy.net 30s 仅 3.9MB（不稳，弃用）；gh-proxy.com 完整 8.7MB 可用 → 定为 apk 主源，github 直连降为备用
- 规则：update.json 里 apk 字段放国内可达镜像、apk_mirror 放 github 直连；UPDATE_MIRROR 也从 ghproxy.net 改 gh-proxy.com

## 2026-11-28 设置页系统状态从外部返回不刷新（v0.8.30）
- 现象：去系统设置开电池白名单/通知权限/Shizuku 授权后返回 App，设置页状态还是旧的，必须重进应用才刷新
- 根因：这些状态（isIgnoringBatteryOptimizations / checkSelfPermission / ShizukuGate）都是重组时直接读系统值，但从外部 Activity 返回不会触发本页重组；shizukuTick 只在点按钮时 ++
- 修复：SettingsScreen 顶部加 resumeTick，用 DisposableEffect + LifecycleEventObserver 监听 ON_RESUME 时 ++；三个状态分别 remember(resumeTick) / remember(shizukuTick, resumeTick) 依赖它，返回即刷新
- 规则：Compose 里凡是"读系统/外部状态"的 UI，都要挂一个 lifecycle ON_RESUME tick 驱动，否则从系统页返回不会更新

## 2026-11-28 代码审查修复（v0.8.31）
- 并行 tool_calls 清理 bug：AgentEngine.loadHistory 清理孤儿 tool 时原用单个 boolean（prevHadToolCalls），一条 assistant 带 N 个并行 tool_calls 时只保留第 1 条 tool 结果，第 2 条起被误删 → assistant 声明 N 个调用却剩 1 个结果，DeepSeek 仍 400。改成 pendingToolResults 计数，按声明数量逐条保留
- 定时任务上下文隔离：CronTaskReceiver 用独立 AgentEngine 但与 UI 共用 history.json，到点执行若用户正在聊天会互相覆盖丢对话。给 AgentEngine 加 ephemeralHistory 参数，定时任务用它 → loadHistory/saveHistory 直接 return，全新空上下文，不碰用户对话
- 清空长期记忆原无二次确认（不可恢复），补 AlertDialog 确认
- SkillUpdater 的 BASE_MIRROR 从 ghproxy.net（实测不稳）统一改 gh-proxy.com
- 规则：同一检查点文件不能被多个 AgentEngine 实例同时读写；孤儿 tool 清理必须按 tool_calls 数量计数，不能用布尔

## 2026-11-28 移动端特有坑（v0.8.32）
- 规则：审查 App 不能用桌面/网页思维——手机进程随时被系统冻结/杀（切后台/内存紧张/Doze），桌面开线程等几分钟没事，手机上必挂
- 文件写入非原子：writeTextCompat 原直接 Files.write 覆盖，写一半被杀 → 半截 JSON，下次启动解析失败 → 会话/密钥/配置全丢。改为写唯一后缀 .tmp 再 ATOMIC_MOVE 覆盖（不支持则普通 move），一处改 core/NioCompat 全仓库受益
- BroadcastReceiver.goAsync() 只有约 10 秒窗口，定时任务 result.get(6, MINUTES) 基本必被腰斩。改为前台服务 AgentTaskService（startForegroundService + 常驻通知），Manifest 加 FOREGROUND_SERVICE / FOREGROUND_SERVICE_DATA_SYNC 权限 + foregroundServiceType="dataSync"（Android 14+ 必须声明类型）；Receiver 只拉起服务
- 移动端长任务（>10s）一律前台服务，不要 goAsync/普通线程

## 2026-11-28 应用内浏览器替代跳系统浏览器（v0.8.34）
- 需求：API Key 官网教程点「打开官网」老跳系统浏览器，用户嫌麻烦要应用内打开
- 方案：不用 Chrome Custom Tabs——国内机型常无支持浏览器会 fallback 回外部，达不到"不跳出"。用独立 Activity + WebView 真正内置
- BrowserActivity.kt：顶栏(返回/标题/浏览器兜底) + 进度条 + WebView；JS/DOM storage 开(平台控制台登录需要)、禁 file 访问；shouldOverrideUrlLoading 里 http(s) 留应用内、tel/mailto 交系统、其他协议拦掉；返回键 goBack 能退则退否则 finish；Android 15 强制 edge-to-edge 顶栏加 statusBar inset
- 注册 Manifest：BrowserActivity exported=false；openUrl 改成 BrowserActivity.start，失败兜底外部 ACTION_VIEW
- 发包前 lintRelease 务必跑（已固化为规矩）；SSH push 用 ssh://git@ssh.github.com:443 显式 URL 推完后，本地 origin/main 跟踪引用不会自动更新会显示 ahead N（假象），git fetch 该 SSH URL 后 git update-ref refs/remotes/origin/main FETCH_HEAD 修正

## 2026-11-28 更新完成反复弹安装 + 安装包残留（v0.8.35）
- 现象：更新装好后仍反复弹系统安装器；系统通知栏一直挂着「下载完成」，点一下又弹
- 根因：下载任务成功后从没 dm.remove(id)，DownloadManager 的通知常驻且点通知会重发完成广播；resumeDownload 进设置页又读到同一个 SUCCESSFUL 旧记录重复拉起；autoInstall 无去重
- 修复：①新增 AppUpdater.afterInstallLaunched(ctx,id)=dm.remove(任务,通知随之消失)+清 pref；②Screens 加 autoInstall(f,id) 用 autoInstalledId 去重，三处自动拉起(广播/轮询/resume)统一走它；③手动「立即安装」按钮拉起后也调 afterInstallLaunched；④clearStaleApk 只删 cache/update.apk（私有目录那份由 dm.remove 删，不能手动删否则已下载未安装的包会被毁）
- 时序坑：cache/update.apk 不能拉起安装器当场删——安装器此刻可能还在读；留到下次进设置页 clearStaleApk 删

## 2026-11-28 弹安装的真正根源：历史通知堆积（v0.8.36，0.8.35 修复不彻底的补刀）
- 用户反馈装好后打开 App 仍弹安装。0.8.35 只清了「当前记录的那一个任务」，但 0.8.30~0.8.34 每次成功下载都留一条 DownloadManager 完成通知 + 任务，通知栏积了好几条，点任何一条都会打开对应 apk 重弹安装器；且清理逻辑只在进设置页触发，主界面根本跑不到
- 根治：MainActivity.onCreate 即调 AppUpdater.clearFinishedTasks(ctx, currentVer)——query 本应用全部下载任务（DownloadManager.query 天然只返回本 uid 的任务），从 COLUMN_TITLE 解析版本号（yansui-ai-x.y.z-release.apk），<= 当前版本或 FAILED 的 dm.remove（删任务+通知+安装包），> 当前版本的保留给 resumeDownload 弹安装
- 规则：**DownloadManager 任务完成通知的生命周期 = 任务本身**，remove 是唯一清理方式；凡是往通知栏发持久通知的组件（DownloadManager 等），清理必须放在「应用启动」而非「某个页面进入时」

## 2026-11-28 供应商「自定义…」片点击无反应（v0.8.37）
- 现象：设置页供应商片里点「自定义…」完全没反应
- 根因：providers 列表里自定义项的值是 ("" to "")，点击处理写成 `if (pair.first.isNotBlank())` 才切换，空地址被跳过；选中态 `sel = pair.first == baseUrl` 也让自定义地址永远不高亮
- 修复：区分 isCustom(pair.first.isBlank())，自定义点击→清空 baseUrl/model/apiKey 供手填，其余照旧切换；sel 用 usingBuiltIn 反推，地址不在内置厂商里就高亮自定义片
- 规则：列表里用「空值」当特殊项标识时，凡是 if(isNotBlank) 之类的守卫都会误杀它，特殊项必须单独分支处理

## 2026-11-28 自定义 API 持久化为可选供应商（v0.8.38）
- 需求：自定义 API 保存后应成为可选供应商片，切走回来能回显，可删除；不能"一保存就找不到"
- 实现：AgentEngine 新增 custom-providers.json（data/ 下），存 CustomProvider(name,baseUrl,model) 列表；Key 仍复用 keys.json 按 providerKeyOf(baseUrl) 加密存
  - upsertCustomProvider 按 baseUrl 归一去重；removeCustomProvider 同时删记录+删 Key+saveKeys
  - initialize 里 loadCustomProviders（ephemeral 跳过）
- UI：providers 列表 = 内置预设 + openai + 已存自定义 + 「自定义…」新增入口；用 customTick 状态在增删后重建；自定义片旁加 × 删除按钮 + 确认弹窗（删当前使用地址则回退默认 DeepSeek）；builtinUrls 集合判断保存时是否登记为自定义
- 规则：用户"新增的配置项"必须持久化并出现在可选列表里，不能只写当前配置就丢；删除配置要连带清理其关联数据（Key）

## 2026-11-29 模型预设扩充到 20 个（v0.8.52）
- 需求：用户问「DeepSeek 没有多模态吗」→ 确认 deepseek-v4-flash-vision-exp（官方 2026-08 上线，OpenAI 兼容 image_url+base64，与 App 多模态实现同套），随后要求「多加一些模型选择」
- 新增纯文本 5 个：DeepSeek-V4 Flash(deepseek-v4-flash)、GLM-5.1(glm-5.1)、GLM-4.7(glm-4.7)、通义千问 Flash(qwen3.8-flash)、MiniMax-M3(MiniMax-M3)
- 新增视觉 5 个：DeepSeek 看图(deepseek-v4-flash-vision-exp)、GLM-4.6V Flash 看图(glm-4.6v-flash 永久免费)、通义 VL Flash 看图(qwen3-vl-flash)、Kimi K2.7 看图(kimi-k2.7-code)、硅基流动 Qwen3-VL(Qwen/Qwen3-VL-8B-Instruct)
- 关键：全部沿用各自厂商已有 Key（providerKeyOf 按 baseUrl 归档），换同家模型不用重填；视觉模型走现成 send(imageBase64)/AgentLoop.run(imageDataUrl) 通道无需改引擎
- 查证要点：智谱 glm-4v/glm-4.5v 已在 2026-10 下架勿用，视觉用 glm-4.6v / glm-4.6v-flash；qwen3-vl-plus/flash/max 为新旗舰，qwen-vl-max 旧版仍在售
- 发包前 lintRelease 零 Error，SSH/直推后 gh release create v0.8.52 已发

## 2026-11-29 模型列表按供应商分组（v0.8.53）
- 需求：用户「相同供应商的放一起啊」——上一版新增模型全堆在末尾，DeepSeek 纯文本在开头 / 看图在中间 / V4 在末尾，散了
- 修复：ModelPresets.all 重排为按 provider 连续分组（DeepSeek→Kimi→智谱→通义→MiniMax→硅基流动），组内纯文本在前视觉在后；新增 providerLabel() 映射厂商中文名
- 分段坑：弹层有纯文本/多模态 FilterChip 切换，shown = all.filter{vision==visionOnly}。同一厂商的行可能跨两个分段，分组小标题必须基于过滤后的 shown 用 forEachIndexed 比较「上一个的 provider」来插入，不能基于 all 全量分组（否则某段里厂商标题缺失或错位）
- 保持每组内顺序稳定靠 all 的物理排序，不额外 sortBy（sortBy 会把纯文本/视觉打乱）

## 2026-11-29 移除设置页 OpenAI 供应商片（v0.8.54）
- 用户发现设置页 API 有 OpenAI 片但模型列表没有（两边不一致）。解释：OpenAI 国内直连不了，当初定的是全国内可直连端点，模型预设没纳入；设置页那条是硬编码进来的。给两个方向（加进列表需代理 vs 去掉片保持一致），用户选「去掉」
- 改动：Screens.kt 两处——providers 里 `builtin.add("openai" to (...))` 删除；builtinUrls 里 `+ "https://api.openai.com/v1"` 删除
- 保留：AgentEngine.kt:196 `else -> "openai"` 与 Screens.kt:711 `family = "openai"` 是 OpenAI 兼容协议的 family 默认值，跟供应商片无关，不能删
- 规则：用户说「去掉某供应商」时，只删展示/可选列表项，别动协议兼容层的 family 默认值——那是接口格式标识不是厂商

## 2026-11-29 顶栏显示"1"不是 bug，是配置里真实存的模型名（v0.8.55）
- 用户报：没选模型时右上角显示"1"，期望"暂未选择模型"
- 排查链：顶栏 Text(displayName(currentModel)) → currentModel = engine.config?.model → displayName(null) 返回"选择模型"，非 null 不匹配预设/自定义就原样显示 model id → 显示"1"说明 config.json 里 model 真的是"1"
- 全局核对所有 saveConfig/ModelConfig.save 调用点：参数全为强类型 String，无错位；引擎初始化无兜底写入 → "1"只能来自用户手填（测保存/自定义接口时在 MODEL 框填的）
- 修复：displayName(null) 文案「选择模型」→「暂未选择模型」（用户要求）；"1"本身不动——手填模型名原样显示是自定义接口的特性，无法也无须启发式判断"像不像模型名"
- 规则：用户报"显示了奇怪的值"时，先分清是渲染 bug 还是数据本身就是那个值（查数据源头，别急着改渲染）；文案类小改动也要走完整发包流程

## 2026-11-29 多模态模型名去掉「看图」后缀（v0.8.56）
- 用户截图指出：多模态分段里名字都带「看图」+「看图」徽章，双重冗余，且 GLM-4.6V Flash 那行徽章挤到窗口数字旁边溢出
- 改动：vision=true 的预设 name 全部去「看图」后缀（DeepSeek 看图→DeepSeek-V4 Vision、Kimi K2.7 看图→Kimi K2.7、GLM-4.6V 看图→GLM-4.6V、通义 VL 看图→通义 VL），badges 里的「看图」徽章也全删（Kimi K2 / MiniMax M2 / 硅基流动两片同样处理）
- displayName 按 model id 匹配，改 name 不影响老用户已选模型的顶栏显示（自动跟随新名）
- 规则：分段/过滤器已经表达的信息，条目名和徽章里不要再重复——冗余标注不仅啰嗦还会把行挤溢出

## 2026-11-29 预设里不写价格/时效性信息（v0.8.57）
- 用户问：GLM-5.1 标「限时免费」，不免费了还挂着不误导吗——对。GLM-4.6V Flash 的「永久免费」同理
- 改动：删「免费」徽章与 desc 里的「限时免费/永久免费」字样（GLM-5.1 desc→"智谱最新旗舰"，GLM-4.6V Flash desc→"智谱视觉版，轻快够用"）
- 规则：**预设元数据（名字/描述/徽章）里不写价格和时效性承诺**——App 里的文案随版本固化，价格随时会变，写死必过期误导；免费与否让用户看平台页面。「低价」这类相对稳定档位可以留，「免费」这类绝对承诺不行

## 2026-11-29 输入栏选图后溢出（v0.8.58）
- 用户截图：选图后输入栏白框鼓成大椭圆，左侧缩略图/右侧✕像被挤出弧线外
- 根因：输入栏玻璃 backdrop 的 shape 写死 Capsule()，胶囊半径=高度/2。平时只有一行输入框高度小正常；图片预览行/引用条把 Column 撑高后，Capsule 半径随高度膨胀，两端成大半圆把内容挤出去
- 修复：shape 改为按状态选——pendingImageUri==null && quotedText==null 用 Capsule()（单行保留药丸形），否则 RoundedCornerShape(22.dp) 固定圆角不随高度变。fallback 分支本来就是固定圆角不用动
- 规则：**Capsule/FullRound 形状别用在会动态变高的容器上**——半径跟着高度走，内容一多就鼓成椭圆溢出；多行场景用固定圆角 RoundedCornerShape，单行才用胶囊

## 2026-11-29 图片独立胶囊 + 一次多选多图（v0.8.59）
- 用户：图片预览不要挤在输入框里，单独做胶囊；且问能否一次传多张
- UI：图片预览从输入栏外壳内搬到外层 Column 的独立胶囊（Surface + RoundedCornerShape(18dp)），横排缩略图可横向滚动、每张右上角 ✕ 单独删、右侧 ✕ 清空全部；输入栏外壳恢复单行胶囊（shape 判断只看 quotedText）
- 多选：GetContent→GetMultipleContents，pendingImageUri/pendingThumb→pendingImages: List<PendingImage(uri,thumb)>，上限 9 张防撑爆；缩略图异步解码后按 uri 匹配更新 state（不能整体覆盖，否则后完成的回调会冲掉刚加的图）
- 协议链路：AgentLoop.run 新增 imageDataUrls: List<String>（content 数组里 forEach 塞多个 image_url），AgentEngine.send 新增 imageBase64s: List<String>；都放在旧单图参数之后并 `ifEmpty { 旧参数 }` 兜底，Main.kt/AgentTaskService 等旧调用点零改动
- stripImagesFromHistory 改 mapNotNull 只取非空 text，避免多张图留下多个空行；fallback 文案改通用「（图片已看过）」
- 规则：**扩展对外函数签名时新参数追加在末尾并用 ifEmpty{旧参数} 兜底**，能保住所有旧调用点不用改；异步任务回写列表 state 要按标识定位单项，别整体赋值

## 2026-11-29 键盘弹起时输入区空白过大（v0.8.60）
- 用户截图：键盘弹起后输入框/技能提示条离键盘一大截空白，中间露出消息文字
- 根因：AppScaffold 给自定义玻璃导航栏固定预留 navInset=86dp，输入栏无脑 `bottom = 8.dp + bottomInset`；但键盘弹起时 GlassNavBar 被键盘顶掉不可见，86dp 却还在，把输入区又多抬了一截
- 修复：ChatScreen 用 `WindowInsets.isImeVisible` 判断键盘，可见时 inputBottomInset=0.dp；输入栏 padding / LazyColumn contentPadding / 渐隐遮罩高度三处统一改用 inputBottomInset；两个气泡 spacedBy 6dp→3dp
- 坑：`WindowInsets.isImeVisible` 是实验性 API，ChatScreen 必须加 `@OptIn(ExperimentalLayoutApi::class)` 并 import，否则编译报 "The API of this layout is experimental"
- 规则：**给自定义底栏预留的 inset，键盘弹起时要归零**——imePadding 已把内容推到键盘上方，再叠加固定 navInset 会空出一大截；多个使用点要一起换，别只改输入栏

## 2026-11-29 收键盘时输入栏弹跳（v0.8.62）
- 现象：收回输入法时，输入栏先往上弹到导航栏位置、再落回输入栏位置，抖一下
- 根因：`isImeVisible` 是 boolean、翻转瞬时 → `inputBottomInset = if(imeVisible) 0.dp else bottomInset` 从 0 瞬间跳到 86dp；但外层 Column 的 `.imePadding()` 是跟随键盘的平滑动画。收键盘瞬间 imePadding 还没收缩、inset 已跳满，输入栏先弹上去，随后 imePadding 收缩才拉回 → 抖动
- 修复：inset 也走动画平滑过渡。用 `animateFloatAsState` 把 0→1 进度做 tween(200, FastOutSlowInEasing)，`inputBottomInset = bottomInset * progress`；三处使用点（contentPadding / 遮罩高度 / 输入栏 padding）共用这个值，无需各改
- 坑：本依赖组合（compose-bom 2026.09.00，只显式依赖 ui/material3、未单列 animation）下 `import androidx.compose.animation.animateDpAsState` 报 Unresolved reference；改用项目已验证可用的 `animateFloatAsState` + Dp*Float 规避，别再试 animateDpAsState
- 规则：**凡是和 imePadding 叠加的 inset，别用 boolean 瞬时值，要做成同节奏动画**——一个平滑一个跳变必然产生弹跳

## 2026-11-29 动效升级：弹窗动画 + 按压反馈（v0.8.63）
- 用户诉求："组件UI加动效，不然太死板"，但又一直强调简约。做法是盘点现有动画（导航切换/页面滑动/消息入场/光标闪烁/图片预览展开都已有）后，只补真正生硬的两处，不做大面积装饰动画
- AppDialog（Dialogs.kt，全项目十几处共用）加入场 fadeIn+scaleIn(0.94→1, 220ms) 和退场 fadeOut+scaleOut(0.96, 160ms)。退场靠内部 closing 状态：点遮罩/返回键 → requestClose 置 visible=false 播动画 → delay(170) 后调 onDismissRequest；确认/取消按钮由调用方直接改状态关闭，不走退场
- 通用按压缩放 `Modifier.pressScale(onClick, scale=0.975f)` 放 Dialogs.kt（同 package 直接用）：interactionSource.collectIsPressedAsState 驱动 animateFloatAsState(tween120)，graphicsLayer 缩放 + clickable(indication=null)。只用于裸 `.clickable` 的行（ModelPicker 的 ModelRow / 自定义供应商行 / 新增入口），Material 的 Button/TextButton/Switch 自带涟漪不动
- 不做 LazyColumn 逐项错峰淡入：滚动会反复触发、闪烁，和简约冲突
- 坑1：`pressScale { ... }` 尾随 lambda 会匹配到第二个参数 scale:Float → 编译报 "Float was expected"；必须写 `pressScale(onClick = { ... })` 命名参数
- 坑2：本依赖组合下 `import androidx.compose.animation.animateDpAsState` Unresolved；但 scaleIn/scaleOut/fadeIn/fadeOut/AnimatedVisibility 都能用（在 androidx.compose.animation 根包）
- 规则：**动效只补"硬切换"的交互点，且一处改全局受益的组件最优先（如共用弹窗）**；Material 自带反馈的组件别重复加；别为"动效"而大面积铺装饰动画

## 2026-11-29 移除底部「已启用」技能提示条（v0.8.61）
- 用户：底部常驻的「已启用 love-companion」提示条不要了
- 删除 ChatScreen 里独立玻璃气泡整块（backdrop/glass 分支 + 圆点 + MonoStyle 文本）、专用的 activeSkillNames() 函数、相关注释；spacedBy 保持 3dp（只剩图片胶囊和输入框之间）
- 规则：**底部输入区保持极简，不放常驻状态提示条**（技能启用状态在设置页看即可）；与「多模态名去『看图』后缀」「预设不写免费字样」同源——用户反复倾向去掉一切冗余标注，做 UI 时默认不主动加常驻提示

## 2026-11-29 诊断：run_command 报 error=13 Permission denied（未改代码）
- 用户截图：让 Agent 执行 `npx -y @tencent-weixin/openclaw-weixin-cli@latest install`，多条 run_command 失败，报 `IllegalStateException: Cannot run program "sh" (in directory "/data/user/0/com.yansui.app/files"): error=13, Permission denied`
- 排查：ShizukuGate.granted() 为 true 才会注入 commandRunner，所以 Shizuku 已授权；真正原因是 AgentEngine 把 ShizukuGate.run 的 workdir 传成 root（app 私有目录 filesDir），Shizuku 借的是 shell 用户身份，无权 cd 进只有 app UID 能进的 /data/user/0/<pkg>/，Java 启动进程 chdir 失败 → error=13。与网络/包/版本无关（截图里 registry 200、包存在、版本都对得上）
- 潜在修法：ShizukuGate.run 里若 workdir 位于 /data/user/ 或 /data/data/，fallback 到 /data/local/tmp 或传 null；文件读写走专门的 file 工具
- 关键限制：**即便修好工作目录，Android 无 Node/npm，npx 类桌面 CLI 命令在手机上仍跑不通**。用户真实目标若是装 openclaw-weixin-cli，正解是电脑终端执行那条 npx，与 App 无关。已向用户给出两条路径待选，暂未改代码
- 规则：**遇到 run_command 报错先看 workdir 和 Shizuku 身份**；error=13 + app 私有目录 = 权限问题不是环境问题。别顺着模型自己给的「环境无法执行命令」结论直接去改网络配置
- 关键澄清：`@tencent-weixin/openclaw-weixin-cli` 是**微信官方出品**（WeixinTeam / @tencent-weixin，微信内「微信 ClawBot」官方介绍页推荐，官方接入指南确认是腾讯官方外部插件），但它是 **OpenClaw**（跑在电脑/服务器上的独立 AI 网关）的微信通道插件——截图原文写明"在运行 OpenClaw 的设备安装插件"。正确用法是在 OpenClaw 所在设备终端执行、再用手机微信扫码授权。言岁AI 不是 OpenClaw、没有 Gateway 也没有 Node，这套命令跟它无关、装不上。**问题不在命令真假（它是官方正规命令）而在运行错了地方**。用户"想连接微信"若指让言岁AI 本身在微信聊天，属另一个工程（个人号接入有封号风险），别误当成装个插件就行
- 结局：用户了解两种方案后决定**不做微信连接**，言岁AI 保持现状，无需任何改动

## 2026-11-28 自定义 API 持久化为可选供应商（v0.8.38）
- 需求：自定义 API 保存后应成为可选供应商片，切走回来能回显，可删除；不能"一保存就找不到"
- 实现：AgentEngine 新增 custom-providers.json（data/ 下），存 CustomProvider(name,baseUrl,model) 列表；Key 仍复用 keys.json 按 providerKeyOf(baseUrl) 加密存
  - upsertCustomProvider 按 baseUrl 归一去重；removeCustomProvider 同时删记录+删 Key+saveKeys
  - initialize 里 loadCustomProviders（ephemeral 跳过）
- UI：providers 列表 = 内置预设 + openai + 已存自定义 + 「自定义…」新增入口；用 customTick 状态在增删后重建；自定义片旁加 × 删除按钮 + 确认弹窗（删当前使用地址则回退默认 DeepSeek）；builtinUrls 集合判断保存时是否登记为自定义
- 规则：用户"新增的配置项"必须持久化并出现在可选列表里，不能只写当前配置就丢；删除配置要连带清理其关联数据（Key）

## 2026-11-30 v0.8.74/v0.8.75 图片高清预览 + Markdown 渲染
- 图片全屏预览：点气泡缩略图 → 黑底 Dialog（双指缩放 1~5x + 拖动 + 点按关闭）
  - 坑：预览初版直接加载落盘缩略图（320px/JPEG72）→ 全屏糊；修复=发送时后台另落盘 2048px/JPEG88 高清图（f 前缀命名约定），预览按 t→f 反查，旧消息回退缩略图；点开时高清未写完则 1.2s 后自动换图
- Markdown 渲染：AI 回复气泡接入自写轻量渲染器（无三方依赖，避免 maven 网络坑）：块级=标题#/列表/引用>/代码块```/分割线---；行内=**粗**/*斜*（要求无空格防误伤乘号）//`码`；未闭合符号原样保留；解析套 runCatching 失败回退原文
  - 坑：Compose FontStyle 在 androidx.compose.ui.text.font 包，不在 text.style
- 工具坑（连续犯 7 次）：Bash 工作目录每条命令后重置，./gradlew 与裸 git 反复 not found/not a git repository；对策=git -C <abs>、gradlew 用 <abs>/gradlew -p <abs>，或命令开头显式 cd &&；同一命令失败后禁止原样重试
- 冒烟标准动作补全：am start 的 Activity 全名是 com.yansui.app/com.mobileagent.app.MainActivity（包名≠命名空间），写错报 "Activity does not exist" 而非崩溃
- v0.8.76 滚动修复（两层坑）：① 时序——恢复历史 effect 先把 seenSize 设成 items.size，items.size 监听 effect 判断「变大」恒假，滚动分支永不执行 → 打开停在顶部；对策=在加载 effect 里直接跳。② Compose 坑——LazyListState.scrollToItem(lastIndex) 语义是「末条顶边对齐视口顶」，末条比屏高（长 Markdown 回复）时不会被钳制到底，视觉上停在半截；对策=snapToChatEnd：scrollToItem 后 while(canScrollForward) scrollBy(viewportEndOffset) 续滚。另 rememberLazyListState 在旧版无 isScrolledToTheBottom()，用 canScrollForward 判断
- gh release create 与 git push 走的通道可用性不同：git push 502 时 gh 往往还能用；先建 release 后补 push 也行
- v0.8.77 文件附件：📄 按钮（SAF GetContent */*）→ 后台线程读字节（≤200KB；控制字符/替换符占比>5% 判二进制拒绝）→ PendingFile(name,content)；发送时附件全文拼 prompt 尾部（<file> 围栏包裹防格式冲突），气泡只显文件名胶囊（ChatItem.User.files）；至多 3 个
  - 坑：ChatScreen 局部 fun toast 声明位置在文件后段，lambda 里引用会 Unresolved —— 局部函数必须先声明后引用，把 toast 提到 keyboard 声明后
- v0.8.78 导出功能：单条（长按菜单「导出为文件」）+ 整段对话合并（顶栏「⇪ 导出」，用户/AI/工具分角色标注）
  - 格式实现零三方依赖：TXT/MD 原文；PDF=android.graphics.pdf.PdfDocument+StaticLayout.Builder 分页（A4 595x842pt，标题/正文/等宽代码三档画笔）；DOCX=手写最小 OOXML（zip 三文件：[Content_Types].xml/_rels/.rels/word/document.xml，Word/WPS 可开，python 已验证结构合法）
  - 坑1：TextPaint 在 android.text 包不是 android.graphics；Paint 没有 copy()，不同样式要独立建画笔
  - 坑2：ActivityResultContracts.CreateDocument 的 MIME 在构造时固定（remember 不重建），一种格式一个 launcher
  - 坑3：Kotlin 局部函数/变量不允许前向引用（后声明的 fun 不能在前面 lambda 里用）——导出字节大小直接在 runCatching 里 return 出来，别另开 helper
  - 安全写文件用 openOutputStream(uri, "wt")（w=truncate，防旧内容残留）

## 2026-11-30 v0.8.80 四合一：Markdown 增强 / 停止生成 / 分享接收 / SkillHub
- Markdown 增强：Code 块带 lang（解析 ``` 后缀）+ 一键复制（LocalClipboardManager + ✓ 状态 1.5s 复原）；表格解析（| 表头 + |---| 分隔线判定，竖线行不像表格则落回段落），列宽 weight(1f) 均分
- 停止生成：AgentEngine @Volatile cancelRequested + turnThread，cancelTurn() 置位+interrupt；AgentLoop.run 加 shouldCancel 回调（每轮开始/每个工具执行前检查，抛 TurnCancelled）；catch 里若 cancelRequested → history 合成 assistant「（本轮生成被用户停止）」兜住悬空 tool 消息（防下次请求 400）+ onFailed("已停止生成")；UI 发送键 running 态改点按=停止
- 重新生成：lastTurnPrompt 只存纯文本轮（带图轮 base64 已剥离重发会缺图）；撤 items 尾部 Agent+Meta + engine.popLastAssistant() + launchTurn(prompt) 重发；入口在 Meta 行末轮显示「↻ 重新生成」
  - 坑：send() 的 Thread 里 engine.send 回调块抽成局部 fun launchTurn 必须声明在 send() 之前（Kotlin 局部函数禁止前向引用，又犯）
- 分享接收：MainActivity launchMode=singleTask + ACTION_SEND intent-filter（text/plain、image/*），consumeShare 在 onCreate 与 onNewIntent 双入口；ShareInbound object 暂存，ChatScreen LaunchedEffect(Unit) 取走清空
  - 坑：嵌套 object 引用要写全 MainActivity.ShareInbound，光写 ShareInbound Unresolved
- SkillHub（腾讯系 skills 社区，2.2万技能，真实站点已核实）：不逆向其 API，闭环走系统分享——技能页入口 → 内置浏览器打开 skillhub.cn/skills → 网页复制/分享技能全文到言岁AI → 识别 front-matter（--- 开头 + ^name:）弹「保存为技能/仅粘贴」→ engine.installSkill 写 skillsDir/SKILL.md + refreshSkills
- v0.8.83 输入栏＋抽屉：📷/📄 两按钮合并为「＋」，Popup(alignment=BottomStart, offset 负值) 贴按钮上弹小抽屉（surfaceContainer 圆角卡 + focusable=true 点外部/返回关闭），AttachDrawerRow 行组件
  - 坑：IntOffset 重复导入（Edit 时已有同名导入未察觉）→ Conflicting import；PopupProperties 与 DialogProperties 是两个类，Popup 用 PopupProperties(focusable=true)
  - 代理 502 数小时后自行恢复，push 一把全补上（积压提交不必反复重试，恢复后一条命令即可）

## 2026-11-30 v0.8.84 URL 正文抓取（路线图 #7）
- 双链路：① UI 层 send() 用 WebReader.extractUrls 正则提链（最多 5 条）→ 后台 Thread 内 WebReader.fetchReadable 抓正文拼进 finalPrompt（与文件 <file> 同样的 <web> 围栏），latency 不阻塞主线程，lastTurnPrompt 在 Thread 里 main.post 回填（带链接正文才能重新生成）；② core 新增 fetch_url 工具供模型主动读链接 + 系统提示词第 6 条引导
- WebReader.kt 放 core（桌面/移动共用轻量内核），只用 HttpURLConnection 不引 Jsoup：去 script/style/nav/footer 等噪音块 → 优先 article/main/body → 块级标签转换行 → 正则实体解码 → 压缩空白 → 上限 12000 字；编码先 Content-Type 再 <meta charset> 再 UTF-8；MAX_BYTES=3MB 防超大响应
  - 抓取失败不阻断发送：linkBlock 里标注失败原因让模型可改用 fetch_url 重试，全部失败 toast 一句友好提示
  - 坑：ChatScreen 原 send() 用 val fullPrompt 在主线程算好，改成后台抓链接后必须引入 var finalPrompt 并把它传给 launchTurn + 回填 lastTurnPrompt（否则重新生成丢链接正文）
  - 坑：Git Bash 里 `gradlew ... | tail -n` 偶发 `assertion "bc_ctl.arg_max >= LINE_MAX" failed: xargs.c` 是管道 xargs 的锅不是编译失败；改成重定向 `> /tmp/build.log 2>&1` 再 `tail` 即正常
- 本轮无真机在线，跳过真机冒烟，编译通过即发版（如实标注）

## 长期约定：朗读功能不做（2026-11-30 用户重申）
- 用户原话「朗读之前明确过的不要」= 回复 TTS 朗读保持撤掉状态，别再加回来、别列进待办
- 历史：v0.6.9 长按菜单做过 ♪ 朗读（系统 TTS），v0.7.3 撤掉——只有系统默认音色、无专属声线，机器念稿很出戏，和豆包定制音色比显廉价；当时定了「除非接上像样音色源（云端 TTS/声音克隆，需确认接受哪家+是否上传样本）否则不加回」
- 路线图 #6 已改为只做「语音输入（系统 ASR）」，朗读移入「明确不做」。若日后要恢复朗读，必须先跟用户确认音色来源，别直接用系统 TTS 糊弄

## 2026-11-30 v0.8.85 附件抽屉上移 + 液态玻璃 + 键盘跳变修复
- 用户反馈（视频+截图）：点＋弹出的「发送图片/文件」抽屉压在输入框上、材质是普通卡不是玻璃；点＋后键盘不收；收键盘瞬间抽屉先掉到导航栏那一行再弹回
- 根因：抽屉用独立 `Popup` 窗口（Alignment.BottomStart + offset）贴按钮上弹，Popup 定位与 imePadding 输入条是两套动画 —— 收键盘时输入条被 imePadding 平滑拉回，Popup 却按窗口坐标瞬时重算，于是先出现在导航栏再跳回
- 修法：删掉 Popup，改成输入栏 Column 里的内联浮层（AnimatedVisibility + expandVertically），放在输入框 Row 之前 = 视觉上在输入框正上方、不再遮挡；位置随输入条一起被 imePadding 推拉，不再独立跳变
  - 材质复用输入框同一套：真玻璃 `Modifier.drawBackdrop(backdrop, shape, effects{vibrancy+blur14+lens18}, onDrawSurface)`，API<31 回退 `Modifier.glass()` —— backdrop 是 ChatScreen 顶层 rememberLayerBackdrop，抽屉和输入框同录一层
  - 点＋时 `focusManager.clearFocus()` + `keyboard?.hide()` 主动收键盘（LocalFocusManager/LocalSoftwareKeyboardController 都已在 ChatScreen 导入）
  - 坑：抽屉从 Popup 改内联后，`PopupProperties` import 只剩 520 行气泡菜单用，别误删
- 本轮无真机在线，跳过真机冒烟，编译通过即发版；release 已发 v0.8.85，但 git push 遇代理 502（schannel/CONNECT tunnel），本地已提交、远程 main 落后这一个提交，等代理恢复补推，不反复重试

## 2026-11-30 v0.8.86 UI 优化 P0（图标矢量化 + 设计令牌）
- 豆包出方案（用户转 docx→后给 md 全文），代码基线 662afe4/0.8.85；方案存档 docs/ui-plan.md（含执行进度，P1 动效/P2 reduced-motion 未做）
- 核实方案论断基本准确：AppEasing 两套曲线并存、FailColor 硬编码、引导页 STEP 1/2 与三步 dots 口径不符、圆角发散（8dp×42）、仅 material-icons-core、设置页 StaggerIn 每次回主页重播（AnimatedContent 切回重建条目→LaunchedEffect 重跑）
- P0 落地：① error 色纳入 colorScheme（dark #E05A5A / light 加深 #C63A31 保对比），FailColor 删除、7 处引用改 MaterialTheme.colorScheme.error；② Theme.kt 加 UiRadius(8/12/16) + UiSpacing(4/8/12/16/24) 令牌，全部 RoundedCornerShape(8/12/16.dp) 字面量 replace_all 换引用（值等价，玻璃 22/26dp 豁免）；③ 引入 material-icons-extended，15+ 类字符/emoji 全换矢量（映射表外补充：⧉ 复制→ContentCopy、气泡附件胶囊 📄 前缀→Description、API 教程「？」→HelpOutline；🛍/📖 文本拼接拆成 Row(icon+text)）；QuickAction/MenuRow/AttachDrawerRow 签名 String→ImageVector；发送键 ↑/⏹ 双层 alpha 淡入淡出逻辑原样换 Icon；④ 气泡圆角 18→16、内边距 15→12；AppDialog 22→16dp、阴影 18→14dp
- 坑 1：MultiEdit 是原子的——23 个 edit 里 1 个 old_string 匹配 2 处失败 → 全批回滚，后续编辑要基于回滚后状态重发（行号漂移后 grep 重定位）
- 坑 2：release isMinifyEnabled=false，material-icons-extended 全量打包 APK 8.5→13MB（+4.5MB）；不开 R8（混淆需完整回归，0.x 少 bug 优先），体积如实告知
- 坑 3：git push 成功但 "unable to write credential store: Permission denied" 只是凭证存储写入警告，不影响推送（多次出现，勿误判失败）
- 本轮无真机在线跳过冒烟（如实标注）；git tag v0.8.85 指向错 commit（发 release 时 502 代码未推上去，gh 在旧 HEAD 打 tag）→ 待修（用户未确认）

## 2026-11-30 v0.8.87 附件抽屉观感回退
- 用户反馈 v0.8.85 把抽屉改内联后"融合进输入栏"，要的是独立弹窗抽屉观感
- 根因：v0.8.85 为修键盘收起跳变（独立 Popup 与 IME insets 两套动画不同步）把 Popup 改成 fillMaxWidth 内联浮层 → 视觉上成输入栏长高的一块
- 解法：**保留内联布局**（不跳变、不遮挡输入）但视觉独立化——去掉 fillMaxWidth，改 `.width(190.dp)` 靠左 + `padding(start12/end12/top6/bottom12)` 与输入栏留空隙，圆角 UiRadius.Large + 浮起；材质仍 drawBackdrop 玻璃与输入栏一致
- 教训：这种"＋小抽屉"要同时满足 ①独立弹窗观感 ②不遮挡输入 ③收键盘不跳变——独立 Popup 满足①但坏③，内联满足②③但坏①；折中=内联布局 + 独立卡片视觉
- 本轮无真机在线跳过冒烟（如实标注）；git push 遇代理 502（CONNECT tunnel / schannel），本地已提交 dfa3cc6、远程 main 落后，等代理恢复补推不反复重试；release 已发 v0.8.87

## 2026-11-30 应用内检查更新停留在旧版本（gh api 绕过 push）
- 现象：官网（读 Releases API）显示 0.8.87，应用内检查更新还显示 0.8.86
- 根因：应用内更新读仓库 main 根目录 update.json（AppUpdater.kt：UPDATE_RAW raw.githubusercontent.com + UPDATE_MIRROR gh-proxy 双通道，无本地缓存，实时拉）；v0.8.87 的 git push 撞 502 失败 → 远程 update.json 还是 0.8.86；官网读 Releases API 不受 git push 影响，所以正常
- **workaround（git push 502 但 gh api 通道可用时）**：用 gh api 直接改远程单文件绕过 push——
  1. `gh api repos/{owner}/{repo}/contents/update.json --jq '.sha'` 拿当前 blob sha
  2. python 把本地 update.json 读成 base64，构造 `{message, content(b64), sha}` 写到**项目目录**（不能写 /tmp，gh 按 Windows 路径解析找不到）
  3. `gh api -X PUT repos/{owner}/{repo}/contents/update.json --input payload.json --jq '.commit.sha'`
  4. 验证：`gh api ... --jq '.content | @base64d | fromjson | .version'`
- curl 从本环境访问 raw.githubusercontent.com 不通（代理），但 gh api 与 raw 读同一仓库文件，PUT 后 raw 自动同步；用户手机端能访问 raw，重进一次检查更新即可（CDN 可能几分钟缓存）
- **副作用（待处理）**：gh api PUT 生成远程新 commit 2921856，本地有 dfa3cc6/6b4a931 未推，与远程在 795d3e4 处分叉；等代理恢复需 `git fetch` + `git rebase origin/main`（dfa3cc6 的 update.json 改动与 2921856 内容相同，rebase 应自动合并）+ `git push`，不要直接 push（non-fast-forward）
- 教训：凡「应用内检查更新/官网落地页」依赖的远程文件，发版时若 git push 失败，必须用 gh api 单独把 update.json 也更新，否则应用内版本滞后于官网/release

## 2026-11-30 v0.8.88 会话轮数上限 15→40
- 用户反馈"15轮太短，运行一半就断"；排查发现三个叠加问题：①默认 maxRounds=15 且规划器还占 1 轮（实际工具轮更少）；②老用户配置写死 15，光改默认值不生效；③设置页根本没有轮数入口，但截断文案却说"提高轮数上限"=空头支票
- 方案（治本三件套）：
  - core ModelClient.kt 加 `DEFAULT_MAX_ROUNDS=40` 常量，load() 默认改用它（原 15）
  - AgentEngine.saveConfig 默认改 40、coerceIn 从 (1,40) 改 (16,60)；引擎内 `?: 15` 兜底、ChatScreen meta `?: 15` 都改 40 常量；ModelPicker 两处 saveConfig 补传当前 maxRounds（否则切模型会用默认值覆盖用户调低的值）
  - 老配置迁移：initialize() 里 `if (maxRounds<=15)` 提到 40 并写回，天然幂等；新设置页下限设 16，避开迁移阈值，用户主动调低不会被误抬
  - 设置页模型卡片加轮数步进器（−/＋ 每次 5，范围 16-60），保存时透传 maxRounds
- 坑：saveConfig 有多处调用（ModelPicker 切换/保存、首启引导、设置页），改默认值时必须逐一检查——切模型那两处不传会被默认值 40 覆盖用户的轮数偏好，要显式传 engine.config?.maxRounds
- 分叉修复：v0.8.87 因 502 留下的 2921856(gh api 改 update.json) 与本地 3 提交分叉；代理恢复后 git fetch 成功 → rebase 理顺 → 统一 push（详见下方提交历史）
- 本轮无真机在线跳过冒烟（如实标注），编译通过即发版

## 2026-11-30 v0.8.89 SkillHub 装技能报「工具执行异常」
- 现象：用户从 SkillHub 复制提示词发到言岁AI，一直报「工具执行异常」，装不上
- 根因（关键认知）：SkillHub 详情页「复制 Prompt」复制的**不是 SKILL.md 全文**，而是自然语言指令 `帮我下载并安装这个SKILL:https://skillhub.cstcloud.cn/download/zh`（该 URL 返回 Content-Type: application/zip）。ChatScreen.send() 原来只在「以 --- 开头且含 name:」时拦截为 skillOffer（只有 SKILL.md 全文才命中），所以这类安装提示词漏给模型 → 模型自己调工具下载/读二进制 zip → executeTool 的 catch(Exception) 分支 → 「工具执行异常」
- 正解：App 直接接管 zip 安装，不靠模型调工具
  - AgentEngine.installSkillFromUrl(url)：HttpURLConnection 下载 → 校验 zip 魔数 PK\x03\x04 → ZipInputStream 解压 → 取**最浅层** SKILL.md 为主文件（SkillHub zip 实际结构是 `zh/SKILL.md`，演示/证书等在其同目录）→ name 取证优先 name: 再 slug: 再 URL 末段 → 剥掉顶层目录前缀写其余文件（跳过 CLS-Certify-Report.md 证书）→ zip slip 防护(target.startsWith(dir)) → refreshSkills()
  - ChatScreen 加 detectSkillZipUrl()：仅当「含 SKILL」+「含 安装/install」+「链接含 /download/ 或 .zip」才接管，避免误判普通「读链接」；命中后弹 AppDialog 确认 → 后台 Thread 调 installSkillFromUrl → toast 结果
- 验证：实测 curl SkillHub /download/zh 返回 13.9KB zip，内部 `zh/SKILL.md`(17KB)+`zh/CLS-Certify-Report.md`(9KB)，解压剥离逻辑与之一致
- 注意：另有 `请根据 https://skillhub.cn/install/skillhub.md，安装 @user/xxx` 这种指向 CLI 规范文档的提示词（不含 /download/），当前未接管，会走模型流程；如用户反馈再补友好提示。SkillLoader 用 name: 取技能名，缺失则退回目录名，故 slug-only 的 SKILL.md 也能装
- 本轮仍无真机在线（adb devices 为空，用户开了无线调试但未 adb pair/connect），跳过冒烟如实标注；编译通过即发版

## 2026-11-30 v0.8.90 真机联调：输入栏三连修（首次真机冒烟）
- 突破：用户无线调试配对里已有本机（24447@MOYAN），`adb connect <手机IP:端口>` 直连成功（D:/platform-tools/adb.exe，无需再 pair）。坑：每次 Bash 调用 adb server 都重启，connect 和后续命令必须串在同一条命令里；`/sdcard/...` 会被 Git Bash 路径改写，要写 `//sdcard/...`；uiautomator dump + 解析 bounds 是给 Compose 界面定位点击坐标的最可靠手段（截图估算坐标会偏）
- 真机（Xiaomi 15 / Android 16，1200x2670@520dpi）冒烟通过：0.8.89 装包成功、无崩溃、附件抽屉浮起卡片正常、检查更新显示已是最新、设置页轮数=40（迁移生效）
- 真机复现两个老 bug 并修复：
  1. **收键盘瞬间输入条掉进导航栏再弹回**：根因是收键盘时 navInset 用「isImeVisible 布尔 + 200ms 补间」补 86dp，比系统 imePadding 收缩慢半拍 → 总占位短暂小于终值。正解：放弃自管动画，改为实时读 `WindowInsets.ime.getBottom(density)`，input = max(bottomInset-ime, 0)，总占位 = max(ime, navInset)，与键盘动画严格同曲线、单调不回落。注意 `WindowInsets.ime`/`isImeVisible` 是 @Composable，不能在 LaunchedEffect 里读，要在外层取 density
  2. **键盘开着点「＋」输入法不收回**：`focusManager.clearFocus()+keyboard.hide()` 不够——输入框仍持焦点、下一帧键盘又被顶回。正解：`clearFocus(force = true)` + withFrameNanos 等 1 帧 + hide，再 delay(80) 后用 `WindowCompat.getInsetsController(activity.window, decorView).hide(Type.ime())` 兜底
  3. 顺带：抽屉加「点外部关闭」——attachOpen 提升到 ChatScreen 顶层，消息区盖一层透明 clickable 遮罩（indication=null），不用 Popup 以免回到收键盘跳变的老路
- 教训：真机自动化测试期间用户可能在用手机，tap 前必须 `dumpsys window | grep mCurrentFocus` 确认前台是目标应用——本轮两次 tap 打进了用户正在用的微信（一次误输入已当场清掉，没发出去）
- 发版：git push 仍 502，release 与远程 update.json 照旧走 gh api/gh release API 通道；本地领先 2 提交待代理恢复后 rebase 补推

## 2026-11-30 v0.8.91 抽屉撑爆输入栏玻璃（用户截图反馈「没修好」）
- 用户截图：抽屉打开后输入栏玻璃变成一大团、吞掉抽屉卡片——"弹窗正常了，输入栏还是有问题"
- 根因：抽屉 AnimatedVisibility 一直放在**输入胶囊玻璃 Column 内部**（drawBackdrop+Capsule 那层），抽屉一开容器被撑高，Capsule 圆弧随高度膨胀成大团玻璃；抽屉自己的玻璃卡片叠在里面，观感"融合"
- 教训：v0.8.87/0.8.90 反复调抽屉观感却没动它的**层级位置**——视觉问题先查"玻璃画在哪层"，内容在玻璃容器里就注定跟着膨胀，改 padding/宽度都是白调
- 正解：抽屉移出玻璃胶囊，作为外层输入 Column 的兄弟节点（独立 drawBackdrop 小卡片），输入胶囊恢复单行 Capsule
- adb 真机安装无需唤醒前台：install 静默生效，不打断用户当前应用；装完用 dumpsys package 查 versionName 确认

## 2026-11-30 v0.8.93 授权弹窗「没同意就先失败、同意了还是失败」
- 根因：askConfirm 用 CountDownLatch.await(120s) 阻塞等用户点弹窗，超时后台已按拒绝处理、onToolCall 把卡片标失败；但 pendingConfirm 弹窗**没有超时联动**，还挂在屏幕上——用户几分钟后点「同意」，countDown 落在已超时的 latch 上无效，观感就是"没同意先失败，同意了还失败"
- 正解：askConfirm 加 responded 标志，超时走 onConfirmExpired 回调 → ChatScreen 撤掉 pendingConfirm 弹窗 + 把 pending 卡片标「确认超时（120 秒未响应）」；BuiltinTools 拒绝文案补「或 120 秒未确认超时」
- 通用教训：**后台超时与前台弹窗必须联动**——任何"阻塞等待用户输入"的设计都要考虑超时后 UI 状态回收，否则用户晚来的输入永远落空且无解释
- 顺带：0.8.92 用户偏好反转（键盘开着点＋保留输入法，之前要求自动收起），说明交互偏好要跟单次反馈灵活调整，别当"明确不做"写死

## 2026-11-30 v0.8.94 Shizuku「已授权仍异常」真根因 + zip 导入
- Shizuku 已授权但 run_command 依旧失败：真机 `adb shell ls /data/user/0/com.yansui.app/files` → Permission denied。根因：Shizuku 以 shell(uid 2000) 执行，**shell 无权访问 App 私有目录**，而 ShizukuGate.run 一直把工作区 root（files 目录）当 workdir 传给 newProcess → 授权无关，必炸。正解：workdir 固定 /sdcard；工具描述里告诉模型只能用 shell 可读路径
- 通用教训：**跨 uid 执行通道（Shizuku/adb shell/su）不能假设拥有 App 的私有目录权限**；同类坑会出现在 any process 工作目录、文件工具与命令工具混合用时
- 技能安装逻辑抽成 installSkillZipBytes(bytes, fallback)（URL 下载版只做 HTTP + 魔数校验再委托），Skill 库加「从 zip 导入」入口（GetContent + coroutineScope），同一套 zip slip 防护
- 图标坑：material-icons-extended 仍需逐个 import（androidx.compose.material.icons.filled.X），只引包不 import 会 Unresolved reference；FolderZip 不存在用 Archive 代替
- git push 仍被 502/分叉挡，本地又攒提交；release 与 update.json 照旧走 API 通道

## 2026-11-30 v0.8.95 抽屉遮罩吃掉聊天滚动
- 用户反馈：抽屉打开后聊天记录滑不动。根因：v0.8.90 的「点外部关闭」用 matchParentSize 透明 clickable 遮罩盖住整个消息 Box——遮罩成为 hit test 顶层目标，LazyColumn 收不到任何指针事件，滚动直接死
- 正解：去掉遮罩，把单击监听挂到 LazyColumn 自己的 modifier 链上：`.pointerInput(attachOpen) { if (attachOpen) detectTapGestures { attachOpen = false } }`。detectTapGestures 只拦 tap 不拦拖动，滚动照常
- 通用教训：**Compose 里给"点外部关闭"盖全屏遮罩时，遮罩会同时吃掉滚动/拖动手势**；要保留滚动的场景必须把 tap 监听挂到可滚动容器本身（或用 awaitPointerEventScope 判断位移量），别用 clickable 遮罩
- 小坑：升版本号 sed 后忘了重新构建就 cp 旧 APK 安装，真机 versionName 停在旧值；装包前先确认 `dumpsys package` 的 versionCode/Name 与构建产物一致

## 2026-11-30 v0.8.96 Skill 库三连修（zip 描述缺失/卡片溢出/删除）
- zip 导入技能描述显示成 `|-`：SkillHub zip 的 front-matter 用 YAML 块标量（description: |- 多行缩进块），旧 field() 正则只认单行。SkillLoader.field() 补块标量分支：识别 `|`/`|-`/`>`/`>-` 指示符后收集连续缩进行拼成一段（take(400) 防超长）。教训：**解析第三方 YAML front-matter 必须处理块标量**，`|-` 是最常见多行写法
- 卡片溢出：长技能名 + 类别/自定义 chips + Switch 挤爆一行。两个修法都可复用：①标题 Text 加 `Modifier.weight(1f, fill = false)`——占满剩余空间且过长换行（fill=false 保持自然宽度）；②横排 chips 换 `FlowRow`（ExperimentalLayoutApi）窄屏自动换行
- 删除技能：AgentEngine.deleteSkill——Files.walk 逆序递归删目录 + 清 disabledSkills 开关状态 + refreshSkills；内置技能（builtinSkills）硬拒绝；UI 用 combinedClickable 长按卡片弹 AppDialog。注意 combinedClickable 需要 ExperimentalFoundationApi 和 interactionSource/indication=null（避免涟漪叠 Surface 边框怪异）
- 小坑：Screens.kt 里 MutableInteractionSource 之前一直用全限定名，新建代码写短名忘了补 import

## 2026-11-30 v0.8.97 内置技能不可删除（用户纠偏）
- 用户原话「内置的love-companion不可删除」是**要求保护**，我上一轮理解成了"要能删内置"，已经动手做了 deleted_builtins 名单+恢复机制，被用户打断纠偏，全部撤回
- 教训：**简短中文陈述句歧义大**（陈述现状 vs 提需求），拿不准先问一句再动手，别按自己猜测直接改一版
- 定稿行为：内置技能（assets/skills 随 APK 提取、每次启动覆盖）不可删；长按内置卡片 Toast「内置技能不可删除，如不需要在卡片上关闭开关即可」——之前是弹删除确认框但 deleteSkill 返回 false 静默失败，用户困惑。**入口存在但操作必然失败时，宁可把入口对这类对象禁用/提示**

## 2026-11-30 v0.8.98 第三方技能自动适配移动端
- 用户观察：SkillHub 第三方技能"不完全适配移动端"。本质：技能为桌面 Agent（bash 常驻、node/python 运行时、GUI 浏览器、C:/ /Users/ 路径）编写，注入后模型照做必然踩坑
- 方案：**注入前适配，不改原文件**。core 新增 SkillAdapter：对技能正文做正则静态分析，命中特征才给对应条目（node/python/npm/git clone/桌面路径/浏览器），AgentLoop 的 skillSection 在第三方技能（非 builtinSkillNames）注入时附「移动端适配」+ 末尾一段全局能力说明（run_command=Shizuku shell 工作目录 /sdcard、fetch_url、沙箱文件工具）。桌面端 AgentLoop 默认 mobileAdapt=false 不受影响
- 设计取舍：不做"自动改写正文"（把 bash 指令硬改成 run_command 之类的改写风险高、易破坏原意），只做**环境认知注入**——告诉模型设备真实能力，让它自己选等效方法；特征命中才加注释，避免每技能都背一大段
- 后续可做：read_file 按需读取的技能正文不走适配（模型读原文）——若发现实际任务踩坑，可考虑在 read_file 返回时对第三方技能包一层适配头

## 2026-11-30 v0.8.99 技能安装可视化进度
- 用户要"适配加载进度条"：适配本身是注入瞬间完成、无耗时，把可视化做在**安装过程**（URL 下载/zip 解压）才合理——耗时反馈要挂在真正耗时的环节
- 实现：installSkillFromUrl/installSkillZipBytes 加 onProgress(stage, fraction?) 回调；下载段 16KB 分块读 + contentLengthLong 算真实百分比；阶段：连接服务器→下载技能包(0..1)→校验格式→解压写入→适配分析
- UI 两处：ChatScreen skillUrlOffer 弹窗原地变进度（installing 时隐藏按钮、back 键禁关、装完自动关）；Screens.kt zip 导入入口下方内联进度卡（本地阶段无分数用不确定动画）
- 适配预检顺手做进安装结果：解压完用 SkillLoader+SkillAdapter.notesFor 预检，成功文案注明"已自动适配移动端"
- 坑：ChatScreen 只 import 了 CircularProgressIndicator，LinearProgressIndicator 也要单独 import；M3 新 API 是 `LinearProgressIndicator(progress = { frac })` lambda 形式
- zip 导入的 IO 从 main 挪到 Dispatchers.IO（读文件+解压不该阻塞重组）

## 2026-11-30 v0.8.100 技能兼容性分级（无法适配的怎么办）
- 用户追问"无法适配的技能呢"：适配层只让模型"换方法"不够——模型可能硬撑着假装完成。补两层：
  1. 安装时警示：SkillAdapter.hardPatterns（node/python 运行时、npm install、playwright/selenium/pyautogui、docker、本地服务端口监听）命中 → 安装结果附「⚠️ 核心功能可能无法在手机上运行」，不阻止安装（说明里可能仍有可用部分）
  2. 注入时死命令：notesFor 对硬伤技能追加"核心依赖缺失时如实说明无法完成及原因，禁止硬做或假装已完成"——防幻觉完成比降级建议更重要
- 分级逻辑：hardLimits 非空=受限（警示+死命令）；仅 patternNotes=可降级（等效方法）；两者皆无=完全兼容
- bug 修复：Kotlin raw string 里 `C:////` 是正则双反斜杠（匹配两个 \ 字符），`C:/Users` 一个反斜杠根本匹配不上——**raw string 里正则的 \ 转义就是字面一个 \，别再双写**
- 发版小坑：gh release notes 里含 `C:/` 时 Git Bash 把它当路径展开报 "C:/: Is a directory"（release 本身创建成功，notes 丢失部分内容）；含反斜杠的文本写进 notes 要小心

## 2026-12-01 v0.8.101 内置 Python 运行时
- **WorkBuddy Bash 会话自带代理环境变量**（HTTP_PROXY/HTTPS_PROXY=127.0.0.1:51917）：curl/gh 自动走代理所以测试通，但 Gradle 守护进程不读这些 env，新依赖下载全部失败。报错极具误导性——"Plugin xxx not found in any repository"，其实网络根本没出去。解决：gradlew 命令行传 `-Dhttps.proxyHost=127.0.0.1 -Dhttps.proxyPort=51917`（不要写进 gradle.properties，代理只在会话里存活）。
- Chaquopy 17.2 与 AGP 9.5.x 兼容（官方支持 7.3~9.5.x），minSdk≥24；abiFilters 只留 arm64-v8a 比 arm64+x86_64 省约 8MB。pip 块要求构建机 Python 主次版本与 app 一致（本机 py -3.13 刚好匹配）。
- Kotlin `Thread.join(ms)` 返回 Unit，不能 `val ok = thread.join(ms); !ok`——编译错 "Unresolved reference 'not'"；用 `thread.join(ms); val ok = !thread.isAlive`。
- Chaquopy 进程内解释器无法强杀：超时只能守护线程+有限等待的"软超时"，超时后线程自然跑完但结果丢弃；每次调用前后用 sys.argv/sys.path/cwd 快照恢复现场，保证互不污染。
- Python 工具设计要点：runpy.run_path(script, run_name="__main__") 执行技能脚本、catch SystemExit 取退出码、redirect_stdout/StringIO 捕获输出回传模型；技能目录在 App 私有 filesDir 下，App uid 进程内执行反而比 Shizuku shell（无权访问私有目录）权限更好。

## 2026-12-01 v0.8.102 内置 jq/curl + Pillow
- **Android shell 无 DNS 解析**：系统没有 /etc/resolv.conf，musl 静态 curl 报 exit 6（couldn't resolve host）。c-ares 编进去了但 --dns-servers 选项没开；`--doh-url https://223.5.5.5/dns-query` 可用（直连 IP 的 DoH）。解决：ShizukuGate 引导脚本里定义 shell 函数 `curl() { command curl --doh-url ... "$@"; }` 遮蔽 PATH 查找，对所有 curl 调用透明生效。
- **往 Android App 里藏可执行文件**：jniLibs 放 lib*.so 伪装的静态 ELF（curl 9.8MB/gojq 5.4MB），必须配 `packaging { jniLibs { useLegacyPackaging = true } }`——默认 extractNativeLibs=false 时 nativeLibraryDir 里只是指向 APK 内部的软链接，shell 用户 cp/执行不了。真解压后是 rwxr-xr-x 真文件，shell 可读可执行（App 数据目录反而对 shell 关闭）。首条命令时由 shell 自身 cp 成短名+chmod 到 /data/local/tmp（shell 可写、可执行、重启不丢），用 .ver 标记文件做幂等。
- 静态 Linux aarch64 二进制在 Android 直接可跑：musl 静态（stunnel/static-curl）和 Go 静态（gojq 官方 linux_arm64）都验证通过；glibc 动态的不行。
- jq 官方仓库没有 arm64 发布，用 itchyny/gojq（jq 兼容的 Go 实现）顶替，单文件静态 5.4MB。
- Go Bash 的 tar 缺 xz 解码器，.tar.xz 用 Python lzma+tarfile 解。

## 2026-12-01 v0.8.103 工具卡片折叠组
- Compose LazyColumn 里做"连续同类条目折叠成组"的模式：不要在 items lambda 内部分支嵌套，先在 composable 外用纯函数 buildDisplayRows() 把数据流预计算成渲染行（sealed interface：One/Group），itemsIndexed 遍历渲染行——Group 出一张组卡、One 走原逻辑。执行中/待确认的条目打断缓冲保持独立，全部落定后自动成组。
- remember(items) 用 mutableStateListOf 做键可行：List equals 是结构比较，元素替换（items[i] = new）会改变 equals → 触发重算。
- 手工数大括号改 LazyColumn lambda 结构必翻车（多一层嵌套少/多一个 `}` 编译错误满天飞且报错位置错乱）。宁可把原 lambda 体抽成 @Composable 函数再包一层。

## 2026-12-01 v0.8.107 Skill 库闪退（重名 key）
- **LazyColumn items(key=...) 重名直接闪退**（IllegalArgumentException: Key xxx was already used），且只在滑到那条目时崩——用户报"下滑闪退"先查 logcat -b crash，一眼定位。技能按目录扫描加载 + SKILL.md front-matter 的 name 字段做标识，同一技能经两个渠道安装（Prompt 保存 + zip 导入）落在不同目录 → 两条同名记录。
- 修复三层：加载 distinctBy name；删除时遍历 skillsDir 下所有目录（目录名或 parse().name 匹配都删），否则副本删不干净；开关状态本来就按 name 存，去重语义一致。

## 2026-12-01 v0.8.109 授权标签动态化
- 用户点破"写死的授权标签是摆设"：改成 permChips(body) 按技能正文特征扫描（read_file/fetch_url/python/run_command/memory_ 等 regex 命中才显示，全未命中显示「纯对话」）。命令行标签文字随 Shizuku granted() 动态变化。
- **替换一段带尾随闭括号的代码块时最容易弄丢结尾的 `}`**：old_string 吞掉了 N 个闭括号，new_string 忘记补回，编译错误却报在几百行外（"local function"/"Expecting '}' at EOF"）。对策：改完立刻 `git diff` 数括号，或用 python 脚本按行算 brace depth 验证每个顶层 fun 收口在 depth 0。

## v0.8.112 (2026-12-01)
- **OutlinedButton 里 Icon 不写 tint 会"隐形"**：默认内容色在浅色主题下与边框几乎同色，40dp 方块看着像空白（用户以为没有加减号）。修复：Icon 显式 `tint = colorScheme.primary`（disabled 时降为 onSurfaceVariant 低透明度）。
- **Claw Bash 会话 cwd 会漂移/重置**，且裸 `cd xxx && cmd` 前缀可能被剥离导致命令在错误目录执行（表现为 No such file or directory）。稳妥做法：命令内全部用绝对路径，git 用 `git -C <repo>`。

## v0.8.113 (2026-12-01)
- **检查更新永远报「更新源不可达」的真凶是键名错位**：update.json 写的是 `url`，AppUpdater.fetch() 读的是 `apk`/`apk_mirror`——下载成功也解析成空 → urls.isEmpty() → return null。自查更新功能从上线起就没通过。教训：自研 JSON 协议的写入端和解析端要一次对齐，出问题时先 diff 两侧字段名，别急着怀疑网络。
- **更新源扩为四通道**：raw.githubusercontent（国内常不可达）+ gh-proxy.com + fastly.jsdelivr.net + gcore.jsdelivr.net（jsDelivr 走 `gh/owner/repo@branch/path`，CDN 缓存对 main 分支约 12h）。单源超时缩短到 10s/10s，四源 worst case ~80s。
- **`./gradlew ... | tail -20` 的 exit code 是 tail 的 0，构建失败/根本没跑也会"成功"**：叠加 cwd 漂移后，`./gradlew: No such file` 都被吞掉，后台任务报 exit 0。0.8.113 首次"构建"其实什么都没产出，GitHub release 传的是旧 0.8.112 包。防范：①用 `gradlew -p <项目绝对路径>` 不依赖 cwd；②构建后必须核验 `outputs/apk/release/output-metadata.json` 的 versionCode/versionName 再发版，别信管道 exit code。

## v0.8.117 (2026-12-01)
- **玻璃材质不适合信息密集浮层**：liquid glass 透底好看，但浮层底下滚着技能卡片时，bodySmall 级别的正文字发虚难读。原则：单行/短标签可用玻璃；多行正文、列表类浮层用不透明 surfaceContainerHigh + shadow，动效保留。ImageVector 的包名是 `androidx.compose.ui.graphics.vector.ImageVector`（不是 ui.graphics 直下）。

## v0.8.119 (2026-12-01)
- **Modifier.shadow 在白底卡片底边会渗出淡灰线**：`.shadow(N.dp, shape)` + `.clip(shape)` 的组合，抗锯齿边缘会让 spot shadow 在下边缘漏出一条 hairline，底色越白越明显（用户截图反馈"底下有淡淡的灰线"）。修法：信息浮层直接去掉 shadow，层次靠 0.5dp outline 描边区分；要投影就用 Surface(shadowElevation) 或外层 Box 承担。
- **Windows Python 不认 Git Bash 的 `/e/...` 路径**：python -c 里要用 `r'E:/...'` 原生路径；bash 工具（cp/base64/git）继续用 `/e/...`，两者混用在同一条命令里是常态。
- **浮层描边尺度**：0.5dp + outline 35% alpha 在真机上几乎不可见（用户："淡得没有边缘了"）。信息浮层描边用 1dp 实色 outlineVariant 才有清晰边界；0.5dp 半透明只适合同色系卡片之间的弱分隔。
- **浮层描边定稿参数**（三轮迭代：0.5dp/35% 看不见 → 1dp 实色太重）：1dp + outlineVariant 55% alpha 刚好——边界可辨又不生硬。这类"视觉强度"参数用户会给两极反馈，先各发一个极端再收敛到中间值比一开始猜更快。

## v0.9.1 (2026-12-01)
- **对话轮保活模式定型**：UI 线程 Thread{engine.send} 裸跑会被 Android 12+ cached freezer 冻结（1-3 分钟后）。定型方案 = 发送时 ChatTurnService.begin(appCtx) 挂前台服务（dataSync type + IMPORTANCE_LOW 常驻通知），收尾 finally 里 end(appCtx)（stopService 不受后台启动限制，startService 带 action 才受限）。主动任务（AgentTaskService）同思路，任务自己管理生命周期。
- **后台完成通知 = AppState.resumed + ProactiveNotifier**：MainActivity onResume/onPause 维护 AppState.resued（mutableStateOf object），onDone 回调里 !resumed 才推通知。通知深链双通道：EXTRA_FOCUS_SECTION（设置页区块）/ EXTRA_FOCUS_CHAT（会话页），MainActivity singleTop 让前台点击走 onNewIntent 而非叠新实例。
- **Kotlin runCatching.getOrDefault(0L) 编译错**：签名是 (Throwable)->T，常量要写 getOrElse { 0L }。
- **技能页快照不刷新根因**：SkillsScreen 用 `remember { mutableStateOf(engine.skills) }` 拿快照 + HorizontalPager beyondViewportPageCount=2 三页常驻 → 切走再回来 remember 不重跑，列表永远停在首进时的状态。定型修法：engine.skills 改 `by mutableStateOf`（UI 直接订阅，安装/删除/热更新全实时），外加两个重扫触发：AppScaffold 里 LaunchedEffect(pagerState.currentPage) 切到技能页时 refreshSkills()、页面 ON_RESUME 时再扫一遍（后台热更新/外部改动）。注意：`var x by androidx.compose.runtime.mutableStateOf(...)` 全限定写法无法推断泛型，必须 import 后 `mutableStateOf(emptyList())` 或显式泛型。

## 2026-12-01 · UI 2.0 重设计（玻璃拟态+新拟态）
- **装机必须走 release 签名包**：手机上装过 release 签名的包后，再装 debug 包直接 INSTALL_FAILED_UPDATE_INCOMPATIBLE（签名不匹配，覆盖安装被拒）。日常装机用 `:app-android:assembleRelease` 的产物（signing/signing.properties 已配好），别用 assembleDebug。
- **adb 路径**：本机 adb 在 `D:/Android/Sdk/platform-tools/adb.exe`（ANDROID_HOME 未设），bash 里 `/d/Android/Sdk/platform-tools/adb.exe`。
- **新拟态/玻璃拟态材质库**（Neu.kt）：`glassPanel(shape, tint)` 玻璃拟态卡片（半透明渐变+棱边高光，无投影——白底 shadow 渗灰线老坑）、`neuRaised`/`neuInset` 新拟态凸/凹（同色系底+渐变描边双向光影，Compose 单 shadow 只有顶光，反向光影靠 linearGradient border 模拟）。夜间新拟态弱化、玻璃主导；白天新拟态主导。
- **主题色板 2.0**：夜间 bg #0C0E11（玻璃靠半透明白分层），白天 bg #E8EAE4 暖灰白（新拟态要求控件与背景同色系）。appBackgroundBrush 改为纵向微渐变（不透明像素，玻璃 backdrop 才采得到）。
- **Field 自绘输入框**：BasicTextField 必须 `textStyle = ...copy(color = onSurface)` 显式给色（默认色不随主题），`onFocusChanged` 记 focused 画聚焦描边，别用 focusRequester（不需要时多余）。
- **弹窗按钮统一（Dialogs.kt）**：AppDialog 只提供 title/text/button 插槽，改容器无法改按钮样式。批量替换 44 处弹窗按钮为共享组件 `DialogPrimary(text, enabled, danger, onClick)`（实心强调胶囊 + pressScale）与 `DialogGhost`（neuInset 幽灵）——用一次性 Python 脚本精确串替换（含多行 lambda），比逐处 Edit 稳。危险操作（删除/清空）统一 danger=true。其他 AppDialog 调用点新增时直接用这两个组件。
- **AppDialog 超高正文**：全屏窗口 + 卡片高度封顶屏高 84%，正文槽 `Box(Modifier.weight(1f, fill=false).verticalScroll())` 才能标题/按钮固定、正文滚动（M3 AlertDialog 同款 pattern）；不加滚动时长内容会顶出屏幕。
- **无线调试端口会变**：手机重启/重开无线调试后端口改变（39089→36463），连接被拒时先让用户重开无线调试并给新端口，别反复重试旧端口。

## 2026-12-01 · 5 种弹窗语言（弹窗提示词落地 v0.9.4）
- **弹性弹簧规格**（Motion.kt）：`OverlaySpring`=spring(damping 0.74, stiffness MediumLow) 入场带轻微过冲回弹；`ExitSpring`=spring(damping 1f, Medium) 退场无过冲。AppDialog/Popover/Sheet/Banner 统一用；reduced-motion 时 snapTo 跳过。
- **AppDialog 弹簧化**：入场 `progress.animateTo(1f, OverlaySpring)`，scale=`0.7+0.3*p` 让过冲显弹性，但 **alpha 必须 `.coerceIn(0f,1f)`**（弹簧 overshoot >1 会渲染异常）。遮罩 alpha 同样 clamp。
- **毛玻璃确认框**（真模糊）：`AppDialog(glass=true)` 用 `(LocalView.current.parent as DialogWindowProvider).window`，改 `window.attributes`：`lp.blurBehindRadius=26` + `lp.flags or FLAG_BLUR_BEHIND` + `lp.dimAmount=0.16f`。**`window.setBlurBehindRadius()` 在 compileSdk 里 unresolved，必须走 LayoutParams 字段**。卡片半透明 surfaceContainerLowest.copy(0.82f) + 白色棱边高光描边，shadow 去掉（白底渗灰线老坑）。7 处 danger 确认弹窗已批量注入 glass=true（Python 按括号匹配 AppDialog 块、含 `danger = true` 就插参）。
- **SwipeUpSheet.kt**（底部抽屉）：自定义 Dialog(usePlatformDefaultWidth=false)，`onGloballyPositioned` 量内容高 → Animatable offsetY 从 height 弹到 0；拖手柄 + detectVerticalDragGestures 跟手，**drag lambda 非 suspend，用 `scope.launch { offsetY.snapTo(...) }`**（Animatable 没有 tryEmit/tryEmitTo）；松手下拉 >1/3 高度关闭否则弹回。替换了 ModelPicker 的 M3 ModalBottomSheet。
- **Popover 锚点缩放**：运行环境浮层用 `Modifier.onGloballyPositioned{boundsInWindow()}` 记录 chip 中心到 `PopoverAnchor`，浮层也记自身窗口坐标，算 `transformOrigin=((anchorX-popLeft)/popW, (anchorY-popTop)/popH)` → 从按钮位置放大/缩回。`boundsInWindow()` 让 chip 与 Popup 内容处在同一坐标系。
- **Banner.kt**（顶部下滑通知）：全局 `AppBanner.show(text)` + serial 计数，BannerHost 挂 MainActivity 根 Box 顶层；`AnimatedVisibility` + `slideInVertically(spring<IntOffset>)`（**slide 动画 spec 类型是 `FiniteAnimationSpec<IntOffset>`，不是 Int/Float**），LaunchedEffect(serial) delay(2000) 自动收起。ChatScreen.toast() 与技能库内置技能提示已改走 Banner。
- **编译坑汇总**：slideInVertically 要 spring<IntOffset>；Window.setBlurBehindRadius 不可见用 attributes；Animatable 无 tryEmit，drag 用 scope.launch+snapTo；非 suspend 函数里 animateTo 要 rememberCoroutineScope().launch 包。

## 2026-12-01 · 10 种高级弹窗交互（v0.9.5）
- **档位抽屉 SwipeUpSheet 重写**：half(0.62屏)/full(0.94屏) 双档，面板顶 y = screenH - height；入场低阻尼弹簧(damping 0.68)过冲"先微起再落下"；圆角 = lerp(28→10dp, progress)、抓手 alpha 随 progress 淡出（档位间插值=同一面板扩展）；VelocityTracker 算松手 vy：>900 下甩关闭、<-900 上甩全屏、慢拖吸附最近档位(half/full)不看中间态；面板用 TopCenter + height(target) 而非 BottomCenter wrap（档位高度才有意义）。
- **VelocityTracker**：`pointerInput` 块内 `val vt = VelocityTracker()`，drag lambda 里 `vt.addPosition(change.uptimeMillis, change.position)`，onDragEnd 里 `vt.calculateVelocity().y`（px/s，向下为正）；drag lambda 非 suspend，snapTo 用 `scope.launch{}`。
- **背景退后 OverlayStack**（Motion.kt）：全局 depth mutableIntStateOf，AppDialog/SwipeUpSheet 用 `DisposableEffect{enter(); onDispose{exit()}}` 登记。根布局 MainActivity 读 depth>0 → animateFloatAsState 驱动 graphicsLayer scale(1-0.035f) 让底层缩小；抽屉读 `depth>=2` → 自身 scale(1-0.06)/alpha(1-0.28) 后退变暗（嵌套弹窗）。真模糊靠 dialog window `lp.blurBehindRadius=20`+FLAG_BLUR_BEHIND（API31+）——注意 dimAmount 设 0 让自绘遮罩接管，否则双层变暗。
- **抽屉变页面 pageMode**：SwipeUpSheet 加 `pageMode:Boolean`，为 true 时 LaunchedEffect 强制升 full 档；ModelPicker 传 `pageMode = showCustom || askKeyFor!=null`，点自定义时抽屉升全屏+编辑弹窗叠加，形成"同一面板延伸成页"。
- **成功态按钮 SuccessConfirm**（Dialogs.kt）：Animatable 0→1 文字淡出+按钮收圆(width lerp 96→42dp)、1→2 Canvas 两段线绘对勾、2→3 收起为 AppBanner.show(successText) 后 onDone 关闭；onConfirm 返回 Boolean 决定是否播放（校验失败中止）；reduced-motion 直接 show+done。落地：人设/记忆保存。
- **编译坑**：`Stroke` 类在 `androidx.compose.ui.graphics.drawscope.Stroke` 但没有 color 参数——颜色走 drawLine 的 `brush = SolidColor(fg)`、`strokeWidth`/`cap` 命名参数（drawLine 第三位置参数是 brush 不是 style）；slide 动画 spec 是 spring<IntOffset>；Animatable 无 tryEmit。

## 2026-12-01 · 抽屉卡顿与违和修复（v0.9.6）
- **跟手别用协程**：drag lambda 里 `scope.launch { animatable.snapTo(v) }` 每帧一个协程，堆积掉帧。正解：拖动期写普通 `mutableFloatStateOf`（dragY，非 suspend 零开销），`graphicsLayer { translationY = if (dragY.isNaN()) panelY.value else dragY }` 读；松手时一次 `scope.launch { panelY.snapTo(settled); dragY = NaN }` 交回 Animatable 驱动后续动画。NaN 作"未拖动"哨兵。
- **Animatable.value 别在组件主体读**：`val progress = (screenH - panelY.value)/...` 放主体 → 每帧重组，把整棵列表子树（20+ ModelRow）全重建。正解：进度只在 `graphicsLayer{}` / `drawBehind{}` 的绘制 lambda 内算（局部 fun progressOf(y)），绘制层读不触发重组；圆角裁剪也用 `graphicsLayer { clip=true; shape=RoundedCornerShape(...) }` 代替 `.clip(shape)`，后者 shape 变化要重组。
- **抽屉拖拽只挂抓手区**：pointerInput 挂整个面板且 drag lambda `change.consume()` 会抢内部列表的 verticalScroll（想滚列表结果面板跟着跑=用户说的"怪"）。正解：把 detectVerticalDragGestures 只挂顶部 ~26dp 抓手区，内容区滚动完全交给调用方。
- **drawBehind lambda 非 Composable**：里面不能读 `MaterialTheme.colorScheme.*`，颜色必须在组件主体取好存局部变量再传进去。
- **pageMode 要能退回**：状态机加 `manualFull` 区分"pageMode 强制全屏"和"用户手动升全屏"；pageMode 撤销时仅当 !manualFull 才降回半屏，否则取消编辑后抽屉卡在全屏很怪。
- **背景模糊随档位**：半屏 blurBehindRadius=8（底层可辨）、全屏=20（强退后），别全程 20。

## 2026-12-01 · 抽屉拖动底层空白修复（v0.9.7）
- **窗口级 blurBehind 是拖动空白+卡顿元凶**：Dialog 窗口开 `lp.blurBehindRadius` + `FLAG_BLUR_BEHIND` 做背景模糊，拖动抽屉时窗口内容每帧 invalidate，国产 ROM 上模糊合成跟不上 → 底层渲染成空块（用户反馈"拖动时下面空的，拖完才出现"），且全屏实时模糊很吃性能。正解：**把模糊从窗口级挪到底层页面自身**——MainActivity 根 Box 的 graphicsLayer 里按 OverlayStack.depth 加 renderEffect 模糊，只在开/关那一刻重算，拖动面板时 depth 不变 → 不重算、不空白。窗口 dim 置 0，层次感交给自绘遮罩 + 底层模糊。静态确认框（AppDialog glass=true）的窗口模糊可保留（不拖动，不会空块）。
- **Compose renderEffect 正确 API**：`graphicsLayer { renderEffect = androidx.compose.ui.graphics.BlurEffect(rx, ry) }`——是顶层函数 `BlurEffect(radiusX, radiusY, edgeTreatment=TileMode.Clamp)`，**不是** `RenderEffect.createBlurEffect(...)`（不存在），也不是 `android.graphics.RenderEffect`（类型不匹配，Compose 要自己的 `androidx.compose.ui.graphics.RenderEffect`）。API<31 会自动 ignored，但保险起见用 isRenderEffectSupported() / SDK_INT 判断。
- **无线调试端口会变**：连不上（10060 超时）就让用户重开无线调试给新端口，别反复重试。

## 2026-12-01 · 抽屉拖动下方空白真根因（v0.9.8）
- **误诊经过**：用户反馈"上滑到一半下面空、拉到全屏下面空"，先误判为背景模糊合成 → 改 renderEffect（无害但没解决）；再误判为滚动容器高度 → 其实都不对。**真根因**：抽屉面板用了"固定档位高度 targetHeight + translationY 平移整块"的模型，拖动只改 Y 位置不改高度 → 面板底边跟着上移离开屏幕底部，下方露出空白；拉到全屏时顶边到顶但高度还是半屏，下面自然全空。
- **正解**：面板高度必须实时 = 屏幕高 − 顶边位置（screenH − drawnY），底边永远贴屏幕底，上滑时面板"长高"露出更多内容。关键：**高度要在 `Modifier.layout { measurable, constraints -> val h=(screenH-y).toInt(); measure(constraints.copy(minHeight=h,maxHeight=h)); layout(w,h){ place(0, y.toInt()) } }` 的 layout 阶段算**，读 dragY 不触发重组（放组件主体读会每帧重建整张列表又卡）。graphicsLayer 里只做 scale/alpha/圆角裁剪，不再设 translationY（位移交给 layout 的 place）。
- **教训**：抽屉交互先分清是"整块平移"还是"底边固定、顶边拉伸"——底部抽屉必须是后者。用户说"下面空"先量面板实际渲染高度 vs 顶边位置，别急着怪模糊/滚动。
- **装机**：adb daemon 在每条 Bash 命令间会重启、mDNS 设备串（adb-e5472db1-..._tcp）会丢，必须单条命令内 start-server→轮询 devices 拿串→install 一次做完。

## 2026-12-01 · 模型页书页叠放双页签（v0.9.8 后续）
- **需求演化**：用户要把顶部「纯文本/多模态」FilterChip 改成整行书签。经 5 轮画图确认：① 不是凸起小书签，② 选中页与下面整页视角上是一体的，③ 是两页纸叠放、选中页盖住未选中页、中间斜切过渡，④ 转角不能尖角要圆弧，⑤ 未选中页的标签头要跟它自己那页连着（有一整页被盖住、从边缘露出一条），不是孤立的圆。
- **落地 BookmarkTabs.kt `BookmarkTabPage`**：Canvas Path 画两层——底层页(backPagePath，标签头在右、被盖住)+前景页(frontPagePath，标签头在左、右上角「圆弧→斜切→圆弧」)。切换第二项用 `withTransform{ translate(left=w); scale(-1f,1f) }` 整组水平镜像（**scale 无 pivotX/pivotY 参数，镜像要用 translate+scale 组合，x→w−x**）。文字用普通 Text 放两个等宽点击热区，不参与镜像、只换颜色字重。两个 Path 在 `drawPath(... color=..., style=Stroke(...))` 描边。
- **Compose Path API 坑**：`quadraticBezierTo` 已 deprecated，改用 `quadraticTo`（只是警告不影响编译）。`withTransform` 的 `scale(scaleX,scaleY)` 没有 pivot 参数。
- **环境排障（重要）**：① adb daemon 每条 Bash 命令后被回收，connect/start/截图必须单条命令内 connect 完立刻执行；② 无线调试端口会变，连不上时**用 Python 并发 socket 扫端口**（ThreadPoolExecutor max_workers=800，`socket.create_connection(timeout=0.35)` 探 30000-65535）比 adb mdns 可靠——本次扫到 43681（旧 39089 已失效）；③ `adb exec-out screencap -p > 本地文件` 截屏，不要用 `adb shell screencap /sdcard/x` 再 pull（Git Bash 会把 /sdcard 路径转换成 D:/WorkBuddy/... 导致失败）；④ 截图落最近任务/通知栏时，先 `input keyevent 3`(HOME) 再 force-stop+monkey 干净启动。
- **状态**：BookmarkTabs.kt 已接入 ModelPicker.kt，release 编译通过，APK 34MB 装到实机(com.yansui.app, v0.9.8/167, 设备 24129PN74C)。未自动点开模型页确认视觉（悬浮通知遮挡+自动点击定位难），待用户实机打开反馈。0.9.0-0.9.8 均未发 GitHub release、update.json 停在 0.8.121，等实测后统一发。

### v0.9.8 书页标签实机翻车修正（同日续）
- **实机翻车两症状**：① 切到「多模态」时书页形状整个消失只剩普通文字；② 斜切处出现突兀灰色三角、描边交错。
- **根因1（致命）——画布镜像顺序反了**：`withTransform{ translate(left=w); scale(-1f,1f) }` 的变换是「后调用先作用于坐标」——先 translate 再 scale 等价于 x → x+w → −(x+w)，把前景页整个画到负坐标（画布外），所以切第二项时前景页消失。正解：**不用画布变换做镜像，改在 Path 生成阶段用 `mx(x)= if(mirrored) w-x else x` 逐点翻转**，纯函数、不踩矩阵顺序坑。若一定要画布镜像，顺序应反过来 `scale(-1f,1f); translate(left=w)`。
- **根因2——底层页标签头起点太靠右(t0.64w)**：斜切缺口（前景页 cutA→cutB≈0.47w~0.60w）下方露出的是空背景而非底层页纸，形成灰三角。**正解**：底层页标签头起点(0.44w)必须 <= 前景页斜切终点(0.60w)，让缺口透出底层页；两者几何要算过再写，别拍脑袋。
- **根因3——底层页太灰**：backFill 从 surfaceContainer(高) 降到 surfaceContainerLow/Container（只沉半档），描边 alpha 也降(0.42)，避免露出区像贴灰片。
- **露边**：reveal=12dp，前景页宽度=w−reveal 且按选中方向左右偏移，露出底层页侧边，内容 Column 同步加对应方向的 padding。
- **经验**：复杂自定义 Shape 的镜像/叠放，先用 Python 把关键路径点坐标算出来核对「重叠区/露出区」，再落到 Path；画布 scale 镜像的坐标顺序是高频坑。

### 书页标签「斜切转角歪扭」修正（build134）
- **症状**：实机看斜切分隔线两端转角"歪歪扭扭"、斜线像被掰了一下。
- **根因（几何，非审美）**：
  1) 旧代码弧1 `quadraticTo(topEnd+arc,0, cutA, r*0.7)` 的控制点只沿水平方向偏 x，导致弧末端切线斜率≈2（63°），而斜线斜率≈0.51（27°）——**弧与斜线不相切，连接处是折角**；弧2 起点切线45°对斜线27°，又一处折角。三处方向突变 = 视觉"扭"。
  2) 底层页斜边 `(bodyX_back,tabH)→(topStart,r*0.6)` 斜率1.53，前景斜边斜率0.70，**两条斜边不平行会交叉**，交叉处露出灰三角。
- **修法（G1 相切几何）**：统一斜切角 theta=32°，ux=cos,uy=sin。
  - 前景弧1：C1=(topEnd+a, 0)(在水平线上)→ P2=C1+b*(ux,uy)（终点切线沿斜线）；斜线 P2→P3；弧2：C2=P3+c*(ux,uy) → P4=C2+(d,0)=bodyX（终点切回水平）。切线角序列 0/32/32/32/0° 全连续。
  - 底层页斜边用**同一 theta 平行**：topStart=w*0.44，bodyX_back=topStart+tabH*ux/uy；且 topStart < 前景 P2x，全程被前景填充盖住 → 斜切缺口透出底层纸面、无交叉灰三角。
  - 参数 a=d=r(水平切入/切出)，b=c=r*0.55(沿斜线弧长)，cutLen=(tabH-c*uy-b*uy)/uy。
- **验证**：Python 先算关键点+切线角再落 Path（0/32/…/0° 连续、两斜边 y=0/42 处间距 12.3/18.7px 不交叉）。
- **经验**：Compose 自定义 Shape 里"弧+直线"相接，必须让弧端切线方向 = 直线方向（二次贝塞尔控制点放在切线上），否则 G1 断裂必有折角；多条轮廓叠放优先保证"平行且一条被另一条完全盖住"，比给尖角补圆省事且不会交叉。

### 书页标签：去点击黑影 + 切换动画（build135）
- **点击"块黑影"根因**：`Modifier.clickable{}` 默认 indication = LocalIndication(M3 ripple)，在 42dp 高的标签热区矩形上被裁成一块深色圆斑，浅色玻璃底上很显眼。**修法**：`clickable(interactionSource = remember { MutableInteractionSource() }, indication = null){}`，反馈交给选中态颜色+书页动画本身。
- **切换动画实现（关键）**：不要用「坐标 lerp(x, w-x, t)」做镜像——t=0.5 时所有 x 塌到 w/2，整页瞬间塌成竖线。正解是**参数化斜切两端点**：
  - `sign = 1-2t`，`center = w*(0.535-0.07t)`，`span = w*0.08`；`ax=center-span*sign`(顶边起点)、`bx=center+span*sign`(主体顶边终点)。
  - t=0：ax<bx 右倾(~31°)；t=0.5：ax=bx 竖直；t=1：ax>bx 左倾（镜像）。全程形状连续、不塌陷。
  - 斜切两端圆角用**控制点落在顶点**的二次贝塞尔：`lineTo(顶点-退距) → quadraticTo(顶点, 顶点+方向*退距)`，进入/离开切线正好沿两边，天然 G1 相切无折角；退距 `min(r, len*0.42)` 防重叠。
  - 底层页用同一 cutPoints 但 `bias = -0.028*w*sign`（负偏置），保证斜边始终落在被前景覆盖的一侧→两条斜线不交叉、无双线。
- **性能**：`Animatable` 的 value 只在 `Canvas{}` 的 draw lambda（drawBehind）里读，只触发 invalidateDraw 不触发重组；不要放到 Composable 主体读（会每帧重组）。文字色用 `animateColorAsState` 跟随。
- **状态**：build135 装机，两态实机截图正常（t=0 右倾、t=1 镜像），点击无水波纹。

### 书页标签「页签位置不跟选中项走 + 底层页左边断口」修正（build138）
- **症状（用户实机反馈）**：选「多模态」时内容对、但书页页签仍在「纯文本」那侧；底层灰页左侧矮一截、从标签下沿才开始，顶上像是缺了一块。
- **根因1（镜像只翻了一半）**：旧 `cutPoints` 只把斜切两端点坐标按 t 翻转（ax→大、bx→小），但 `frontPagePath` 的**绘制顺序没变**（仍是「顶边从左侧起 → 斜切 → 主体顶边向右」）。端点翻了、轮廓遍历顺序没翻，得到的仍是「页签在左」的形状，只是斜切角度变了。→ 选中态与页签位置永远错位半页。
  正解：**镜像要整条轮廓跟着翻**，写成两份独立完整路径（页签在左 / 页签在右），不要只翻端点：
  - 页签在左：`moveTo(r,0) → 顶边向右到 a → 圆角 → 斜切 ↓右下到 b → 圆角 → 主体顶边向右 → 右侧 → 底 → 左边贯通到顶`。
  - 页签在右：`moveTo(r,tabH) → 主体顶边向右到 b → 圆角 → 斜切 ↑右上到 a → 圆角 → 顶边向右 → 右侧 → 底 → 左边只到 tabH`。
  （页签在右时左边缘只从 tabH 起，所以左半边上面要靠底层页补满，见根因2。）
- **根因2（底层页断口）**：底层页原来画的是「带标签头的形状」，标签头在被盖的一侧，于是**露出的那条窄边只从标签下沿开始**，标签行高度里露出的是背景 → 看起来「左边矮了一截」。
  正解：底层页直接画**整页圆角矩形**（`drawRoundRect`）。它的标签头本来就被前景页完全盖住、根本看不见，用整页矩形才能让露出的窄边从顶边一路贯通到底，永不断口。
- **验证方式（可复用）**：`adb exec-out screencap` 后**用 Python 采样像素 RGB 判定前景/底层**——frontFill=surfaceContainerLowest(247,248,244)、backFill=surfaceContainerLow(241,242,236)，差值仅 6 级，肉眼在缩略图上看不出对错，但采样能精确判定哪一侧是前景页、窄边是否贯通（逐 y 采样 x=58/70/85 全部是 backFill 即贯通）。斜切方向也可用「找 F→B 边界随 y 的漂移」量化。
- **状态**：build138 装机，两态实机采样确认正确（页签跟随选中侧、底层窄边贯通、斜切镜像方向一致）。

### v0.9.9 · Banner 挪到底部 + 技能页留白渐隐 + 描述折叠
- **Banner 位置**：原来挂 `Alignment.TopCenter`，而 Activity 是 `enableEdgeToEdge()` —— 根容器是满屏画布，通知会被画到状态栏底下被压住看不见。现在改为 `Alignment.BottomCenter`，并在 Banner 内 `navigationBarsPadding().padding(bottom = 72.dp)`（72dp 让开底部标签栏），入场/出场换成 `slideInVertically{ it }` / `slideOutVertically{ it }`（从下往上），停留 2.6s。
- **列表顶部渐隐**：`Box(weight(1f)).graphicsLayer{ compositingStrategy = Offscreen }.drawWithContent{ drawContent(); drawRect(verticalGradient(Transparent→Black), size=w×22dp, blendMode = DstIn) }`。要点：**DstIn 必须配 Offscreen**，否则 DstIn 会在窗口画布上把底下所有内容（含页面背景）一起擦成透明；效果是把列表自身顶部擦淡，融进背后背景，滚动时卡片不再硬切。搜索框与列表之间补 10dp 间距。
- **技能描述折叠**：默认 `maxLines = 3` + `TextOverflow.Clip`，用 `onTextLayout { hasVisualOverflow }` 判断是否真溢出（短描述不给箭头）；折叠时同样用 Offscreen+DstIn 把最后 20dp 擦淡（比盖色块干净，卡片是玻璃底），右侧 26dp 圆点里放 KeyboardArrowDown/Up 切换全文。
- **删除反馈**：`engine.deleteSkill()` 的 Boolean 返回值以前丢弃，现在成功 `已删除「x」`、失败 `删除失败：任务执行中不可删除，或技能目录已不存在`，都走 AppBanner（底部）。
- **状态**：0.9.9 / versionCode 168 编译通过并装机。0.9.0–0.9.9 仍未发 GitHub release，update.json 停在 0.8.121。

### v0.9.10 · 技能列表顶部渐隐把首张卡片"裁平"的修正
- **症状（实机）**：技能页第一张卡片（love-companion）顶端被擦掉、圆角消失，头顶变成一条直线，看着像被裁了一刀，还多出一块空白。
- **根因**：顶部渐隐是**常驻**的 `drawWithContent { drawRect(DstIn, 高度 22dp) }`，而列表 `contentPadding(top = 2.dp)` —— 首张卡片顶端整段（含圆角）正好落在这 22dp 蒙版里，被 DstIn 擦成透明。渐隐本身没错，错在「静止状态也在擦」。
- **修法**：
  1) 用 `derivedStateOf { firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > 1 }` 门控，**只有列表真的滚动后才启用**（同时 `compositingStrategy` 在 Offscreen/Auto 之间切换，静止时不额外开离屏层）；
  2) 渐隐强度按滚动量线性长出来：`strength = (scrolledPx / fade).coerceIn(0,1)`，蒙版末端色 `Color.Black.copy(alpha = strength)`，避免刚滚 1px 就"啪"地切掉一块；
  3) 搜索框与列表间距 10dp → 14dp，给足呼吸空间。
- **经验**：**任何贴边渐隐/蒙版都要考虑"静止首屏"**——蒙版吃掉的是内容本身而不是背景，首屏内容一进蒙版区就等于被裁剪。要么门控到滚动后，要么让首项 `contentPadding >= 蒙版高度`。

### v0.9.11 · 技能列表顶部「留白也要一点渐隐」
- **需求**：v0.9.10 把渐隐门控到滚动后，静止时留白变成死白、和卡片之间是硬边；用户要留白段"有一点点渐隐"。
- **做法**：不再门控，改**常量底噪 + 滚动叠加**：`strength = rest + (1-rest) * (scrolledPx/fade)`，`rest = 0.30`，`fade = 15dp`；蒙版末端色 `Black.copy(alpha = strength)`。
  - 关键参数关系：卡片顶部在列表坐标 y = `contentPadding.top`。留白 16dp + padding 6dp ⇒ 卡片顶边在 y=6dp，此时蒙版 α = 0.30*6/15 = 0.12（只有 12% 被擦，圆角形状仍完整），到 y=15dp 才到 0.30 上限，刚好落在卡片顶边内侧 9dp 内、标题行之前——所以是"边缘柔化"而不是"顶端被裁"。
  - 满强度常驻（α=1）才是上次"头顶变直线"的原因；只要**上限压到 0.3 左右、且渐变终点不超过卡片内 10dp**，视觉就是柔和淡出，形状不会被吃掉。
- **经验**：贴边渐隐的"柔和度"由两个量共同决定——峰值 α（决定擦多狠）和渐变高度相对首项位置的偏移（决定擦到哪）。要"若有若无"就降峰值，不要靠缩高度。

### v0.9.12 · 顶部渐隐语义搞反（把"渐隐"做成"裁剪"）的修正
- **症状**：v0.9.11 的顶部渐隐看起来仍是硬切，用户明确说"我要做的是渐隐，不是裁剪，是和下面文字描述一样的渐隐"。
- **根因（关键认知）**：`BlendMode.DstIn` 里**蒙版 alpha 是「保留量」不是「擦除量」**。v0.9.11 写了 `0f to Transparent, 1f to Black.copy(alpha = 0.30f)`，本意"只淡 30%"，实际结果是渐隐末端只保留 30%（擦掉 70%），越往下越接近全透明 → 卡片顶端被整段吃掉，看起来就是裁剪。
- **正解**：跟卡片内描述文字的折叠渐隐用同一套：`0f to Color.Transparent, 1f to Color.Black`（alpha 0 → 1），高度 20dp，从列表顶边往下画。顶端完全淡出、往下 20dp 内恢复实心，卡片顶边是以渐变方式"溶进"留白，圆角与标题都还在。
- **配套**：列表 `contentPadding(top = 2.dp)`，搜索框与列表间留 16dp —— 渐变起点落在留白里，掺进卡片的只有约 18dp，正好在标题行之前收实。
- **经验（写下来避免再犯）**：`DstIn` 蒙版 = "矩阵乘法式裁剪"，alpha 全程都必须**从 0 连续升到 1**；想"更淡"只能缩短渐变高度或把渐变挪到内容之外，**绝不能靠把末端 alpha 调小**。同理 `SrcIn/SrcOut` 也是这种"alpha 即结果 alpha"的语义。

### v0.9.13 · 顶部渐隐"看不出来"的原因（白对白）与带长修正
- **症状**：0.9.12 语义已改对（0→1 渐变），用户仍说"没看出来有渐隐"。
- **根因（视觉物理，非代码错）**：技能卡片底色（surfaceContainerLowest≈247,248,244）和页面背景都是**近白色**，白对白的淡出里能体现差异的只有边框细线和极小色差；之前渐变带仅 20dp，卡片顶边在带内只占 ~18dp，过渡太短太弱，视觉上等于没有。
- **修法**：① 渐变带拉长到 36dp；② 整体上探 12dp（`topLeft = Offset(0, -12dp)`）进留白区——卡片顶边（距列表顶 2dp）落在渐变前半段（α≈0.39），从留白里"溶"出来；1.0 实心点落在卡片顶边内侧约 12dp、标题行之前，标题不被洗淡。滚动时内容在顶部 24dp 内逐渐消失，过渡明显。
- **经验**：近白背景上的"渐隐"效果强度 ≈ 内容与背景的对比度 × 过渡带长度。低对比内容必须加长过渡带才能被肉眼感知；带子长度不够时再正确的 0→1 渐变也"看不见"。
- **状态**：0.9.13 / versionCode 172 装机。

### v0.9.14 · 搜索框-列表间距收窄 + 渐隐压进留白
- 搜索框与列表间距 16dp → 8dp；渐隐带从上探 12dp/36dp 收为上探 8dp/28dp：卡片顶边（距列表顶 2dp）在渐变前半段（α≈0.36）从留白里溶出来，1.0 实心点在卡片顶边内侧约 12dp、标题行之前。间距和渐隐带长度是联动的——留白越窄，上探量和带长按同比例收，实心点始终压在标题行之前。
- **状态**：0.9.14 / versionCode 173 装机。

### v0.9.15 · 列表顶部渐隐结构重做（渐隐带=留白本身，contentPadding 对齐）
- **用户反馈**：间距还能再收、渐隐"完全没做"，要的是**组件（标题/标签/边框）**在搜索框下方溶解，不是卡片边缘柔化。
- **旧结构缺陷（认清）**：渐变带负偏移"上探"进留白，0 点悬空 → 列表顶端（裁切线）保留 ~29% 半透明残影 = "硬切 + 淡影"；且首卡顶边静止时落在带内被擦。视觉上永远读不出"渐隐"。
- **正解（标准 pattern）**：**渐隐带 = 搜索框下那段空间本身**，三个量锁死联动：
  1. 删除 Spacer，不留额外空隙；
  2. 渐变从列表顶端 y=0 开始，alpha 0 → 1，高度 20dp（与卡内描述渐隐同高），**禁止负偏移**；
  3. `LazyColumn contentPadding.top == 带高(20dp)` —— 静止时首卡顶边正好落在带底（alpha=1 处），边框圆角完整、标题实心；滚动时组件在带内从实到无溶解，到顶端已完全消失，无残影无硬切。
- **经验**：贴边渐隐想要"组件消失"的观感，必须保证「裁切线处 alpha=0」+「首项静止位置在带外」。contentPadding.top = 带高 是让这两者同时成立的唯一对齐关系；任何"上探/负偏移"都会在裁切线留残影。
- **状态**：0.9.15 / versionCode 174 装机。

### v0.9.16 · 渐隐带加长 + 前缓后陡曲线
- 带高 20→30dp（contentPadding.top 同步 30dp，静止时首卡仍在带外）；曲线加中间站 `0.55f→alpha 0.42`，溶解提早开始、靠近顶端加速消失，拉长可感知的过渡距离。**带高 = 静止留白**，二者是同一根轴，"更明显的渐隐"和"更小的间距"天然互斥，调参时要点明这个 trade-off。
- **状态**：0.9.16 / versionCode 175 装机。

### v0.9.17 · DstIn 蒙版在 LazyColumn 容器上不渲染 → 换同色幕布
- **决定性证据**：同一设备上，卡内描述文字的 DstIn 渐隐正常渲染，而列表容器的同款 `graphicsLayer(Offscreen)+drawWithContent+DstIn` 完全不生效（用户截图：标题被直线裁断、无任何渐变）。多轮调整 alpha 曲线/带长/偏移均无效——问题不在参数，在机制。
- **最终方案（必然生效）**：放弃蒙版，在列表 Box 内 LazyColumn 之上叠一个「同色幕布」：`fillMaxWidth().height(30dp).align(TopCenter)` + `drawBehind` 画 `curtain → curtain.copy(alpha=0.45)@0.55 → alpha 0` 的竖直渐变。纯 SrcOver 绘制，无离屏层、无 BlendMode，不存在失效模式。contentPadding.top(30dp)==幕布高，静止时首卡完整在幕布下；滚动时组件被底色逐渐覆盖、到顶端完全融入背景，观感与文字淡出一致。
- **幕布取色**：页面底色是微渐变（浅 ECEEE8→E4E6DF / 深 0E1115→0A0C0F），幕布取渐变顶端色，与幕布位置的实际底色误差 ≤3/255，无接缝。
- **经验**：**当"同款机制在小元素上正常、在大容器上失效"时，先止损换等价机制，别在失效机制上调参**——参数怎么调都不会让不渲染的蒙版出现。底色幕布是渐隐的可靠替身，代价是幕布色需与底色对齐（微渐变背景下误差不可见）。
- **状态**：0.9.17 / versionCode 176 装机。

### v0.9.18 · 搜索框与渐隐区之间加干净间隔
- 用户反馈：幕布渐隐有了，但内容消失点紧贴搜索栏底边，没有呼吸间隔。
- 结构改为三段：搜索框 → **10dp 干净底色间隔**（Spacer，渐隐不覆盖）→ 20dp 幕布渐隐区 → 首卡（contentPadding.top=20dp）。滚动时内容在幕布内消失，消失点距搜索栏 10dp；静止总留白 30dp 不变（10 间隔 + 20 渐隐区）。
- **经验**：渐隐区顶端（alpha=0 处）就是内容"消失点"，它必须与搜索栏隔开一段干净底色，否则内容贴着搜索栏蒸发，观感是"间隔没了"。
- **状态**：0.9.18 / versionCode 177 装机。

### v0.9.19 · 幕布直线接缝根因：固定取渐变顶端色 → 按位置插值取色
- **直线根因**：幕布固定用页面渐变的顶端色（ECEEE8），但幕布实际位于屏幕约 1/3 处，该处真实底色已向底色端偏移 2~3 个色阶——**大面积纯色上 2~3/255 的阶差就是一条可见直线**（之前判断"≤3 级肉眼不可见"是错的：均匀色域里的阶差比纹理中明显得多）。
- **修法**：`onGloballyPositioned { curtainY = it.positionInRoot().y }` 拿幕布在窗口里的实际位置，`lerp(bgTop, bgBottom, curtainY/screenH)` 插值出本处底色作为幕布基色——幕布顶边与背景精确同色，接缝消除。
- **同时加强**：幕布 20→24dp，曲线 0f→1 / 0.4f→0.72 / 0.75f→0.30 / 1f→0（上半段维持高覆盖、下 1/3 释放），溶解过程更明显。
- **经验**：**任何"与背景同色的覆盖物"都必须按自身位置从背景渐变里实时插值取色，不能取固定端点色**；且色阶差在均匀大面积上的可见阈值远低于直觉（2~3/255 即可见）。
- **状态**：0.9.19 / versionCode 178 装机。

### v0.9.20 · 聊天消息列表顶端同款渐隐幕布
- 聊天消息区 LazyColumn 自带 `.background(appBackgroundBrush())`（玻璃采样层），渐变从列表顶端开始 → 顶部幕布直接取渐变顶端色（浅 ECEEE8 / 深 0E1115）即与背景无缝，无需技能页那套按位置插值（技能页背景画在页面根上、幕布悬在渐变中段才需要插值）。
- `contentPadding.top` 8→24dp 对齐幕布高，静止时首条消息完整在幕布下方；上滚时消息被底色覆盖消失。幕布画在消息 Box 内、底部渐隐遮罩之后，24dp 高、四段曲线（1/0.72/0.30/0）。
- 注意：幕布是 LazyColumn 的兄弟节点，不进 `layerBackdrop` 采样层——底部输入条玻璃采到的仍是未渐隐内容（合理，玻璃在底部）。
- **状态**：0.9.20 / versionCode 179 装机。

## 2026-12-01 设置分类重组 (v0.9.21/180)
- 设置分类从 5 组拆成 6 组：技能更新从「系统与权限」移出、应用更新从「更新与自动化」移出，两者合并为「软件更新」；余下定时任务+每周回顾单列为「自动化」。
- 重组技巧：Compose 里各 section 本是独立 `if (section == N)` 块，同一 N 可以拆成多个 if 块放在文件不同位置——不用搬大段代码，只需移动 if 边界即可重分组。

## 2026-12-01 教程弹窗文字漏出 (v0.9.22/181)
- 现象：API 开通教程弹窗里介绍文字从卡片缝隙漏出来。
- 根因：自绘 AppDialog 的 text 槽是 **Box**（子组件叠放），不是 M3 AlertDialog 的 ColumnScope——text 里传多个兄弟节点会重叠。ApiGuideDialog 直接放了 Text + LazyColumn 兄弟对，介绍文字被列表压住。
- 修复：调用处包一层 Column。排查了全部 AppDialog 调用点，其余均已 Column 包裹。
- 教训：自绘容器替换 M3 组件时，槽位的 scope 语义（Box=叠放 / Column=竖排）必须与原组件一致，或在注释里显式标注。

## 2026-12-01 步进器图标消失 (v0.9.23/182)
- 现象：轮数上限 +/- 按钮只剩空壳方块、数值文字不居中。
- 根因：OutlinedButton 固定 44×44 但没清 contentPadding——M3 默认左右各 24dp 内边距，内容区被挤成 0 宽，22dp Icon 被 size() 强制后又被父约束 coerce 归零。
- 修复：contentPadding = PaddingValues(0.dp)；文字改 weight(1f) + textAlign.Center 占满两按钮之间并居中。
- 教训：方形图标按钮必须 contentPadding 清零（或直接用 IconButton），M3 默认内边距按文字按钮设计。

## 2026-12-01 工具轮数挪位 (v0.9.24/183)
- 用户指出：模型卡片里 BASE URL/MODEL/Key 都是按厂商独立的，全局的 maxRounds 混在里面语义不一致。
- 处理：轮数上限整体挪到「对话与记忆」页（SectionLabel"工具轮数"），全局设置归全局分组；同时改为点加减立即 saveConfig 生效（原方案依赖同页「保存」按钮，挪页后断链）。
- 细节：即时保存按 engine.config 已落盘的值存，不带上模型卡片里未按「保存」的草稿，避免误提交。

## 2026-12-01 版权行落位 (v0.9.26/185)
- 用户问 "© 2026 言岁AI" 放哪合适：先给位置建议不改，用户确认后实施。
- 落位：关于言岁AI 面板（设置主页介绍卡入口）信息键值行（版本/官网）下方，11sp 弱化色小字。版权惯例位置就是"关于"，不占其他页面空间。
- 版本号小坑：Edit 前若没重新 Read，versionCode 可能已被上一轮顺手改过（184 已存在），报 old_string 不匹配时先 Grep 当前值再改。

## 2026-12-01 v0.9.26 发版（gh release API 通道）
- git push 依旧 502（代理只放行 api.github.com/uploads.github.com，github.com git 端点拒），沿用既定流程：本地攒提交，gh release create 发版+传 APK，gh api PUT 单文件更新 update.json。
- update.json 升级点：新增 "code" 键（AppUpdater.fetch 实际读它，旧文件只有 versionCode 导致 code 恒 0）；新增 "apk_mirror" 直连 GitHub（fetch 支持 apk_mirror 备源，旧文件没配，镜像主源挂了就没得切）。
- 本地 main 领先远端 54 提交（0.9.0→0.9.26 全部未推），代理恢复后需 fetch+rebase 补推；远端历史停在 af5068d (v0.8.89)。

## 2026-12-01 v0.9.26 自查优化
- 仓库卫生：13 个 build*.log 误入库已 git rm --cached，.gitignore 补 *.log 与 _*.png（调试截图，本机留档不入库）。
- 渐变端点色四处硬编码（Theme/Screens/ChatScreen）抽成 BgTopDark/BgBottomDark/BgTopLight/BgBottomLight 公共常量，防幕布与页面渐变漂移出接缝。
- AppDialog 正文槽签名改 @Composable ColumnScope.() -> Unit 并内部包 Column：把"多个兄弟节点会叠放"的坑从类型上根治（无需调用处记得包 Column，向后兼容无 receiver 旧写法）。
- 复查确认：设置 6 个分区索引映射正确（section 1/5 各拆两个 if 块同 key 无冲突）；maxRounds 是 SettingsScreen 顶层单状态两分区共享，无跨页覆盖问题；Banner 串号重置计时（LaunchedEffect(serial)）正确。
- 同版本号重打包 install -r 覆盖装机（无可见行为变化，不发新 release）。

## 2026-12-01 v0.9.26 性能/体积优化（待真机验证）
- **R8 压缩**：release 原来没开 minify，dex 32MB / APK 33MB。开 isMinifyEnabled+shrinkResources + 保守 keep 规则（proguard-rules.pro：core+app 业务层整体保留、kotlinx.serialization 补底、JNI native 方法、枚举 values）→ APK 22.1MB（-33%）。更大压缩率需要放开业务层 keep，风险大不做。
- 坑：produceReleaseComposeMapping 任务要拉 compose-group-mapping:2.4.10，阿里云镜像没有 → 落到 google()/mavenCentral，走 ~/.gradle/gradle.properties 的 systemProp 代理——里面写死 127.0.0.1:7897 早已失效。改成当前会话代理 65448 后成功。**注意：该端口是会话级的，下次构建若失败先 env | grep HTTP_PROXY 同步端口**。
- **displayRows 缓存**：ChatScreen 消息列表 buildDisplayRows 是 O(n) 分组扫描且在 LazyColumn content lambda（非组合上下文）里，每次重组全量重算。提升到组合体 remember(items) 缓存（key=SnapshotStateList 结构相等，列表变了才重建）。教训：remember 不能放进 LazyColumn 的 content lambda（LazyListScope 非 @Composable）。
- R8 试验包已装机（versionName 仍 0.9.26，与已发布 release 的 APK 不同），待用户冒烟：重点测技能加载/Python/备份/序列化路径。mapping.txt 39MB 在 build/outputs/mapping/release/，发版归档用于崩溃还原。
- 遗留优化项（未做）：AgentEngine.initialize() 在 onCreate 主线程跑（extractSkills+loadHistory+loadStream 全是磁盘 IO），冷启动可优化，但 UI 依赖同步就绪状态，需 ready 门控重构，单独排期。

## 2026-12-01 聊天记录不显示 (v0.9.27/186) —— R8 试验包翻车
- 现象：装机 R8 压缩试验包后聊天记录整个不显示。
- 根因：上一轮"性能优化"加的 `remember(items) { buildDisplayRows(items) }`——items 是 `remember { mutableStateListOf }`，引用永不变，remember key 永不失效，displayRows 定格在首次组合的空结果。与 R8 无关，是纯 Compose bug。
- 修复：回退为每次重组直接重算；注释里写了正确优化路径：要用 items.toList() 作 key（List 结构相等比较）而不是列表对象本身。
- 教训：**SnapshotStateList 的引用不变性使它不能作 remember key**；性能优化必须验证"缓存失效条件"在真实数据流下会触发，否则就是永久脏缓存。
- 验证方法：优化只影响消息列表渲染路径，与 R8 无关的判断依据是"回退该 commit 即恢复"。

## 2026-12-01 历史搜索 (v0.9.28/187)
- 「历史会话」列表升级为「历史搜索」：顶部新拟态搜索框（与技能页同款），空查询回退原会话列表；输入后 engine.searchSessions() 跨归档会话全文检索（大小写不敏感，片段以命中位置为中心截 ~60 字，上限 60 条防刷屏）。
- 搜索在 LaunchedEffect(query) 里 250ms 防抖 + withContext(Dispatchers.Default)（逐会话解析 JSON 不能在主线程）。
- 跳转：命中卡点击 → viewingSession + viewingJumpIdx；会话只读弹窗加 rememberLazyListState，scrollToItem(idx-1) 让目标不顶死在顶端；命中消息 Surface 主色 10% 底 + 45% 边框高亮。从列表进入时 viewingJumpIdx=-1。
- 关键词高亮用 buildAnnotatedString + withStyle(SpanStyle(background=primary.copy(alpha=.32)))，口径与引擎一致（lowercase indexOf）。
- AppDialog text 槽已是 ColumnScope（v0.9.26 根治），搜索框/Spacer/结果列表兄弟节点直接竖排，无需再包 Column。

## 2026-12-01 搜索命中跳主页 (v0.9.29/188)
- 用户要求：搜索命中直接跳到主页对话当前位置，不是在归档弹窗里看。
- 关键认知：主页显示流（stream）保留全部历史话题记录（新话题只插 Divider），所以归档消息原文必然也在主页 items 里——按 SessionHit.full 原文在 items 精确匹配 → buildDisplayRows 找到所属行 → scope.launch animateScrollToItem(rowIdx) → mainJumpIdx 高亮（Box 主色 12% 淡底，6s LaunchedEffect 自动清）。
- 检索范围并入当前对话（未归档）：UI 侧用 engine.hitSnippet（片段截取抽成公共函数）扫 items，伪 SessionInfo(id="current", title="当前对话", timeLabel="现在") 排最前。
- 回退路径：items 匹配不到（显示流被清理的极端情况）才开归档只读视图。
- 坑：行高亮包 Box 包裹 itemsIndexed 内容时，itemsIndexed lambda 的收尾多一层 `}`，结构要数清楚。

## 2026-12-02 当前对话检索越界 (v0.9.30/189)
- 用户截图反馈：已开新话题，搜索结果仍出现「当前对话」命中。
- 根因：v0.9.29 的当前对话检索扫了整个显示流 items——而主页流保留旧话题消息（新话题只插 Divider），旧消息被错标为"当前对话"，且与归档会话命中重复。
- 修复：topicStart = items.indexOfLast { it is Divider } + 1，只扫其后的消息；旧话题交给归档检索。
- 教训：显示流 = 全量历史 + 当前话题，「当前」类语义必须以最后一条 Divider 为界，不能拿整个流。

## 2026-12-02 手表 VNC 黑屏排查
- 现象：noVNC 网页只剩黑屏。排查顺序：服务器 vnc-recorder active 正常 → journalctl 显示「手表已拨入」最后一条 12-01 13:33（拨入即 Connection reset），之后持续「等待手表重新拨入」→ 手表无线 adb 192.168.0.105:5555 超时，LAN 5555 端口扫描仅手机在线 → 结论：手表端离线（关机/没电/不在家 Wi-Fi）。
- 关键信息源：ObsidianVault/项目/手表-VNC-远程监控.md（架构/命令）+ 环境/手表-华米.md（adb 接入/拉起命令）。**用户提"之前另外的东西"时先查 ObsidianVault，grep -rli 关键词**。
- 恢复动作（等手表上线后）：adb connect → am startservice ACTION_CONNECT_REVERSE 162.14.114.45:5501 → 补发 WATCHDOG 广播注册看门狗（am startservice 拉起不注册）。

## 2026-12-02 代理恢复后补推 57 提交（rebase 踩坑全记录）
- 背景远端分叉：0.8.9x~0.9.26 期间 update.json 走 gh api 单文件提交，远端 main 攒了 33 个本地没有的提交；本地 58 个提交未推。代理放行 github.com 后 push 报 non-FF。
- rebase 踩坑（按顺序）：①rebase 前有未提交改动（MEMORY.md 追加 + proguard-rules.pro 漏提交）要先 commit；②**git rm --cached 后留盘的文件（13 个 build*.log）会阻塞重放**——历史提交里它们是 tracked，与磁盘 untracked 撞名"would be overwritten by merge"，先 mv 到临时目录再继续；③dumb terminal 下 rebase --continue 报 "EDITOR unset" 不能提交，必须 GIT_EDITOR=true；④失败的 pick 会被 reschedule 回 todo，同一提交反复失败需查真实报错（--continue 输出被吞时手动跑一次不静默）；⑤**checkout --theirs 在 rebase 里是"被重放的本地提交"**——对 update.json 每次冲突取 theirs 会把内容回卷到历史版本，最终态需手动恢复（git show <远端权威提交>:update.json > update.json 单独提交一次）。
- 推送通道：HTTPS CONNECT github.com 时好时坏（502），**ssh://git@ssh.github.com:443 稳定可用**；SSH 显式 URL 推完后 origin/main 跟踪引用不自动更新，fetch 该 URL 后 git update-ref refs/remotes/origin/main FETCH_HEAD 修正（第二次踩到，已固化流程）。
- 终态：远端 main = 7c1edfd，57 提交全部入库（0.8.90→0.9.30 全代码 + R8 规则 + update.json 0.9.26/185），tags 134 个 up-to-date。

## 2026-12-02 UI 审计方案复核 (v0.9.31/190)
- 用户贴入长文 UI/动效优化方案（P0/P1/P2 分级）。逐条核实：AppUpdater 只读 code✅、BookmarkTabs 旧曲线✅、4 处列表无 key✅、config 样例 15✅；**字符/emoji 图标映射表已过时**（全码库 grep 0 命中，主路径早已矢量化）。
- update.json 停在已发布版本（0.9.26）是正确做法——它对齐最新 release 而非本地构建版本，文档"发版前对齐"理解无误但"当前落后是问题"理解偏了。
- 已落地 P0：versionCode→code 双字段回退、4 处稳定 key（消息行按 items 下标锚定/会话按 id/搜索结果按 会话#下标/只读消息按序号）、BookmarkTabs→AppEasing、删 3 处未用曲线导入、步进按钮 44→48dp、config 样例 40。
- 未做（等用户拍板）：P1 令牌归档/会话索引/任务启停、P2 流式输出/记忆结构化、第十二节玻璃材质分级。
- 手机无线调试端口又变：43681→46079（每次连接前扫端口已是常态流程）。

## 2026-12-02 UI 审计方案复核 (v0.9.31/190)
- 用户贴入长文 UI/动效优化方案（P0/P1/P2 分级）。逐条核实：AppUpdater 只读 code✅、BookmarkTabs 旧曲线✅、4 处列表无 key✅、config 样例 15✅；**字符/emoji 图标映射表已过时**（全码库 grep 0 命中，主路径早已矢量化）。
- update.json 停在已发布版本（0.9.26）是正确做法——它对齐最新 release 而非本地构建版本，文档"发版前对齐"理解无误但"当前落后是问题"理解偏了。
- 已落地 P0：versionCode→code 双字段回退、4 处稳定 key（消息行按 items 下标锚定/会话按 id/搜索结果按 会话#下标/只读消息按序号）、BookmarkTabs→AppEasing、删 3 处未用曲线导入、步进按钮 44→48dp、config 样例 40。
- 未做（等用户拍板）：P1 令牌归档/会话索引/任务启停、P2 流式输出/记忆结构化、第十二节玻璃材质分级。
- 手机无线调试端口又变：43681→46079（每次连接前扫端口已是常态流程）。

## 2026-12-02 P1/P2 全量落地 (v0.9.32/191)
- 用户拍板"都做"，把上一轮复核列出的未做项一次性落地：
  1. **令牌归档**：GlassTint（导航/输入栏 backdrop 录制层底色）+ PanelGlass（填充/棱边/顶部柔光深浅分档）令牌入 Theme.kt；替换 Screens/ChatScreen 里 4 处 #121418/#FAFAFA 硬编码。
  2. **面板玻璃分级**：glassPanel（Neu.kt）加顶部窄高光 drawBehind（PanelGlass.topSheen）+ 令牌化填充/棱边；不叠加实时模糊，导航/输入栏真液态玻璃完全不碰。
  3. **会话索引**：AgentEngine 加 sidecar `_index.json`（id/title/count/timeLabel/summary），列表读索引不逐条解析 history；id 集合对不上则重建一次并落盘，兼容老安装。archiveHistory/clearAllChats 同步维护并清内存缓存。
  4. **任务启停与状态**：CronTask 加 enabled/lastRunAt/lastStatus/lastError；CronStore.setEnabled/updateRunStatus；scheduleNext/scheduleAll 跳过停用；AgentTaskService 失败重试一次 + 记录状态；设置页加 Switch + 状态行（成功/失败色）。
  5. **SSE 流式输出**：ModelClient.chatStream 读 event-stream 按 data: 累积 content、tool_calls 按 index 聚合并拼 arguments，返回与 chat() 同构 JsonObject（AgentLoop 工具循环零改动）；解析失败（无 httpCode）自动回退非流式，网络重试耗尽也回退；shouldCancel 每轮 readLine 检查。AgentLoop.run / AgentEngine.send 加 onToken/onStreamStart；ChatScreen 加 streamText 临时气泡。
  6. **记忆结构化**：core 新增 MemoryStore.kt（分类|事实，append 去重更新、update 覆盖旧事实、removeByCategory、trim 每类留最近 30）；memory_write 加 category/match_prefix 与 update/remove_by_category 模式；distill 落盘改走 MemoryStore 去重。旧纯文本记忆兼容。
- 上下文压缩早就有（AgentLoop.compressIfNeeded 预算式字符压缩 24000 触发保最近 10、tool_calls 保留、单条超大兜底，v0.8.27 修过丢 tool_calls 400）；本轮没做"真·摘要/按真实 token 窗口"，仍是占位符 + 字符粗估。
- **签名坑**：手机装的是 release 签名包，debug APK 装不上（INSTALL_FAILED_UPDATE_INCOMPATIBLE）。以后装机直接 assembleRelease 签名包。
- adb 坑：daemon 每次 Bash 调用会重启导致 mdns 设备丢失——必须 start-server;sleep 2;查 devices;install 全放在同一条命令里。
- 编译：`./gradlew :app-android:assembleRelease --offline`（约 2 分钟）；debug 40MB / release R8 后 23MB。

## 2026-12-02 MonoStyle 中英文混排 chip 高度不一致
- 现象：技能卡片「工具授权」chips 里，"文件读写"/"记忆"（中文）比 "Python"（英文）高出一截。
- 根因：TagChip 高度靠 内容 intrinsic height + vertical padding 撑出，没有固定高度；文字用 MonoStyle=FontFamily.Monospace 且没设 lineHeight。等宽字体无中文字形→中文回退系统中文字体，其 ascent/descent/lineHeight 比等宽英文字体大，导致同行高不同。
- 修法：TagChip 的 Box 固定 `.height(22.dp)` + `contentAlignment=Alignment.CenterStart` + Text 用 `MonoStyle.copy(lineHeight=14.sp)`、padding 改 horizontal only。固定高度是根治，lineHeight 双保险。
- 通用经验：凡是 MonoStyle 等宽字体混排中文又靠内容撑高的地方（模型名/端点/工具调用），都可能中英高度不齐，优先固定高度+居中或统一 lineHeight。

## 2026-12-02 发布前代码审查：SSE 降级洞
- 审查 v0.9.32 各高风险链路（流式/记忆/会话索引/定时任务/R8）：停止生成异常路径完整（send 的 catch Exception+catch Throwable 都判断 cancelRequested）；_index.json 老安装 ids 对不上自动重建正确；MemoryStore 兼容旧 `- 事实` 格式、trim 保序；R8 proguard 业务层整体 keep 覆盖新类。
- **发现并修**：chatStream 原来只把"解析失败（httpCode==null）"降级非流式，HTTP 400 直接抛。但国产模型/代理转发常因不认 stream/stream_options 参数返回 400→用户一开流式就报 400，反而比加流式前更差。改为 400 也降级试一次非流式：成功=仅失去逐字效果，非流式同样 400 则抛非流式错误（文案更准），401/403/404 硬错误不降级。
- 教训：给 OpenAI 兼容协议加"可选增强参数"（stream_options 等）必须假设部分供应商不认；降级判定要覆盖"参数被拒（400）"而不只是"解析失败"。

## 2026-12-02 发布前二轮审查
- AppUpdater：isNewer 只按 versionName 逐段数字比较，Release.code 字段解析后无人使用——update.json 的 code 写错不会导致误判更新，发布时按规范对齐即可；1.0.0 > 0.9.32 判定正确；下载残留 versionName 相等时返回 false 不会重复弹装。
- memory_write 收紧：content 缺失原是 !! 抛 NPE（有 executeTool 兜底但文案差），改 ToolException；remove_by_category 原缺 category 会默认清「一般」整类记忆（误删风险），改为一律拒绝要求指明分类。
- R8 assembleRelease 对最新代码构建通过；流式渲染分支（气泡+生成中 / 思考中）逻辑正确。

## 2026-12-02 落地页与备案（言岁AI）
- 用户已有：域名 moyan06.icu（腾讯云注册、已网站备案 蜀ICP备2026022208号-2）、腾讯云服务器 162.14.114.45、公安备案 川公网安备51050402000412号。App 备案走腾讯云"已有主体新增 App"，最简路径；App 名称需与桌面显示名一致，包名 com.yansui.app。
- 落地页在 `landing/index.html`（部署于服务器站点根目录），页脚已挂双备案号；新增 `landing/privacy.html` 隐私政策页（备案必填项），内容按真实数据行为写：无账号无 SDK、Key Keystore 加密、对话仅本机、传输仅三场景（用户自配模型服务商/GitHub 更新检查/定时任务）、权限说明含 Shizuku 可选通道。
- 落地页首屏 CTA 区加了"隐私政策"幽灵按钮 + 页脚小链接，样式与备案链接一致。
- 备案影响评估：Shizuku 是技术通道库不收集数据，对备案/商店均无影响；love-companion（内置 AI 恋人技能，gate.json 已有 18+ 门禁）对工信部备案无影响，用户确认不上应用商店，故无商店审核风险，仅留存记录。
- update.json 里 Release.code 字段解析后实际无人使用——更新判断只按 versionName 逐段数字比较，code 写错不会误判更新。

## 2026-12-02 落地页部署纠偏
- **部署真身在独立仓库 MoYan1638/yansui-landing（本地 E:/WorkBuddyData/yansui-landing），不是 mobile-agent/landing/**——后者只是留档副本，改副本不推送独立仓库 = 线上不更新。用户反馈"看不到"时先核对部署链路再怀疑推送。
- Vercel 项目 yansui-landing 已连接 GitHub 仓库，push 到 main 自动部署（约 30s 生效），vercel CLI `--prod` 都不需要（本次 CLI 部署还撞 502 代理，与 GitHub https 推送同款网络问题；token 在 ~/.vercel_token 仅作兜底）。
- cleanUrls:true → privacy.html 也可用 /privacy 访问；备案隐私政策链接填 https://yansui.moyan06.icu/privacy.html。
