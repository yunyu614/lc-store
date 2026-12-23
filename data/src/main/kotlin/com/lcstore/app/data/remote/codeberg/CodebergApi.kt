package com.lcstore.app.data.remote.codeberg

import com.lcstore.app.domain.exception.MarketException
import com.lcstore.app.domain.model.download.DownloadMeta
import com.lcstore.app.domain.model.download.DownloadPart
import com.lcstore.app.domain.model.market.AppDetail
import com.lcstore.app.domain.model.market.AppSource
import com.lcstore.app.domain.model.market.MarketAppInfo
import com.lcstore.app.domain.model.market.SearchPage
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.encodeURLParameter
import io.ktor.http.isSuccess
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

private const val PageSize = 15
private const val CacheCapacity = 256
private const val UserAgent = "LCStore/1.0 (Android; Codeberg Client)"

/**
 * Codeberg (Forgejo/Gitea API v1) 开源发行版数据源。
 * 支持搜索 Android 开源仓库、抓取最新正式 Release 中的 APK 附件并直连下载。
 */
internal class CodebergApi(private val client: HttpClient) {
    private val json = Json { ignoreUnknownKeys = true }
    private val cacheMutex = Mutex()
    private val cache = linkedMapOf<Long, CachedEntry>()

    private data class CachedEntry(
        val app: MarketAppInfo,
        val fullName: String,
        val description: String,
        val releaseNotes: String,
        val apkUrl: String,
        val apkSize: Long,
        val htmlUrl: String,
    )

    suspend fun search(keyword: String, page: Int): SearchPage {
        val query = keyword.trim()
        if (query.isBlank()) return SearchPage(emptyList(), hasMore = false)
        val pageNum = page + 1
        val url = "https://codeberg.org/api/v1/repos/search?q=${query.encodeURLParameter()}&sort=stars&order=desc&limit=$PageSize&page=$pageNum"
        val response = client.get(url) { header(HttpHeaders.UserAgent, UserAgent) }
        if (!response.status.isSuccess()) {
            throw MarketException("Codeberg 搜索失败：HTTP ${response.status.value}")
        }
        val root = runCatching { json.parseToJsonElement(response.bodyAsText()) as? JsonObject }.getOrNull()
            ?: throw MarketException("Codeberg 搜索响应解析失败")
        val data = root["data"] as? JsonArray ?: return SearchPage(emptyList(), hasMore = false)
        val repos = data.mapNotNull { it as? JsonObject }

        val entries = coroutineScope {
            repos.map { repo ->
                async { runCatching { resolveRepoEntry(repo) }.getOrNull() }
            }.awaitAll().filterNotNull()
        }
        remember(entries)
        return SearchPage(entries.map { it.app }, hasMore = repos.size >= PageSize)
    }

    suspend fun trendingAndroid(page: Int = 0): SearchPage {
        val pageNum = page + 1
        val url = "https://codeberg.org/api/v1/repos/search?q=android&topic=true&sort=stars&order=desc&limit=$PageSize&page=$pageNum"
        val response = client.get(url) { header(HttpHeaders.UserAgent, UserAgent) }
        if (!response.status.isSuccess()) return SearchPage(emptyList(), hasMore = false)
        val root = runCatching { json.parseToJsonElement(response.bodyAsText()) as? JsonObject }.getOrNull()
            ?: return SearchPage(emptyList(), hasMore = false)
        val data = root["data"] as? JsonArray ?: return SearchPage(emptyList(), hasMore = false)
        val repos = data.mapNotNull { it as? JsonObject }
        val entries = coroutineScope {
            repos.map { repo ->
                async { runCatching { resolveRepoEntry(repo) }.getOrNull() }
            }.awaitAll().filterNotNull()
        }
        remember(entries)
        return SearchPage(entries.map { it.app }, hasMore = repos.size >= PageSize)
    }

