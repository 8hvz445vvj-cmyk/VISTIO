package cz.vistio.data

import cz.vistio.domain.ContentRow
import cz.vistio.domain.LiveChannel
import cz.vistio.domain.Provider
import cz.vistio.domain.ProviderId
import cz.vistio.domain.ProviderInfo
import cz.vistio.domain.visibleRows

class ContentRepository(private val providers: List<Provider>) {
    fun providerInfos(): List<ProviderInfo> = providers.map { it.info }

    fun liveChannels(): List<LiveChannel> = providers.flatMap { it.liveChannels }

    fun allowedDomains(id: ProviderId): List<String> = providers.first { it.info.id == id }.allowedDomains

    /** Zdroj katalogu přibude v etapě 4. Do té doby nejsou žádné řady. */
    fun homeRows(): List<ContentRow> = visibleRows(emptyList())
}
