# iOS 27 计算器 · Android 复刻（非官方）

用 Jetpack Compose 复刻 iOS 27（iOS 26 起的 Liquid Glass 设计）iPhone 计算器 App 的安卓版：基本、科学、换算、数学笔记（含手写、变量、二维/三维绘图）。

> 非官方项目，与 Apple 无关。界面与交互参考 Apple 官方 iOS 27 支持文档截图与公开资料，玻璃材质使用开源库 [Glasmio](https://github.com/NEORUAA/Glasmio)（Apache-2.0，对 iOS 27 Liquid Glass 的 1:1 复刻）。

| 基本 | 科学 | 换算 |
| --- | --- | --- |
| ![基本](docs/screenshots/basic.jpg) | ![科学](docs/screenshots/scientific.jpg) | ![换算](docs/screenshots/convert.jpg) |

| 数学笔记 | 笔记列表 | 模式菜单 |
| --- | --- | --- |
| ![数学笔记](docs/screenshots/math-notes.jpg) | ![笔记列表](docs/screenshots/notes-list.jpg) | ![模式菜单](docs/screenshots/mode-menu.jpg) |

横屏（基本 / 科学 / 转换）—— 对应 iOS 18 起的横屏布局：基本是 5 列 × 4 行宽胶囊键排在下方，科学/转换是 10 列 × 5 行宽胶囊键：

![横屏基本](docs/screenshots/landscape-basic.jpg)
![横屏科学](docs/screenshots/landscape-scientific.jpg)
![横屏转换](docs/screenshots/landscape-convert.jpg)

模式菜单（基本带「＋− ×÷」图标、科学 ƒ(x)、数学笔记 坐标轴双曲线、分隔线、转换 ⇆，与 iOS 18/26 一致；「转换」即 iOS 中文版对 Convert 的叫法，旧称换算）：

小窗（240×400dp 自由窗口，基本 / 转换）：

![小窗基本](docs/screenshots/small-window-basic.jpg) ![小窗换算](docs/screenshots/small-window-convert.jpg)

## 参考（细节校对依据）

没有可公开获取的 iPhone 内置计算器 IPA（系统 App 不对外分发、也没有公开解密包），所以界面细节以 Apple 官方资料为准，并逐项对照：

- Apple 支持文档 iOS 27 版《在 iPhone 上使用计算器》系列（基本 / 科学 / 换算 / 数学笔记 / 二维与三维图形 / 历史记录），以及文档中的官方 iPhone 截图（本仓库 `research/` 下只保留说明，不随源码分发）。
- Apple 支持文档对横屏键位的说明（横屏时 `Rad/Deg` 位于底部中间、`Rand` 位于左下或中下），对应本项目的横屏 10 列科学布局。
- MacRumors《iOS 18: What's New With the Calculator App》与 Gadget Hacks 的 iOS 18 计算器评测截图：换算模式的两行数值 + 橙色互换箭头、单位选择器的搜索框/类别胶囊/字母索引/汇率更新时间、模式菜单四项（基本/科学/换算/数学笔记）与 iOS 18 起「方向不再强制切换模式、两种方向都可使用当前模式」。
- iPadOS 18 计算器 SwiftUI 复刻（bofeiw/ios-calculator-clone-for-ipados）用于对照换算单位类别列表。
- 液态玻璃材质：NEORUAA/Glasmio 0.1.7（Apache-2.0，iOS 27 Liquid Glass 的开源复现）。

## 外观：为什么计算器不跟随浅色模式

iPhone 计算器从 iOS 18 重做到 iOS 26/27 **始终是深色外观**，系统切到浅色也不会变白（浅色的计算器只存在于 iPadOS / macOS）。本项目照此处理：基本/科学/换算固定深色；数学笔记（属于备忘录家族）跟随系统深浅色，浅色模式下是白底黑字。

## 下载

- GitHub Actions 每次提交自动构建：`ios27-calculator-release` 产物（约 44 MB，arm64-v8a + armeabi-v7a）。
- 发布标签 `v*` 会自动生成 GitHub Release。

## 功能

- **基本计算器**：表达式显示、标准运算优先级、百分比（`100+15%=115`，再按 `=` 得 `132.25`，输入新数再按 `=` 套用上次运算）、重复按 `=`、`C/AC`、长按 C/删除 全清、长按结果拷贝、历史记录（点历史恢复表达式与结果、编辑删除、清空、长按拷贝）。
- **状态记忆**：当前模式（基本/科学/换算）、角度单位（度/弧度）、换算所选单位都会持久化，重启 App 后保持。
- **外观**：和 iPhone 原版一致，计算器（基本/科学/换算）固定深色，不随系统浅色变白；数学笔记跟随系统深浅色（浅色时是白纸黑字）。
- **横屏**：横屏基本模式为「显示在左、键盘在右」；横屏科学/换算为经典 iPhone 横屏 10 列布局（左 6 列科学键 + 右 4 列基本键盘），转换显示在右上方。屏幕旋转不受系统自动旋转开关限制（fullSensor）。
- **小窗**：作为自由窗口/分屏被缩小时，整个界面按 360×600dp（竖）/ 640×320dp（横）逻辑画布等比缩放，不裁切、不重叠。
- **科学计算器**：`sin/cos/tan` 及反三角与双曲函数（`2nd` 切换）、`x² x³ xʸ eˣ 10ˣ 2ˣ`、`1/x √ ∛ ʸ√ ln log₁₀ log₂`、`x!`、`EE`、`π`、`e`、`Rand`、`Rad/Deg`、`mc m+ m− mr`；横屏自动切换左右分栏布局。
- **换算**：长度/面积/体积/重量/温度/速度/时间/压力/能量/功率/数据/角度/货币，支持输入即换算、互换单位；汇率在线更新（open.er-api.com，失败时用缓存或离线近似汇率）。
- **数学笔记**：
  - 自动求值：键入表达式 + 空格或 `=`，结果以橙色追加显示；自动/建议/从不三档（右上角 `…` 菜单）。
  - 变量：`Airfare = $600`、`Lodging = $223 × Days`，后面的表达式自动重算；变量名与结果橙色高亮。
  - 单位与货币混算：`50 m in feet`、`42 meters + 143 feet`、`$100 in CNY`。
  - 二维绘图：`Y = 0.5x + 1`（或任何含两个未定义变量的方程）→ 插入图形；支持拖动/双指缩放、图例工具条、网格开关、等比例坐标轴、复制、删除。
  - 三维绘图：`z = sin(xy/10)` → 插入三维图形；软件光栅 3D 曲面，拖动旋转。
  - 手写：手写画布 + ML Kit Digital Ink（优先尝试 `zxx-Zsym-x-math` 数学模型，ML Kit 当前版本若没有该模型会自动回退到 `en-US`；需要 Google Play 服务下载模型，失败时提示并保留墨迹）。
  - 撤销/重做、分享、照片插入、笔记列表（搜索栏在本机存储）。
- **Liquid Glass**：顶部圆形玻璃按钮、玻璃按键、按下高光与弹性形变、玻璃模式菜单、玻璃底部弹层与弹窗，全部由 Glasmio 渲染。
- 深色/浅色跟随系统；中英文界面跟随系统语言。

## 构建

CI 在 GitHub Actions 上免费构建（`.github/workflows/build.yml`）：`testDebugUnitTest`（25 个单元测试：数学引擎、笔记引擎、计算器状态机、模式/单位持久化）+ `assembleDebug` + `assembleRelease`，产物在 Actions 的 Artifacts；打 `v*` 标签会自动发 Release。

本地构建需要 JDK 21、Android SDK 37.1：
```sh
./gradlew :app:testDebugUnitTest :app:assembleRelease
```

## 技术栈

- Kotlin 2.4.21 + Jetpack Compose（BOM 2026.09.00）
- AGP 9.4.1，`compileSdk 37.1`，`minSdk 31`（Glasmio 要求；AGSL 折射需要 Android 13+，低版本自动退化）
- [Glasmio](https://github.com/NEORUAA/Glasmio) 0.1.7（`glasmio-ui` / `glasmio-glass` / `glasmio-icons`）
- ML Kit `digital-ink-recognition` 19.0.0
- kotlinx.serialization（本地 JSON 持久化：笔记、历史、设置、汇率缓存）

## 签名

仓库里的 `keystore/ci.p12` 是公开的 CI 调试签名（口令 `budgetmeow`），仅用于让 CI 产物可覆盖安装。正式发布请换成你自己的密钥。

## v1.3.1 更新要点（2026-12-21）

![重新打开恢复上次输入](docs/screenshots/session-restore.jpg)

- **字体换成主人提供的 iOS 26「苹方中简」可变字体**（`res/font/pingfang_sc.ttf`，wght 轴 150–700，含 5 万字形，拉丁数字也是苹方自带的类 SF 设计）。Compose 里按苹方的字重名映射：Light 250 / Regular 330 / Medium 380 / Semibold 520 / Bold 630；显示数字和按键数字从原来的「Light」改成 **Regular 330**（实测官方截图大数字笔画占比 0.113 ≈ 苹方 330 的 0.115；按键数字官方 0.463 介于 330–380 之间）。移除了上一版的 Inter。
- **重新打开记住上次输入**：iPhone 计算器关掉重开会保留上次输入/结果（iOS 18 论坛常见「计算器停留在上次结果」的反馈）。现在把 expr / justEvaluated / evaluatedExpr / result / lastOp 存成 `calc_session`（SharedPreferences JSON），每次变化通过 snapshotFlow 写入，冷启动用 `CalculatorState(store, store.session)` 恢复；按 AC 清空后重开就是 0。单元测试 `lastInputIsRestoredAfterReopen`。

## v1.3.0 更新要点（2026-12-21）

- **转换模式键盘**：按 Apple 官方 iOS 27《转换单位或货币》文档截图，转换模式键盘是「6 列科学键（5 行）+ 4 列胶囊基本键」。iOS 18 时代的转换是纯基本键盘（见 ioshacker 当年截图），iOS 26 起改为与科学共享键盘，本 App 跟最新版。科学键行外沿现在与下方基本键左右对齐（同宽网格，圆键缩小时把空余宽度均分到间隙）。
- **上次模式**：只记住「基本 / 科学」；停在「转换」时关闭 App，重开回到之前的基本或科学（转换不写入 lastMode）。
- **开屏**：去掉启动闪屏里的计算器图标（`windowSplashScreenAnimatedIcon = transparent`），纯黑开场。
- **字体**：App 内置开源 **Inter**（SIL OFL，4 个字重，`res/font/inter_*.ttf`，许可 `assets/licenses/Inter-OFL.txt`）用于数字与拉丁字母（最接近苹果 SF Pro 的免费字体），中文仍回退到系统字体（本机系统字体为苹方时中文就是苹方）。苹果的 SF Pro / 苹方为专有字体，不能随 App 分发，所以**未内置苹方**；在系统字体不同的手机上，中文会显示该机的系统字体。`GlasmioTheme(typography = glasmioTypography(CalcFontFamily))` 全局生效，另在自绘文本的 TextStyle 里补 `fontFamily = CalcFontFamily`。

## v1.2.0 更新要点

- **横屏按 iOS 18/26 原版重做**：基本模式 = 上显示 + 下方 5 列 × 4 行宽胶囊键（7 8 9 AC ÷ / 4 5 6 +/− × / 1 2 3 % − / ⌫ 0 . = +）；科学/转换 = 上显示 + 10 列 × 5 行宽胶囊键，逐键对应 Apple 横屏截图（`( ) mc m+ m− mr | AC +/− % ÷` … 第五行 `⌫ sinh cosh tanh π Rad Rand 0 . =`）。参考：瘋先生（mrmad）iOS 18 計算機教學里的横屏实拍截图。
- **模式菜单**：补上原版图标（基本=2×2 运算符、科学=ƒ(x)、数学笔记=坐标轴+双曲线+x/y、转换=⇄）、在「转换」前加分隔线；中文模式名改为 iOS 官方的「转换」。
- **删除键**：⌫ 图标放大到约键帽一半（SF `delete.left`，与 iOS 同款图形）。
- **小窗基本/科学显示区**：字号按显示区高度自适应，长结果不再被下方键盘截掉下半部分。
- **App 图标**：换成主人提供的 iOS 计算器图标（前景为原版像素风计算器图形，自适应图标，背景为原版浅灰渐变）。

## v1.2.6 – v1.2.9 更新要点（2026-12-21）

- **减号「−」字形光学居中**：Roboto/Noto 把 U+2212 画得比键帽中心低约 0.06em（实测竖屏 2.1dp、横屏 1.6dp）；所有按键标签（含基础键 `CalcKey(label=…)` 与横屏胶囊键 `PillCalcKey`，二者此前绕过了 `mathLabel`，v1.2.8 修好）统一给 `−` 加 `BaselineShift(0.06f)`，现在 ÷ × − + 中心一致。
- **最终方案（v1.2.9）**：独立的「−」运算符键改由 Canvas 画一条圆角横杠（宽 0.54em、粗 0.105em）精确居中（字体基线偏移会被居中线盒抵消一半，所以不再依赖它）。
- **旋转锁定的可靠实现**：Android 的 `SCREEN_ORIENTATION_PORTRAIT` 是相对「显示器的自然方向」的，在虚拟/副屏上会把屏旋转 90° 导致黑屏；改用 `SCREEN_ORIENTATION_LOCKED`（锁定当前方向），旋转锁定开启时保持当前朝向，关闭时 `FULL_SENSOR` 按重力自由旋转。

## v1.2.4 / v1.2.5 更新要点（2026-12-21）

- **横屏基本模式按 iOS 18 实拍重排**：5 列宽胶囊键铺满屏宽（左右各留 8.3% 边距，与 iPhone 实拍量得一致），胶囊宽高比约 3:1，键盘贴底；显示数字紧贴键盘上方，历史/模式两个圆形玻璃按钮在左上/右上角。
- **跟随系统旋转锁定**：`screenOrientation` 保持 fullSensor 以保留真机横屏能力，但 `MainActivity` 读取系统「自动旋转」开关（`accelerometer_rotation` / `user_rotation`，并注册 ContentObserver 实时响应开关切换）：锁定开启时按锁定方向固定（通常竖屏），关闭时允许重力感应旋转。与 iPhone 计算器一致——锁屏旋转时不会乱转。

## v1.2.3 更新要点（2026-12-21）

- **模式菜单恢复液态玻璃弹层样式**（撤回 1.2.2 的自绘面板）：继续用 GlasmioMenu 的毛玻璃面板与拟物按钮；保留官方图标（基本 ＋−×÷ 2×2、科学斜体 ƒ(x)、数学笔记坐标轴、转换 ⇆）、分隔线与「转换」。
- **菜单可以立刻连点**：每次菜单关闭时整块菜单实例重建（`key(menuGeneration)`），旧弹窗立即销毁，不用等退场动画；实测选「科学」后马上再点右上角按钮，菜单当场重开且勾已在新模式上。
- **磁贴打开更快**：`MainActivity` 改 `singleTask`（复用已有任务，不重建）；磁贴 PendingIntent 加 `FLAG_ACTIVITY_NO_ANIMATION`（只剩控制中心收起这一段系统动画）；启动闪屏改为纯黑 + 计算器图形（`windowSplashScreenBackground/AnimatedIcon`），和黑色界面无缝衔接。

## v1.2.2 更新要点（2026-12-21）

- **控制中心磁贴 + 长按图标快捷方式**：新增 `CalcTileService`（快捷设置磁贴，一点打开计算器，在控制中心编辑里添加「计算器」）；长按桌面图标可直达 基本 / 科学 / 转换 / 数学笔记（`res/xml/shortcuts.xml`，通过 `MainActivity` 的 `calc_mode` extra 处理）。
- **模式菜单重做（更快、可连点）**：不再是独立 Popup 窗口，改成同窗口内嵌面板；选择后立即生效、立即关闭，不等退场动画；120ms 弹出动画；图标按官方：基本 = ＋−×÷ 2×2、科学 = 斜体 ƒ(x)、数学笔记 = 坐标轴双曲线、转换 = ⇆，中间保留分隔线，中文名「转换」。
- **换算按官方改为「任一栏都能输入」**（Apple 支持文档：在任一栏中输入一个值以在你键入时查看转换结果）：点数值区选中该栏（选中栏白色、另一栏灰色），点单位名/箭头弹出单位选择器；交换按钮不变。
- **数学笔记对齐官方**：
  - 默认**深色背景**（官方：数学笔记默认使用深色背景），`…` 菜单新增「**使用浅色背景**」开关（持久化）。
  - `…` 菜单改为官方文案：「**数学结果**」→「插入结果 / 建议结果 / 关闭」。
  - 「建议结果」模式下输入 `=` 后出现「**解题**」按钮，点一下才插入答案（不再自动显示）。
- **基本模式竖屏**：结果数字贴近键盘上方（官方截图量得数字底到首行键仅约 8dp）。

## v1.1.0 更新要点

- 横屏：基本模式为「历史 / 显示 / 键盘 / 模式按钮」一行式；科学/换算为 10 列键盘（上一条为 v1.0 的旧布局），换算的两行数值放在标题行右侧。
- 小窗：`ResponsiveRoot` 以 360×600dp（竖）/640×320dp（横）为逻辑画布按比例缩放 `LocalDensity`；换算两行数值有明确行高与随高度计算的字号，科学键盘按「固定间距 + 剩余高度」缩放，任何小窗都不再被裁切。
- 换算：选择不同类别单位时另一侧自动切到同类默认单位；新增「力」与「油耗」类别；油耗为倒数换算（L/100km ↔ mpg ↔ km/L）。
- 结果格式：换算结果保留 6 位有效数字（至少 2 位小数），输入框最多 6 位小数。

## 已知边界

- 手写识别依赖 Google Play 服务；无 GMS 或模型未下载成功时会提示，已写墨迹仍显示在笔记里。ML Kit 官方模型目录里没有专门的数学手写模型（`zxx-Zsym-x-math` 已不在 manifest 中），回退的英文模型对数字较准、对运算符有限，达不到 Apple 手写数学的水平。
- 手写「竖式求和」（画横线把上面的数字相加）未实现；手写结果以「识别成文字行」方式插入笔记，而非原位墨迹转写。
- 图形视图是单个方程一块图（原版可把多个方程叠在同一张图上）；二维图加载入时的默认视窗为 ±10、可拖动和双指缩放，没有原版的坐标轴自动适配动画。
- 货币汇率来自免费公共接口，仅供参考。
- `glasmio-icons` 包含完整 SF Symbols 目录，开启资源压缩/R8 后仍会让包体偏大。

## 许可

代码 GPL-3.0（见 LICENSE）。Glasmio 为 Apache-2.0；SF Symbols 相关资源由 Glasmio 提供。
