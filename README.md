# iOS 27 计算器 · Android 复刻（非官方）

用 Jetpack Compose 复刻 iOS 27（iOS 26 起的 Liquid Glass 设计）iPhone 计算器 App 的安卓版：基本、科学、换算、数学笔记（含手写、变量、二维/三维绘图）。

> 非官方项目，与 Apple 无关。界面与交互参考 Apple 官方 iOS 27 支持文档截图与公开资料，玻璃材质使用开源库 [Glasmio](https://github.com/NEORUAA/Glasmio)（Apache-2.0，对 iOS 27 Liquid Glass 的 1:1 复刻）。

![基本](docs/screenshots/basic.jpg) ![科学](docs/screenshots/scientific.jpg) ![换算](docs/screenshots/convert.jpg)

![数学笔记](docs/screenshots/math-notes.jpg) ![笔记列表](docs/screenshots/notes-list.jpg)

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

## 已知边界

- 手写识别依赖 Google Play 服务；无 GMS 或模型未下载成功时会提示，已写墨迹仍显示在笔记里。ML Kit 官方模型目录里没有专门的数学手写模型（`zxx-Zsym-x-math` 已不在 manifest 中），回退的英文模型对数字较准、对运算符有限，达不到 Apple 手写数学的水平。
- 手写「竖式求和」（画横线把上面的数字相加）未实现；手写结果以「识别成文字行」方式插入笔记，而非原位墨迹转写。
- 图形视图是单个方程一块图（原版可把多个方程叠在同一张图上）；二维图加载入时的默认视窗为 ±10、可拖动和双指缩放，没有原版的坐标轴自动适配动画。
- 货币汇率来自免费公共接口，仅供参考。
- `glasmio-icons` 包含完整 SF Symbols 目录，开启资源压缩/R8 后仍会让包体偏大。

## 许可

代码 GPL-3.0（见 LICENSE）。Glasmio 为 Apache-2.0；SF Symbols 相关资源由 Glasmio 提供。
