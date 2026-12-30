package cz.vistio.providers

import cz.vistio.domain.IntegrationStatus
import cz.vistio.domain.LiveChannel
import cz.vistio.domain.Provider
import cz.vistio.domain.ProviderId
import cz.vistio.domain.ProviderInfo

// Moduly jen odkazují na oficiální stránky živého vysílání. Stream z nich nezískávají
// a stránku neupravují: přehrávač, přihlášení, reklamy i ochrana obsahu patří stanici.
// Adresy ověřeny na webech stanic 30. 12. 2026.

class NovaProvider : Provider {
    override val info = ProviderInfo(ProviderId.NOVA, "TV Nova", IntegrationStatus.PARTIAL)
    override val allowedDomains = listOf("nova.cz", "oneplay.cz")
    override val liveChannels = listOf(
        LiveChannel("nova-nova", ProviderId.NOVA, "Nova", "https://tv.nova.cz/sledujte-zive/1-nova"),
        LiveChannel("nova-nova-cinema", ProviderId.NOVA, "Nova Cinema", "https://tv.nova.cz/sledujte-zive/2-nova-cinema"),
        LiveChannel("nova-nova-action", ProviderId.NOVA, "Nova Action", "https://tv.nova.cz/sledujte-zive/3-nova-action"),
        LiveChannel("nova-nova-fun", ProviderId.NOVA, "Nova Fun", "https://tv.nova.cz/sledujte-zive/4-nova-fun"),
        LiveChannel("nova-nova-lady", ProviderId.NOVA, "Nova Lady", "https://tv.nova.cz/sledujte-zive/29-nova-lady"),
        LiveChannel("nova-nova-krimi", ProviderId.NOVA, "Nova Krimi", "https://tv.nova.cz/sledujte-zive/5-nova-krimi"),
    )
}

class PrimaProvider : Provider {
    override val info = ProviderInfo(ProviderId.PRIMA, "Prima+", IntegrationStatus.PARTIAL)
    override val allowedDomains = listOf("iprima.cz")
    override val liveChannels = listOf(
        LiveChannel("prima-prima", ProviderId.PRIMA, "Prima", "https://www.iprima.cz/zive/prima"),
        LiveChannel("prima-zoom", ProviderId.PRIMA, "Prima ZOOM", "https://www.iprima.cz/zive/zoom"),
        LiveChannel("prima-love", ProviderId.PRIMA, "Prima LOVE", "https://www.iprima.cz/zive/love"),
        LiveChannel("prima-krimi", ProviderId.PRIMA, "Prima KRIMI", "https://www.iprima.cz/zive/krimi"),
        LiveChannel("prima-cool", ProviderId.PRIMA, "Prima COOL", "https://www.iprima.cz/zive/cool"),
        LiveChannel("prima-max", ProviderId.PRIMA, "Prima MAX", "https://www.iprima.cz/zive/max"),
        LiveChannel("prima-show", ProviderId.PRIMA, "Prima SHOW", "https://www.iprima.cz/zive/show"),
        LiveChannel("prima-star", ProviderId.PRIMA, "Prima STAR", "https://www.iprima.cz/zive/star"),
        LiveChannel("prima-sport", ProviderId.PRIMA, "Prima SPORT", "https://www.iprima.cz/zive/sport"),
        LiveChannel("prima-cnn", ProviderId.PRIMA, "CNN Prima News", "https://cnn.iprima.cz/vysilani"),
    )
}

class IPlayerProvider : Provider {
    override val info = ProviderInfo(ProviderId.CT, "ČT iVysílání", IntegrationStatus.PARTIAL)
    override val allowedDomains = listOf("ceskatelevize.cz")
    override val liveChannels = listOf(
        LiveChannel("ct-1", ProviderId.CT, "ČT1", "https://www.ceskatelevize.cz/ivysilani/zive/ct1"),
        LiveChannel("ct-all", ProviderId.CT, "Všechny kanály ČT", "https://www.ceskatelevize.cz/zive/"),
    )
}

fun allProviders(): List<Provider> = listOf(IPlayerProvider(), NovaProvider(), PrimaProvider())
