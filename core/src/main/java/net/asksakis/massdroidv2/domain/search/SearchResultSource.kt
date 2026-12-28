package net.asksakis.massdroidv2.domain.search

/**
 * Where a search result comes from, and whether the user already owns it.
 *
 * A search over "everything" returns the same artist twice when it is both in the library and on a
 * streaming service. Library items carry a `library://` uri; a streaming-only result carries the
 * provider instance's own uri (`ytmusic--abc123://album/...`).
 */
fun isInLibrary(uri: String): Boolean = uri.startsWith("library://")

/** The provider instance in a uri (`ytmusic--abc123`), or null for a library item or an odd uri. */
fun providerInstanceOf(uri: String): String? {
    val scheme = uri.substringBefore("://", missingDelimiterValue = "")
    return scheme.takeIf { it.isNotEmpty() && it != "library" }
}

/**
 * The name to show for a result's source, such as "YouTube Music", or null when the result is a
 * library item (it has no single source) or the provider is unknown.
 *
 * [nameOf] maps a provider domain or instance id to the server's display name.
 */
fun sourceLabel(uri: String, providerDomains: List<String>, nameOf: (String) -> String?): String? {
    if (isInLibrary(uri)) return null
    val candidates = providerDomains + listOfNotNull(providerInstanceOf(uri))
    return candidates.firstNotNullOfOrNull(nameOf)
}

/**
 * The provider instance and the item id inside a provider uri
 * (`ytmusic--abc://album/MPREb_1` gives `ytmusic--abc` and `MPREb_1`), or null for a library uri.
 * A library item lists the provider items it was made from, so this is how to ask "is it in yet".
 */
fun providerItemKey(uri: String): Pair<String, String>? {
    val instance = providerInstanceOf(uri) ?: return null
    val id = uri.substringAfter("://").substringAfter('/', "")
    return if (id.isEmpty()) null else instance to id
}
