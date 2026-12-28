package net.asksakis.massdroidv2.domain.model

/**
 * One list of an artist's albums from every place that has some: the streaming catalogues first (they are the
 * fullest), then the albums the library itself holds. An album is the same album when its name, version and year
 * match, so the library copy of an album a catalogue already listed is not shown twice.
 *
 * The library list matters on its own: an artist made of local files has no catalogue at all, and the artist page
 * used to show "No albums" for it.
 */
fun mergeArtistAlbums(catalogues: List<List<Album>>, library: List<Album>): List<Album> =
    (catalogues.flatten() + library).distinctBy {
        Triple(it.name.trim().lowercase(), it.version?.trim()?.lowercase().orEmpty(), it.year)
    }
