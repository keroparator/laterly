package com.keroparator.laterly.data

import java.net.URI

/** Paylaşım menüsünden gelen ham veriden çıkarılan içerik. */
data class SharedContent(
    val url: String?,
    val title: String?,
    val text: String?,
) {
    companion object {
        private val URL_REGEX = Regex("""https?://[^\s<>"'`]+""", RegexOption.IGNORE_CASE)
        private const val TRAILING = ".,;:!?)]}>'\"”’»"

        /** Takip parametreleri; aynı bağlantının iki kez kaydedilmesini de önler. */
        private val TRACKING_PARAMS = setOf(
            "fbclid", "gclid", "dclid", "msclkid", "igshid", "igsh", "si", "feature",
            "mc_cid", "mc_eid", "ref_src", "ref_url", "_hsenc", "_hsmi", "yclid", "twclid",
        )

        fun parse(text: String?, subject: String?): SharedContent? {
            val body = text?.trim().orEmpty()
            val subj = subject?.trim()?.takeIf { it.isNotEmpty() }
            val match = URL_REGEX.find(body)
            if (match == null) {
                if (body.isEmpty() && subj == null) return null
                // Bağlantısız düz metin: not olarak kaydedilir.
                return SharedContent(url = null, title = subj, text = body.ifEmpty { subj })
            }
            val rawUrl = match.value.trimEnd { it in TRAILING }
            val url = normalizeUrl(rawUrl)
            val rest = (body.removeRange(match.range))
                .trim()
                .trim { it == '-' || it == '|' || it == ':' || it.isWhitespace() }
                .takeIf { it.isNotEmpty() && it != subj }
            // Bazı uygulamalar başlığı bağlantının yanında metin olarak gönderir.
            val title = subj ?: rest?.takeIf { it.length <= 200 && '\n' !in it }
            val extra = rest?.takeIf { it != title }
            return SharedContent(url = url, title = title, text = extra)
        }

        fun normalizeUrl(raw: String): String {
            val uri = runCatching { URI(raw) }.getOrNull() ?: return raw
            val host = uri.host ?: return raw
            val query = uri.rawQuery
                ?.split('&')
                ?.filter { part ->
                    val key = part.substringBefore('=').lowercase()
                    key.isNotEmpty() && !key.startsWith("utm_") && key !in TRACKING_PARAMS
                }
                ?.joinToString("&")
                ?.takeIf { it.isNotEmpty() }
            return buildString {
                append(uri.scheme.lowercase()).append("://")
                uri.rawUserInfo?.let { append(it).append('@') }
                append(host.lowercase())
                if (uri.port != -1) append(':').append(uri.port)
                append(uri.rawPath.orEmpty())
                if (query != null) append('?').append(query)
                uri.rawFragment?.let { append('#').append(it) }
            }
        }
    }
}

object ContentTypes {
    private val VIDEO_HOSTS = listOf(
        "youtube.com", "youtu.be", "vimeo.com", "dailymotion.com", "dai.ly",
        "twitch.tv", "tiktok.com", "fb.watch", "puhutv.com", "blutv.com", "netflix.com",
    )
    private val AUDIO_HOSTS = listOf(
        "music.youtube.com", "open.spotify.com", "spotify.link", "podcasts.apple.com",
        "music.apple.com", "soundcloud.com", "deezer.com", "pca.st", "pocketcasts.com",
        "castbox.fm", "overcast.fm", "podcasts.google.com", "audible.com",
    )
    private val OTHER_HOSTS = listOf(
        "play.google.com", "apps.apple.com", "maps.app.goo.gl", "goo.gl",
        "pinterest.com", "pin.it",
    )

    fun hostOf(url: String): String? =
        runCatching { URI(url).host?.lowercase()?.removePrefix("www.")?.removePrefix("m.") }.getOrNull()

    private fun String.matchesHost(domain: String) = this == domain || endsWith(".$domain")

    /** Yalnız bağlantıya bakarak tahmin; [ogType] varsa onu da kullanır. */
    fun detect(url: String, ogType: String? = null): ItemType {
        val host = hostOf(url) ?: return ItemType.OTHER
        val path = runCatching { URI(url).path.orEmpty() }.getOrDefault("")
        // Ses, YouTube Music gibi video alanlarının altında olabilir; önce ona bak.
        if (AUDIO_HOSTS.any { host.matchesHost(it) }) return ItemType.AUDIO
        if (VIDEO_HOSTS.any { host.matchesHost(it) }) return ItemType.VIDEO
        if (host.matchesHost("instagram.com")) {
            return if (path.startsWith("/reel") || path.startsWith("/tv")) ItemType.VIDEO else ItemType.OTHER
        }
        if (host.matchesHost("facebook.com") && (path.startsWith("/watch") || "/videos/" in path)) {
            return ItemType.VIDEO
        }
        if (host.matchesHost("google.com") && path.startsWith("/maps")) return ItemType.OTHER
        if (OTHER_HOSTS.any { host.matchesHost(it) }) return ItemType.OTHER
        val og = ogType?.lowercase()
        return when {
            og == null -> ItemType.TEXT
            og.startsWith("video") -> ItemType.VIDEO
            og.startsWith("music") -> ItemType.AUDIO
            else -> ItemType.TEXT
        }
    }
}
