# 📚 Renjana 界面指南文档

Renjana 容器应用每个界面的布局、功能、交互流程与技术控件的完整说明。

---

## 📑 界面索引

| 界面 | 指南 | 功能说明 |
| :--- | :--- | :--- |
| **🏠 首页** | [`HOME.md`](HOME.md) | 全部虚拟实例列表总览与实时状态监控 |
| **📱 应用** | [`APPS.md`](APPS.md) | 设备已装应用目录，用于克隆 |
| **✨ 创建实例** | [`CREATE_INSTANCE.md`](CREATE_INSTANCE.md) | 新建容器向导与伪装初始配置 |
| **⚙️ 实例详情** | [`INSTANCE_DETAIL.md`](INSTANCE_DETAIL.md) | 多应用管理、状态控制、设备页与直接操作 |
| **🔍 诊断** | [`DIAGNOSTICS.md`](DIAGNOSTICS.md) | 实时检查硬件伪装：真实属性 vs 伪装属性 |
| **👤 账号** | [`ACCOUNTS.md`](ACCOUNTS.md) | 多 Google 账号管理与 GMS 沙箱集成 |
| **🛠️ 设置** | [`SETTINGS.md`](SETTINGS.md) | 主题偏好、容器性能设置与数据存储 |
| **🪵 错误日志** | [`ERROR_LOG.md`](ERROR_LOG.md) | 运行时日志查看、崩溃拦截与虚拟化诊断 |

---

## 🗺️ 导航流程图

```mermaid
graph TD
    Home["HomeScreen（首页）"] -->|点 FAB +| Apps["AppsScreen（选择应用）"]
    Apps -->|选择应用| Create["CreateInstanceScreen（创建实例）"]
    Create -->|保存并创建| Home
    Home -->|点实例卡片| Detail["InstanceDetailScreen（实例详情）"]
    Detail -->|点 Bug 报告| Diag["DiagnosticsScreen（诊断）"]
    Home -->|底栏：账号| Accounts["AccountsScreen（账号）"]
    Home -->|底栏：设置| Settings["SettingsScreen（设置）"]
    Settings -->|菜单：错误日志| Logs["ErrorLogScreen（错误日志）"]
```
