package com.lcstore.app.data.remote.uptodown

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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val CacheCapacity = 256
private const val UserAgent =
    "Mozilla/5.0 (Linux; Android 15; Pixel 9 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

/**
 * Uptodown 国际应用市场数据源。
 * 通过公开网页目录检索应用、解析详情与官方下载页，补充海外主流应用覆盖。
 */
internal class UptodownApi(private val client: HttpClient) {
    private val cacheMutex = Mutex()
    private val cache = linkedMapOf<Long, CachedEntry>()

    private data class CachedEntry(
        val app: MarketAppInfo,
        val detailUrl: String,
        val summary: String,
    )

    suspend fun search(keyword: String, page: Int): SearchPage {
        val query = keyword.trim()
        if (query.isBlank() || page > 0) return SearchPage(emptyList(), hasMore = false)
        val url = "https://en.uptodown.com/android/search/${query.encodeURLParameter()}"
        val response = client.get(url) {
            header(HttpHeaders.UserAgent, UserAgent)
            header(HttpHeaders.AcceptLanguage, "en-US,en;q=0.9")
        }
        if (!response.status.isSuccess()) {
            throw MarketException("Uptodown 搜索失败：HTTP ${response.status.value}")
        }
        val html = response.bodyAsText()
        val entries = parseSearchCards(html)
        remember(entries)
        return SearchPage(entries.map { it.app }, hasMore = false)
    }

    suspend fun detail(appId: Long, packageName: String): AppDetail {
        val cached = readCache(appId)
            ?: throw MarketException("未找到 Uptodown 应用详情")
        val response = runCatching {
            client.get(cached.detailUrl) {
                header(HttpHeaders.UserAgent, UserAgent)
                header(HttpHeaders.AcceptLanguage, "en-US,en;q=0.9")
            }
        }.getOrNull()
        val html = if (response?.status?.isSuccess() == true) response.bodyAsText() else ""
        val pkg = Regex("""Package Name</th>\s*<td[^>]*>([^<]+)</td>""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: cached.app.packageName
        val version = Regex("""class="version"[^>]*>([^<]+)<""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: cached.app.versionName
        val desc = Regex("""<div class="text-description"[^>]*>([\s\S]*?)</div>""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)
            ?.replace(Regex("<[^>]+>"), "\n")
            ?.replace(Regex("\n{3,}"), "\n\n")
            ?.trim()
            .orEmpty()
            .ifBlank { cached.summary }

        val updatedApp = cached.app.copy(
            packageName = pkg,
            versionName = version,
        )
        remember(listOf(cached.copy(app = updatedApp, summary = desc)))

        return AppDetail(
            app = updatedApp,
            brief = cached.summary,
            introduction = desc,
            changeLog = "",
            category = "Uptodown",
            ageClassification = "",
            downloadCount = 0L,
            registrationNum = "",
            privacyUrl = cached.detailUrl,
            screenshots = emptyList(),
            comments = emptyList(),
            sameDeveloperApps = emptyList(),
        )
    }

    suspend fun downloadMeta(app: MarketAppInfo): DownloadMeta {
        val cached = readCache(app.appId)
            ?: throw MarketException("Uptodown 下载信息已过期，请重新搜索")
        val dlPageUrl = cached.detailUrl.trimEnd('/') + "/download"
        val response = client.get(dlPageUrl) {
            header(HttpHeaders.UserAgent, UserAgent)
            header(HttpHeaders.AcceptLanguage, "en-US,en;q=0.9")
        }
        if (!response.status.isSuccess()) {
            throw MarketException("Uptodown 下载页请求失败：HTTP ${response.status.value}")
        }
        val html = response.bodyAsText()
        val dataUrl = Regex("""data-url="([^"]+)"""").find(html)?.groupValues?.getOrNull(1)
            ?: throw MarketException("Uptodown 当前需要浏览器验证，请点击在官网打开")
        val finalUrl = if (dataUrl.startsWith("http")) dataUrl else "https://dw.uptodown.com/dwn/$dataUrl"
        return DownloadMeta(
            appId = cached.app.appId,
            packageName = cached.app.packageName,
            displayName = cached.app.displayName,
            versionName = cached.app.versionName,
            versionCode = cached.app.versionCode,
            url = finalUrl,
            size = cached.app.apkSize,
            parts = listOf(
                DownloadPart(
                    name = "base.apk",
                    type = "base",
                    url = finalUrl,
                    size = cached.app.apkSize,
                    hash = "",
                ),
            ),
            installedBaseApkPath = app.installedBaseApkPath,
            icon = cached.app.icon,
            changeLog = cached.summary,
            source = AppSource.UPTODOWN,
        )
    }

    private fun parseSearchCards(html: String): List<CachedEntry> {
        val cardRegex = Regex(
            """<div class="item"[^>]*>([\s\S]*?)</div>\s*</div>""",
            RegexOption.IGNORE_CASE,
        )
        val linkRegex = Regex("""href="(https://[^"]+\.en\.uptodown\.com/android)"[^>]*>([^<]+)<""")
        val imgRegex = Regex("""(?:data-src|src)="(https://img\.utdstc\.com/icon/[^"]+)"""")
        val descRegex = Regex("""<div class="description"[^>]*>([^<]+)</div>""")

        val results = mutableListOf<CachedEntry>()
        val seen = hashSetOf<String>()
        for (match in cardRegex.findAll(html)) {
            val block = match.groupValues[1]
            val linkMatch = linkRegex.find(block) ?: continue
            val detailUrl = linkMatch.groupValues[1].trim()
            if (!seen.add(detailUrl)) continue
            val title = decodeHtml(linkMatch.groupValues[2].trim())
            if (title.isBlank()) continue
            val icon = imgRegex.find(block)?.groupValues?.getOrNull(1).orEmpty()
            val summary = decodeHtml(descRegex.find(block)?.groupValues?.getOrNull(1).orEmpty().trim())
            val slug = detailUrl.substringAfter("://").substringBefore(".en.uptodown.com")
            val app = MarketAppInfo(
                appId = stableId(detailUrl),
                packageName = "uptodown.$slug",
                displayName = title,
                publisherName = "Uptodown",
                icon = icon,
                versionName = "Latest",
                versionCode = 1L,
                apkSize = 0L,
                ratingScore = 0.0,
                category = "Uptodown",
                downloadCount = 0L,
                changeLog = summary,
                source = AppSource.UPTODOWN,
            )
            results += CachedEntry(app = app, detailUrl = detailUrl, summary = summary)
            if (results.size >= 24) break
        }
        return results
    }

    private fun decodeHtml(text: String): String = text
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")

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
}
