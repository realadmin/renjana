# 总计划 —— 多应用运行时控制与界面改版

截至 2026-08-23 的状态。背景：容器引擎已端到端跑通
（1.1.1.1 通过启动屏 → 引导页）。当前重点：按**应用**（而非按实例）
的控制、停止/运行体验、详情视觉与快速切换悬浮球。

## PR-1 —— AppRuntimeRegistry（基础）⭐ 阻塞其余全部
按 **(实例, 应用)** 记录状态，而非按实例：
- `RunningApp(instanceId, packageName, appName, stubIndex, startedAt)`
- `core/AppRuntimeRegistry.kt`：StateFlow<Set<RunningApp>> + API：
  - `register(...)` 来自 InstanceLauncher（主进程）与 LifecycleService（来自 stub）
  - `refresh()` —— 与存活的 `:pN` 进程对账（同 ActivityStubManager）
  - `openApp(ctx, app)` —— Intent 到 `StubActivity_N` + REORDER_TO_FRONT|SINGLE_TOP|NEW_TASK
  - `closeApp(ctx, app)` —— `ActivityManager.getAppTasks()` 找 stub 任务 → `finishAndRemoveTask()` → stub 自杀（机制已存在）
- StubActivity.reportStateToService 携带 packageName + stubIndex。
- InstanceLifecycleService：按应用登记/移除；派生实例运行状态。

## PR-2 —— 实例详情：按应用控制 + 视觉修复
- 应用行：图标、名称、状态徽标（运行中 + 时长 / 已停止）。
- 操作：**打开**（运行中）/ **启动**（已停止）/ **关闭**（确认弹窗）/
  **移除**（确认弹窗，仅停止时）。
- 修复「盒中盒」视觉 bug：SectionCard 内嵌套的 Surface 拉平为一层。

## PR-3 —— 可复用 ConfirmDialog + 首页卡片升级
- `ui/components/ConfirmDialog.kt`：标题、消息、红色危险操作。
- 首页卡片：实时运行徽标（「运行中 · 2 个应用」）、**打开**按钮
  （运行中时）、**停止**（确认 → 停止该实例全部应用）、**启动**
  （单应用直接启动；多应用 → 进详情）。

## PR-4 —— 快速切换悬浮球：可见且可用
- 悬浮球面板显示**运行中的应用**（按应用）：点按 → openApp，
  每行有停止按钮。
- SYSTEM_ALERT_WINDOW 权限：首页横幅 + 设置开关 → 深链
  `ACTION_MANAGE_OVERLAY_LINK`。（测试：`adb shell appops
  set com.fesu.renjana SYSTEM_ALERT_WINDOW allow`。）

## PR-5 —— 响应式与流畅度
- UI 订阅时 Registry 每 5 秒自动刷新 → 徽标自动熄灭准确无误。
- 首页「运行中」由运行应用列表派生。

## PR-6 —— 构建与真机冒烟测试
- assembleDebug → 安装 → 验证：按应用打开/关闭、确认弹窗、
  详情拉平、悬浮球出现 + 切换应用。

执行顺序：1 → 2 → 3 → 4 → 5 → 6。
