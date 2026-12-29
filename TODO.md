# ChatGPT Flow · Liquid Glass 待办与维护清单

## 当前状态（已发布 `v2.1.2-1230` / `versionCode: 72`）
- [x] **发布 `v2.1.2-1230`（`versionCode: 72`，tag `72-2.1.2-1230`）**：完成光标双 Bug 修复（收起键盘/输入框折叠 0ms 瞬清 + 语音听写波形三层隔离）、合入 `codex-perf-5files-20261228` 与 `pauseRendering()` 按压清理，清理临时测试包，双仓同步发版并提交 `AGENTS.md` / `TODO.md` / `.gitignore`。

## 持续跟踪事项
- [ ] **关注 GitHub Issue 回复**：
  - Issue #3（`@lizheng31`，侧边栏穿透）：已在 `v2.1.1-1228` 回复根治说明，待用户确认后关闭。
  - Issue #5（`@lolokeksu09`，俄语本地化）：已在 `v2.1.0-1228` 上线并回复，待社区校对反馈。
- [ ] **适配下一版 ChatGPT Android**：当前最新公开版为 `1.2026.356`（`2635606`），预计 2027 年 1 月初发布 `1.2026.363` / `1.2027.xxx`，上线后及时拉取 APKM 核对 `ComposeSymbols` 并适配。
- [ ] **可选增强**：补充 `CONTRIBUTING.md`，规范社区多语言校对与新版本适配 PR 提交流程；连接真机后可用 `adb shell dumpsys gfxinfo com.openai.chatgpt` 复测 120Hz 帧耗时与功耗。
