<div align="center">

<br />

<h1>✨ ChatGPT 流光 · 液态玻璃</h1>

<p>
  <strong>为 Android 版 ChatGPT 带来原生级动态流光背景、4D Apple 风格 AGSL 液态玻璃与 iOS 26 悬浮水滴底栏</strong>
</p>

<p>
  <a href="https://github.com/dx101625/ChatGPT-Flow-LiquidGlass/releases/latest">
    <img src="https://img.shields.io/github/v/release/dx101625/ChatGPT-Flow-LiquidGlass?style=for-the-badge&color=6366f1&label=Release" alt="Latest Release" />
  </a>
  <img src="https://img.shields.io/badge/ChatGPT-1.2026.349%20(2634921)-10a37f?style=for-the-badge&logo=openai&logoColor=white" alt="ChatGPT Version" />
  <img src="https://img.shields.io/badge/Android-12L%2B%20%7C%20AGSL%2013%2B-3ddc84?style=for-the-badge&logo=android&logoColor=white" alt="Android 12L+" />
  <img src="https://img.shields.io/badge/LSPosed-API%20102-8b5cf6?style=for-the-badge" alt="LSPosed API 102" />
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-MIT-0ea5e9?style=for-the-badge" alt="MIT License" />
  </a>
</p>

<p>
  基于开源项目 <a href="https://github.com/NorthWolf8192/ChatGPT-Flow"><strong>NorthWolf8192/ChatGPT-Flow</strong></a> 深度演进的 Liquid Glass 增强分支 ·
  <a href="https://github.com/dx101625/ChatGPT-Flow-LiquidGlass/releases/latest">下载最新版 APK</a> ·
  <a href="CHANGELOG.md">更新日志</a> ·
  <a href="https://github.com/dx101625/ChatGPT-Flow-LiquidGlass/issues">反馈问题</a>
</p>

<br />

</div>

---

## 📸 实机效果与界面预览

<div align="center">

| 主聊天页 · 悬浮液态玻璃底栏 | Codex · 全屏无缝流光 | 模块概览 · 浅色 | 外观参数 · 深色 |
| :---: | :---: | :---: | :---: |
| <img src="docs/images/preview-chat-dock.jpg" width="195" alt="主聊天页与悬浮液态玻璃底栏" /> | <img src="docs/images/preview-codex-flow.jpg" width="195" alt="Codex 全屏无缝流光" /> | <img src="docs/images/overview-light.png" width="195" alt="模块概览浅色" /> | <img src="docs/images/appearance-dark.png" width="195" alt="外观参数深色" /> |

</div>

---

## 💎 核心亮点

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>🌊 全屏无缝动态流光</h3>
      覆盖主聊天页、<strong>Dots 对话页</strong>、<strong>Codex 主页 / 对话</strong>、<strong>扩展探索页（YouScreen）</strong>、侧边栏与设置页，彻底消除顶栏与底栏白块隔断；支持自定义流动速度与色彩强度，深浅色主题自适应。
    </td>
    <td width="50%" valign="top">
      <h3>🔮 4D Apple 风格液态玻璃</h3>
      基于 Android 13+ AGSL <code>RuntimeShader</code> 与共享 GPU <code>RenderNode</code> 实时折射渲染，支持透明度、边缘折射、7 波段光谱色散、双瓣镜面亮边与按压形变。
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>💧 iOS 26 自适应水滴底栏</h3>
      完整适配 ChatGPT 新版可自定义底栏（支持 3 / 4 / 5 枚图标自动贴合宽度），静止态选中胶囊呈现通透微光玻璃感；按住横向滑动切换标签时自动液化放大为跟手水滴透镜。
    </td>
    <td width="50%" valign="top">
      <h3>🛡️ 纯净输入框 · 打字零串字</h3>
      输入框采用纯净流光液态玻璃材质，后台切回、输入法弹出或任意滚动位置均不会透出背后聊天正文，兼顾通透美感、输入可读性与更低 GPU 开销。
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>⚡ 动态节能与深度 GPU 缓存</h3>
      整合为单一 <strong>动态节能模式</strong> 开关，结合单进程共享 <code>RuntimeShader</code>、AGSL 平坦区快速路径、持久化 GPU 合成层缓存、视口离屏裁剪与 48ms 非拖拽节流；切后台自动暂停，兼顾 120Hz 顺滑与超低功耗。
    </td>
    <td width="50%" valign="top">
      <h3>🧭 360° 重力追光 & 配置备份</h3>
      可选开启手机倾斜重力追光，边缘高光随握持角度流转；内置实时光学预览沙盒、JSON 配置导入导出、一键 Root 重启 ChatGPT 与旧包参数自动迁移。
    </td>
  </tr>
</table>

---

## 🧩 兼容性一览

| 项目 | 要求 / 说明 |
| :--- | :--- |
| **Android 版本** | Android 12L（API 32）及以上；**液态玻璃需 Android 13（API 33）及以上** |
| **Xposed 框架** | 支持现代 `libxposed` API 102 的 LSPosed |
| **适配 ChatGPT** | `1.2026.349`（`2634919` / `2634921`）、`1.2026.342`（`2634224`）、`1.2026.335`（`2633521`）、`1.2026.328`（`2632815`）、`1.2026.321`（`2632100` / `2632116` / `2632128` / `2632129`）、`1.2026.314`（`2631421`–`2631432`）、`1.2026.307`（`2630709`–`2630718`） |
| **目标作用域** | `com.openai.chatgpt` |
| **模块包名** | `io.github.dx101625.chatgptflow.liquidglass`（可与原版共存；首次启动自动迁移旧版设置） |

