package com.bansify.computer.data.repository

import android.net.Uri
import android.webkit.WebResourceResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayInputStream
import java.io.File
import java.net.URI
import java.util.concurrent.TimeUnit

object AdBlockEngine {

    private val blockedHosts = setOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google.com",
        "pagead2.googlesyndication.com",
        "ads.google.com",
        "tpc.googlesyndication.com",
        "taboola.com",
        "outbrain.com",
        "popads.net",
        "popcash.net",
        "propellerads.com",
        "adnxs.com",
        "adroll.com",
        "criteo.com",
        "criteo.net",
        "rubiconproject.com",
        "pubmatic.com",
        "openx.net",
        "casalemedia.com",
        "amazon-adsystem.com",
        "moatads.com",
        "scorecardresearch.com",
        "quantserve.com",
        "adsrvr.org",
        "revcontent.com",
        "mgid.com",
        "exoclick.com",
        "juicyads.com",
        "trafficjunky.net",
        "adsterra.com",
        "adcolony.com",
        "unityads.unity3d.com",
        "smartadserver.com",
        "zedo.com",
        "bidswitch.net"
    )

    fun shouldBlockUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val host = runCatching { URI(url).host?.lowercase() }.getOrNull() ?: return false
        return blockedHosts.any { blocked ->
            host == blocked || host.endsWith(".$blocked")
        }
    }

    fun emptyBlockedResponse(): WebResourceResponse = WebResourceResponse(
        "text/plain",
        "utf-8",
        ByteArrayInputStream(ByteArray(0))
    )
}

object SafeDownloadEngine {

    private const val MAX_DOWNLOAD_BYTES = 50L * 1024L * 1024L // 50 MB safe cap

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun guessFileName(url: String, contentDisposition: String?, mimeType: String?): String {
        val fromDisp = contentDisposition
            ?.let { Regex("filename\\*?=(?:UTF-8''|\"?)([^\";\\r\\n]+)", RegexOption.IGNORE_CASE).find(it)?.groupValues?.getOrNull(1) }
            ?.let { Uri.decode(it) }
            ?.trim()
            ?.trim('"')

        val fromUrl = runCatching {
            URI(url).path?.substringAfterLast("/")?.takeIf { it.contains(".") }
        }.getOrNull()

        val rawName = (fromDisp ?: fromUrl ?: "download_${System.currentTimeMillis()}").trim()
        val sanitized = rawName
            .replace(Regex("[^a-zA-Z0-9._\\- ]"), "_")
            .replace("..", "_")
            .trim()
            .take(80)
            .ifBlank { "download_${System.currentTimeMillis()}" }

        return if (sanitized.contains(".")) sanitized else {
            val ext = when {
                mimeType?.contains("pdf") == true -> ".pdf"
                mimeType?.contains("png") == true -> ".png"
                mimeType?.contains("jpeg") == true || mimeType?.contains("jpg") == true -> ".jpg"
                mimeType?.contains("mp4") == true -> ".mp4"
                mimeType?.contains("mp3") == true -> ".mp3"
                mimeType?.contains("zip") == true -> ".zip"
                mimeType?.contains("text") == true -> ".txt"
                else -> ".bin"
            }
            sanitized + ext
        }
    }

    suspend fun downloadToFile(url: String, targetFile: File): Long = withContext(Dispatchers.IO) {
        require(WebMetadataFetcher.isSafeWebUrl(url)) { "Blocked unsafe URL scheme" }
        val host = URI(url).host.orEmpty()
        require(WebMetadataFetcher.isPublicHost(host)) { "Blocked non-public host" }

        val req = Request.Builder()
            .url(url)
            .header(
                "User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
            )
            .build()

        client.newCall(req).execute().use { resp ->
            require(resp.isSuccessful) { "HTTP ${resp.code}" }
            val body = resp.body ?: error("Empty download body")
            targetFile.parentFile?.mkdirs()
            var totalBytes = 0L
            body.byteStream().use { input ->
                targetFile.outputStream().use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        totalBytes += read
                        if (totalBytes > MAX_DOWNLOAD_BYTES) {
                            targetFile.delete()
                            error("File exceeds 50 MB download limit")
                        }
                        output.write(buffer, 0, read)
                    }
                }
            }
            totalBytes
        }
    }
}
