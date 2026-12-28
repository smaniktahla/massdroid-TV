package net.asksakis.massdroidv2.domain.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchResultSourceTest {
    private val names = mapOf("ytmusic" to "YouTube Music", "spotify" to "Spotify")
    private val nameOf: (String) -> String? = { names[it] }

    @Test fun libraryUriIsInLibrary() {
        assertTrue(isInLibrary("library://artist/1726"))
        assertFalse(isInLibrary("ytmusic--xnUhbRwg://artist/UCr_iyUANcn9OX_yy9piYoLw"))
    }

    @Test fun instanceIsReadFromTheUriScheme() {
        assertEquals("ytmusic--xnUhbRwg", providerInstanceOf("ytmusic--xnUhbRwg://album/MPREb_1"))
        assertNull(providerInstanceOf("library://album/9"))
        assertNull(providerInstanceOf("nonsense"))
    }

    @Test fun streamingResultNamesItsProviderFromDomains() {
        assertEquals("YouTube Music", sourceLabel("ytmusic--x://album/1", listOf("ytmusic"), nameOf))
    }

    @Test fun fallsBackToTheInstanceWhenDomainsAreEmpty() {
        val byInstance: (String) -> String? = { if (it == "ytmusic--x") "YouTube Music" else null }
        assertEquals("YouTube Music", sourceLabel("ytmusic--x://album/1", emptyList(), byInstance))
    }

    @Test fun libraryItemHasNoSourceLabel() {
        assertNull(sourceLabel("library://album/9", listOf("filesystem_local"), nameOf))
    }

    @Test fun unknownProviderGivesNull() {
        assertNull(sourceLabel("mystery--1://album/1", listOf("mystery"), nameOf))
    }

    @Test fun providerItemKeySplitsInstanceAndId() {
        assertEquals("ytmusic--x" to "MPREb_1", providerItemKey("ytmusic--x://album/MPREb_1"))
        assertNull(providerItemKey("library://album/9"))
        assertNull(providerItemKey("ytmusic--x://album/"))
    }
}
