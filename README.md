<div align="center">

<img src="docs/icon.jpg" width="108" height="108" alt="LC Store 图标" style="border-radius: 26px;" />

# LC Store

**聚合 32 个内置应用源（另支持自建 F-Droid）的全新 Android 应用商店**

找软件、下旧版、逛开源、管更新、换机导清单 —— 一个干净好用的客户端全部搞定。

[![官方网站](https://img.shields.io/badge/官方网站与下载-yunyu614.github.io-3B5BFF?style=for-the-badge)](https://yunyu614.github.io/lc-store/)
[![最新版本](https://img.shields.io/github/v/release/yunyu614/lc-store?style=for-the-badge&label=最新版本&color=10B981)](https://github.com/yunyu614/lc-store/releases/latest)
[![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-111827?style=for-the-badge)](https://github.com/yunyu614/lc-store/releases/latest)
[![开源协议](https://img.shields.io/badge/License-GPL--3.0-6366F1?style=for-the-badge)](LICENSE)

</div>

---

## 为什么选择 LC Store？

装了好几个应用商店还是找不到想要的软件？新版广告太多想退回旧版？想逛 GitHub、LSPosed 或 F-Droid 却觉得找安装包太麻烦？

**LC Store** 把国内外主流应用市场与开源软件仓库聚合在一个界面里。应用信息与安装包主要**直连对应应用市场或开源仓库**；项目不运营中转服务器，部分源使用镜像或第三方聚合站。客户端不注入或修改安装包，干净省心。

👉 **立即访问官网下载安装包**：[https://yunyu614.github.io/lc-store/](https://yunyu614.github.io/lc-store/)
👉 **或前往 GitHub Releases 获取 APK**：[Releases 下载页](https://github.com/yunyu614/lc-store/releases/latest)

---

## 核心功能一览

### 1. 32 个内置应用源一站聚合，搜一次全网比价
- 同时覆盖 **小米、OPPO、vivo、TapTap、Google Play、酷安、豌豆荚、应用汇、好游快爆、7723、Uptodown、APKPure、Aptoide** 等主流市场与海外源。
- 支持多源并行搜索，自动合并同一款应用的不同来源，版本号、安装包大小一目了然，还可一键过滤广告推广。

### 2. 跨源历史版本回退
- 新版不好用或闪退？在应用详情页即可直接查看并下载历史旧版。
- 支持自动匹配豌豆荚、应用汇、HAIS、GitHub 历史发行版等多个历史版本库，轻松回到顺手的版本。

### 3. 独立「开源工坊」专区
- 把 **GitHub Releases、LSPosed 模块仓库、F-Droid、IzzyOnDroid、Codeberg、Gitee** 整合到独立一级入口，随时发现优质开源软件与玩机模块。
- 内置 **GitHub 账号授权登录**，登录后可解除匿名限流，稳定浏览与下载仓库安装包。

### 4. 自动检测更新 & 灵活忽略
- 每次打开 LC Store 自动在后台静默检查本机已装应用的新版本，点进更新列表即看即更，无需每次手动刷新。
- 支持对单款应用选择**忽略本次更新**或**永久忽略**，也支持随时在忽略管理中恢复；并支持后台定期检查（可限制仅在 Wi-Fi 下进行）。
- 内置 **LC Store 本体更新提醒**，有新版本发布时自动弹窗提示一键升级。

### 5. 换机必备：应用清单导入与导出
- 「已安装」与「我的收藏」清晰分离，展示真实应用名称与图标，支持快捷搜索。
- 支持自由勾选本机应用一键导出清单文件；换新手机后导入清单，可逐个勾选需要下载的软件一键批量还原。

### 6. 高透液态玻璃界面 & 英文自动翻译
- 全新打造的现代移动界面：高透明悬浮液态玻璃底栏、磨砂胶囊轻提示、浅色 / 深色 / AMOLED 纯黑主题自由切换。
- 遇到英文开源软件或海外应用时，**自动将应用简介与更新日志翻译为中文**，也可一键切回原文对照查看。

### 7. 多种安装方式随心切换
- 支持 **系统标准安装、Shizuku 免 Root 静默安装、Dhizuku、Root 静默安装、第三方安装器**。
- 切换安装器时自动检测权限状态并给出清晰引导；支持**每次安装前弹窗确认安装方式**与**安装完成后自动删除安装包**，不占手机空间。

---

## 安装与使用说明

1. 支持 **Android 8.0 及以上**手机系统（支持 `arm64-v8a` / `armeabi-v7a`）。
2. 前往 [官网下载页](https://yunyu614.github.io/lc-store/) 或 [GitHub Releases](https://github.com/yunyu614/lc-store/releases/latest) 下载最新 `LCStore-v3.0.2-release.apk` 并安装。
3. 首次打开请阅读用户协议与权限说明；如需下载安装软件，请按系统提示允许 LC Store「安装未知应用」。
4. Root / Shizuku / Dhizuku 安装依赖系统或第三方服务，属于实验性能力；不同 Root 管理器、ROM 和 Android 版本上请先在测试设备验证。

---

## 开源致谢与引用

LC Store 的诞生离不开以下优秀开源项目与社区生态的启发和支持，特此致谢：

| 项目 | 说明 | 链接 |
| :--- | :--- | :--- |
| **Trove** | 核心功能灵感、多源聚合与底层安装框架参考 | [BeiChen-CN/Trove](https://github.com/BeiChen-CN/Trove) |
| **gplayapi** | Google Play 商店协议支持（GPL-3.0-or-later） | [AuroraOSS/gplayapi](https://gitlab.com/AuroraOSS/gplayapi) |
| **Shizuku** | 免 Root 系统级静默安装框架 | [RikkaApps/Shizuku](https://github.com/RikkaApps/Shizuku) |
| **Dhizuku** | 设备所有者静默安装支持 | [iamr0s/Dhizuku](https://github.com/iamr0s/Dhizuku) |
| **Kyant0 AndroidLiquidGlass** | 液态玻璃、毛玻璃与形状效果 | [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) |
| **AndroidHiddenApiBypass** | Android 隐藏接口兼容支持 | [LSPosed/AndroidHiddenApiBypass](https://github.com/LSPosed/AndroidHiddenApiBypass) |
| **Coil** | 应用图标与详情截图高效加载 | [coil-kt/coil](https://github.com/coil-kt/coil) |
| **Ktor & OkHttp** | 多源网络请求与断点续传下载引擎 | [ktorio/ktor](https://github.com/ktorio/ktor) / [square/okhttp](https://github.com/square/okhttp) |
| **Koin** | 轻量级依赖注入框架 | [InsertKoinIO/koin](https://github.com/InsertKoinIO/koin) |
| **开源软件仓库生态** | F-Droid、IzzyOnDroid、LSPosed 模块仓库、GitHub、Codeberg、Gitee | [f-droid.org](https://f-droid.org) |

---

## 免责与合规声明

1. **零中转服务器**：LC Store 为纯客户端软件，不设立、不运营、不托管任何第三方应用安装包服务器。
2. **对应源直连**：应用内展示的软件信息、截图、评论及安装包主要直连对应应用市场或开源仓库；部分源使用镜像或第三方聚合站，具体以源配置为准。
3. **原包不注入**：客户端不会向安装包注入代码或修改其内容；增量更新会由官方基础包与补丁合成，并在源提供摘要时校验。
4. **版权归属**：所有应用、图标、商标及内容的版权均归原厂商或开发者所有。请遵守 GPL-3.0 许可证及当地法律法规，不得用于非法用途。

## 开源协议

本项目基于 [GNU General Public License v3.0 (GPL-3.0)](LICENSE) 协议开源。

第三方组件及其许可证见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。
