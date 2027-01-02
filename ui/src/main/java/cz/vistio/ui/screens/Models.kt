package cz.vistio.ui.screens

import androidx.annotation.StringRes
import cz.vistio.domain.ChannelGenre
import cz.vistio.domain.LiveChannel
import cz.vistio.domain.OnAir
import cz.vistio.domain.ProviderId
import cz.vistio.ui.R

/** Co obrazovky potřebují vědět o kanálech. */
data class Channels(
    val all: List<LiveChannel>,
    val favorites: List<String>,
    val history: List<String>,
    /** Program od právě běžícího pořadu podle id kanálu (jen kde ho máme). */
    val shows: Map<String, List<OnAir>>,
    val now: Long,
    val open: (LiveChannel, List<LiveChannel>) -> Unit,
    val toggleFavorite: (LiveChannel) -> Unit,
) {
    fun byIds(ids: List<String>): List<LiveChannel> = ids.mapNotNull { id -> all.firstOrNull { it.id == id } }

    fun current(id: String): OnAir? = shows[id]?.firstOrNull { now >= it.start && now < it.end }

    fun next(id: String): OnAir? {
        val current = current(id) ?: return null
        return shows[id]?.firstOrNull { it.start >= current.end }
    }
}

@StringRes
fun genreLabel(genre: ChannelGenre): Int = when (genre) {
    ChannelGenre.GENERAL -> R.string.genre_general
    ChannelGenre.NEWS -> R.string.genre_news
    ChannelGenre.SPORT -> R.string.genre_sport
    ChannelGenre.FILMS -> R.string.genre_films
    ChannelGenre.DOCUMENTARIES -> R.string.genre_documentaries
    ChannelGenre.ENTERTAINMENT -> R.string.genre_entertainment
    ChannelGenre.KIDS -> R.string.genre_kids
}

@StringRes
fun providerLabel(id: ProviderId): Int = when (id) {
    ProviderId.CT -> R.string.provider_ct
    ProviderId.NOVA -> R.string.provider_nova
    ProviderId.PRIMA -> R.string.provider_prima
}
