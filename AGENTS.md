# ChatGPT Flow · Liquid Glass 项目协作与开发指南

本文件是 `ChatGPT-Flow-LiquidGlass` 开源仓库的长期维护上下文。**每次开启新会话处理本项目时，先阅读本文件与 [TODO.md](TODO.md)**（如存在本机私有文件 `AGENTS.local.md`，一并读取本机路径与构建命令），无需追溯冗长历史对话。

## 1. 项目概览与架构前提

- **模块包名**：`io.github.dx101625.chatgptflow.liquidglass`
- **目标宿主**：`com.openai.chatgpt`（当前完整验证适配至 `1.2026.356` / `versionCode: 2635606`，支持热更自动放行与未收录新版运行时兜底）
- **运行要求**：Android 12L–16（API 32–36），4D AGSL 液态玻璃推荐 Android 13+（API 33+），LSPosed（`libxposed` API 102）
- **核心架构约束（务必遵守）**：
  - **纯 Java（`-source 8 -target 8`）、零 Gradle、零第三方运行时依赖**；通过根目录 `build.py` + `Compile.java` + `tools/`（`r8.jar`、`apktool.jar`、`signer.jar`、`xposed.jar`）直接编译打包。
  - 请勿提议或引入 Kotlin / Gradle / Jetpack 等破坏零依赖定位的重构。
- **双仓库与发版规范**：
  - 主仓库：`https://github.com/dx101625/ChatGPT-Flow-LiquidGlass`（默认分支 `liquid-glass`，本地跟踪分支 `liquid-glass-local`）
  - LSPosed 官方仓库：`https://github.com/Xposed-Modules-Repo/io.github.dx101625.chatgptflow.liquidglass`
  - 版本命名：`<major>.<minor>.<patch>-<MMDD>` + 递增 `versionCode`；Release Tag 格式为 `<versionCode>-<versionName>`（如 `71-2.1.1-1228`）。
  - 每次正式发版需**双仓库同步发布**，保持两边 `README.md` 与 `SUMMARY` 同步，校验 SHA-256 一致；发版说明突出用户可感知的重点修复，内部优化简明带过。

## 2. 源码地图（`src/app/chatgpt/flow/`，34 个 Java 文件）

1. **Hook、符号发现与宿主生命周期（8 个）**：
   `FlowModule.java`, `GlassHooks.java`, `GlassPolicy.java`, `ComposeSymbols.java`, `ComposeAutoDiscovery.java`, `DrawBehindAdapter.java`, `ImeWindowCompat.java`, `ChatGptRestart.java`
2. **渲染管线、液态玻璃光学与背景（14 个）**：
   `FlowRenderer.java`, `SceneBackdrop.java`, `WindowBackdrop.java`, `GlassRenderer.java`, `LiquidGlassRenderer.java`, `BackdropLens.java`, `BackdropBlur.java`, `ComposerOptics.java`, `FooterFrostedGeometry.java`, `FooterFrostedRenderer.java`, `FooterGradientRegistry.java`, `PopupGlassDrawable.java`, `Palette.java`, `RenderSession.java`
3. **触摸手势、物理动效与帧调度（5 个）**：
   `TabBarDragState.java`, `ComposerTypingEffects.java`, `GlassPress.java`, `FramePacer.java`, `GravityTilt.java`
4. **配置存储、壁纸缓存、备份、多语言与模块 UI（7 个）**：
   `MainActivity.java`, `SettingsProvider.java`, `PreferenceMigration.java`, `WallpaperStore.java`, `ConfigBackup.java`, `DiagnosticsReport.java`, `I18n.java`

## 3. 通用构建与测试规范

- **完整编译 + 运行 11 组单元测试 + 打包**：
  ```bash
  python build.py --android-jar <path-to-android-36/android.jar>
  ```
  - 传入 `--unsigned` 或 `--debug` 可不依赖正式密钥；配置 `FLOW_KEYSTORE` 与 `FLOW_KEYSTORE_PASSWORD_FILE` 环境变量时自动执行正式 v3 签名。
  - **注意**：直接运行 `build.py` 会生成 `classes.jar`、`package/classes.dex` 与 `dist/<version>/` 产物；仅做代码审查或验证单测时，建议将 `javac`（`Compile.java`）输出指向系统临时目录以避免污染仓库工作区。
