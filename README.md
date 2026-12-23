# LC Store

**LC Store** 是一款全新独立打造的现代化 Android 多源聚合应用商店，采用原生 **Jetpack Compose + Material 3** 与原创的 **Editorial Bento 画报风** 设计语言，聚合 **32 个**国内外主流应用市场与开源软件仓库。

## 核心亮点

- **全新原创 Editorial Bento UI**：摒弃传统千篇一律的列表商店布局，采用杂志画报风首页焦点、2×2 Bento 快捷矩阵、悬浮玻璃态胶囊导航栏、暖灰/深邃暗夜/AMOLED 纯黑主题与精致微动效。
- **32 源并行聚合检索**：支持同时勾选多个应用市场并行搜索，按包名智能去重合并，支持行内展开**多源版本与体积对比**，并支持广告净化过滤。
- **独立「开源工坊」专区**：将 GitHub Releases、F-Droid、IzzyOnDroid、**Codeberg（新增）**、**Gitee 发行版（新增）**与 LSPosed 模块库整合到独立的一级入口，一站式发现与下载开源 Android 应用。
- **国际与历史版本覆盖**：集成 Google Play、**Uptodown（新增）**、Aptoide、APKPure，以及豌豆荚 / 应用汇 / F-Droid / HAIS 历史版本回溯下载。
- **全能下载与安装引擎**：
  - 支持多线程分片下载与本地差分增量合成（HDiffPatch / VCDIFF）
  - 支持系统标准安装、Shizuku 免 Root 静默安装、Dhizuku、Root 静默安装与第三方安装器交接
  - 聚合多源检查本机应用更新，支持一键批量升级
- **纯客户端零中转**：不设任何中转服务器，所有应用信息与安装包均直连官方源或开源仓库。

## 架构概览

```text
app (Jetpack Compose Editorial UI + Android Services)
 ├── data   (32 个应用源协议适配器 + 下载/增量合成/安装引擎 + DataStore)
 └── domain (纯 Kotlin 领域模型与仓储契约)
```

## 构建方式

```bash
# 构建 Debug APK
./gradlew :app:assembleDebug

# 构建 Release APK
./gradlew :app:assembleRelease
```

## 开源致谢

- 协议与底层能力参考自 [BeiChen-CN/Trove](https://github.com/BeiChen-CN/Trove)
- Google Play 协议客户端使用 [AuroraOSS/gplayapi](https://gitlab.com/AuroraOSS/gplayapi)（GPL-3.0-or-later）
- 静默安装能力基于 [Shizuku](https://github.com/RikkaApps/Shizuku)、[Dhizuku](https://github.com/iamr0s/Dhizuku) 与 [HiddenApiBypass](https://github.com/LSPosed/AndroidHiddenApiBypass)
