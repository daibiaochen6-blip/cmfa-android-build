<p align="center">
  <img src="docs/assets/release/icon.png" width="120" alt="AegisX">
</p>

<h1 align="center">AegisX Clash for Android</h1>

<p align="center">
  <sub>Clash 内核的 Android 客户端 · 界面以 Jetpack Compose 完全重建<br>
  A Clash (mihomo) client for Android with an interface rebuilt in Jetpack Compose</sub>
</p>

<p align="center">
  <a href="https://github.com/daibiaochen6-blip/cmfa-android-build/releases/latest">
    <img src="https://img.shields.io/github/v/release/daibiaochen6-blip/cmfa-android-build?style=flat-square&label=release&color=111111" alt="release">
  </a>
  <img src="https://img.shields.io/badge/Android-6.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 6.0+">
  <img src="https://img.shields.io/badge/ABI-arm64--v8a-555555?style=flat-square" alt="arm64-v8a">
  <img src="https://img.shields.io/github/downloads/daibiaochen6-blip/cmfa-android-build/total?style=flat-square&color=111111" alt="downloads">
  <img src="https://img.shields.io/github/license/daibiaochen6-blip/cmfa-android-build?style=flat-square&color=111111" alt="license">
</p>

<p align="center">
  <a href="https://github.com/daibiaochen6-blip/cmfa-android-build/releases/latest"><b>⬇ Download · 下载</b></a>
  &nbsp;·&nbsp;
  <a href="PRIVACY_POLICY.md">Privacy · 隐私</a>
  &nbsp;·&nbsp;
  <a href="NOTICE">Third-party licenses · 第三方许可</a>
</p>

---

## About · 关于

