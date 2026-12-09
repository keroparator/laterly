package com.keroparator.laterly.data

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.io.IOException
import java.util.Locale

data class LinkPreview(
    val title: String?,
    val siteName: String?,
    val imageUrl: String?,
    val ogType: String?,
    /** Yönlendirmeden sonraki adres (kısaltılmış bağlantılarda tür tahmini için). */
    val finalUrl: String,
)

/**
 * Bağlantının başlığını, görselini ve site adını çeker.
 * Bilinen platformlarda oEmbed (YouTube izin sayfasına takılmamak için), diğerlerinde Open Graph.
 * Ağ hatasında [IOException] fırlatır; içerik yoksa alanlar null döner.
 */
class LinkPreviewFetcher(private val client: OkHttpClient) {

    fun fetch(url: String): LinkPreview {
        oEmbedEndpoint(url)?.let { endpoint ->
            runCatching { fetchOEmbed(url, endpoint) }.getOrNull()?.let { return it }
        }
        return fetchHtml(url)
    }

    private fun oEmbedEndpoint(url: String): String? {
        val host = ContentTypes.hostOf(url) ?: return null
        return when {
            host == "youtu.be" || host.endsWith("youtube.com") -> "https://www.youtube.com/oembed?format=json&url="
            host == "vimeo.com" -> "https://vimeo.com/api/oembed.json?url="
            host == "open.spotify.com" -> "https://open.spotify.com/oembed?url="
            host == "soundcloud.com" -> "https://soundcloud.com/oembed?format=json&url="
            else -> null
        }
    }

    private fun fetchOEmbed(url: String, endpoint: String): LinkPreview? {
        val requestUrl = (endpoint + java.net.URLEncoder.encode(url, "UTF-8")).toHttpUrlOrNull() ?: return null
        client.newCall(request(requestUrl.toString())).execute().use { res ->
            if (!res.isSuccessful) return null
            val json = JSONObject(res.body?.string() ?: return null)
            val title = json.optString("title").cleaned() ?: return null
            return LinkPreview(
                title = title,
                siteName = json.optString("provider_name").cleaned(),
                imageUrl = json.optString("thumbnail_url").cleaned(),
                ogType = json.optString("type").cleaned()?.let { if (it == "rich") null else it },
                finalUrl = url,
            )
        }
    }

    private fun fetchHtml(url: String): LinkPreview {
        client.newCall(request(url)).execute().use { res ->
            if (!res.isSuccessful) {
                // 408/429/5xx geçici: tekrar dene. Diğer 4xx (paywall, engel) kalıcı.
                val temporary = res.code == 408 || res.code == 429 || res.code >= 500
                if (temporary) throw IOException("HTTP ${res.code}")
                throw IllegalStateException("HTTP ${res.code}")
            }
            val finalUrl = res.request.url.toString()
            val body = res.body ?: throw IOException("Boş yanıt")
            val contentType = body.contentType()
            if (contentType != null && contentType.subtype != "html" && contentType.subtype != "xhtml+xml") {
                // PDF, görsel vb.: yalnız dosya adını başlık yap.
                val name = res.request.url.pathSegments.lastOrNull { it.isNotBlank() }
                return LinkPreview(name, ContentTypes.hostOf(finalUrl), null, null, finalUrl)
            }
            // Yalnız ilk 1 MB; meta etiketleri <head> içinde.
            val bytes = body.source().let { src ->
                src.request(MAX_BYTES)
                src.buffer.snapshot().let { snap ->
                    if (snap.size > MAX_BYTES) snap.substring(0, MAX_BYTES.toInt()) else snap
                }.toByteArray()
            }
            val doc = Jsoup.parse(bytes.inputStream(), contentType?.charset()?.name(), finalUrl)
            return LinkPreview(
                title = doc.meta("og:title") ?: doc.meta("twitter:title") ?: doc.title().cleaned(),
                siteName = doc.meta("og:site_name") ?: doc.meta("application-name"),
                imageUrl = doc.metaUrl("og:image:secure_url") ?: doc.metaUrl("og:image")
                    ?: doc.metaUrl("twitter:image") ?: doc.metaUrl("twitter:image:src"),
                ogType = doc.meta("og:type"),
                finalUrl = finalUrl,
            )
        }
    }

    private fun request(url: String) = Request.Builder()
        .url(url)
        .header("User-Agent", USER_AGENT)
        .header("Accept", "text/html,application/xhtml+xml,application/json;q=0.9,*/*;q=0.8")
        .header("Accept-Language", "${Locale.getDefault().toLanguageTag()},en;q=0.8")
        .build()

    private fun Document.meta(name: String): String? =
        (selectFirst("meta[property=$name]") ?: selectFirst("meta[name=$name]"))
            ?.attr("content").cleaned()

    private fun Document.metaUrl(name: String): String? =
        (selectFirst("meta[property=$name]") ?: selectFirst("meta[name=$name]"))
            ?.absUrl("content").cleaned()
            ?.takeIf { it.startsWith("http") }

    companion object {
        private const val MAX_BYTES = 1_048_576L
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

        private fun String?.cleaned(): String? =
            this?.replace(Regex("\\s+"), " ")?.trim()?.takeIf { it.isNotEmpty() }
    }
}
