<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/hero-dark.svg" />
  <source media="(prefers-color-scheme: light)" srcset="docs/images/hero-light.svg" />
  <img src="docs/images/hero-light.svg" alt="ChatGPT Flow · Liquid Glass" width="100%" />
</picture>

<br />
<br />

<p>
  <a href="https://github.com/dx101625/ChatGPT-Flow-LiquidGlass/releases/latest"><img src="https://img.shields.io/github/v/release/dx101625/ChatGPT-Flow-LiquidGlass?style=flat&labelColor=1e293b&color=6366f1&label=Release" alt="Latest Release" /></a>
  <a href="https://github.com/dx101625/ChatGPT-Flow-LiquidGlass/actions/workflows/build.yml"><img src="https://github.com/dx101625/ChatGPT-Flow-LiquidGlass/actions/workflows/build.yml/badge.svg?branch=liquid-glass" alt="Build & Test CI" /></a>
  <a href="https://github.com/dx101625/ChatGPT-Flow-LiquidGlass/releases"><img src="https://img.shields.io/github/downloads/dx101625/ChatGPT-Flow-LiquidGlass/total?style=flat&labelColor=1e293b&color=0ea5e9&label=Downloads" alt="Downloads" /></a>
  <img src="https://img.shields.io/badge/ChatGPT-1.2026.363-10b981?style=flat&labelColor=1e293b&logo=openai&logoColor=white" alt="ChatGPT 1.2026.363" />
  <img src="https://img.shields.io/badge/Android-13%2B%20AGSL-8b5cf6?style=flat&labelColor=1e293b&logo=android&logoColor=white" alt="Android 13+ AGSL" />
  <img src="https://img.shields.io/badge/LSPosed-API%20102-475569?style=flat&labelColor=1e293b" alt="LSPosed API 102" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-64748b?style=flat&labelColor=1e293b" alt="MIT License" /></a>
</p>

<p>
  <a href="#-实机视觉预览">实机预览</a> &nbsp;·&nbsp;
  <a href="#-核心特性">核心特性</a> &nbsp;·&nbsp;
  <a href="#-快速安装">快速安装</a> &nbsp;·&nbsp;
  <a href="#-兼容性矩阵">兼容矩阵</a> &nbsp;·&nbsp;
  <a href="CHANGELOG.md">更新日志</a> &nbsp;·&nbsp;
  <a href="https://github.com/dx101625/ChatGPT-Flow-LiquidGlass/issues">问题反馈</a>
</p>

</div>

---

## 📸 实机视觉预览

<div align="center">

| 主聊天页 | 扩展探索页 | 设置页 |
| :---: | :---: | :---: |
| <img src="docs/images/showcase-home.png" width="220" alt="主聊天页与悬浮液态玻璃底栏" /> | <img src="docs/images/showcase-explore.png" width="220" alt="扩展探索页液态玻璃瓷砖" /> | <img src="docs/images/showcase-settings.png" width="220" alt="设置页无缝流光分组卡片" /> |

| 模块概览 | 背景与配色 | 玻璃与动效 |
| :---: | :---: | :---: |
| <img src="docs/images/showcase-module-overview.png" width="220" alt="模块概览交互沙盒与运行诊断" /> | <img src="docs/images/showcase-module-background.png" width="220" alt="背景模式与 6 套精选流光配色" /> | <img src="docs/images/showcase-module-glass.png" width="220" alt="光学预设与对话玻璃输入动效" /> |

<p><sub>上排为 ChatGPT <code>1.2026.349</code> 实机效果 · 下排为 <code>v2.0.0-1225</code> 全新 Miuix 模块控制台</sub></p>

</div>

---