**English** — AegisX is an Android client for the **Clash** kernel ([mihomo](https://github.com/MetaCubeX/mihomo), the maintained continuation of Clash.Meta). The networking engine is upstream; every screen you interact with has been rewritten from scratch in Jetpack Compose, with Liquid Glass surfaces, dynamic color, and a live network dashboard. It is derived from the open-source **Clash Meta for Android** project (GPL-3.0): the proven core stays, the interface is replaced.

**中文** — AegisX 是基于 **Clash** 内核（[mihomo](https://github.com/MetaCubeX/mihomo)，Clash.Meta 的持续维护版本）的 Android 客户端。代理内核来自上游；你实际使用的每一个界面都用 Jetpack Compose 重写，并加入液态玻璃材质、动态取色与实时网络面板。项目源自开源项目 **Clash Meta for Android**（GPL-3.0）：内核保持上游，界面彻底替换。

## Features · 主要能力

**Proxy · 代理**（由 Clash 内核提供）

- 本地 HTTP / HTTPS / SOCKS 代理服务
- VMess、VLESS、Shadowsocks、Trojan、Hysteria、TUIC、Snell 等协议
- 内置 DNS，支持 DoH / DoT 上游与 fake-ip，降低 DNS 污染影响
- 按域名、GEOIP、IPCIDR、进程规则分流
- 策略组：自动回退、负载均衡、按延迟自动选择
- 远程订阅（Providers），节点与规则可远程下发
- TUN 模式接管全局流量

**Interface · 界面**（AegisX 自有改造）

- 主页仪表盘：连接开关、当前节点、延迟与实时 ↓↑ 速率
- 节点页：策略组切换，逐节点测速并显示测试状态
- 配置管理：导入、编辑、删除、设为当前，支持 AGE 私钥（选填）
- 三种颜色来源：系统壁纸取色、自定义种子色、iOS 配色

## Highlights · 四个亮点

### Liquid Glass · 液态玻璃

采用控件库的 iOS 材质实现半透明层叠与背景模糊，可在设置中开关；切换时有一段全屏模糊过渡，随后恢复清晰。玻璃只作用于表面材质，不影响内核行为。

### Dynamic Color · 动态取色

颜色来源三选一：**System** 由 Material You 壁纸调色板驱动；**Custom** 用预设种子色加色相条微调，预览即真实渲染；**iOS** 使用系统语义色板。强调色、卡片与文字对比度整体推导，深浅色各自独立。

### Real-time Network Information · 实时网络信息

状态面板在连接时每秒刷新、停止时每 4 秒刷新，显示状态、当前节点、延迟与 ↓ / ↑ 速率。速率取自内核流量接口并按差值计算；未测速节点显示 `—` 而非占位数值。

### Native Android Experience · Android 原生体验

Compose + Material 3，无 WebView；支持预测性返回（默认开启）；明暗主题、动态取色、图标与字体全部使用原生资源；仅打包 `arm64-v8a`。

## Interface Rewrite · 界面重构

上游客户端用 Quickie DSL 以编程方式构建 Android View 界面。AegisX 将其替换为 Compose 应用骨架，并从零重建主要页面；系统级页面（访问控制、授权、崩溃提示、设置子页）沿用上游实现。

| 页面 | 重构内容 |
|---|---|
| **Dashboard 主页** | 世界地图矢量背景（Natural Earth 110m 轮廓，本地简化路径，非位图）、连接开关、状态/节点/延迟/↓↑ 面板 |
| **Proxies 节点** | 策略组横向切换，逐节点测速与状态反馈（未测速 / 测试中 / 毫秒 / 超时） |
| **Settings 设置** | 分组式：外观、液态玻璃开关、底栏样式、预测性返回、端口配置、TUN 模式 |
| **Profiles 配置** | 列表 + 二级操作面板（设为当前 / 编辑 / 删除），表单支持 AGE 私钥 |
| **About 关于** | 日期式版本命名、包名与组件库信息 |

支撑改造：`MochiTabScaffold` + `MochiNavHost` 导航；图标全部改为静态 VectorDrawable（Lucide, ISC），移除按帧解码的动画图标；延迟/端口/速率统一等宽字体并右对齐；冷启动优化（服务绑定延迟、日志订阅仅在运行态、状态轮询分频、debug 同样启用 R8）。

## Technology · 技术来源

| 层 | 组件 | 版本 / 来源 |
|---|---|---|
| 内核 | Clash 内核 — [mihomo](https://github.com/MetaCubeX/mihomo)（预编译 `libclash.so`，随 APK 分发） | 上游构建，本仓库不固定版本号 |
| 上游客户端 | [Clash Meta for Android](https://github.com/MetaCubeX/ClashMetaForAndroid) | GPL-3.0 |
| 语言 / 构建 | Kotlin · Android Gradle Plugin · JDK | 2.3.0 · 8.8.0 · 21 |
| 平台 | compileSdk / targetSdk / minSdk | 36 / 35 / 23 |
| UI | Jetpack Compose（BOM 2025.04.01）· Material 3 · activity-compose 1.10.1 | — |
| UI 组件库 | `io.github.feice11:mochi-compose` · `mochi-ios` | 0.3.0 · 0.3.0 |
| 图标 | Lucide Icons（AegisX 导出为 VectorDrawable） | ISC |
| 地图数据 | Natural Earth 110m | Public Domain |

AegisX **未修改内核源码**：代理、规则、DNS、TUN 等能力均由 Clash 内核提供，AegisX 的改动集中在界面与交互层。

## Download · 下载

| | |
|---|---|
| 最新版本 | [Releases](https://github.com/daibiaochen6-blip/cmfa-android-build/releases/latest) |
| 文件 | `AegisX-Clash-Android-arm64-v8a.apk` |
| 包名 | `com.github.aegisx.czx` |
| 要求 | Android 6.0+ / arm64-v8a |

发布包由正式证书签名，可用于校验：

```
SHA-256: CC:9E:DF:18:D7:1B:2D:25:CC:F2:A1:07:97:99:A5:7F:FD:D4:DF:68:83:B9:54:B6:CB:DC:9E:C4:4B:42:33:2E
```

```bash
apksigner verify --print-certs AegisX-Clash-Android-arm64-v8a.apk
```

若已安装使用其他签名证书的同包名版本，需先卸载再安装。

## Build · 本地构建

1. 准备 **JDK 21** 与 **Android SDK（platform 36 / build-tools 35.0.0）**。
   `core/src/main/jniLibs/arm64-v8a/` 已内置预编译内核，**无需**初始化 Go 子模块。
2. 在项目根目录创建 `local.properties`：

   ```properties
   sdk.dir=/path/to/android-sdk
   custom.application.id=com.github.aegisx.czx
   remove.suffix=true
   ```

3. 若需签名发布，在项目根目录放置 keystore 为 `release.keystore`，并创建 `signing.properties`：

   ```properties
   keystore.password=<store password>
   key.alias=<alias>
   key.password=<key password>
   ```

   > 键名固定，`storeFile` 固定读取仓库根 `release.keystore`；缺失该文件时构建会回退到 debug 签名。

4. 构建：

   ```bash
   ./gradlew :app:assembleMetaRelease
   ```

**CI**：推送到 `main` 自动构建 debug 包；推送 `v*` 标签自动签名构建并发布 GitHub Release（含指纹、包名、版本号三重校验，仅上传 arm64-v8a）。

## Automation · 自动化

包名为 `com.github.aegisx.czx`。

- 开关 / 启动 / 停止内核：向 `com.github.kr328.clash.ExternalControlActivity` 发送
  `com.github.aegisx.czx.action.TOGGLE_CLASH` / `.START_CLASH` / `.STOP_CLASH`
- 导入配置：URL Scheme `clash://install-config?url=<encoded URI>` 或 `clashmeta://install-config?url=<encoded URI>`

## License · 许可证与致谢

本项目以 **GPL-3.0** 发布，源自 [Clash Meta for Android](https://github.com/MetaCubeX/ClashMetaForAndroid)。第三方组件许可见 [`NOTICE`](NOTICE)。

致谢：MetaCubeX（mihomo、Clash Meta for Android）、JetBrains（Kotlin、Compose）、Google（AndroidX、Material 3）、feice11（mochi-compose / mochi-ios）、Lucide 贡献者、Natural Earth。
