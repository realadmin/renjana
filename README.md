<div align="center">

# 🫙 Renjana 双语版（English / 简体中文）

**现代化 Android 多应用虚拟容器，真沙箱隔离与防检测**

[![Android](https://img.shields.io/badge/Android-10%2B%20(API%2029%2B)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9.20-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Version](https://img.shields.io/badge/Release-v0.2.0--zh6-007ACC?style=for-the-badge&logo=github)](https://github.com/realadmin/renjana/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-success?style=for-the-badge)](LICENSE)

<p align="center">
  <b>无限多开并行实例、单容器多应用，文件系统与账号隔离、自带防检测——无需 Root。</b>
</p>

</div>

---

> [!NOTE]
> **English note for upstream:** This is a bilingual (English / Simplified Chinese) fork of [josskixg/renjana](https://github.com/josskixg/renjana) v0.2.0. The UI language follows the system by default (Chinese system → Chinese UI, otherwise English) and can be switched in Settings → Language (Follow system / English / 简体中文), so you can install this fork's release APKs directly for testing. The three guest-launch bug fixes (activity-alias resolution, `perform*` lifecycle, WebView `ApkInfo` crash) are also submitted upstream separately in [PR #5](https://github.com/josskixg/renjana/pull/5) with fixes only.

> [!IMPORTANT]
> 本仓库是 [josskixg/renjana](https://github.com/josskixg/renjana) 的双语 Fork，基于上游 v0.2.0（`14302a5`），遵循 Apache License 2.0。改动包括：界面双语可选（约 475 处可见文字，默认跟随系统，设置 → 语言可切 English / 简体中文）、README 与教程汉化，以及三个客体启动 bug 的修复（见下）。原项目版权与许可证保持不变，改动说明见 [`NOTICE`](NOTICE)。

## 📥 下载双语版 APK

到 [Releases](https://github.com/realadmin/renjana/releases) 下载最新双语版（默认跟随系统语言，设置里可切换）：

- `renjana-0.2.0-zh6-arm64-v8a.apk`：64 位 ARM 设备（绝大多数手机）装这个。
- `renjana-0.2.0-zh6-universal.apk`：不确定架构时装这个（含 arm64-v8a 与 armeabi-v7a）。

要求 Android 10（API 29）以上。自 zh6 起使用维护者正式发布密钥签名（证书 SHA-256 指纹 97:1C:D7:EF:02:07:19:2E:80:99:0F:90:A3:34:26:9F:A9:9E:AD:3C:E4:15:D6:1B:FE:AA:00:3B:73:BB:45:BD），后续版本可覆盖升级；从 zh5 及更早的 debug 签名版升级需先卸载。

## 🐛 本 Fork 修复的三个上游 bug

1. **入口别名崩溃**：客体应用桌面入口是 `<activity-alias>` 时（如 AppShare 的 `launcher0`），上游把别名当真类加载导致 `ClassNotFoundException`。已在 ApkLoader、StubActivity、WrapperActivity 解析别名，运行通知改走隔离启动路径。
2. **Compose 客体黑屏**：上游直接调用客体 `onCreate/onStart/onResume`，绕过 `Activity.perform*`，客体生命周期停在未创建状态，Compose 界面不组合只剩黑屏。已改走 `performCreate/performStart/...` 委托。
3. **WebView 客体闪退**：防检测把容器自身包从 `getPackageInfo` 藏掉，Chromium WebView 的 `ApkInfo` 查询自身包拿到空值空指针崩溃。已停止隐藏容器包（Hook 框架包仍隐藏）。

修复已提交上游：[issue #4](https://github.com/josskixg/renjana/issues/4)、[PR #5](https://github.com/josskixg/renjana/pull/5)。

---

## 📖 概述

**Renjana** 是一款高性能 Android 虚拟容器，可克隆、沙箱化并同时运行多个应用。每个实例容器拥有完全隔离的存储目录、独立的 Google 账号、唯一的硬件指纹和专属子进程栈（`:p0` – `:p9`），无需 Root 或修改系统。

> [!NOTE]
> 基于 **Pine** 动态插桩框架与 **AndroidX Jetpack Compose Material 3** 设计系统。

---

## ✨ 核心功能

| 功能 | 说明 |
| :--- | :--- |
| 🗂️ **多实例容器** | 把任意已装应用或 APK 克隆进相互隔离的虚拟容器。 |
| 📦 **单容器多应用** | 一个容器实例内同时托管并启动多个不同应用。 |
| 🔑 **独立 Google 账号** | 为每个容器实例分配并虚拟化不同的 Google 账号。 |
| 🔒 **真沙箱数据隔离** | 数据库、SharedPrefs、缓存与 DEX 缓存使用专属 `/instances/<id>/packages/<package>/` 路径。 |
| 🧩 **Split APK（App Bundle）支持** | 无缝动态加载 Google Play 多分包 APK 架构。 |
| 🛡️ **防检测与指纹伪装** | 随机化 Android ID、IMEI、Build 属性，签名伪装与检测规避。 |
| 🌱 **免 Root 运行** | 纯用户空间虚拟化，轻量 ART 运行时插桩。 |

---

## 🗺️ 路线图与里程碑

| 里程碑 / 能力 | 状态 | 目标 |
| :--- | :---: | :--- |
| 📦 单容器多应用 | ✅ **已完成** | `v0.2.0` |
| 🧩 Split APK（App Bundle）加载 | ✅ **已完成** | `v0.2.0` |
| 🔒 按应用存储沙箱 | ✅ **已完成** | `v0.2.0` |
| 🛡️ GMS 与 Firebase 客户端隔离 | ✅ **已完成** | `v0.2.0` |
| 📱 硬件指纹伪装 | ✅ **已完成** | `v0.2.0` |
| ✍️ 包签名伪装 | ✅ **已完成** | `v0.2.0` |
| 🔌 Xposed 框架支持（Root） | 🔄 *规划中* | `v0.3.0` |

---

## 🏗️ 架构

```mermaid
graph TD
    UI["Jetpack Compose 界面 (Material 3)"] --> Core["容器核心层 (InstanceManager / Lifecycle)"]
    Core --> Stub["ActivityStubManager (StubActivity_0 - 9)"]
    Stub --> Sandbox["VirtualContext (存储 / Prefs / 数据库)"]
    Stub --> Engine["Pine Hook 引擎 (CoreHooks / AntiDetection)"]
    Engine --> Guest["客体应用 (:p0 - :p9 子进程)"]
```

---

## 📋 系统要求

- **操作系统：** Android 10.0+（API 29+）
- **架构：** `arm64-v8a`、`armeabi-v7a`
- **构建工具链：** JDK 17、Android Gradle Plugin 8.1.0+、Kotlin 1.9.20

---

## 🛠️ 构建与安装

### 前置条件
克隆仓库并确保环境已配置 Android SDK platform tools：

```bash
# 克隆双语版仓库
git clone https://github.com/realadmin/renjana.git
cd renjana

# Debug 构建
./gradlew assembleDebug

# Release 构建（需要签名密钥，无密钥时回退 debug 签名）
./gradlew assembleRelease
```

---

## 🚀 快速上手

1. **安装 APK**：在目标 Android 设备上安装双语版 APK（见上方下载）。
2. **授予权限**：启动 Renjana，授予所需的悬浮窗与存储权限。
3. **添加账号**：（可选）在**账号**页关联 Google 账号，用于 GMS 虚拟化。
4. **创建容器**：在首页点 **+**，选择要克隆的应用，配置伪装选项，点**创建**。
5. **启动使用**：点 **▶ 启动** 运行虚拟实例。

---

## 📚 文档索引

各模块详细指南见 [`docs/`](docs/README.md) 目录：

- [🏠 首页指南](docs/HOME.md) —— 容器总览、状态卡片与快捷操作。
- [📱 应用目录](docs/APPS.md) —— APK 扫描与克隆界面。
- [✨ 创建实例向导](docs/CREATE_INSTANCE.md) —— 容器配置与伪装预设。
- [⚙️ 实例详情页](docs/INSTANCE_DETAIL.md) —— 多应用启动器、运行时控制与设备配置。
- [🔍 诊断与硬件](docs/DIAGNOSTICS.md) —— 实时伪装验证与 Hook 遥测。
- [👤 账号管理](docs/ACCOUNTS.md) —— Google 登录虚拟化。
- [🛠️ 错误日志](docs/ERROR_LOG.md) —— 应用内崩溃日志与运行时诊断。
- [🐛 问题与复盘日志](PROBLEM.md) —— 9 个已解决虚拟化难题的详细技术记录（上游原文）。

---

## 💻 技术栈

| 层 | 组件 | 版本 |
| :--- | :--- |
| **语言** | Kotlin | `1.9.20` |
| **UI 工具包** | Jetpack Compose BOM | `2023.10.01` |
| **本地数据库** | Room DB | `2.6.0` |
| **并发** | KotlinX Coroutines | `1.7.3` |
| **Hook 引擎** | Pine Framework | `0.3.0` |
| **Xposed 桥** | Pine Xposed Layer | `0.2.0` |
| **导航** | AndroidX Navigation Compose | `2.7.4` |

---

## 🤝 参与贡献

欢迎贡献代码、报告 bug 与提出功能建议！提交 PR 前请先阅读[贡献指南](CONTRIBUTING.md)（上游原文）。双语或修复相关问题也可以在本仓库提 issue。

---

## ⚖️ 许可证

遵循 **Apache License 2.0** 分发，详见 [`LICENSE`](LICENSE)。本 Fork 的改动说明见 [`NOTICE`](NOTICE)。

> [!WARNING]
> *免责声明：Renjana 仅供教育、测试与研究用途。请确保遵守被虚拟化第三方应用的服务条款。*
