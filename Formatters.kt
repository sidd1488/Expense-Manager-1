package com.example.data.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.model.CurrencyInfo
import java.io.File
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToLong

object Formatters {
    val CURRENCIES = listOf(
        CurrencyInfo("₹", "Indian Rupee", "en-IN"),
        CurrencyInfo("$", "US Dollar", "en-US"),
        CurrencyInfo("€", "Euro", "de-DE"),
        CurrencyInfo("£", "British Pound", "en-GB"),
        CurrencyInfo("¥", "Yen / Yuan", "ja-JP"),
        CurrencyInfo("AED", "UAE Dirham", "en-US"),
        CurrencyInfo("R", "South African Rand", "en-ZA"),
        CurrencyInfo("Rs", "Rupee (Rs)", "en-IN")
    )

    val MONTHS_SHORT = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    val MONTHS_LONG = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    val WEEKDAYS_SHORT = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val WEEKDAYS_LONG = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

    fun formatMoney(amount: Double, currencySymbol: String, maxFractionDigits: Int = 2): String {
        val sign = if (amount < 0) "-" else ""
        val absVal = abs(amount)
        val tag = CURRENCIES.firstOrNull { it.symbol == currencySymbol }?.languageTag ?: "en-US"
        val locale = Locale.forLanguageTag(tag)
        val formatted = try {
            val nf = NumberFormat.getNumberInstance(locale)
            nf.minimumFractionDigits = 0
            nf.maximumFractionDigits = maxFractionDigits
            nf.format(absVal)
        } catch (_: Exception) {
            if (maxFractionDigits == 0) absVal.roundToLong().toString()
            else String.format(Locale.US, "%.2f", absVal)
        }
        val spacer = if (currencySymbol.length > 1) " " else ""
        return "$sign$currencySymbol$spacer$formatted"
    }

    fun formatSigned(amount: Double, currencySymbol: String, maxFractionDigits: Int = 2): String {
        if (abs(amount) <= 0.005) return formatMoney(0.0, currencySymbol, maxFractionDigits)
        return if (amount > 0.0) {
            "+${formatMoney(amount, currencySymbol, maxFractionDigits)}"
        } else {
            formatMoney(amount, currencySymbol, maxFractionDigits)
        }
    }

    fun formatCompact(amount: Double, currencySymbol: String): String {
        val sign = if (amount < 0) "-" else ""
        val absVal = abs(amount)
        val spacer = if (currencySymbol.length > 1) " " else ""
        val compactNum = when {
            absVal >= 10_000_000.0 && (currencySymbol == "₹" || currencySymbol == "Rs") ->
                String.format(Locale.US, "%.1fCr", absVal / 10_000_000.0).removeSuffix(".0Cr") + if (String.format(Locale.US, "%.1f", absVal / 10_000_000.0).endsWith(".0")) "Cr" else ""
            absVal >= 1_000_000.0 -> {
                val v = absVal / 1_000_000.0
                if (v >= 10) "${v.roundToLong()}M" else String.format(Locale.US, "%.1fM", v).replace(".0M", "M")
            }
            absVal >= 1_000.0 -> {
                val v = absVal / 1_000.0
                if (v >= 100) "${v.roundToLong()}k" else String.format(Locale.US, "%.1fk", v).replace(".0k", "k")
            }
            else -> absVal.roundToLong().toString()
        }
        return "$sign$currencySymbol$spacer$compactNum"
    }

    fun pad2(n: Int): String = if (n < 10) "0$n" else "$n"

    fun toIso(year: Int, month1Based: Int, day: Int): String {
        return "$year-${pad2(month1Based)}-${pad2(day)}"
    }

    fun toIso(cal: Calendar): String {
        return toIso(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun todayIso(): String = toIso(Calendar.getInstance())

    fun currentYearMonth(): String = todayIso().take(7)

    fun parseIso(iso: String): Calendar {
        val parts = iso.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 1
        val d = parts.getOrNull(2)?.toIntOrNull() ?: 1
        return Calendar.getInstance().apply {
            clear()
            set(y, (m - 1).coerceIn(0, 11), d.coerceIn(1, 31))
        }
    }

    fun addDays(iso: String, delta: Int): String {
        val cal = parseIso(iso)
        cal.add(Calendar.DAY_OF_MONTH, delta)
        return toIso(cal)
    }

    fun shiftMonth(yearMonth: String, delta: Int): String {
        val parts = yearMonth.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 1
        val cal = Calendar.getInstance().apply {
            clear()
            set(y, (m - 1).coerceIn(0, 11), 1)
            add(Calendar.MONTH, delta)
        }
        return "${cal.get(Calendar.YEAR)}-${pad2(cal.get(Calendar.MONTH) + 1)}"
    }

    fun monthLabel(yearMonth: String, full: Boolean = false): String {
        val parts = yearMonth.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val m = (parts.getOrNull(1)?.toIntOrNull() ?: 1).coerceIn(1, 12)
        val name = if (full) MONTHS_LONG[m - 1] else MONTHS_SHORT[m - 1]
        return "$name $y"
    }

    fun shortDate(iso: String): String {
        val parts = iso.split("-")
        if (parts.size != 3) return iso
        val m = (parts[1].toIntOrNull() ?: 1).coerceIn(1, 12)
        val d = parts[2].toIntOrNull() ?: 1
        return "$d ${MONTHS_SHORT[m - 1]}"
    }

    fun dayHeader(iso: String): String {
        val today = todayIso()
        val yesterday = addDays(today, -1)
        return when (iso) {
            today -> "Today · ${shortDate(iso)}"
            yesterday -> "Yesterday · ${shortDate(iso)}"
            else -> {
                val wd = WEEKDAYS_SHORT[weekdayIndex(iso)]
                val year = iso.take(4)
                val currentYear = today.take(4)
                if (year == currentYear) "$wd, ${shortDate(iso)}" else "$wd, ${shortDate(iso)} $year"
            }
        }
    }

    /** Returns 0 for Monday .. 6 for Sunday, matching the web app. */
    fun weekdayIndex(iso: String): Int {
        val cal = parseIso(iso)
        val dow = cal.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2..Sat=7
        return (dow + 5) % 7
    }

    fun daysInMonth(year: Int, month1Based: Int): Int {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, (month1Based - 1).coerceIn(0, 11), 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun calendarGrid(yearMonth: String): List<Int?> {
        val parts = yearMonth.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val m = (parts.getOrNull(1)?.toIntOrNull() ?: 1).coerceIn(1, 12)
        val firstDayCal = Calendar.getInstance().apply {
            clear()
            set(y, m - 1, 1)
        }
        val leadBlanks = (firstDayCal.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val totalDays = daysInMonth(y, m)
        val cells = mutableListOf<Int?>()
        repeat(leadBlanks) { cells.add(null) }
        for (d in 1..totalDays) cells.add(d)
        while (cells.size % 7 != 0) cells.add(null)
        return cells
    }

    fun generateId(prefix: String): String {
        val suffix = UUID.randomUUID().toString().replace("-", "").take(12)
        return "${prefix}_$suffix"
    }

    fun shareCsv(context: Context, fileNameBase: String, csvContent: String): Boolean {
        return try {
            val safeName = fileNameBase.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "expense_export" }
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(exportDir, "$safeName.csv")
            file.writeText(csvContent, Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "$safeName.csv")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Export CSV")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }
}
