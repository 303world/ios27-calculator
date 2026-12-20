# iOS 27 计算器 · Android 复刻（非官方）

用 Jetpack Compose 复刻 iOS 27（iOS 26 起的 Liquid Glass 设计）iPhone 计算器 App 的安卓版：基本、科学、换算、数学笔记（含手写、变量、二维/三维绘图）。

> 非官方项目，与 Apple 无关。界面与交互参考 Apple 官方 iOS 27 支持文档截图与公开资料，玻璃材质使用开源库 [Glasmio](https://github.com/NEORUAA/Glasmio)（Apache-2.0，对 iOS 27 Liquid Glass 的 1:1 复刻）。

## 功能

- **基本计算器**：实时表达式显示、标准运算优先级、百分比（`100+15%=115`）、重复按 `=` 重复上一步、`C/AC`、长按清除、长按结果拷贝、历史记录。
- **科学计算器**：`sin/cos/tan` 及反三角与双曲函数（`2nd` 切换）、`x² x³ xʸ eˣ 10ˣ 2ˣ`、`1/x √ ∛ ʸ√ ln log₁₀ log₂`、`x!`、`EE`、`π`、`e`、`Rand`、`Rad/Deg`、`mc m+ m− mr`；横屏自动切换左右分栏布局。
- **换算**：长度/面积/体积/重量/温度/速度/时间/压力/能量/功率/数据/角度/货币，支持输入即换算、互换单位；汇率在线更新（open.er-api.com，失败时用缓存或离线近似汇率）。
- **数学笔记**：
  - 自动求值：键入表达式 + 空格或 `=`，结果以橙色追加显示；自动/建议/从不三档（右上角 `…` 菜单）。
  - 变量：`Airfare = $600`、`Lodging = $223 × Days`，后面的表达式自动重算；变量名与结果橙色高亮。
  - 单位与货币混算：`50 m in feet`、`42 meters + 143 feet`、`$100 in CNY`。
  - 二维绘图：`Y = 0.5x + 1`（或任何含两个未定义变量的方程）→ 插入图形；支持拖动/双指缩放、图例工具条、网格开关、等比例坐标轴、复制、删除。
  - 三维绘图：`z = sin(xy/10)` → 插入三维图形；软件光栅 3D 曲面，拖动旋转。
  - 手写：手写画布 + ML Kit Digital Ink（`zxx-Zsym-x-math` 数学模型，需要 Google Play 服务与一次模型下载）；不可用时保留墨迹并提示。
  - 撤销/重做、分享、照片插入、笔记列表（搜索栏在本机存储）。
- **Liquid Glass**：顶部圆形玻璃按钮、玻璃按键、按下高光与弹性形变、玻璃模式菜单、玻璃底部弹层与弹窗，全部由 Glasmio 渲染。
- 深色/浅色跟随系统；中英文界面跟随系统语言。

## 构建

CI 在 GitHub Actions 上免费构建（`.github/workflows/build.yml`）：`testDebugUnitTest` + `assembleDebug` + `assembleRelease`，产物在 Actions 的 Artifacts；打 `v*` 标签会自动发 Release。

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

- 手写识别依赖 Google Play 服务；无 GMS 或模型未下载成功时会提示，已写墨迹仍显示在笔记里。
- 手写「竖式求和」（画横线把上面的数字相加）未实现。
- 货币汇率来自免费公共接口，仅供参考。
- `glasmio-icons` 包含完整 SF Symbols 目录，开启资源压缩/R8 后仍会让包体偏大。

## 许可

代码 GPL-3.0（见 LICENSE）。Glasmio 为 Apache-2.0；SF Symbols 相关资源由 Glasmio 提供。
