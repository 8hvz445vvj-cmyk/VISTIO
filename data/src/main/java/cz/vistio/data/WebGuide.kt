package cz.vistio.data

import cz.vistio.domain.Programme
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.ConcurrentHashMap

/**
 * Program Novy a Primy tak, jak je vypsaný na veřejné stránce živého vysílání kanálu.
 * Čtou se jen časy a názvy pořadů, žádné video ani adresy streamů.
 * Uživatel uvedl, že má od stanic písemný souhlas.
 */
class WebGuide(
    private val download: (String) -> ByteArray,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val cache = ConcurrentHashMap<String, Pair<Long, List<Pair<LocalTime, String>>>>()

    fun load(code: String, pageUrl: String, now: LocalDateTime): List<Programme> {
        if (code.startsWith("ctweb:")) return schedule(loadCt(code.removePrefix("ctweb:"), pageUrl), now)
        val cached = cache[pageUrl]?.takeIf { clock() - it.first < CACHE_MS }?.second
        val entries = cached ?: download(pageUrl).toString(Charsets.UTF_8).let { html ->
            if (code.startsWith("prima:")) parsePrima(html) else parse(html)
        }.also {
            check(it.isNotEmpty()) { "Program na stránce nebyl nalezen." }
            cache[pageUrl] = clock() to it
        }
        return schedule(entries, now)
    }

    private var ctPage: Pair<Long, Map<String, List<Pair<LocalTime, String>>>>? = null

    /** Jedna stránka nese program všech kanálů ČT, stahuje se proto jen jednou. */
    @Synchronized
    private fun loadCt(channel: String, pageUrl: String): List<Pair<LocalTime, String>> {
        val page = ctPage?.takeIf { clock() - it.first < CACHE_MS }?.second
            ?: parseCt(download(pageUrl).toString(Charsets.UTF_8)).also { ctPage = clock() to it }
        return checkNotNull(page[channel]) { "Program na stránce nebyl nalezen." }
    }

    companion object {
        private const val CACHE_MS = 5 * 60 * 1000L
        private val hidden = Regex("(?is)<!--.*?-->|<(script|style|noscript|svg)\\b.*?</\\1>")
        private val token = Regex("<[^>]*>|[^<]+")
        private val tag = Regex("^</?\\s*([a-zA-Z0-9]+)")
        private val timeText = Regex("^\\s*([01]?\\d|2[0-3]):([0-5]\\d)")
        private val entity = Regex("&(#x?[0-9a-fA-F]+|[a-z]+);")

        private const val GAP = "[\\s\\u0001]*"
        private const val TIME = "([01]?\\d|2[0-3]):([0-5]\\d)"
        private const val RANGE = "$TIME$GAP[-–]$GAP$TIME"
        private val marks = Regex("\\((?:ST|AD|PP|L|N|V|P|,|\\s)+\\)")
        private val primaNowNext = Regex(
            "([^\\u0001]+?)$GAP$RANGE${GAP}Následuje:?$GAP([^\\u0001]+?)$GAP$RANGE",
        )

        private val ctHeading = Regex("(?:^| )na (ČT ?(?:24|1|2|sport|art|:D)|Déčko)", RegexOption.IGNORE_CASE)
        private val ctTime = Regex("^([01]?\\d|2[0-3]):([0-5]\\d)$")
        private val ctCodes = mapOf("čt1" to "ct1", "čt2" to "ct2", "čt24" to "ct24", "čtsport" to "ct4",
            "čt:d" to "ct5", "déčko" to "ct5")

        /** Program ČT z webu: nadpisy „… na ČT1“ a pod nimi vždy čas a název pořadu. */
        fun parseCt(html: String): Map<String, List<Pair<LocalTime, String>>> {
            val parts = decode(hidden.replace(html, " ").replace(Regex("<[^>]*>"), "\n"))
                .split('\n')
                .map { it.replace(Regex("[\\s\\u00a0]+"), " ").trim() }
                .filter { it.isNotEmpty() }
            val result = LinkedHashMap<String, ArrayList<Pair<LocalTime, String>>>()
            var channel: String? = null
            parts.forEachIndexed { i, part ->
                val heading = part.takeIf { it.length < 40 }?.let { ctHeading.find(it) }
                if (heading != null) {
                    channel = ctCodes[heading.groupValues[1].replace(" ", "").lowercase()]
                    return@forEachIndexed
                }
                val time = ctTime.find(part)?.groupValues ?: return@forEachIndexed
                val title = parts.getOrNull(i + 1) ?: return@forEachIndexed
                val key = channel ?: return@forEachIndexed
                if (ctTime.matches(title)) return@forEachIndexed
                result.getOrPut(key) { ArrayList() }.add(LocalTime.of(time[1].toInt(), time[2].toInt()) to title)
            }
            return result
        }

        /** Stránka kanálu Primy: právě běžící pořad a za slovem „Následuje“ ten další. */
        fun parsePrima(html: String): List<Pair<LocalTime, String>> {
            val text = decode(hidden.replace(html, " ").replace(Regex("<[^>]*>"), "\u0001"))
                .replace(marks, " ")
                .replace(Regex("[\\s\\u00a0]+"), " ")
                .replace(Regex(" ?\\u0001[ \\u0001]*"), "\u0001")
            val found = primaNowNext.find(text)?.groupValues ?: return emptyList()
            fun time(i: Int) = LocalTime.of(found[i].toInt(), found[i + 1].toInt())
            return listOf(time(2) to found[1].trim(), time(7) to found[6].trim())
        }

        /** Stránka kanálu Novy: nadpisy h3 s časy pod nadpisem h1. */
        fun parse(html: String): List<Pair<LocalTime, String>> {
            val result = ArrayList<Pair<LocalTime, String>>()
            var afterTitle = false
            var insideTitle = false
            var seenTitle = false
            val title = StringBuilder()
            var pending: LocalTime? = null
            var waiting: String? = null
            var timeFirst: Boolean? = null
            for (match in token.findAll(hidden.replace(html, " "))) {
                val part = match.value
                if (part.startsWith("<")) {
                    val name = tag.find(part)?.groupValues?.get(1)?.lowercase() ?: continue
                    val closing = part.startsWith("</")
                    if (name == "h1" && !closing) afterTitle = true
                    if (name == "h2" && !closing && result.isNotEmpty()) break
                    if (name == "h3" && afterTitle) {
                        if (!closing) {
                            insideTitle = true
                            title.setLength(0)
                        } else if (insideTitle) {
                            insideTitle = false
                            val text = decode(title.toString()).replace(Regex("\\s+"), " ").trim()
                            if (!seenTitle) {
                                seenTitle = true
                                timeFirst = pending != null
                            }
                            if (text.isNotEmpty()) {
                                if (timeFirst == true) pending?.let { result.add(it to text) } else waiting = text
                            }
                            pending = null
                        }
                    }
                } else if (insideTitle) {
                    title.append(part)
                } else if (afterTitle) {
                    val found = timeText.find(part) ?: continue
                    val time = LocalTime.of(found.groupValues[1].toInt(), found.groupValues[2].toInt())
                    if (timeFirst == false) {
                        waiting?.let { result.add(time to it) }
                        waiting = null
                    } else if (pending == null) {
                        pending = time
                    }
                }
                if (result.size >= 80) break
            }
            return result
        }

        /** Doplní data podle toho, který pořad právě běží. Zastaralý program nevrátí. */
        fun schedule(entries: List<Pair<LocalTime, String>>, now: LocalDateTime): List<Programme> {
            fun minutes(t: LocalTime) = t.hour * 60 + t.minute
            val minute = minutes(now.toLocalTime())
            val live = entries.indices.firstOrNull { i ->
                val start = minutes(entries[i].first)
                val length = entries.getOrNull(i + 1)?.let { Math.floorMod(minutes(it.first) - start, 1440) } ?: 180
                Math.floorMod(minute - start, 1440) < length
            } ?: return emptyList()
            val starts = arrayOfNulls<LocalDateTime>(entries.size)
            var current = now.toLocalDate().atTime(entries[live].first)
            if (current.isAfter(now)) current = current.minusDays(1)
            starts[live] = current
            for (i in live + 1 until entries.size) {
                val previous = starts[i - 1]!!
                val next = previous.toLocalDate().atTime(entries[i].first)
                starts[i] = if (next.isBefore(previous)) next.plusDays(1) else next
            }
            for (i in live - 1 downTo 0) {
                val following = starts[i + 1]!!
                val previous = following.toLocalDate().atTime(entries[i].first)
                starts[i] = if (previous.isAfter(following)) previous.minusDays(1) else previous
            }
            return entries.mapIndexed { i, entry -> Programme(starts[i]!!, entry.second, "") }
        }

        private fun decode(text: String): String = entity.replace(text) { match ->
            val body = match.groupValues[1]
            val code = when {
                body.startsWith("#x") || body.startsWith("#X") -> body.drop(2).toIntOrNull(16)
                body.startsWith("#") -> body.drop(1).toIntOrNull()
                else -> mapOf("amp" to 38, "lt" to 60, "gt" to 62, "quot" to 34, "apos" to 39,
                    "nbsp" to 32, "ndash" to 0x2013, "mdash" to 0x2014, "hellip" to 0x2026)[body]
            }
            if (code != null && Character.isValidCodePoint(code)) String(Character.toChars(code)) else match.value
        }
    }
}
