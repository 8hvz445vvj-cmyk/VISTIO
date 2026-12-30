package cz.vistio.data

import cz.vistio.domain.isAllowedPage
import cz.vistio.providers.allProviders
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentRepositoryTest {
    private val repository = ContentRepository(allProviders())

    @Test
    fun everyPageStaysOnItsProvidersDomains() {
        val channels = repository.channels
        assertEquals(channels.size, channels.map { it.id }.distinct().size)
        channels.forEach {
            assertTrue(it.pageUrl, isAllowedPage(it.pageUrl, repository.allowedDomains(it.provider)))
        }
        repository.providerInfos().forEach { info ->
            repository.programmeUrl(info.id)?.let {
                assertTrue(it, isAllowedPage(it, repository.allowedDomains(info.id)))
            }
        }
    }

    private val xml = """<?xml version="1.0" encoding="utf-8"?>
        <program datum_vysilani="2026-12-30" kanal="ct1">
          <porad><cas>20:00</cas><nazvy><nazev>Večerní film</nazev><nazev_casti/></nazvy><noticka>Popis</noticka></porad>
          <porad><cas>0:15</cas><nazvy><nazev>Noční pořad</nazev></nazvy></porad>
        </program>""".toByteArray()

    @Test
    fun parsesProgrammeAcrossMidnight() {
        val list = CtGuide.parse(xml, LocalDate.of(2026, 12, 30))
        assertEquals(listOf("Večerní film", "Noční pořad"), list.map { it.title })
        assertEquals("Popis", list[0].detail)
        assertEquals(31, list[1].start.dayOfMonth)
    }

    @Test
    fun guideIsCached() {
        var downloads = 0
        val guide = CtGuide({ downloads++; xml }, { 0L })
        repeat(3) { guide.load("u", "ct1", LocalDate.of(2026, 12, 30)) }
        assertEquals(1, downloads)
        assertTrue(CtGuide.url("a b", "ct24", LocalDate.of(2026, 1, 2)).endsWith("user=a+b&date=02.01.2026&channel=ct24"))
    }
}
