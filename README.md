<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/hero-dark.svg" />
  <source media="(prefers-color-scheme: light)" srcset="docs/images/hero-light.svg" />
  <img src="docs/images/hero-light.svg" alt="ChatGPT Flow · Liquid Glass" width="100%" />
</picture>

<br />
<br />

<p>
  <a href="https://github.com/dx101625/ChatGPT-Flow-LiquidGlass/releases/latest">
    <img src="https://img.shields.io/github/v/release/dx101625/ChatGPT-Flow-LiquidGlass?style=for-the-badge&color=6366f1&label=Release" alt="Latest Release" />
  </a>
  <a href="https://github.com/dx101625/ChatGPT-Flow-LiquidGlass/releases">
    <img src="https://img.shields.io/github/downloads/dx101625/ChatGPT-Flow-LiquidGlass/total?style=for-the-badge&color=0ea5e9&label=Downloads" alt="Downloads" />
  </a>
  <img src="https://img.shields.io/badge/ChatGPT-1.2026.349%20(2634921)-10a37f?style=for-the-badge&logo=openai&logoColor=white" alt="ChatGPT Version" />
  <img src="https://img.shields.io/badge/Android-12L%2B%20%7C%20AGSL%2013%2B-3ddc84?style=for-the-badge&logo=android&logoColor=white" alt="Android 12L+" />
  <img src="https://img.shields.io/badge/LSPosed-API%20102-8b5cf6?style=for-the-badge" alt="LSPosed API 102" />
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-MIT-64748b?style=for-the-badge" alt="MIT License" />
  </a>
</p>

<p>
  <a href="#-实机视觉预览">实机预览</a> ·
  <a href="#-核心特性">核心特性</a> ·
  <a href="#-真机性能实测">性能实测</a> ·
  <a href="#-快速安装">快速安装</a> ·
  <a href="#-兼容性矩阵">兼容矩阵</a> ·
  <a href="CHANGELOG.md">更新日志</a> ·
  <a href="https://github.com/dx101625/ChatGPT-Flow-LiquidGlass/issues">问题反馈</a>
</p>

<p>
  <sub>基于开源项目 <a href="https://github.com/NorthWolf8192/ChatGPT-Flow">NorthWolf8192/ChatGPT-Flow</a> 深度演进的 Liquid Glass 视觉与性能增强分支</sub>
</p>

</div>

---

## 📸 实机视觉预览

<div align="center">

| 主聊天页 · 悬浮水滴底栏 | 扩展探索页 · 液态玻璃瓷砖 | 设置页 · 全分组玻璃卡片 | 模块控制台 · 外观与光学 |
| :---: | :---: | :---: | :---: |
| <img src="docs/images/showcase-home.png" width="196" alt="主聊天页与悬浮液态玻璃底栏" /> | <img src="docs/images/showcase-explore.png" width="196" alt="扩展探索页液态玻璃瓷砖" /> | <img src="docs/images/showcase-settings.png" width="196" alt="设置页无缝流光分组卡片" /> | <img src="docs/images/showcase-module-dark.png" width="196" alt="模块外观与光学参数深色界面" /> |

<p><sub>实拍于 ChatGPT <code>1.2026.349</code> · Android 13+ AGSL 实时折射 · 顶栏与底栏零白块隔断</sub></p>

</div>

---

## ✨ 核心特性

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>🌊 全屏无缝动态流光</h3>
      覆盖 <strong>主聊天页</strong>、<strong>Dots 对话页</strong>、<strong>Codex 主页 / 对话</strong>、<strong>扩展探索页（YouScreen）</strong>、侧边栏与设置页，彻底清除顶栏白底与滚动阴影隔断；自由调节流动速度与色彩强度，深浅色主题自动适配。
    </td>
    <td width="50%" valign="top">
      <h3>🔮 4D Apple 风格 AGSL 液态玻璃</h3>
      基于 Android 13+ <code>RuntimeShader</code> 与共享 GPU <code>RenderNode</code> 实时光学渲染，支持透明度、边缘折射、7 波段光谱色散、双瓣镜面亮边、按压形变与可选 360° 重力追光。
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>💧 iOS 26 自适应悬浮水滴底栏</h3>
      自适应 3 / 4 / 5 枚自定义底栏图标宽度，静止态选中胶囊呈现通透微光玻璃感；按住横向滑动切页瞬间自动液化放大为跟手水滴透镜，Codex 顶部宿主筛选胶囊同步享受同款交互。
    </td>
    <td width="50%" valign="top">
      <h3>🛡️ 纯净输入框 & 防白底防环路</h3>
      输入框采用纯净流光液态玻璃，后台切回、键盘弹出或任意滚动均不串字；内置非破坏性场景切换、脏图层即时补刷与 <code>RenderNode</code> 环路硬防线，杜绝切页白底与闪退。
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>⚡ 引擎级 GPU 性能优化</h3>
      单进程共享 <code>RuntimeShader</code>、AGSL 平坦中心区快速路径、持久化 GPU 合成层缓存、离屏视口裁剪与 48ms 非拖拽节流；保持原汁原味液态玻璃画质的同时实现 120Hz 顺滑体验。
    </td>
    <td width="50%" valign="top">
      <h3>🧩 两层宽松兼容 & 自动兜底</h3>
      除精确验证的正式映射外，同构热更版本自动满血放行；遇到重新混淆的新大版本时自动启用 <code>ComposeAutoDiscovery</code> 反射兜底，并支持旧包参数无感迁移与 JSON 配置备份。
    </td>
  </tr>