> [!NOTE]
> 自 `1.0.34-lg.2` 起内置**两层宽松版本兼容**：结构一致的 ChatGPT 热更版本自动满血放行；遇到重新混淆的新大版本时自动启用运行时反射兜底（提供基础全屏流光与通用液态玻璃），待发布完整适配版后升级即可恢复全部细粒度特性，请关注 [Releases](https://github.com/dx101625/ChatGPT-Flow-LiquidGlass/releases)。

---

## 🚀 快速安装与使用

1. **下载安装**：从 [GitHub Releases](https://github.com/dx101625/ChatGPT-Flow-LiquidGlass/releases/latest)（或通过 LSPosed 模块仓库搜索 **`ChatGPT 流光 · 液态玻璃`**）下载并安装 APK。
2. **自动迁移参数**：打开模块 App，首次启动会自动导入原版或旧测试包（`local.chatgptflow.liquidglass`）的外观设置。
3. **启用模块**：在 LSPosed 中停用上游旧版模块，启用本模块并勾选作用域 **`ChatGPT`（`com.openai.chatgpt`）**。
4. **重启生效**：在模块「概览」点击 **「重启 ChatGPT」**（或手动强行停止后重开 ChatGPT）即可生效。

---

<details>
<summary><strong>🎛️ 查看全部外观与光学参数说明（点击展开）</strong></summary>

<br />

| 设置项 | 默认值 | 说明 |
| :--- | :---: | :--- |
| **流光背景** | 开启 | 启停动态彩色流光背景（两种玻璃材质的前置开关） |
| **流动速度** | `55` | `1–100` 调节背景流光流动速度 |
| **色彩强度** | `70%` | `0–100%` 调节流光色彩饱和度与明度 |
| **控件磨砂材质** | 开启 | 应用于侧栏、普通弹窗及未启用液态玻璃的控件 |
| **液态玻璃** | 开启 | 独立开关，优先应用到支持 4D AGSL 透镜的控件 |
| **输入框透明度** | `96%` | `0–100%`，`≥ 90%` 为高通透纯净流光玻璃中心 |
| **边缘折射强度** | `78%` | 全局调节液态玻璃控件边缘折射形变 |
| **彩虹光谱色散强度** | `68%` | 全局调节光谱色散，`0%` 为纯净无彩虹边水晶 |
| **镜面边缘高光强度** | `76%` | 全局调节玻璃边缘双瓣镜面亮线与焦散亮度 |
| **动态节能模式** | 开启 | 开启时静止自动降频休眠、启用 3 通道快速色散与 32ms 非拖拽录制节流；关闭后释放满血 7 波段色散与实时高频刷新 |
| **手机倾斜重力追光** | 关闭 | 随手机倾角 360° 流转边缘高光与折射摆动，平放与后台零耗电 |
| **模糊半径** | `22 dp` | `0–60 dp` 磨砂材质模糊半径 |
| **材质底色浓度** | `38%` | `0–100%` 磨砂底色叠加浓度 |
| **原阴影区域磨砂** | 开启 | 聊天页、侧栏和设置页上下滚动阴影渐入磨砂 |
| **移除键盘黑色遮罩** | 关闭 | 可选键盘黑色遮罩兼容（透明输入法用户可开启） |

</details>

<details>
<summary><strong>🛠️ 开发者本地构建指南（点击展开）</strong></summary>

<br />

准备 **Java 17+**（已兼容 JDK 25）、**Python 3**、**Android SDK 平台 API 33+** 与网络环境：

```bash
# 调试签名构建（自动运行全部 6 组单元测试）
python3 build.py --android-jar /path/to/android.jar --debug

# 未签名构建
python3 build.py --android-jar /path/to/android.jar --unsigned
```

正式发布签名需配置外部密钥环境变量（切勿将密钥放入仓库）：

```bash
export FLOW_KEYSTORE=/path/to/release.p12
export FLOW_KEYSTORE_PASSWORD_FILE=/path/to/password.txt
python3 build.py --android-jar /path/to/android.jar
```

构建脚本会自动拉取固定版本的 `libxposed API 102`、`D8`、`apktool` 与 `uber-apk-signer`，并在打包前执行颜色对比度、材质策略、生命周期、滚动几何与配置备份等全部单元测试。

</details>

---

## 🔒 隐私与免责声明

- 本模块**不申请任何网络权限**，仅在本地进程内调整 ChatGPT 的视觉材质与外观参数。
- 本项目为社区开源视觉增强模块，与 OpenAI 无任何隶属或官方关联。

## 🙏 致谢与开源许可

- **上游项目**：本仓库 Fork 自 [NorthWolf8192/ChatGPT-Flow](https://github.com/NorthWolf8192/ChatGPT-Flow)，感谢原作者奠定的基础架构与 Compose 符号适配方案。
- **光学折射算法**：圆角距离场与折射曲线改编自 [Kyant0/AndroidLiquidGlass（Backdrop 2.0.1）](https://github.com/Kyant0/AndroidLiquidGlass/tree/2.0.1)（Copyright 2025 Kyant，[Apache License 2.0](docs/licenses/Apache-2.0.txt)）。
- **界面参考与工具链**：设置页视觉风格参考 [OShin](https://github.com/suqi8/OShin)；感谢 `libxposed`、`LSPosed`、`apktool`、`R8` 与 `uber-apk-signer`。
- **开源协议**：本项目遵循 [MIT License](LICENSE)。