- **11 组必过单元测试（`tests/`）**：
  `PaletteTest`, `GlassPolicyTest`, `RenderSessionTest`, `FooterGradientRegistryTest`, `FooterFrostedGeometryTest`, `ConfigBackupTest`, `ComposerTypingEffectsTest`, `SidebarAndWallpaperCacheTest`, `I18nTest`, `TabBarDragStateTest`, `FramePacerTest`

## 4. 已锁定的设计偏好与核心红线（严禁回退）

1. **底栏与顶部不等宽胶囊栏拖动（`TabBarDragState` / `GlassHooks` / `GlassRenderer`）**
   - 保持 120Hz 真实 `dt` 子步长弹簧阻尼、过槽线性马达震动反馈。
   - **仅支持拖入不同槽位后松手切换**，严禁加回快速轻扫（fling）切页以免误触。
   - 不等宽胶囊行在拖动中保持紧凑穿梭宽度，松手后弹性形变至目标槽真实宽度。
   - 底栏选中胶囊全程保持**全时统一 4D AGSL 液态玻璃**（静止时保留清晰可辨的透光晶面，拖动时随 `pressure` 平滑液化为清澈水滴），不要退回纯白底板。
2. **侧边栏防透明穿透（Issue #3 根因防线）**
   - `LiquidGlassRenderer` 严禁恢复离屏裁剪剔除（否则关闭态抽屉 `translationX = -width` 会被缓存成 0px 透明 DisplayList）；保持 `GlassRenderer.sampleOffsetX/Y` 视口钳位离屏采样。
   - 侧边栏抽屉及其内部控件保持纯流光/壁纸玻璃（`includeBody = false`），避免底层聊天正文透出串字。
3. **输入框能量光标、果冻字与语音波形隔离（`ComposerTypingEffects` / `GlassHooks` / `FlowModule`）**
   - `GlassPolicy.INPUT` 与输入框区域点击严禁触发 `GlassPress`（避免 380ms 重绘卡顿）；`typingOverlayNodeRef` / `typingTextNodeRef` 无条件独立 120Hz 驱动。
   - `PopupLayout` `< 72dp` 的系统水滴光标手柄排除在 `popupOwner()` 之外。
   - 软键盘退场与输入框折叠时 **0ms 立即清除光标**（仅监听 `imeVisible: true -> false` 或大幅收起边沿，不误伤外接实体键盘）。
   - 语音听写波形保持三层隔离（`GlassPolicy.waveformTag` + 多点/多柱 Canvas 原语自动拉黑 + `Layout.draw` 文本变化严格校验），绝不吞掉波形柱子或误炸删除粒子。
4. **功耗与画质边界**
   - 保持 `FramePacer` 延迟睡眠（`postFrameCallbackDelayed`）+ 0ms 120Hz 抢占，以及 `SettingsSnapshot.sameAs()` / `FlowRenderer.configureGlobalStyle()` 相等性去重。
   - `BackdropLens.java` 中 `dDp >= 20.0` 阈值刻意保留，用于避免 `topMeniscus` 出现色阶断层。
   - `GravityTilt` 默认关闭且不做降频批量采样，以保真倾斜手感。
5. **壁纸缓存、三语与冷启动**
   - 静态壁纸采用真实解码校验 + 带版本号独立文件原子切换 + 串行执行器防并发回写；`onResume()` 远程设置同步走后台线程（0 主线程阻塞）。
   - 模块 UI 保持**简中 / English / Русский**三语同步（`I18n.java` 与 `package/res/values-{zh,ru}/strings.xml`），新增文案须同步更新三语并通过 `I18nTest`。

## 5. 安全、隐私与发版审批红线

1. **零敏感泄漏**：严禁提交密钥文件，严禁读取或打印密码文件内容，严禁在文档、截图、测试或提交记录中暴露个人聊天记录、账号头像或昵称。
2. **先测试再发版**：未经用户真机实测确认与明确指令，**严禁执行 `git commit`、`git push` 或创建 GitHub Release**；测试打包不得覆盖已发布的正式版 APK。
3. **回滚基线保护**：保留历史分支 `backup/1.0.35-lg.2` 与标签 `backup-1.0.35-lg.2` 不动。
