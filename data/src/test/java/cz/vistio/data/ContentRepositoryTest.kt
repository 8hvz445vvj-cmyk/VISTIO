package cz.vistio.data

import cz.vistio.domain.IntegrationStatus
import cz.vistio.domain.LiveChannel
import cz.vistio.domain.Provider
import cz.vistio.domain.ProviderId
import cz.vistio.domain.ProviderInfo
import cz.vistio.domain.isAllowedPage
import cz.vistio.providers.allProviders
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentRepositoryTest {
    private val fake = object : Provider {
        override val info = ProviderInfo(ProviderId.CT, "ČT", IntegrationStatus.PARTIAL)
        override val liveChannels = emptyList<LiveChannel>()
        override val allowedDomains = emptyList<String>()
    }

    @Test
    fun exposesProviderInfo() {
        assertEquals(listOf(fake.info), ContentRepository(listOf(fake)).providerInfos())
    }

    @Test
    fun everyLiveChannelStaysOnItsProvidersDomains() {
        val repository = ContentRepository(allProviders())
        val channels = repository.liveChannels()
        assertEquals(channels.size, channels.map { it.id }.distinct().size)
        channels.forEach {
            assertTrue(it.pageUrl, isAllowedPage(it.pageUrl, repository.allowedDomains(it.provider)))
        }
    }

    @Test
    fun noInventedContent() {
        assertTrue(ContentRepository(listOf(fake)).homeRows().isEmpty())
    }
}
