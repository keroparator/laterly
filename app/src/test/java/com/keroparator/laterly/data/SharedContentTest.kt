package com.keroparator.laterly.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SharedContentTest {

    @Test fun plainUrl() {
        val c = SharedContent.parse("https://example.com/a", null)!!
        assertEquals("https://example.com/a", c.url)
        assertNull(c.title)
        assertNull(c.text)
    }

    @Test fun chromeStyleSubjectBecomesTitle() {
        val c = SharedContent.parse("https://example.com/post", "Güzel yazı")!!
        assertEquals("Güzel yazı", c.title)
    }

    @Test fun titleBeforeUrlInText() {
        val c = SharedContent.parse("Harika bir video https://youtu.be/abc123?si=XYZ", null)!!
        assertEquals("https://youtu.be/abc123", c.url)
        assertEquals("Harika bir video", c.title)
    }

    @Test fun trailingPunctuationTrimmed() {
        val c = SharedContent.parse("Şuna bak: https://example.com/x).", null)!!
        assertEquals("https://example.com/x", c.url)
    }

    @Test fun trackingParamsRemovedOthersKept() {
        assertEquals(
            "https://www.youtube.com/watch?v=abc&t=30",
            SharedContent.normalizeUrl("https://www.YouTube.com/watch?v=abc&utm_source=x&t=30&feature=share"),
        )
        assertEquals("https://example.com/p", SharedContent.normalizeUrl("https://example.com/p?fbclid=123"))
    }

    @Test fun textWithoutUrlIsNote() {
        val c = SharedContent.parse("Bir alıntı\nikinci satır", null)!!
        assertNull(c.url)
        assertEquals("Bir alıntı\nikinci satır", c.text)
    }

    @Test fun emptyIsNull() {
        assertNull(SharedContent.parse("   ", null))
        assertNull(SharedContent.parse(null, null))
    }

    @Test fun typeDetection() {
        assertEquals(ItemType.VIDEO, ContentTypes.detect("https://youtu.be/abc"))
        assertEquals(ItemType.VIDEO, ContentTypes.detect("https://m.youtube.com/watch?v=abc"))
        assertEquals(ItemType.AUDIO, ContentTypes.detect("https://music.youtube.com/watch?v=abc"))
        assertEquals(ItemType.AUDIO, ContentTypes.detect("https://open.spotify.com/episode/123"))
        assertEquals(ItemType.VIDEO, ContentTypes.detect("https://www.instagram.com/reel/xyz/"))
        assertEquals(ItemType.OTHER, ContentTypes.detect("https://www.instagram.com/p/xyz/"))
        assertEquals(ItemType.TEXT, ContentTypes.detect("https://medium.com/some-post"))
        assertEquals(ItemType.VIDEO, ContentTypes.detect("https://example.com/v", "video.other"))
        assertEquals(ItemType.AUDIO, ContentTypes.detect("https://example.com/s", "music.song"))
        assertEquals(ItemType.TEXT, ContentTypes.detect("https://example.com/a", "article"))
    }
}
