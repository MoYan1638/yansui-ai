# 言岁AI App 本体 UI / 动效优化方案清单

> 作者：豆包（外部顾问），2026-11-30；经核实现状后由本项目按 P0/P1/P2 分批执行。
> 范围：`app-android` Jetpack Compose 外壳界面；不重写 `core` 核心循环、工具调用、持久化与定时任务。
> 产品定位：手机端伪 Agent，用户自带 OpenAI 兼容的 API Key、接口地址与模型名。
> 视觉基准：`prototype/` 下四张 HTML 高保真原型（会话主页、首启引导、模型设置、Skill 库）。
> 代码基线：仓库 `main` 提交 `662afe4`，`versionName = 0.8.85`、`versionCode = 121`。

## 一、保留不动的部分（边界）

1. **底部导航液态玻璃**：玻璃胶囊、滑动透镜指示器、选中磨砂胶囊、回退版玻璃胶囊、Pager 手指跟随。
2. **输入栏液态玻璃**：输入框容器、附件抽屉玻璃、发送按钮现有质感与模糊/高光实现。
3. **现有交互触发逻辑**：长按气泡出菜单、按压缩放、弹窗触点缩放、工具卡片三态折叠、页面 Pager 切换。
4. **核心后端**：模型适配层、有界工具循环、Skill 加载器、文件记忆、备份、Shizuku 通道、定时任务与每周回顾。

## 二、现状偏差（核实记录）

1. 图标用 Unicode 字符 / emoji 渲染（实际盘点还有方案映射表遗漏的 ⧉ 复制、气泡附件胶囊 📄 前缀、API 教程入口「？」）；
2. 圆角发散：8dp×42、12dp×19、16dp×9，另有 7/10/14/20/22/24dp 零散值；
3. 错误色 `FailColor #E05A5A` 硬编码在 ChatScreen；
4. 引导页进度点三步，文案却是 STEP 1/2、STEP 2/2；
5. 动效曲线两套并存（FastOutSlowInEasing / AppEasing），时长档位分散；无 reduced-motion；
6. 内边距混用 7/10/15dp 多套数值。

## 三、设计令牌（P0，已完成）

- **颜色**：error 色纳入 colorScheme（dark `#E05A5A`，light 加深至 `#C63A31` 保对比度），组件禁止裸写 `Color(0xFF…)`；玻璃内部叠色豁免。
- **圆角令牌**：`UiRadius.Small=8dp / Medium=12dp / Large=16dp`；玻璃导航/输入栏自有 22/26dp 不并入；AppShapes 兜底档位保留。
- **间距令牌**：`UiSpacing` 4/8/12/16/24dp 档位；气泡内横向 15→12dp 归档。
- **图标**：引入 `material-icons-extended`（R8 裁剪后 release 增量可控），15+ 类字符/emoji 全部换矢量；发送键 ↑/⏹ 淡入淡出过渡逻辑原样保留。

## 四、分屏清单（P0 已做：圆角/图标/error 色；P1 剩：组件细节、动效档位、引导页口径）

- 会话主页：新会话/附加按钮 Add、长按菜单（ContentCopy/Reply/Add/Share/Upload/Close/DeleteSweep）、附件抽屉 Photo/Description、发送键 Send/Stop、附件胶囊 Description、危险行主题 error、气泡圆角 18→16 与内边距 15→12。
- 模型选择页：✎→Edit（渐变底、层级保留）。
- 设置页：？→HelpOutline、›→ChevronRight、🛍→ShoppingBag（拆 Row）、📖→MenuBook（拆 Row）、✕→Close。
- 弹窗：AppDialog 圆角 22→16dp、阴影 18→14dp。

## 五、动效规范（P1 待做）

- 曲线统一到 AppEasing；时长收敛四档：按压 120 / 小控件 150–180 / 进场 220–260 / 转场 260–300ms。
- 循环动画仅限状态指示（思考圆点、红点呼吸、光标）。
- P2：reduced-motion 适配；StaggerIn 只在首次进入播放；长列表只对首屏条目入场。

## 六、移动端边界（执行约束）

- minSdk 26：实时模糊仅 API 31+，回退渐变玻璃；玻璃只保留导航/输入栏，内容卡片一律 surface+细描边。
- 手势边界：列表滚动不打断 Pager、长按不被滚动吞掉、可点区域达触控目标尺寸。
- 图标只用矢量；mono 用系统等宽不内嵌字体。

## 七、验收标准

1. 无 emoji/字符功能图标；2. 圆角/间距走令牌（玻璃 22/26 豁免）；3. 颜色走 colorScheme；4. 动效落四档、循环仅状态指示；5. 各屏结构与原型一致、交互不变；6. 玻璃模糊/折射/高光/指示器原样；7. API 26–30 回退可读；8. 编译通过、深浅色走查无脱节。

## 执行进度

- **P0 完成（v0.8.86）**：令牌落地、error 色收编、图标全量矢量化、圆角全量归档、气泡 padding 归档、AppDialog 阴影收敛。
- **v0.8.87/v0.8.90 抽屉与输入栏**：附件抽屉定稿为「内联布局 + 独立浮起卡片」（190dp 靠左、UiRadius.Large、玻璃同输入栏）；v0.8.90 真机修复收键盘掉进导航栏（input = max(navInset−ime,0)，与键盘动画同曲线）、点＋自动收键盘（force 清焦点 + insetsController 兜底）、点外部关闭抽屉（消息区透明遮罩，弃 Popup）。
- P1 待做：缓动曲线统一、时长四档收敛、引导页步骤口径、chip/表单细节。
- P2 待做：reduced-motion、StaggerIn 重播策略、空态层级、逐屏回归。