</table>

---

## ⚡ 真机性能实测

> 基于 `v1.0.35-lg.1`（ChatGPT `1.2026.349` · 120Hz 屏幕）使用 `adb shell dumpsys gfxinfo` 与 `simpleperf` 实测对比：

| 测试场景 | 关键指标 | 优化前 | `v1.0.35-lg.1` 优化后 | 提升幅度 |
| :--- | :--- | :---: | :---: | :---: |
| **设置页连续快速滑动** | 掉帧率（Janky frames） | `98.55%` | **`6.67%`** | 掉帧降低 **14.8×** |
| **设置页连续快速滑动** | 50th 帧耗时 / GPU 50th | `18 ms` / `12 ms` | **`11 ms`** / **`8 ms`** | **-39%** / **-33%** |
| **底栏 4 标签连续切换** | GPU 90th / 95th 耗时 | `16 ms` / `20 ms` | **`11–13 ms`** / **`13–14 ms`** | **-25% ~ -35%** |
| **Skia Vulkan 离屏显存** | Scratch Surface 峰值占用 | `162–297 MB` | **`38–99 MB`** | **-50% ~ -85%** |
| **静止待机（动态节能）** | 后台与静止刷新开销 | 持续重绘 | **自动降频休眠 / 切后台暂停** | 接近原生零耗电 |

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
| **已精确验证版本** | `1.2026.349`（`2634919` / `2634921`）· `1.2026.342`（`2634224`）· `1.2026.335`（`2633521`）· `1.2026.328`（`2632815`）· `1.2026.321`（`2632100`–`2632129`）· `1.2026.314`（`2631421`–`2631432`）· `1.2026.307`（`2630709`–`2630718`） |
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
| **流光背景** | 开启 | 启停动态彩色流光背景（两种玻璃材质的前置开关） |
| **流动速度** | `55` | `1–100` 调节背景流光流动速度 |
| **色彩强度** | `70%` | `0–100%` 调节流光色彩饱和度与明度 |
| **控件磨砂材质** | 开启 | 应用于侧栏、普通弹窗及未启用液态玻璃的控件 |
| **液态玻璃** | 开启 | 独立开关，优先应用到支持 4D AGSL 透镜的控件 |
| **输入框透明度** | `96%` | `0–100%`，`≥ 90%` 为高通透纯净流光玻璃中心 |
| **边缘折射强度** | `78%` | 全局调节液态玻璃控件边缘折射形变 |
| **彩虹光谱色散强度** | `68%` | 全局调节光谱色散，`0%` 为纯净无彩虹边水晶 |
| **镜面边缘高光强度** | `76%` | 全局调节玻璃边缘双瓣镜面亮线与焦散亮度 |
| **动态节能模式** | 开启 | 开启时静止自动降频休眠、启用 3 通道快速色散与 48ms 非拖拽节流；关闭后释放满血 7 波段色散与实时高频刷新 |
| **手机倾斜重力追光** | 关闭 | 随手机倾角 360° 流转边缘高光与折射摆动，平放与后台零耗电 |
| **模糊半径** | `22 dp` | `0–60 dp` 磨砂材质模糊半径 |
| **材质底色浓度** | `38%` | `0–100%` 磨砂底色叠加浓度 |
| **原阴影区域磨砂** | 开启 | 聊天页、侧栏和设置页上下滚动阴影渐入磨砂 |
| **移除键盘黑色遮罩** | 关闭 | 可选键盘黑色遮罩兼容（透明输入法用户可开启） |

</details>

<details>
<summary><strong>开发者本地构建指南（点击展开）</strong></summary>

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

- 本模块**不申请任何网络权限**，不收集、不上传任何对话或设备数据，仅在本地进程内调整 ChatGPT 的视觉材质与外观参数。
- 本项目为社区开源视觉增强模块，与 OpenAI 无任何隶属或官方关联。

## 🙏 致谢与开源许可

- **上游项目**：本仓库 Fork 自 [NorthWolf8192/ChatGPT-Flow](https://github.com/NorthWolf8192/ChatGPT-Flow)，感谢原作者奠定的基础架构与 Compose 符号适配方案。
- **光学折射算法**：圆角距离场与折射曲线改编自 [Kyant0/AndroidLiquidGlass（Backdrop 2.0.1）](https://github.com/Kyant0/AndroidLiquidGlass/tree/2.0.1)（Copyright 2025 Kyant，[Apache License 2.0](docs/licenses/Apache-2.0.txt)）。
- **界面参考与工具链**：设置页视觉风格参考 [OShin](https://github.com/suqi8/OShin)；感谢 `libxposed`、`LSPosed`、`apktool`、`R8` 与 `uber-apk-signer`。
- **开源协议**：本项目遵循 [MIT License](LICENSE)。

<div align="center">
  <br />
  <sub>如果这个项目让你的 ChatGPT 变得更好看、更顺滑，欢迎点一颗 ⭐ <strong>Star</strong> 支持持续适配更新！</sub>
</div>
