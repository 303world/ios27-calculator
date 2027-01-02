# iOS 27.2.1「计算器」原包逆向分析

> 数据来源：iPhone14,7（iPhone 14）的 iOS 27.2.1（24B156），iDroid 根文件系统中的
> `/private/var/containers/Bundle/Application/14E910D7-7285-406F-B9E9-A379C669A108/Calculator.app`。
> 分析方法：Mach-O 结构解析 + ObjC/Swift 元数据提取 + `.loctable`/Assets.car/plist 解码。
> Swift 源码无法还原（只有二进制），这里记录的是「元数据级」的确定事实。
> 结构化数据见本目录 `original/`（buttons / colors / converter_units / loctable_en_zh）。

## 1. 包体

| 项 | 值 |
| --- | --- |
| Bundle ID | `com.apple.calculator` |
| 版本 | 12.0 (225) · MinimumOSVersion 27.2 |
| 构建 | Xcode 27.0 (27A225b)，SDK iphoneos27.2.internal (24B107) |
| 架构 | Mach-O 64-bit arm64e（1,708,192 B，PIE） |
| 平台 | UIDeviceFamily 1,2（iPhone + iPad） |
| 方向 | iPhone：竖屏 + 左右横屏（不含倒置）；iPad：四方向 |
| URL scheme | `PrivateURLSchemes = ["calc"]`（支持用 `calc://…` 恢复表达式/单位，见 §8） |
| AccentColor | `#FF9300`（sRGB 255,147,0；P3 0.93,0.51,0） |
| 启动屏 | 纯黑（LaunchScreenColor） |
| 插件 | `PlugIns/CalculatorWidget.appex`（小组件，二进制 98,928 B） |
| App Intents | `LaunchCalculatorOpenIntent`（打开 App），App 值 `CalculatorAppView` |
| 帮助 | CFBundleHelpBookName `com.apple.calculator.help` |
| 表亲 | `com.apple.NanoCalculator.watchkitapp`（watchOS） |

### 链接的库（33 个，节选）

SwiftUI · UIKit · SwiftData · Swift Observation · AppIntents · TipKit · Combine · Foundation ·
CoreGraphics · CoreServices · Accessibility · DeveloperToolsSupport · Network ·
**Calculate.framework**（表达式/计算引擎、单位数据）· **CalculateUI.framework**（键盘/显示器 UI 组件）·
**NotesUIServices.framework**（数学笔记宿主，`MathPaperViewWrapper`）· TextInputUI ·
ManagedConfiguration（MDM 限制）· FrontBoardServices · SpringBoardServices · PrivacyDisclosureCore ·
libswiftCore / Observation / Concurrency / StringProcessing 等。

> 注意：Calculate.framework / CalculateUI.framework 在系统盘上**只有资源、没有二进制**——它们的代码在
> dyld 共享缓存（`/System/Library/Caches/com.apple.dyld`）里，本次未抽。

## 2. 代码结构（ObjC 类 39 个，Swift 类型 128 个）

| 类 | 作用 |
| --- | --- |
| `AppDelegate` / `SceneDelegate` | 生命周期、scene、URL、快捷指令 |
| `CalculatorViewModel` | 主状态（模式、输入/结果、内存、精度、焦点…） |
| `CalculatorKeypadViewModel` | 键盘：哪些键生效、shift、Deg/Rad、RPN |
| `CalculatorExpressionManager` | 表达式/求值调度（`_calculateEngine`） |
| `CalculatorToolbarViewModel` | 顶栏：模式菜单、历史、转换开关 |
| `CalculatorHistoryViewModel` + `CalculatorHistoryRecordManager` + `SchemaV1.HistoryRecord` | SwiftData 历史记录（含分节、去重、多选删除） |
| `CalculatorUnitConversionViewModel`(+Wrapper) + `…DataProvider` | 单位换算状态/单位清单 |
| `CalculatorCurrencyCacheProvider` | 汇率缓存（来自 Yahoo Finance，图标资源 `yahoo-finance.png`） |
| `CalculatorLayout` + `CalculatorButtonSizeCacheManager` | 布局尺寸（按钮尺寸缓存 `calculator_button_sizes.cache`） |
| `CalculatorMDMRestrictionsManager` | 描述文件限制（`_isCalculatorMode*Allowed`） |
| `CalculatorPrivacyDisclosureManager` / `CalculatorTipManager` | 数学笔记隐私披露 / TipKit 提示 |
| `AnalyticsManager` / `AnalyticsTimeStampInfo` / `AppRotationPPT` | 埋点、UI 测试 |
| `AppSettings` · `StoreContext` · `Utilities` · `Helper` · `DebugMenu` | 设置/存储/调试菜单 |

App 内可见 Swift 源文件名（断言字符串）：`CalculatorDisplayView.swift`、
`CalculatorHistoryRecordManager.swift`、`DebugMenu.swift`、`DelayEffectModifier.swift`。

