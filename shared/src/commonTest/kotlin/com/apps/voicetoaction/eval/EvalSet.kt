package com.apps.voicetoaction.eval

import com.apps.voicetoaction.domain.ParseContext
import kotlinx.datetime.LocalDateTime

sealed interface Expected {
    data class Reminder(val title: String, val at: LocalDateTime) : Expected
    data object Clarification : Expected
    data object Unsupported : Expected
}

data class EvalCase(val category: String, val text: String, val expected: Expected)

private fun reminder(
    category: String,
    text: String,
    title: String,
    month: Int,
    day: Int,
    hour: Int,
    minute: Int = 0,
    year: Int = 2026,
) = EvalCase(category, text, Expected.Reminder(title, LocalDateTime(year, month, day, hour, minute)))

private fun clarification(category: String, text: String) =
    EvalCase(category, text, Expected.Clarification)

private fun unsupported(text: String) = EvalCase("unsupported", text, Expected.Unsupported)

/**
 * Ground truth is written by hand, NOT copied from parser output.
 * "Now" is fixed at Tuesday 22 Dec 2026, 10:00.
 */
object EvalSet {
    val context = ParseContext(LocalDateTime(2026, 12, 22, 10, 0), "Asia/Jakarta")

    val cases: List<EvalCase> = listOf(
        // --- relative_date (14) ---
        reminder("relative_date", "ingetin beli galon besok jam 5 sore", "Beli galon", 12, 23, 17),
        reminder("relative_date", "ingetin bayar listrik besok jam 9 pagi", "Bayar listrik", 12, 23, 9),
        reminder("relative_date", "ingetin kirim laporan lusa jam 3 sore", "Kirim laporan", 12, 24, 15),
        reminder("relative_date", "ingetin cek email hari ini jam 8 malam", "Cek email", 12, 22, 20),
        reminder("relative_date", "ingetin servis motor lusa jam 10 pagi", "Servis motor", 12, 24, 10),
        reminder("relative_date", "ingetin beli tiket besok jam 7 malam", "Beli tiket", 12, 23, 19),
        reminder("relative_date", "ingetin ambil paket hari ini jam 4 sore", "Ambil paket", 12, 22, 16),
        reminder("relative_date", "tolong ingetin bayar pajak besok jam 11 siang", "Bayar pajak", 12, 23, 11),
        reminder("relative_date", "ingetin besok jam 6 pagi olahraga", "Olahraga", 12, 23, 6),
        reminder("relative_date", "ingetin ibu ulang tahun besok jam 8 pagi", "Ibu ulang tahun", 12, 23, 8),
        reminder("relative_date", "ingetin meeting tim lusa jam 2 siang", "Meeting tim", 12, 24, 14),
        reminder("relative_date", "ingetin minum vitamin besok jam 7 pagi", "Minum vitamin", 12, 23, 7),
        reminder("relative_date", "ingetin transfer uang kuliah lusa jam 1 siang", "Transfer uang kuliah", 12, 24, 13),
        reminder("relative_date", "ingetin jemput adik hari ini jam 5 sore", "Jemput adik", 12, 22, 17),

        // --- weekday (12) ---
        reminder("weekday", "ingetin kirim laporan jumat jam 3 sore", "Kirim laporan", 12, 25, 15),
        reminder("weekday", "ingetin futsal hari sabtu jam 4 sore", "Futsal", 12, 26, 16),
        reminder("weekday", "ingetin ibadah hari minggu jam 8 pagi", "Ibadah", 12, 27, 8),
        reminder("weekday", "ingetin rapat senin jam 9 pagi", "Rapat", 12, 28, 9),
        reminder("weekday", "ingetin belanja bulanan rabu jam 6 sore", "Belanja bulanan", 12, 23, 18),
        reminder("weekday", "ingetin dokter kamis jam 10 pagi", "Dokter", 12, 24, 10),
        reminder("weekday", "ingetin kirim proposal jumat depan jam 2 siang", "Kirim proposal", 1, 1, 14, year = 2027),
        reminder("weekday", "ingetin rapat senin depan jam 10 pagi", "Rapat", 12, 28, 10),
        reminder("weekday", "ingetin bayar kos selasa jam 7 malam", "Bayar kos", 12, 29, 19),
        reminder("weekday", "ingetin laundry sabtu jam 9 pagi", "Laundry", 12, 26, 9),
        reminder("weekday", "ingetin nonton bola ahad jam 7 malam", "Nonton bola", 12, 27, 19),
        reminder("weekday", "ingetin ambil gaji jum'at jam 4 sore", "Ambil gaji", 12, 25, 16),

        // --- explicit_date (12) ---
        reminder("explicit_date", "ingetin bayar listrik tanggal 25 jam 9 pagi", "Bayar listrik", 12, 25, 9),
        reminder("explicit_date", "ingetin cicilan tanggal 5 jam 10 pagi", "Cicilan", 1, 5, 10, year = 2027),
        reminder("explicit_date", "ingetin bayar kos tgl 1 jam 8 pagi", "Bayar kos", 1, 1, 8, year = 2027),
        reminder("explicit_date", "ingetin natal 25 desember jam 7 pagi", "Natal", 12, 25, 7),
        reminder("explicit_date", "ingetin ulang tahun ibu 10 januari jam 8 pagi", "Ulang tahun ibu", 1, 10, 8, year = 2027),
        reminder("explicit_date", "ingetin upacara 17 agustus jam 7 pagi", "Upacara", 8, 17, 7, year = 2027),
        reminder("explicit_date", "ingetin tahun baru 1 januari jam 12 malam", "Tahun baru", 1, 1, 0, year = 2027),
        reminder("explicit_date", "ingetin bayar asuransi tanggal 15 jam 3 sore", "Bayar asuransi", 1, 15, 15, year = 2027),
        reminder("explicit_date", "ingetin tanggal 31 jam 9 pagi kirim laporan", "Kirim laporan", 12, 31, 9),
        reminder("explicit_date", "ingetin kontrol gigi 5 maret jam 11 pagi", "Kontrol gigi", 3, 5, 11, year = 2027),
        reminder("explicit_date", "ingetin wisuda 28 desember jam 8 pagi", "Wisuda", 12, 28, 8),
        reminder("explicit_date", "ingetin bayar pajak tanggal 22 jam 9 pagi", "Bayar pajak", 1, 22, 9, year = 2027),

        // --- time_only (10) ---
        reminder("time_only", "ingetin minum obat jam 8 malam", "Minum obat", 12, 22, 20),
        reminder("time_only", "ingetin ambil jas hujan jam 12 siang", "Ambil jas hujan", 12, 22, 12),
        reminder("time_only", "ingetin minum obat jam 9 pagi", "Minum obat", 12, 23, 9),
        reminder("time_only", "ingetin telepon klien jam 3 sore", "Telepon klien", 12, 22, 15),
        reminder("time_only", "ingetin jemput anak jam 11 siang", "Jemput anak", 12, 22, 11),
        reminder("time_only", "ingetin sholat isya jam 7 malam", "Sholat isya", 12, 22, 19),
        reminder("time_only", "ingetin sarapan jam 7 pagi", "Sarapan", 12, 23, 7),
        reminder("time_only", "ingetin tidur jam 10 malam", "Tidur", 12, 22, 22),
        reminder("time_only", "ingetin standup jam 10.30 pagi", "Standup", 12, 22, 10, 30),
        reminder("time_only", "ingetin angkat jemuran jam 2 siang", "Angkat jemuran", 12, 22, 14),

        // --- time_format (12) ---
        reminder("time_format", "bangunin gue besok subuh jam 4", "Bangun", 12, 23, 4),
        reminder("time_format", "ingetin berangkat jam 17", "Berangkat", 12, 22, 17),
        reminder("time_format", "ingetin meeting jam 13.30", "Meeting", 12, 22, 13, 30),
        reminder("time_format", "ingetin pulang kantor jam 5:30 sore", "Pulang kantor", 12, 22, 17, 30),
        reminder("time_format", "ingetin deadline besok jam 23.59", "Deadline", 12, 23, 23, 59),
        reminder("time_format", "ingetin rapat besok jam 12 siang", "Rapat", 12, 23, 12),
        reminder("time_format", "ingetin kirim file besok jam 8 malam", "Kirim file", 12, 23, 20),
        reminder("time_format", "ingetin sahur besok jam 3 subuh", "Sahur", 12, 23, 3),
        reminder("time_format", "ingetin zoom besok jam 9.15 pagi", "Zoom", 12, 23, 9, 15),
        reminder("time_format", "ingetin ibadah jam 6 sore", "Ibadah", 12, 22, 18),
        reminder("time_format", "ingetin yoga besok jam 6 pagi", "Yoga", 12, 23, 6),
        reminder("time_format", "ingetin cek server besok jam 00.30", "Cek server", 12, 23, 0, 30),

        // --- ambiguous (10): must ask, never guess AM/PM ---
        clarification("ambiguous", "ingetin telepon ibu jam 5"),
        clarification("ambiguous", "ingetin besok jam 3 ambil laundry"),
        clarification("ambiguous", "ingetin rapat jumat jam 2"),
        clarification("ambiguous", "ingetin minum obat jam 6"),
        clarification("ambiguous", "ingetin lusa jam 4 kirim dokumen"),
        clarification("ambiguous", "ingetin bayar tagihan tanggal 25 jam 5"),
        clarification("ambiguous", "bangunin gue besok jam 5"),
        clarification("ambiguous", "ingetin meeting senin jam 1"),
        clarification("ambiguous", "ingetin dokter jam 4.30"),
        clarification("ambiguous", "ingetin besok jam 2 survei lokasi"),

        // --- missing_info (8): must ask for what is missing ---
        clarification("missing_info", "ingetin bayar listrik tanggal 25"),
        clarification("missing_info", "ingetin beli galon"),
        clarification("missing_info", "ingetin besok jam 5 sore"),
        clarification("missing_info", "ingetin kirim laporan jumat"),
        clarification("missing_info", "ingetin telepon ibu besok"),
        clarification("missing_info", "ingetin rapat"),
        clarification("missing_info", "ingetin lusa"),
        clarification("missing_info", "ingetin jam 8 malam"),

        // --- slang (10) ---
        reminder("slang", "ntar ingetin gue bayar kos besok jam 8 pagi", "Bayar kos", 12, 23, 8),
        reminder("slang", "ingetin dong beli galon besok jam 5 sore ya", "Beli galon", 12, 23, 17),
        reminder("slang", "tolong ingetin aku buat telepon ibu besok jam 10 pagi", "Telepon ibu", 12, 23, 10),
        reminder("slang", "bangunin gue lusa subuh jam 4", "Bangun", 12, 24, 4),
        reminder("slang", "ingetin gw jemput pacar jumat jam 7 malam", "Jemput pacar", 12, 25, 19),
        reminder("slang", "ingetin aku minum obat nanti jam 8 malam", "Minum obat", 12, 22, 20),
        reminder("slang", "jangan lupa ingetin beli kado lusa jam 4 sore", "Beli kado", 12, 24, 16),
        reminder("slang", "ingetin gua ambil motor di bengkel besok jam 2 siang", "Ambil motor di bengkel", 12, 23, 14),
        reminder("slang", "ingetin yaa transfer uang besok jam 9 pagi", "Transfer uang", 12, 23, 9),
        reminder("slang", "reminder: standup besok jam 9 pagi", "Standup", 12, 23, 9),

        // --- unsupported (8): not a reminder command ---
        unsupported("cuaca besok gimana?"),
        unsupported("putar lagu dangdut"),
        unsupported("jam berapa sekarang"),
        unsupported("kirim pesan ke ibu bahwa aku telat"),
        unsupported("apa ibu kota australia"),
        unsupported("hitung 25 dikali 4"),
        unsupported("buka kamera"),
        unsupported("halo apa kabar"),

        // --- tricky (4): time words that can leak into the title ---
        reminder("tricky", "ingetin makan malam jam 7.30 malam", "Makan malam", 12, 22, 19, 30),
        reminder("tricky", "ingetin makan siang besok jam 12 siang", "Makan siang", 12, 23, 12),
        reminder("tricky", "ingetin ulang tahun ibu tanggal 25 desember jam 8 pagi", "Ulang tahun ibu", 12, 25, 8),
        reminder("tricky", "ingetin cek tekanan darah hari ini jam 11 siang", "Cek tekanan darah", 12, 22, 11),
    )
}
