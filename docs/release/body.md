<p align="center">
  <img src="https://raw.githubusercontent.com/daibiaochen6-blip/cmfa-android-build/main/docs/assets/release/icon.png" width="132" alt="AegisX">
</p>

<h1 align="center">AegisX Clash for Android</h1>
<p align="center"><code>{{VERSION}}</code> &nbsp;·&nbsp; arm64-v8a &nbsp;·&nbsp; Android 6.0+</p>

---

## English

**AegisX Clash for Android** is an Android client built on the **Clash** kernel ([mihomo](https://github.com/MetaCubeX/mihomo), the maintained continuation of Clash.Meta). The proxy engine is upstream; what AegisX rebuilds is the entire presentation layer — every screen you interact with has been rewritten in Jetpack Compose, with Liquid Glass surfaces, dynamic color, and a live network dashboard.

It is derived from the open-source **Clash Meta for Android** project (GPL-3.0): the proven core stays, the interface is replaced.

## 中文简介

**AegisX Clash for Android** 是基于 **Clash** 内核（[mihomo](https://github.com/MetaCubeX/mihomo)，Clash.Meta 的持续维护版本）的 Android 客户端。代理内核来自上游；AegisX 重做的是**整个展示层** —— 你实际使用的每一个界面都用 Jetpack Compose 重写，并加入液态玻璃材质、动态取色与实时网络面板。

项目源自开源项目 **Clash Meta for Android**（GPL-3.0）：内核保持上游，界面彻底替换。

---

## Interface Rewrite · 界面重构

The upstream client builds its screens with programmatic Android Views (Quickie DSL). AegisX replaces that with a Compose application shell and rebuilds the primary screens from scratch.
上游客户端使用 Quickie DSL 以编程方式构建 Android View 界面。AegisX 将其替换为 Compose 应用骨架，并从零重建主要页面。

**What was rebuilt · 重构范围**

| 页面 | 重构内容 |
|---|---|
| **Dashboard 主页** | 全新仪表盘：世界地图矢量背景（Natural Earth 110m 轮廓，本地简化路径，非位图）、连接开关、状态/节点/延迟/↓↑ 速率面板 |
| **Proxies 节点** | 策略组横向切换、每个节点的独立测速与状态反馈（未测速 / 测试中 / 毫秒 / 超时） |
| **Settings 设置** | 分组式设置页：外观（主题、颜色来源、强调色）、液态玻璃开关、底栏样式、预测性返回、端口配置、TUN 模式 |
| **Profiles 配置** | 配置列表 + 二级操作面板（设为当前 / 编辑 / 删除），导入与编辑表单支持 AGE 私钥（选填） |
| **About 关于** | 版本号改为构建日期命名，显示包名与组件库信息 |

**Engineering work behind it · 支撑改造**

- **导航**：`MochiTabScaffold` + `MochiNavHost`，支持预测性返回（Predictive Back）。
- **图标**：全部换为静态 VectorDrawable（Lucide, ISC）；移除了按帧解码并播放动画的图标方案，长列表滚动因此不再掉帧。
- **数字排版**：延迟、端口、上下行速率统一使用系统等宽字体并右对齐，避免数值跳动。
- **冷启动**：服务绑定延迟、日志订阅仅在运行态开启、状态轮询分频（运行 1s / 停止 4s）、debug 构建同样启用 R8 与资源压缩。
- **保留上游**：系统级页面（访问控制、授权、崩溃提示、设置子页）沿用上游 Quickie 实现，不重复造轮子。

## Features · 产品特点

- **Dashboard · 主页** — 连接开关、当前节点、延迟与实时上/下行速率集中在一屏。
- **Proxies · 节点** — 按策略组切换，可对单个节点发起延迟测试并看到测试进度。
- **Profiles · 配置** — 导入、编辑、删除订阅配置，一键设为当前。
- **Appearance · 外观** — 主题跟随系统/浅色/深色，颜色来源三选一，底栏可切换「仅图标」或「图标 + 文字」。

## Liquid Glass · 液态玻璃

使用组件库的 iOS 材质（`iosMaterials(glass, blur)`）实现半透明层叠与背景模糊，可在设置中开关；切换时有一段全屏模糊过渡，随后恢复清晰。玻璃只作用于表面材质，不改变内核行为。

## Dynamic Color · 动态取色

三种颜色来源：

1. **System / 壁纸取色** — 由系统 Material You 调色板驱动；
2. **Custom / 自定义** — 选择预设种子色后用色相条微调，预览即真实渲染结果；
3. **iOS 配色** — 使用系统语义色板，呈现 iOS 风格。

强调色、卡片与文字对比度随所选颜色整体推导，深浅色各自独立。

## Real-time Network Information · 实时网络信息

状态面板在连接时每秒刷新、停止时每 4 秒刷新，显示状态、当前节点、延迟与 ↓ 下载 / ↑ 上传速率。速率取自内核流量接口并按差值计算；未测速的节点显示 `—` 而不是占位数值。

## Native Android Experience · Android 原生体验

- Jetpack Compose + Material 3，无 WebView；
- 支持**预测性返回**（Predictive Back，默认开启）；
- 明暗主题、动态取色、图标与字体全部使用原生资源；
- 仅打包 **arm64-v8a**。

---

## Technology & Credits · 技术来源与致谢

### Kernel · 内核

| 项目 | 说明 |
|---|---|
| 内核 | **Clash** 内核 — [mihomo](https://github.com/MetaCubeX/mihomo)（MetaCubeX，Clash.Meta 的持续维护版本） |
| 分发形式 | 预编译 `libclash.so`（arm64-v8a），随 APK 分发，由上游构建 |
| 内核版本 | 未在本仓库固定：仓库直接分发上游构建的 `libclash.so`，不含内核源码与版本号 |
| 上游客户端 | **Clash Meta for Android**（MetaCubeX），GPL-3.0 |

> AegisX **未修改内核源码**。代理、规则、DNS、TUN 等全部能力由 Clash 内核提供；AegisX 的改动集中在界面与交互层。

### Android Stack · Android 技术框架

| 组件 | 版本 |
|---|---|
| Kotlin | 2.3.0 |
| Android Gradle Plugin | 8.8.0 |
| JDK | 21 |
| compileSdk / targetSdk / minSdk | 36 / 35 / 23 |
| Jetpack Compose BOM | 2025.04.01 |
| Material 3 | 随 BOM |
| activity-compose | 1.10.1 |

### UI Libraries · UI 组件库

| 组件 | 版本 | 用途 |
|---|---|---|
| `io.github.feice11:mochi-compose` | 0.3.0 | 列表、对话框、底栏、Tab 脚手架 |
| `io.github.feice11:mochi-ios` | 0.3.0 | iOS 语义色板与液态玻璃材质表 |
| Lucide Icons | ISC | 静态矢量图标（AegisX 导出为 VectorDrawable） |
| Natural Earth 110m | Public Domain | 主页世界地图形状数据 |

> `mochi-icons` 未使用：其字形按帧解码动画，在长列表中掉帧；AegisX 改用静态矢量。

### Acknowledgements · 致谢

MetaCubeX（mihomo、Clash Meta for Android、maven-backup）、JetBrains（Kotlin、Compose）、Google（AndroidX、Material 3）、feice11（mochi-compose / mochi-ios）、Lucide 贡献者、Natural Earth。完整第三方许可见仓库 `NOTICE`。

### Verify the build · 校验安装包

| 项 | 值 |
|---|---|
| package | `com.github.aegisx.czx` |
| 签名证书 SHA-256 | `CC:9E:DF:18:D7:1B:2D:25:CC:F2:A1:07:97:99:A5:7F:FD:D4:DF:68:83:B9:54:B6:CB:DC:9E:C4:4B:42:33:2E` |

```bash
apksigner verify --print-certs AegisX-Clash-Android-arm64-v8a.apk
```

---

## Download · 下载

**[⬇ AegisX-Clash-Android-arm64-v8a.apk](https://github.com/daibiaochen6-blip/cmfa-android-build/releases/download/{{VERSION}}/{{APK}})** · arm64-v8a · Android 6.0+

安装前请确认设备为 arm64 架构（近十年主流 Android 机型均为 arm64）。若已安装使用其他签名证书的同包名版本，需先卸载再安装。