## ✨ 核心特性

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>🌊 精选流光 · Material You · 深浅双壁纸</h3>
      覆盖主聊天页、Dots 对话页、Codex、扩展探索页、侧边栏与设置页。内置 <strong>6 套双主题精选流光</strong>、<strong>Android 12+ Material You 动态取色</strong>，并支持零权限导入 <strong>浅色 / 深色独立双槽 0fps 静态壁纸</strong>（离线原子镜像缓存 + 柔焦模糊 + 阅读遮罩）。
    </td>
    <td width="50%" valign="top">
      <h3>🔮 4D Apple 风格 AGSL 液态玻璃</h3>
      基于 Android 13+ <code>RuntimeShader</code> 与共享 GPU <code>RenderNode</code> 实时光学渲染，涵盖顶栏、底栏、输入框、卡片、<strong>用户消息气泡</strong>与 <strong>Markdown 代码块</strong>；支持折射、7 波段光谱色散、镜面亮边与可选 360° 重力追光。
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>✨ AI 呼吸光边 & 输入框能量动效</h3>
      AI 思考或流式输出时在输入框泛起彩色呼吸光边，结束即回归 0fps；全场景输入框新增 <strong>清透亮蓝能量光标</strong>（弹簧拖尾）、<strong>退格删除粒子</strong>与 <strong>果冻文字</strong> 入场动效，全部支持独立开关。
    </td>
    <td width="50%" valign="top">
      <h3>💧 iOS 26 自适应悬浮水滴底栏</h3>
      自适应 3 / 4 / 5 枚自定义底栏图标宽度，按住横向滑动切页瞬间液化放大为跟手水滴透镜；Codex 与各子页面顶部分类筛选胶囊同步享受同款滑动交互，切页防白底防环路。
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>🎛️ Miuix 控制台 · 多语言 · 实时沙盒</h3>
      纯 Java 还原 Miuix / HyperOS 浅深双色界面，支持 <strong>简体中文 / English / Русский</strong> 三语切换与线性马达触感；概览交互沙盒支持 <strong>☀️/🌙 深浅一键预览</strong>，并内置 <strong>脱敏运行诊断一键复制</strong>、JSON 配置备份与一键恢复默认。
    </td>
    <td width="50%" valign="top">
      <h3>⚡ 引擎级 GPU 优化 & 两层自动兼容</h3>
      单进程共享着色器、AGSL 平坦中心快速路径、GPU 合成层缓存与静态 0fps 休眠；除精确验证版本外，同构热更自动满血放行，未收录新大版本自动启用 <code>ComposeAutoDiscovery</code> 反射兜底。
    </td>
  </tr>
</table>

---

## 🚀 快速安装

<table>
  <tr>
    <td width="25%" valign="top">
      <strong>① 下载安装</strong><br /><br />
      从 <a href="https://github.com/dx101625/ChatGPT-Flow-LiquidGlass/releases/latest">GitHub Releases</a> 或在 LSPosed 仓库搜索 <code>ChatGPT 流光 · 液态玻璃</code> 安装 APK。
    </td>
    <td width="25%" valign="top">
      <strong>② 自动迁移配置</strong><br /><br />
      打开模块 App，首次启动会自动导入原版或旧测试包的全部外观与光学参数。
    </td>
    <td width="25%" valign="top">
      <strong>③ 勾选作用域</strong><br /><br />
      在 LSPosed 中停用上游旧版，启用本模块并勾选作用域 <code>com.openai.chatgpt</code>。
    </td>
    <td width="25%" valign="top">
      <strong>④ 重启生效</strong><br /><br />
      在模块「概览」点击 <strong>「重启 ChatGPT」</strong>（或手动强行停止后重开）即可享受效果。
    </td>
  </tr>
</table>

---

## 🧩 兼容性矩阵

| 项目 | 说明 |
| :--- | :--- |
| **Android 版本** | Android 12L（API 32）及以上；**4D AGSL 液态玻璃需 Android 13（API 33）及以上** |
| **Xposed 框架** | 支持现代 `libxposed` API 102 的 LSPosed |
| **已精确验证版本** | `1.2026.363`（`2636300`）· `1.2026.356`（`2635606`）· `1.2026.349`（`2634919` / `2634921`）· `1.2026.342`（`2634224`）· `1.2026.335`（`2633521`）· `1.2026.328`（`2632815`）· `1.2026.321`（`2632100`–`2632129`）· `1.2026.314`（`2631421`–`2631432`）· `1.2026.307`（`2630709`–`2630718`） |
| **目标包名** | `com.openai.chatgpt` |
| **模块包名** | `io.github.dx101625.chatgptflow.liquidglass`（独立包名，首次启动自动迁移旧版设置） |

