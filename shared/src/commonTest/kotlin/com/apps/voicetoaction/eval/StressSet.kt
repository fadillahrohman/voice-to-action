package com.apps.voicetoaction.eval

import kotlinx.datetime.LocalDateTime

private fun probe(
    category: String,
    text: String,
    title: String,
    month: Int,
    day: Int,
    hour: Int,
    minute: Int = 0,
    year: Int = 2026,
) = EvalCase(category, text, Expected.Reminder(title, LocalDateTime(year, month, day, hour, minute)))

private fun probeAsk(category: String, text: String) =
    EvalCase(category, text, Expected.Clarification)

/**
 * Probes for known or suspected gaps. This is NOT an accuracy number: the cases were chosen
 * because they are likely to fail. Fix gaps one by one, then promote the cases to EvalSet.
 * "Now" is Tuesday 22 Dec 2026, 10:00.
 */
object StressSet {
    val cases: List<EvalCase> = listOf(
        // number words
        probe("number_words", "ingetin telepon ibu jam lima sore", "Telepon ibu", 12, 22, 17),
        probe("number_words", "ingetin rapat besok jam sepuluh pagi", "Rapat", 12, 23, 10),

        // relative durations
        probe("duration", "ingetin cek oven 30 menit lagi", "Cek oven", 12, 22, 10, 30),
        probe("duration", "ingetin matikan kompor 10 menit lagi", "Matikan kompor", 12, 22, 10, 10),
        probe("duration", "ingetin meeting 2 jam lagi", "Meeting", 12, 22, 12),
        probe("duration", "ingetin ambil paket sejam lagi", "Ambil paket", 12, 22, 11),
        probe("duration", "ingetin telepon klien setengah jam lagi", "Telepon klien", 12, 22, 10, 30),

        // spelling variants of the period word (dangerous if misread as morning)
        probe("period_spelling", "ingetin bayar cicilan jam 9 malem", "Bayar cicilan", 12, 22, 21),
        probe("period_spelling", "ingetin minum obat jam 8 pm", "Minum obat", 12, 22, 20),
        probe("period_spelling", "ingetin tidur jam 10 mlm", "Tidur", 12, 22, 22),

        // colloquial times
        probe("colloquial", "ingetin berangkat setengah 5 sore", "Berangkat", 12, 22, 16, 30),
        probeAsk("colloquial", "ingetin pulang habis maghrib"),

        // titles that overlap with period words or fillers
        probe("title_overlap", "ingetin makan malam jam 7", "Makan malam", 12, 22, 19),
        probe("title_overlap", "ingetin jemput anak sore ini jam 4", "Jemput anak", 12, 22, 16),
        probe("title_overlap", "ingetin gue mau minum obat besok jam 6 sore", "Minum obat", 12, 23, 18),

        // date phrases
        probe("date_phrase", "ingetin kerja bakti hari minggu depan jam 7 pagi", "Kerja bakti", 1, 3, 7, year = 2027),
        probeAsk("date_phrase", "ingetin bayar tagihan akhir bulan"),

        // should already work: guards against over-fixing
        probe("sanity", "ingetin rapat minggu depan jam 9 pagi", "Rapat", 12, 29, 9),
        probe("sanity", "ingetin jangan lupa bawa payung besok jam 7 pagi", "Bawa payung", 12, 23, 7),
        probe("sanity", "ingatkan saya rapat jumat jam 3 sore", "Rapat", 12, 25, 15),
    )
}
