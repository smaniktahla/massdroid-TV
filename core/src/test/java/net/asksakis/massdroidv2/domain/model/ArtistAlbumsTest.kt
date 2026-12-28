package net.asksakis.massdroidv2.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ArtistAlbumsTest {
    private fun album(name: String, provider: String = "library", version: String? = null, year: Int? = null) =
        Album(itemId = "$provider-$name", provider = provider, name = name, uri = "$provider://$name", version = version, year = year)

    @Test fun anArtistMadeOfLocalFilesShowsItsLibraryAlbums() {
        val library = listOf(album("Mellon Collie"), album("Siamese Dream"))
        assertThat(mergeArtistAlbums(emptyList(), library).map { it.name }).containsExactly("Mellon Collie", "Siamese Dream").inOrder()
    }

    @Test fun aCatalogueAndTheLibraryAreMergedWithoutRepeats() {
        val catalogue = listOf(album("Mellon Collie", "ytmusic"), album("Gish", "ytmusic"))
        val library = listOf(album("MELLON COLLIE"), album("Adore"))
        val merged = mergeArtistAlbums(listOf(catalogue), library)
        assertThat(merged.map { it.name }).containsExactly("Mellon Collie", "Gish", "Adore").inOrder()
        assertThat(merged.first().provider).isEqualTo("ytmusic")      // the catalogue copy wins
    }

    @Test fun differentEditionsAreKeptApart() {
        val list = listOf(album("Greatest Hits", year = 2001), album("Greatest Hits", year = 2010), album("Greatest Hits", version = "Deluxe", year = 2001))
        assertThat(mergeArtistAlbums(emptyList(), list)).hasSize(3)
    }

    @Test fun nothingAnywhereIsAnEmptyList() {
        assertThat(mergeArtistAlbums(listOf(emptyList()), emptyList())).isEmpty()
    }
}
