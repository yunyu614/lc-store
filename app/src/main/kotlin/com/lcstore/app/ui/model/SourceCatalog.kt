package com.lcstore.app.ui.model

import androidx.compose.ui.graphics.Color
import com.lcstore.app.domain.model.market.AppSource

enum class SourceGroup(val label: String) {
    OEM("大厂商店"),
    OPEN_SOURCE("开源仓库"),
    THIRD_PARTY("综合市场"),
    GAMING("游戏社区"),
    GLOBAL("国际市场"),
}

data class SourceMeta(
    val source: AppSource,
    val title: String,
    val shortTitle: String,
    val group: SourceGroup,
    val accent: Color,
    val isNewInLCStore: Boolean = false,
)

object SourceCatalog {
    val all: List<SourceMeta> = listOf(
        // 大厂商店
        SourceMeta(AppSource.XIAOMI, "小米应用商店", "小米", SourceGroup.OEM, Color(0xFFFF6900)),
        SourceMeta(AppSource.VIVO, "vivo 应用商店", "vivo", SourceGroup.OEM, Color(0xFF415FFF)),
        SourceMeta(AppSource.OPPO, "OPPO 软件商店", "OPPO", SourceGroup.OEM, Color(0xFF008A5E)),
        SourceMeta(AppSource.HUAWEI, "华为应用市场", "华为", SourceGroup.OEM, Color(0xFFCF0A2C)),
        SourceMeta(AppSource.HONOR, "荣耀应用市场", "荣耀", SourceGroup.OEM, Color(0xFF007DFF)),
        SourceMeta(AppSource.SAMSUNG, "三星应用商店", "三星", SourceGroup.OEM, Color(0xFF1428A0)),

        // 综合市场 & 历史库
        SourceMeta(AppSource.WANDOUJIA, "豌豆荚", "豌豆荚", SourceGroup.THIRD_PARTY, Color(0xFF28B446)),
        SourceMeta(AppSource.COOLAPK, "酷安", "酷安", SourceGroup.THIRD_PARTY, Color(0xFF11AB60)),
        SourceMeta(AppSource.TENCENT, "应用宝", "应用宝", SourceGroup.THIRD_PARTY, Color(0xFF1296DB)),
        SourceMeta(AppSource.APPCHINA, "应用汇", "应用汇", SourceGroup.THIRD_PARTY, Color(0xFF29B6F6)),
        SourceMeta(AppSource.X360, "360 手机助手", "360", SourceGroup.THIRD_PARTY, Color(0xFF34A853)),
        SourceMeta(AppSource.SHOUDJI, "手机乐园", "手机乐园", SourceGroup.THIRD_PARTY, Color(0xFF009688)),
        SourceMeta(AppSource.HAIS, "HAIS 归档", "HAIS", SourceGroup.THIRD_PARTY, Color(0xFF6366F1)),

        // 开源仓库 (含 LC Store 新增 Codeberg / Gitee)
        SourceMeta(AppSource.GITHUB, "GitHub Releases", "GitHub", SourceGroup.OPEN_SOURCE, Color(0xFF24292F)),
        SourceMeta(AppSource.FDROID, "F-Droid", "F-Droid", SourceGroup.OPEN_SOURCE, Color(0xFF1976D2)),
        SourceMeta(AppSource.IZZYONDROID, "IzzyOnDroid", "Izzy", SourceGroup.OPEN_SOURCE, Color(0xFF00897B)),
        SourceMeta(AppSource.FDROID_TUNA, "F-Droid 清华源", "清华源", SourceGroup.OPEN_SOURCE, Color(0xFF660874)),
        SourceMeta(AppSource.CODEBERG, "Codeberg 开源库", "Codeberg", SourceGroup.OPEN_SOURCE, Color(0xFF2185D0), isNewInLCStore = true),
        SourceMeta(AppSource.GITEE, "Gitee 发行版", "Gitee", SourceGroup.OPEN_SOURCE, Color(0xFFC71D23), isNewInLCStore = true),
        SourceMeta(AppSource.GITLAB, "GitLab Releases", "GitLab", SourceGroup.OPEN_SOURCE, Color(0xFFFC6D26)),
        SourceMeta(AppSource.LSPOSED, "LSPosed 模块库", "LSPosed", SourceGroup.OPEN_SOURCE, Color(0xFF8B5CF6)),
        SourceMeta(AppSource.FDROID_CUSTOM, "自建 F-Droid", "自建源", SourceGroup.OPEN_SOURCE, Color(0xFF0284C7)),

        // 国际市场 (含 LC Store 新增 Uptodown)
        SourceMeta(AppSource.GOOGLE, "Google Play", "Play", SourceGroup.GLOBAL, Color(0xFF34A853)),
        SourceMeta(AppSource.UPTODOWN, "Uptodown 国际", "Uptodown", SourceGroup.GLOBAL, Color(0xFF00AAD5), isNewInLCStore = true),
        SourceMeta(AppSource.APTOIDE, "Aptoide", "Aptoide", SourceGroup.GLOBAL, Color(0xFFFF6D00)),
        SourceMeta(AppSource.APKPURE, "APKPure", "APKPure", SourceGroup.GLOBAL, Color(0xFF24CD77)),

        // 游戏社区
        SourceMeta(AppSource.TAPTAP, "TapTap", "TapTap", SourceGroup.GAMING, Color(0xFF00D9C5)),
        SourceMeta(AppSource.KUAIBAO, "好游快爆", "快爆", SourceGroup.GAMING, Color(0xFFFF8C00)),
        SourceMeta(AppSource.BOX7723, "7723 游戏盒", "7723", SourceGroup.GAMING, Color(0xFFFB923C)),
        SourceMeta(AppSource.GAME4399, "4399 游戏盒", "4399", SourceGroup.GAMING, Color(0xFF22C55E)),
        SourceMeta(AppSource.HULUXIA, "葫芦侠", "葫芦侠", SourceGroup.GAMING, Color(0xFF10B981)),
        SourceMeta(AppSource.CCPLAY, "虫虫助手", "虫虫", SourceGroup.GAMING, Color(0xFFEF4444)),
        SourceMeta(AppSource.GHZS, "光环助手", "光环", SourceGroup.GAMING, Color(0xFF8B5CF6)),
    )

    private val bySource = all.associateBy { it.source }

    fun metaOf(source: AppSource): SourceMeta =
        bySource[source] ?: SourceMeta(source, source.name, source.token, SourceGroup.THIRD_PARTY, Color(0xFF3B5BFF))

    val defaultMultiSearch: Set<AppSource> = setOf(
        AppSource.XIAOMI,
        AppSource.WANDOUJIA,
        AppSource.COOLAPK,
        AppSource.FDROID,
        AppSource.GITHUB,
        AppSource.TAPTAP,
        AppSource.GOOGLE,
    )

    val todayFeedSources: List<AppSource> = listOf(
        AppSource.XIAOMI,
        AppSource.VIVO,
        AppSource.OPPO,
        AppSource.TAPTAP,
    )

    val openSourceHubSources: List<AppSource> = listOf(
        AppSource.GITHUB,
        AppSource.LSPOSED,
        AppSource.FDROID,
        AppSource.IZZYONDROID,
        AppSource.CODEBERG,
        AppSource.GITEE,
    )
}
