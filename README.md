# ChatGPT 流光 · 液态玻璃（ChatGPT-Flow-LiquidGlass）

基于上游开源项目 [NorthWolf8192/ChatGPT-Flow](https://github.com/NorthWolf8192/ChatGPT-Flow) 派生的 **Liquid Glass 增强分支**，持续跟进最新 ChatGPT Android 版本（现已支持至 **1.2026.335 / `2633521`**），遵循原项目 MIT License。

## 核心增强特性

- **实时流光动态背景**：循环彩色流动渐变，可调流动速度、色彩强度，支持主聊天页、侧边栏、设置页及 **Codex 主页/对话全屏无缝流光**（彻底消除顶栏与底栏白块隔断）。
- **4D Apple 风格液态玻璃（Android 13+）**：基于 Android AGSL `RuntimeShader` + 共享 GPU `RenderNode` 实时透镜渲染，支持独立调节透明度、边缘折射强度、7 波段彩虹色散与双瓣镜面高光；按压与横向滑动实时驱动高光和透镜形变，可选开启 **360° 手机倾斜重力追光**。
- **iOS 26 悬浮 4 图标水滴底栏**：完整适配 ChatGPT 新版四标签底栏（`聊天 / Dots / Codex / 应用`），与上方输入框左右像素级对齐；静止为微柔悬浮液态玻璃大胶囊，按住横向滑动切换标签时自动液化放大为跟随手指的清透水滴玻璃透镜。
- **纯净输入框防串字**：输入框采用纯净流光液态玻璃材质，后台切回、输入法弹出或任意滚动位置均不透出背后聊天正文，打字清晰且省电。
- **三档功耗与帧率架构**：提供 **省电优先（静止 0fps 休眠＋交互 60fps）** / **原画自适应（16fps 休眠＋120Hz 交互）** / **始终 120Hz** 三档选择，后台自动暂停动画并在回到前台后自动恢复。
- **独立模块设置与备份**：支持配置 JSON 导入导出、实时交互式光学沙盒预览、一键 Root 重启 ChatGPT，以及可选键盘黑色遮罩兼容。

## 界面

上游模块的界面预览：

| 概览 · 浅色 | 外观 · 深色 |
| --- | --- |
| ![概览](docs/images/overview-light.png) | ![外观](docs/images/appearance-dark.png) |

## 兼容性

| 项目 | 要求 |
| --- | --- |
| Android | 12L / API 32 及以上 |
| 框架 | 支持现代 libxposed API 102 的 LSPosed |
| 目标应用 | ChatGPT 1.2026.335（2633521）、1.2026.328（2632815）、1.2026.321（2632100、2632116、2632128、2632129）、1.2026.314（2631421、2631424、2631428、2631431、2631432）、1.2026.307（2630709、2630717、2630718） |
| 作用域 | `com.openai.chatgpt` |
| 模块包名 | `local.chatgptflow.liquidglass` |

适配器核对特定版本的 Compose 绘制入口；ChatGPT 更新后可能需要重新适配。

## 安装

1. 安装本地签名的 APK。
2. 打开模块 App。首次运行时会从已安装的上游模块导入外观参数。
3. 在 LSPosed 中停用上游模块，启用「ChatGPT 流光 · 液态玻璃」，作用域选择 ChatGPT。
4. 在模块「概览」点击「重启 ChatGPT」。首次点击时在 Root 管理器允许超级用户权限。按钮强行停止当前 Android 用户的 ChatGPT，再打开它。

在「外观」关闭「液态玻璃」并开启「控件磨砂材质」即可使用普通磨砂。要回到上游版本，在 LSPosed 切回上游模块后重开 ChatGPT。

## 外观参数

| 设置 | 默认值 | 范围 |
| --- | --- | --- |
| 流光背景 | 开启 | 开／关 |
| 流动速度 | 55 | 1–100 |
| 色彩强度 | 70% | 0–100% |
| 控件磨砂材质 | 开启 | 侧栏、普通弹窗及没有使用液态玻璃的控件 |
| 液态玻璃 | 开启 | 可独立开启，优先应用到支持的控件 |
| 输入框透明度 | 96% | 调节面板与输入框通透程度，90% 起输入框完全零雾化透出实时背景 |
| 边缘折射强度 | 78% | 全局调节液态玻璃控件边缘折射形变 |
| 彩虹光谱色散强度 | 68% | 全局调节七波段光谱色散，0% 为纯净无彩虹边水晶 |
| 镜面边缘高光强度 | 76% | 全局调节玻璃边缘双瓣镜面亮线与焦散亮度 |
| 性能与帧率模式 | 省电优先 | 三档单选：省电优先（静止 0fps 休眠＋滑动 60fps＋3 通道色散）／原画自适应（静止 16fps＋滑动 120Hz＋7 波段色散）／始终 120Hz |
| 手机倾斜重力追光 | 关闭 | 开启后随手机倾角 360° 环绕流转边缘高光与折射摆动（深浅色清晰可见），平放与后台零耗电 |
| 模糊半径 | 22 dp | 0–60 dp |
| 材质底色浓度 | 38% | 0–100% |
| 原阴影区域磨砂 | 开启 | 开／关 |
| 移除键盘黑色遮罩 | 关闭 | 开／关 |

在「外观」选择「应用通透参数」可将输入框透明度设为 92%、边缘折射 72%、底色 10%，同时打开流光和液态玻璃并关闭控件磨砂。已有数值在覆盖安装时保留。

“原阴影区域磨砂”关闭后保持去阴影效果。键盘兼容开启后收起并重新打开键盘。磨砂使用模块的流光背景，上沿的邻近内容采样只用于输入框液态玻璃。

两个材质开关都以「启用流光背景」为前提。两个材质同时开启时，支持液态玻璃的控件优先使用液态玻璃，其他可处理的控件使用磨砂。单独开启液态玻璃时，其余控件使用原生材质。升级会保留之前实际生效的开关状态。

## 构建

准备 Java 17 或更新版本、Python 3、Android SDK 平台 33 或更新版本和网络。

```sh
python3 build.py --android-jar /path/to/android.jar --unsigned
python3 build.py --android-jar /path/to/android.jar --debug
```

正式签名构建需要设置 `FLOW_KEYSTORE`、`FLOW_KEYSTORE_PASSWORD_FILE`，可选 `FLOW_KEY_ALIAS`（默认 `chatgptflow`）。
签名密钥与密码文件放在源码目录外；CI 应使用加密 Secrets。

```sh
python3 build.py --android-jar /path/to/android.jar
```

构建脚本下载固定版本的 libxposed API、D8、apktool 和签名工具，运行颜色、材质策略、生命周期与几何测试。
APK 的 `assets/module-source.zip` 附带当前模块源码。源码包不含签名密钥、密码或原版 ChatGPT APK。

输入框的圆角距离场与折射曲线改编自 [Kyant0/AndroidLiquidGlass（Backdrop 2.0.1）](https://github.com/Kyant0/AndroidLiquidGlass/tree/2.0.1)，Copyright 2025 Kyant，使用 [Apache License 2.0](docs/licenses/Apache-2.0.txt)。

## 隐私与反馈

模块不申请网络权限，配置仅涉及视觉外观。反馈时请提供 ChatGPT 版本、Android／LSPosed 版本、出现问题的页面和模块日志；截图请先遮挡个人信息。

## 致谢与许可

模块设置界面的布局风格参考 [OShin](https://github.com/suqi8/OShin)，使用独立编写的原生 View 实现。
感谢 libxposed、LSPosed、apktool、R8 与 uber-apk-signer。

折射设计参考 [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)，用 Android AGSL 实现。
模块源码采用 [MIT License](LICENSE)。上游项目由 NorthWolf8192 维护，与 OpenAI 无关联。