> [!TIP]
> 模块「概览」诊断卡片会实时显示当前兼容状态：**`已验证完整适配`**（精确匹配） / **`符号一致自动放行`**（同构热更满血运行） / **`自动兼容兜底`**（新大版本反射自动发现基础流光与通用玻璃）。如遇新版 ChatGPT 变更，欢迎在 [Issues](https://github.com/dx101625/ChatGPT-Flow-LiquidGlass/issues) 反馈版本号以便快速跟进完整适配。

---

## 🎛️ 进阶参数与开发构建

<details>
<summary><strong>查看全部外观与光学参数说明（点击展开）</strong></summary>

<br />

| 设置项 | 默认值 | 说明 |
| :--- | :---: | :--- |
| **背景模式与流光配色** | 极光蓝粉 | 6 套精选双主题流光、Android 12+ Material You 动态取色、或浅色/深色独立双槽 0fps 自定义静态壁纸 |
| **流光流动速度 / 色彩强度** | `55` / `70%` | 调节动态流光的流动速度（`1–100`）与色彩强度（`0–100%`） |
| **静态壁纸柔焦 / 阅读遮罩** | `6 dp` / `24%` | 自定义壁纸一次性后台预模糊半径（`0–25 dp`）与阅读遮罩浓度（`0–70%`） |
| **液态玻璃 & 光学四项** | 开启 | 独立调节输入框透明度（`96%`）、边缘折射（`78%`）、光谱色散（`68%`）与镜面高光（`76%`） |
| **用户消息气泡 / 代码块玻璃** | 开启 | 为对话区用户气泡与 Markdown 代码块启用纯背景 GPU 缓存液态玻璃 |
| **AI 思考呼吸光边** | 开启 | AI 思考与流式生成期间在输入框边缘呈现彩色呼吸光边，结束后自动归 0fps |
| **输入框能量动效三件套** | 开启 | 全场景输入框启用清透亮蓝能量光标、退格删除粒子与果冻文字入场动效 |
| **动态节能模式** | 开启 | 静止自动降频休眠、启用快速色散与非拖拽节流；关闭后释放满血 7 波段色散 |
| **手机倾斜重力追光** | 关闭 | 随手机倾角 360° 流转边缘高光与折射摆动，平放与后台零耗电 |
| **模糊半径 / 底色浓度** | `22 dp` / `38%` | 控件磨砂材质模糊半径（`0–60 dp`）与底色叠加浓度（`0–100%`） |
| **应用语言** | 跟随系统 | 支持跟随系统、简体中文、English、Русский 即时切换 |
| **原阴影区域磨砂 / 移除键盘遮罩** | 开启 / 关闭 | 控制滚动阴影渐入磨砂与透明输入法黑色遮罩兼容 |

</details>

<details>
<summary><strong>开发者本地构建指南（点击展开）</strong></summary>

<br />

准备 **Java 17+**（已兼容 JDK 25）、**Python 3**、**Android SDK 平台 API 33+** 与网络环境：

```bash
# 调试签名构建（自动运行全部 11 组单元测试）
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

- 本模块**不申请任何网络权限**，不收集、不上传任何对话或设备数据，仅在本地进程内调整 ChatGPT 的视觉材质与外观参数。
- 本项目为社区开源视觉增强模块，与 OpenAI 无任何隶属或官方关联。

## 🙏 致谢与开源许可

- **致谢 ChatGPT-Flow**：感谢 [NorthWolf8192/ChatGPT-Flow](https://github.com/NorthWolf8192/ChatGPT-Flow) 奠定的早期基础架构与 Compose 符号适配思路。
- **光学折射算法**：圆角距离场与折射曲线改编自 [Kyant0/AndroidLiquidGlass（Backdrop 2.0.1）](https://github.com/Kyant0/AndroidLiquidGlass/tree/2.0.1)（Copyright 2025 Kyant，[Apache License 2.0](docs/licenses/Apache-2.0.txt)）。
- **界面参考与工具链**：设置页视觉风格参考 [OShin](https://github.com/suqi8/OShin)；感谢 `libxposed`、`LSPosed`、`apktool`、`R8` 与 `uber-apk-signer`。
- **开源协议**：本项目遵循 [MIT License](LICENSE)。

<div align="center">
  <br />
  <sub>如果这个项目让你的 ChatGPT 变得更好看、更顺滑，欢迎点一颗 ⭐ <strong>Star</strong> 支持持续适配更新！</sub>
</div>
