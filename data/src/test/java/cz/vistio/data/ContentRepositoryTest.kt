package cz.vistio.data

import cz.vistio.domain.isAllowedPage
import cz.vistio.providers.allProviders
import java.time.LocalDate
import java.time.LocalDateTime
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
            repository.links(info.id).forEach {
                assertTrue(it.url, isAllowedPage(it.url, repository.allowedDomains(info.id)))
            }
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
    fun readsNovaProgrammeFromChannelPage() {
        val html = """<h1>Sledujte živě: Nova</h1>
            <div><span>23:30 - 01:00</span><h3>Film &amp; spol.</h3></div>
            <div><span>01:00</span><h3><a>Noční  zprávy</a></h3></div>
            <script>"05:00"</script><h2>Další živá vysílání</h2><span>02:00</span><h3>Jiný kanál</h3>"""
        val list = WebGuide.schedule(WebGuide.parse(html), LocalDateTime.of(2026, 12, 31, 0, 15))
        assertEquals(listOf("Film & spol.", "Noční zprávy"), list.map { it.title })
        assertEquals(30, list[0].start.dayOfMonth)
        assertEquals(31, list[1].start.dayOfMonth)
    }

    // Sestaveno podle textu stránky, skutečné HTML webu Primy ověřeno nebylo.
    @Test
    fun readsPrimaNowAndNext() {
        val html = """<h1>Prima COOL živě</h1><h2>Právě hraje</h2>
            <a href="/zive/hbo"><h3>Jiný kanál</h3><span>19:00 - 20:00</span></a>
            <a href="/zive/cool">
              <h3>Ferdinand</h3> <span>(ST)</span>
              <span>20:15</span> - <span>22:05</span>
            </a>
            <div>Následuje: Koridor smrti<span>22:05 - 23:40</span></div>"""
        assertEquals(listOf("Ferdinand", "Koridor smrti"), WebGuide.parsePrima(html).map { it.second })
        assertEquals(22, WebGuide.parsePrima(html)[1].first.hour)
        assertTrue(WebGuide.parsePrima("<p>nic</p>").isEmpty())
    }

    // Sestaveno podle textu stránky, skutečné HTML webu ČT ověřeno nebylo.
    @Test
    fun readsCtProgrammeFromWeb() {
        val html = """<span>06:00</span><span>12:00</span>
            <h2>Ráno od 06:00 na ČT1</h2>
            <div><span>06:00</span><h3>Ranní film</h3><p>Popis.</p><p>28 minut ST 4:3</p></div>
            <div><span>6:30</span><h3>Zprávy</h3></div>
            <h2>Ráno od 06:00 na ČT :D</h2><div><span>07:00</span><h3>Pohádka</h3></div>"""
        val page = WebGuide.parseCt(html)
        assertEquals(listOf("Ranní film", "Zprávy"), page["ct1"]!!.map { it.second })
        assertEquals(listOf("Pohádka"), page["ct5"]!!.map { it.second })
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
