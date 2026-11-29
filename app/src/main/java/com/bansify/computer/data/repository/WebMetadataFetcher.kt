package com.bansify.computer.data.repository

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URI
import java.util.concurrent.TimeUnit

data class FetchedWebAppMeta(
    val normalizedUrl: String,
    val suggestedName: String,
    val iconUrl: String,
    val host: String
)

object WebMetadataFetcher {

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val titleRegex = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val ogTitleRegex = Regex("<meta[^>]+property=[\"']og:title[\"'][^>]+content=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
    private val appNameRegex = Regex("<meta[^>]+name=[\"']application-name[\"'][^>]+content=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
    private val appleIconRegex = Regex("<link[^>]+rel=[\"'][^\"']*apple-touch-icon[^\"']*[\"'][^>]+href=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
    private val iconRegex = Regex("<link[^>]+rel=[\"'][^\"']*icon[^\"']*[\"'][^>]+href=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)

    /**
     * Normalizes user input into a safe HTTP/HTTPS URL or a Google search URL.
     * Blocks dangerous schemes such as javascript:, file:, content:, data:, intent:.
     */
    fun normalizeBrowserInput(rawInput: String): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return ""

        val lower = trimmed.lowercase()
        val blockedSchemes = listOf("javascript:", "file:", "content:", "data:", "intent:", "vbscript:")
        if (blockedSchemes.any { lower.startsWith(it) }) {
            return "https://www.google.com/search?q=${Uri.encode(trimmed)}"
        }

        if (lower.startsWith("https://") || lower.startsWith("http://")) {
            return trimmed
        }

        val looksLikeHost = !trimmed.contains(" ") && trimmed.contains(".") && trimmed.length >= 4
        return if (looksLikeHost) {
            "https://$trimmed"
        } else {
            "https://www.google.com/search?q=${Uri.encode(trimmed)}"
        }
    }

    fun isSafeWebUrl(url: String): Boolean {
        return try {
            val uri = URI(url)
            val scheme = uri.scheme?.lowercase()
            (scheme == "https" || scheme == "http") && !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    fun isPublicHost(host: String): Boolean {
        val lower = host.lowercase()
        if (lower == "localhost" || lower == "127.0.0.1" || lower == "::1" || lower == "0.0.0.0") return false
        if (lower.startsWith("10.") || lower.startsWith("192.168.") || lower.startsWith("169.254.")) return false
        if (lower.startsWith("172.")) {
            val second = lower.split(".").getOrNull(1)?.toIntOrNull()
            if (second != null && second in 16..31) return false
        }
        return true
    }

    fun buildGoogleFaviconUrl(host: String): String {
        return "https://www.google.com/s2/favicons?domain=${Uri.encode(host)}&sz=128"
    }

    fun extractHost(url: String): String {
        return try {
            URI(url).host?.removePrefix("www.") ?: url
        } catch (_: Exception) {
            url
        }
    }

    fun friendlyNameFromHost(host: String): String {
        val clean = host.removePrefix("www.").substringBefore(".")
        return clean.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            .ifBlank { "Web App" }
    }

    /**
     * Fetches page HTML head safely to auto-detect app name and best icon URL,
     * falling back gracefully to high-res Google Favicon & domain name.
     */
    suspend fun fetchMetadata(rawUrl: String, fallbackTitle: String? = null): FetchedWebAppMeta =
        withContext(Dispatchers.IO) {
            val trimmed = rawUrl.trim()
            val normalized = when {
                trimmed.startsWith("https://", ignoreCase = true) ||
                    trimmed.startsWith("http://", ignoreCase = true) -> trimmed
                else -> "https://$trimmed"
            }

            if (!isSafeWebUrl(normalized)) {
                return@withContext FetchedWebAppMeta(
                    normalizedUrl = "https://www.google.com",
                    suggestedName = fallbackTitle?.takeIf { it.isNotBlank() } ?: "Web App",
                    iconUrl = buildGoogleFaviconUrl("google.com"),
                    host = "google.com"
                )
            }

            val uri = URI(normalized)
            val host = uri.host ?: "web.app"
            val defaultIcon = buildGoogleFaviconUrl(host)
            val defaultName = fallbackTitle?.trim()?.takeIf { it.isNotBlank() && it != "New Tab" }
                ?: friendlyNameFromHost(host)

            if (!isPublicHost(host)) {
                return@withContext FetchedWebAppMeta(
                    normalizedUrl = normalized,
                    suggestedName = defaultName,
                    iconUrl = defaultIcon,
                    host = host
                )
            }

            try {
                val req = Request.Builder()
                    .url(normalized)
                    .header(
                        "User-Agent",
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
                    )
                    .build()

                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        return@withContext FetchedWebAppMeta(normalized, defaultName, defaultIcon, host)
                    }
                    // Read at most 64 KB to inspect <head> safely
                    val stream = resp.body?.byteStream()
                    val buffer = ByteArray(65536)
                    val readCount = stream?.read(buffer) ?: 0
                    val html = if (readCount > 0) String(buffer, 0, readCount, Charsets.UTF_8) else ""

                    val appName = appNameRegex.find(html)?.groupValues?.getOrNull(1)
                        ?: ogTitleRegex.find(html)?.groupValues?.getOrNull(1)
                        ?: titleRegex.find(html)?.groupValues?.getOrNull(1)

                    val cleanTitle = appName
                        ?.replace(Regex("\\s+"), " ")
                        ?.replace("&amp;", "&")
                        ?.replace("&#39;", "'")
                        ?.replace("&quot;", "\"")
                        ?.trim()
                        ?.substringBefore(" - ")
                        ?.substringBefore(" | ")
                        ?.take(36)
                        ?.takeIf { it.isNotBlank() }
                        ?: defaultName

                    val rawHref = appleIconRegex.find(html)?.groupValues?.getOrNull(1)
                        ?: iconRegex.find(html)?.groupValues?.getOrNull(1)

                    val resolvedIcon = if (!rawHref.isNullOrBlank()) {
                        resolveSafeIconUrl(uri, rawHref) ?: defaultIcon
                    } else {
                        defaultIcon
                    }

                    FetchedWebAppMeta(
                        normalizedUrl = normalized,
                        suggestedName = cleanTitle,
                        iconUrl = resolvedIcon,
                        host = host
                    )
                }
            } catch (_: Exception) {
                FetchedWebAppMeta(
                    normalizedUrl = normalized,
                    suggestedName = defaultName,
                    iconUrl = defaultIcon,
                    host = host
                )
            }
        }

    private fun resolveSafeIconUrl(baseUri: URI, rawHref: String): String? {
        return try {
            val resolved = baseUri.resolve(rawHref.trim()).toString()
            if (isSafeWebUrl(resolved)) resolved else null
        } catch (_: Exception) {
            null
        }
    }
}
