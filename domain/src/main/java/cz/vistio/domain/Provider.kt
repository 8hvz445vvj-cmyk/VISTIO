package cz.vistio.domain

/** Poskytovatelé obsahu, se kterými Vistio počítá. */
enum class ProviderId { NOVA, PRIMA, CT }

/** Skutečný stav integrace. Zobrazuje se uživateli v Nastavení. */
enum class IntegrationStatus {
    FULL,
    PARTIAL,
    REQUIRES_PERMISSION,
    UNSUPPORTED,
}

data class ProviderInfo(
    val id: ProviderId,
    val displayName: String,
    val status: IntegrationStatus,
)

/** Živý kanál: oficiální stránka stanice s jejím vlastním přehrávačem. */
data class LiveChannel(
    val id: String,
    val provider: ProviderId,
    val name: String,
    val pageUrl: String,
)

/** Modul jednoho poskytovatele. Katalog přibude v etapě 4. */
interface Provider {
    val info: ProviderInfo
    val liveChannels: List<LiveChannel>

    /** Domény, na kterých smí zůstat stránka otevřená ve Vistiu. */
    val allowedDomains: List<String>
}