    private suspend fun resolveRepoEntry(repo: JsonObject): CachedEntry? {
        val fullName = repo.str("full_name") ?: return null
        val name = repo.str("name") ?: fullName.substringAfter('/')
        val owner = (repo["owner"] as? JsonObject)?.str("login") ?: fullName.substringBefore('/')
        val avatar = (repo["owner"] as? JsonObject)?.str("avatar_url").orEmpty()
        val description = repo.str("description").orEmpty()
        val stars = repo.int("stars_count") ?: 0
        val htmlUrl = repo.str("html_url").orEmpty()
        val hasReleases = repo.bool("has_releases") ?: true
        if (!hasReleases) return null

        val releaseResp = client.get("https://codeberg.org/api/v1/repos/$fullName/releases?draft=false&pre-release=false&limit=3") {
            header(HttpHeaders.UserAgent, UserAgent)
        }
        if (!releaseResp.status.isSuccess()) return null
        val releases = runCatching { json.parseToJsonElement(releaseResp.bodyAsText()) as? JsonArray }.getOrNull()
            ?: return null

        for (relElem in releases) {
            val rel = relElem as? JsonObject ?: continue
            val assets = rel["assets"] as? JsonArray ?: continue
            val apkAsset = pickBestApk(assets) ?: continue
            val apkUrl = apkAsset.str("browser_download_url") ?: continue
            val apkSize = apkAsset.long("size") ?: 0L
            val tag = rel.str("tag_name").orEmpty().removePrefix("v")
            val body = rel.str("body").orEmpty()
            val id = stableId(fullName)
            val app = MarketAppInfo(
                appId = id,
                packageName = "codeberg.$fullName".lowercase().replace('/', '.').replace('-', '_'),
                displayName = name,
                publisherName = owner,
                icon = avatar,
                versionName = tag.ifBlank { "latest" },
                versionCode = parseVersionCode(tag),
                apkSize = apkSize,
                ratingScore = 0.0,
                category = "Codeberg · ★$stars",
                downloadCount = stars.toLong(),
                changeLog = body.ifBlank { description },
                source = AppSource.CODEBERG,
            )
            return CachedEntry(
                app = app,
                fullName = fullName,
                description = description,
                releaseNotes = body,
                apkUrl = apkUrl,
                apkSize = apkSize,
                htmlUrl = htmlUrl,
            )
        }
        return null
    }

    suspend fun detail(appId: Long, packageName: String): AppDetail {
        val entry = readCache(appId)
            ?: throw MarketException("未找到 Codeberg 应用详情，请从搜索列表重新进入")
        return AppDetail(
            app = entry.app,
            brief = entry.description.ifBlank { "Codeberg 开源仓库：${entry.fullName}" },
            introduction = buildString {
                if (entry.description.isNotBlank()) appendLine(entry.description)
                appendLine()
                appendLine("开源仓库：${entry.htmlUrl}")
            }.trim(),
            changeLog = entry.releaseNotes.ifBlank { entry.description },
            category = entry.app.category,
            ageClassification = "开源软件",
            downloadCount = entry.app.downloadCount,
            registrationNum = "",
            privacyUrl = entry.htmlUrl,
            screenshots = emptyList(),
            comments = emptyList(),
            sameDeveloperApps = emptyList(),
        )
    }

    suspend fun downloadMeta(app: MarketAppInfo): DownloadMeta {
        val entry = readCache(app.appId)
            ?: throw MarketException("Codeberg 下载链接已失效，请重新搜索")
        return DownloadMeta(
            appId = entry.app.appId,
            packageName = entry.app.packageName,
            displayName = entry.app.displayName,
            versionName = entry.app.versionName,
            versionCode = entry.app.versionCode,
            url = entry.apkUrl,
            size = entry.apkSize,
            parts = listOf(
                DownloadPart(
                    name = "base.apk",
                    type = "base",
                    url = entry.apkUrl,
                    size = entry.apkSize,
                    hash = "",
                ),
            ),
            installedBaseApkPath = app.installedBaseApkPath,
            icon = entry.app.icon,
            changeLog = entry.releaseNotes,
            source = AppSource.CODEBERG,
        )
    }

    private fun pickBestApk(assets: JsonArray): JsonObject? {
        val apks = assets.mapNotNull { it as? JsonObject }
            .filter { it.str("name")?.endsWith(".apk", ignoreCase = true) == true }
        if (apks.isEmpty()) return null
        return apks.firstOrNull {
            val n = it.str("name").orEmpty().lowercase()
            "arm64" in n || "universal" in n
        } ?: apks.first()
    }

    private suspend fun readCache(appId: Long): CachedEntry? = cacheMutex.withLock {
        val e = cache.remove(appId) ?: return@withLock null
        cache[appId] = e
        e
    }

    private suspend fun remember(entries: List<CachedEntry>) = cacheMutex.withLock {
        for (e in entries) {
            cache.remove(e.app.appId)
            cache[e.app.appId] = e
        }
        while (cache.size > CacheCapacity) {
            cache.remove(cache.keys.first())
        }
    }

    private fun stableId(key: String): Long {
        var h = 1125899906842597L
        for (c in key) h = 31L * h + c.code
        return (h and Long.MAX_VALUE).coerceAtLeast(1L)
    }

    private fun parseVersionCode(tag: String): Long {
        val nums = Regex("\\d+").findAll(tag).mapNotNull { it.value.toLongOrNull() }.take(3).toList()
        if (nums.isEmpty()) return 1L
        return nums.fold(0L) { acc, n -> acc * 1000L + n.coerceAtMost(999L) }.coerceAtLeast(1L)
    }

    private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
    private fun JsonObject.int(key: String): Int? = (this[key] as? JsonPrimitive)?.intOrNull
    private fun JsonObject.long(key: String): Long? = (this[key] as? JsonPrimitive)?.longOrNull
    private fun JsonObject.bool(key: String): Boolean? = (this[key] as? JsonPrimitive)?.booleanOrNull
}