## 3. 状态模型（由 Swift 反射字段名还原）

- **模式 mode**：`basic` `scientific` `mathPaper`（数学笔记）`programmer`
- **正交开关**：`isUnitConversionMode`（转换）、`isRPN`、`isArabicMathAllowed`、
  `showShiftedButtons`、`__showSeparator`（千位分隔符）、`__automaticPrecision` /
  `__currentPrecision`（小数位数）
- **焦点 focus**：`standardInputField` `unitConversionInputField` `unitConversionResultField`
  `rpnInputField` `unitConversionSearchField` `unitConversionCategoryList`
  `unitConversionSearchList` `unitConversionRecentList` `unitConversionDefaultList`
- **显示**：`__currentDisplayMode` = `none` / `ascii` / `unicode`
- **程序员进制**：`CurrentInputBase` = `8` / `10` / `16`
- **内存**：`_memoryValue`
- **历史记录 SchemaV1.HistoryRecord**：`id` `mode` `isRPN` `isCurrency` `assumeDegrees`
  `inputValue` `resultValue` `inputUnitID` `resultUnitID` `timestamp`
- **历史分节**：`custom` `today` `yesterday` `previousSevenDays` `previousThirtyDays`
- **权限/可用性原因**：`missingNotesApp` `missingNotesPreflight` `noInternetConnection`
  `scientificModeDisabled` `mathPaperModeDisabled` `programmerModeDisabled`
  `unitConversionDisabled` `rpnModeDisabled`
  （MDM 描述文件可禁用某项：文案「此功能受描述文件控制。」）
- **单位换算选择器状态**：`__selectedCategoryID` `__selectedUnitID` `__searchText`
  `_recentUnits` · `_internalUnitCategory` · `_internalInputUnit` · `_internalResultUnit`
- **布局**：`horizontalBasic` `horizontalScientific` `verticalBasic` `verticalScientific`，
  按钮尺寸 `basicButtonSize` / `scientificButtonSize`
- **调试菜单**：Create History Items / Restart App / Show Tips / Number Format from Locale /
  Clear All Records / Currency·Unit Conversions 等

## 4. 键盘按钮全集（`Calculate…CalculatorButton` 枚举，90 个）

基本/通用：`allClear` `clear` `negate` `percent` `divide` `multiply` `subtract` `add` `equals`
`decimal` `mode` `digit0`…`digit9` `openParenthesis` `closeParenthesis` `delete` `comma`

记忆：`memoryClear` `memoryAdd` `memorySubtract` `memoryRecall`

科学：`shift` `square` `cube` `power` `exponential` `exponentialBase10` `exponentialBaseY`
`exponentialBase2` `reciprocal` `squareRoot` `cubeRoot` `root` `xRoot` `logarithmNatural`
`logarithmBase10` `logarithm` `logarithmBase2` `factorial` `sine` `cosine` `tangent` `pi` `random`
`eulerNumber` `timesPowerOfTen` `radians` `degrees` `hyperbolicSine/Cosine/Tangent`
`inverseSine/Cosine/Tangent` `inverseHyperbolicSine/Cosine/Tangent`

程序员：`digitA`…`digitF` `digitFF` `digit00` `bitwiseAND` `bitwiseOR` `bitwiseNOR` `bitwiseXOR`
`rightShiftBy1Bit` `leftShiftBy1Bit` `rightShiftByYBits` `leftShiftByYBits` `rotateRight`
`rotateLeft` `byteFlip` `wordFlip` `neg` `not` `mod`

RPN：`drop` `swap` `rollUp` `rollDown` `enter`

（完整列表：`docs/original/buttons.json`）

## 5. 本地化

- `Localizable.loctable`：56 个语言，英文 324 键 / zh_CN 315 键（另有复数、设备变体）。
- 模式菜单中文：`基础` `科学` `程序员` `数学笔记` `转换` `RPN 模式` `阿拉伯数学`
- 顶栏/菜单：`更改计算器模式` `显示历史记录` `隐藏历史记录` `清除历史记录` `全部删除` `删除(%lld)`
  `拷贝结果` `拷贝表达式` `拷贝上个结果` `显示千位分隔符` `隐藏千位分隔符` `小数位数` …
- 无障碍标签：`加（或按下 + 键）` `计算数值的平方根（或按下Option-V键）` 等（键帽式说明）
- 换算：`单位转换` `输入单位` `结果单位` `交换单位` `搜索所有单位` `最近所选单位`
  `汇率不可用` `“计算器”无法转换货币，因为尚未接入互联网。`
- 空态：`无历史记录`、`未找到“%@”的相关结果`、`检查拼写或尝试新搜索词。`
- 单位名表：`Calculate.framework/LocalizableUnits.loctable`（1.67 MB）、
  `LocalizableUnitsOutput.loctable`（3.95 MB）、`LocalizableErrors.loctable`（167 KB）等。
