package com.apps.voicetoaction.parser

import com.apps.voicetoaction.domain.ParseContext
import com.apps.voicetoaction.domain.ParseResult
import com.apps.voicetoaction.domain.ParseSource
import com.apps.voicetoaction.domain.ParsedAction
import com.apps.voicetoaction.domain.UtteranceParser
import com.apps.voicetoaction.time.DateResolver
import com.apps.voicetoaction.time.RelativeDateResolver
import com.apps.voicetoaction.time.TimeOfDayResolver
import com.apps.voicetoaction.time.TimeResolution
import com.apps.voicetoaction.time.WeekdayResolver
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.plus

class RuleBasedParser : UtteranceParser {

    override suspend fun parse(text: String, context: ParseContext): ParseResult {
        val trigger = triggerPattern.find(text)
            ?: return result(ParsedAction.Unsupported, UNSUPPORTED)

        val now = context.now
        val today = now.date
        val lower = text.lowercase()

        val date = DateResolver.resolve(lower, today)
            ?: RelativeDateResolver.resolve(lower, today)
            ?: WeekdayResolver.resolve(lower, today)

        val time = when (val resolution = TimeOfDayResolver.resolve(lower)) {
            is TimeResolution.Ambiguous -> return clarify(ambiguousQuestion(resolution))
            is TimeResolution.Resolved -> resolution.time
            null -> return if (date != null) {
                clarify("Jam berapa?")
            } else {
                clarify("Kapan perlu diingatkan?", UNKNOWN_WHEN)
            }
        }

        val (dateTime, confidence) = if (date != null) {
            val at = LocalDateTime(date, time)
            if (at <= now) return clarify("Waktu tersebut sudah lewat. Mau diingatkan kapan?")
            at to COMPLETE
        } else {
            val laterToday = LocalDateTime(today, time)
            if (laterToday > now) {
                laterToday to TIME_ONLY_TODAY
            } else {
                LocalDateTime(today.plus(1, DateTimeUnit.DAY), time) to ASSUMED_TOMORROW
            }
        }

        val title = extractTitle(text).ifBlank {
            if (trigger.value.lowercase().startsWith("bangun")) {
                "Bangun"
            } else {
                return clarify("Mau diingatkan tentang apa?")
            }
        }

        return result(ParsedAction.Reminder(title, dateTime), confidence)
    }

    private fun extractTitle(text: String): String {
        // A period word before "jam" is the time ("subuh jam 4") unless the time has its
        // own period after it ("makan malam jam 7.30 malam"), then it belongs to the title.
        var title = timePhrase.replace(text) { match ->
            val leading = match.groups[1]?.value
            val trailing = match.groups[2]?.value
            if (leading != null && trailing != null) " $leading " else " "
        }
        for (pattern in removablePatterns) title = pattern.replace(title, " ")
        title = whitespace.replace(title, " ").trim()

        var changed = true
        while (changed) {
            val before = title
            title = leadingNoise.replace(title, "").trim()
            title = trailingNoise.replace(title, "").trim()
            title = title.trim(',', '.', '!', '?', ';', ':', '-', ' ')
            changed = title != before
        }
        return title.replaceFirstChar { it.uppercaseChar() }
    }

    private fun ambiguousQuestion(time: TimeResolution.Ambiguous): String {
        val clock = if (time.minute == 0) {
            "${time.hour}"
        } else {
            "${time.hour}.${time.minute.toString().padStart(2, '0')}"
        }
        return "Jam $clock pagi atau sore?"
    }

    private fun result(action: ParsedAction, confidence: Double) =
        ParseResult(action, confidence, ParseSource.RULE_BASED)

    private fun clarify(question: String, confidence: Double = CLARIFY) =
        result(ParsedAction.NeedsClarification(question), confidence)

    private companion object {
        const val COMPLETE = 0.9
        const val TIME_ONLY_TODAY = 0.8
        const val ASSUMED_TOMORROW = 0.6
        const val CLARIFY = 0.7
        const val UNKNOWN_WHEN = 0.4
        const val UNSUPPORTED = 0.0

        val ignoreCase = RegexOption.IGNORE_CASE

        const val MONTHS =
            "januari|februari|maret|april|mei|juni|juli|agustus|september|oktober|november|desember|" +
                "jan|feb|mar|apr|jun|jul|agu|sep|okt|nov|des"
        const val PERIODS = "subuh|pagi|siang|sore|malam|malem|mlm|am|pm"
        const val WEEKDAYS = "senin|selasa|rabu|kamis|jum'?at|sabtu|minggu|ahad"

        val triggerPattern = Regex(
            """\b(?:ingetin|ingatin|ingatkan|ingetkan|bangunin|bangunkan|pengingat|reminder|remind me)\b""",
            ignoreCase,
        )

        // Group 1 = period word before "jam", group 2 = period word after the time
        val timePhrase = Regex(
            """\b(?:($PERIODS)\s+)?jam\s+\d{1,2}(?:[.:]\d{2})?(?:\s*($PERIODS))?\b""",
            ignoreCase,
        )

        // Order matters: date phrases first, then trigger words and fillers
        val removablePatterns = listOf(
            Regex("""\b(?:tanggal|tgl)\s+\d{1,2}(?:\s+(?:$MONTHS))?\b""", ignoreCase),
            Regex("""\b\d{1,2}\s+(?:$MONTHS)\b""", ignoreCase),
            Regex("""\bminggu\s+depan\b""", ignoreCase),
            Regex("""\b(?:hari\s+)?(?:$WEEKDAYS)(?:\s+(?:minggu\s+)?depan)?\b""", ignoreCase),
            Regex("""\b(?:hari ini|besok|lusa)\b""", ignoreCase),
            triggerPattern,
            Regex(
                """\b(?:jangan\s+lupa|tolong|dong|deh|ya+h?|aja|saja|please|nanti|ntar|nih)\b""",
                ignoreCase,
            ),
        )

        val whitespace = Regex("""\s+""")
        val leadingNoise = Regex("""^(?:saya|aku|gue|gw|gua|untuk|buat|supaya|agar)(?:\s+|$)""", ignoreCase)
        val trailingNoise = Regex("""(?:^|\s+)(?:pada|pukul|di|hari|tanggal|jam)$""", ignoreCase)
    }
}