- 完整 en/zh_CN 对照：`docs/original/loctable_en_zh.json`

## 6. Assets.car（Xcode 27 / CoreUI 1011，242 个 rendition，44 个逻辑资源）

- `AccentColor` = #FF9300；`LaunchScreenColor` = 黑
- 14 个 `Color-N`（按钮灰阶、分隔线、文字灰（sRGB 212/189/63…）、半透明蒙层等）
- `Gradient-1` / `system-dark`（渐变）
- App 图标（iOS 26/27 分层 `.icon` 结构）：`AppIcon.iconstack` + `AppIcon.iconstack` +
  1024×1024 的 `UIAppearanceAny` / `UIAppearanceDark` / `ISAppearanceTintable` PNG；
  分层 SVG：`2.back` `3.buttonsorange` `4.buttonsgrey` `5.screen`
- `apple.math.notes`、`math.operators`、`radicand.squareroot.ar`、`function.ar`（数学笔记用到的
  SF Symbol 变体资源）、`yahoo-finance.png`（汇率来源署名）
- 颜色原始值：`docs/original/colors.json`

## 7. 单位换算数据库（Calculate.framework/ConverterUnits.plist）

15 类、241 个单位：

| 类 | 数 | | 类 | 数 |
| --- | --- | --- | --- | --- |
| Angle | 8 | | Power | 5 |
| Area | 14 | | Pressure | 8 |
| Currency | 112（只有代码，无汇率，运行时拉取） | | Speed | 6 |
| Data | 12 | | Temperature | 3 |
| Energy | 10 | | Time | 9 |
| Force | 6 | | Volume | 19 |
| Fuel | 5 | | Weight | 11 |
| Length | 13 | | | |

每个单位带：`ValueToBase` / `BaseNumerator` / `BaseDenominator`、`BestEquivalent`（首选等价单位）、
`NextSmallest`（下一小单位）、`PreferredUnit`、`MeasurementSystem`（Metric/US）、`DoNotSuggest`、
`Subunits`、`IsDisplayName`。完整数据已转成 `docs/original/converter_units.json`。

## 8. 行为线索（从 `__oslogstring` 还原）

- **URL 恢复**：支持 `calc://` 带 query；"Restoring calculator from url" → 解析 query →
  可解则算；含单位的 query 会设置输入/结果单位并切到单位换算模式；含货币时若汇率不可用会提示
  「Unable to recompute unit conversion due to currency conversion being unavailable」。
- **历史**：SwiftData 存储；分节（今天/昨天/过去 7 天/过去 30 天）；**重复计算去重**
  （"Duplicate calculation performed, skipping adding existing entry"）；点历史可回填表达式
  （"Restored expression from history"）；单位换算/货币按设置决定是否写入历史。
- **货币**：`CalculatorNetworkManager` + `CalculatorCurrencyCacheProvider`；无网络时
  「Currency Rates Unavailable / 汇率不可用」；有缓存/刷新时间 (`lastRefreshDate`)。
- **按钮尺寸缓存**：`calculator_button_sizes.cache`（basic/scientific 尺寸）。
- **提示**：TipKit / `modeMenuTip`。
- **其它**：按百分比 resolve 单位名、`unitGlossary`、最近单位 `recentUnits`。

## 9. 与当前安卓复刻（v1.8.1）的差距清单（按原包事实）

1. **程序员模式**（原包有：进制 8/10/16 + ASCII/Unicode + A–F + 位运算/移位/翻转/neg/not/mod）— 复刻尚无。
2. **RPN 模式**（原包有：enter/drop/swap/rollUp/rollDown，mode 菜单里有「RPN 模式」）— 尚无。
3. 模式菜单应含：基础 / 科学 / **程序员** / 数学笔记 / 转换 + **RPN 模式** + 阿拉伯数学。
4. 换算数据应换成原包 `ConverterUnits.plist`（241 单位，含 `NextSmallest`/`BestEquivalent` 等）。
5. 强调色 `#FF9300`（现用 `#FF9F0A` / #FF9500 系）。
6. 历史分节：今天 / 昨天 / 过去 7 天 / 过去 30 天；重复计算去重。
7. 设置项：小数位数（自动）、显示千位分隔符、阿拉伯数学、RPN。
8. URL scheme：`calc://…` 恢复表达式 / 单位换算。
9. App 图标：改用原包 Assets.car 的 1024 图标（Any/Dark/Tintable + 分层）。
10. iPad：四方向 + 侧栏/splitview；iPhone 不含倒置。
11. 无障碍文案：用原包 loctable 的 zh_CN 文案。
12. 小组件（CalculatorWidget）未复刻（可选）。
