package com.example.data

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

// --- CURRENCY FORMATTING & AUTO-PUNCTUATED INPUT ($ USD) ---

fun formatUsd(cents: Long): String {
    val isNegative = cents < 0
    val absCents = abs(cents)
    val dollars = absCents / 100.0
    val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    val prefix = if (isNegative) "-$" else "$"
    return "$prefix${formatter.format(dollars)}"
}

fun digitsOnlyToCents(rawDigits: String): Long {
    val cleaned = rawDigits.filter { it.isDigit() }.take(10)
    return cleaned.toLongOrNull() ?: 0L
}

fun centsToRawDigits(cents: Long): String {
    return if (cents <= 0L) "" else cents.toString()
}

/**
 * Automatic USD punctuation VisualTransformation:
 * User types digits only on numeric keypad (e.g. "45000") and sees "$450.00" pre-punctuated.
 * Empty input displays "$0.00".
 */
class UsdAutoCurrencyVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val cents = digitsOnlyToCents(text.text)
        val formatted = formatUsd(cents)
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = formatted.length
            override fun transformedToOriginal(offset: Int): Int = text.text.length
        }
        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}

// --- ECUADOR (+593) PHONE NORMALIZATION FOR WHATSAPP ---

fun normalizeEcuadorWhatsAppPhone(rawPhone: String): String {
    val trimmed = rawPhone.trim()
    val hasExplicitPlus = trimmed.startsWith("+")
    val digits = trimmed.filter { it.isDigit() }
    if (digits.isEmpty()) return ""
    return when {
        hasExplicitPlus -> digits
        digits.startsWith("593") && digits.length >= 11 -> digits
        digits.startsWith("0") && digits.length == 10 -> "593${digits.drop(1)}"
        digits.length == 9 && digits.startsWith("9") -> "593$digits"
        digits.startsWith("00") && digits.length > 6 -> digits.drop(2)
        else -> "593${digits.trimStart('0')}"
    }
}

// --- DATE & PERIOD HELPERS (API 24+ SAFE WITH CALENDAR) ---

fun currentPeriodIso(): String {
    val cal = Calendar.getInstance()
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH) + 1
    return String.format(Locale.US, "%04d-%02d", year, month)
}

fun todayIsoDate(): String {
    val cal = Calendar.getInstance()
    return String.format(
        Locale.US,
        "%04d-%02d-%02d",
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH)
    )
}

fun shiftPeriod(period: String, deltaMonths: Int): String {
    val parts = period.split("-")
    val year = parts.getOrNull(0)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
    val month = parts.getOrNull(1)?.toIntOrNull() ?: (Calendar.getInstance().get(Calendar.MONTH) + 1)
    val cal = Calendar.getInstance().apply {
        clear()
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month - 1)
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MONTH, deltaMonths)
    }
    return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
}

fun formatPeriodSpanish(period: String): String {
    val parts = period.split("-")
    val year = parts.getOrNull(0)?.toIntOrNull() ?: return period
    val month = parts.getOrNull(1)?.toIntOrNull() ?: return period
    val monthNames = listOf(
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    )
    val label = monthNames.getOrNull(month - 1) ?: return period
    return "$label $year"
}

fun computeDueDateForPeriod(period: String, dueDay: Int): String {
    val parts = period.split("-")
    val year = parts.getOrNull(0)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
    val month = parts.getOrNull(1)?.toIntOrNull() ?: (Calendar.getInstance().get(Calendar.MONTH) + 1)
    val cal = Calendar.getInstance().apply {
        clear()
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val clampedDay = dueDay.coerceIn(1, maxDay)
    return String.format(Locale.US, "%04d-%02d-%02d", year, month, clampedDay)
}

fun isoDateToEpochDay(isoDate: String): Long? {
    val parts = isoDate.split("-")
    if (parts.size != 3) return null
    val y = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    val d = parts[2].toIntOrNull() ?: return null
    val cal = Calendar.getInstance().apply {
        clear()
        set(Calendar.YEAR, y)
        set(Calendar.MONTH, (m - 1).coerceIn(0, 11))
        set(Calendar.DAY_OF_MONTH, d.coerceIn(1, 31))
        set(Calendar.HOUR_OF_DAY, 12)
    }
    return cal.timeInMillis / 86_400_000L
}

fun daysBetweenIsoDates(fromIso: String, toIso: String): Int {
    val start = isoDateToEpochDay(fromIso) ?: return 0
    val end = isoDateToEpochDay(toIso) ?: return 0
    return (end - start).toInt()
}

// --- AUTOMATIC DUE ENGINE (STRICTLY SEPARATE FROM MANUAL NOTES) ---

enum class DueBadgeKind {
    PAGADO,
    PARCIAL,
    VENCE_HOY,
    POR_VENCER,
    VENCIDO
}

data class AutomaticDueStatus(
    val kind: DueBadgeKind,
    val label: String,
    val daysDelta: Int, // positive = overdue days, negative = days left, 0 = today
    val urgencyRank: Int // lower = higher priority in alerts
)

fun evaluateAutomaticDueStatus(
    totalDueCents: Long,
    amountPaidCents: Long,
    dueDateIso: String,
    referenceTodayIso: String = todayIsoDate()
): AutomaticDueStatus {
    val balance = (totalDueCents - amountPaidCents).coerceAtLeast(0L)
    if (totalDueCents > 0L && balance == 0L) {
        return AutomaticDueStatus(
            kind = DueBadgeKind.PAGADO,
            label = "Pagado",
            daysDelta = 0,
            urgencyRank = 100
        )
    }

    val diffDays = daysBetweenIsoDates(dueDateIso, referenceTodayIso)
    // diffDays > 0 => today is AFTER dueDate => overdue by diffDays
    // diffDays == 0 => due today
    // diffDays < 0 => due in abs(diffDays) days

    if (amountPaidCents > 0L && balance > 0L) {
        val suffix = when {
            diffDays > 0 -> " • Venció hace $diffDays ${if (diffDays == 1) "día" else "días"}"
            diffDays == 0 -> " • Vence hoy"
            else -> " • Faltan ${abs(diffDays)} ${if (abs(diffDays) == 1) "día" else "días"}"
        }
        return AutomaticDueStatus(
            kind = DueBadgeKind.PARCIAL,
            label = "Parcial$suffix",
            daysDelta = diffDays,
            urgencyRank = if (diffDays > 0) 20 - diffDays.coerceAtMost(15) else 45
        )
    }

    return when {
        diffDays > 0 -> AutomaticDueStatus(
            kind = DueBadgeKind.VENCIDO,
            label = "Venció hace $diffDays ${if (diffDays == 1) "día" else "días"}",
            daysDelta = diffDays,
            urgencyRank = 10 - diffDays.coerceAtMost(9)
        )
        diffDays == 0 -> AutomaticDueStatus(
            kind = DueBadgeKind.VENCE_HOY,
            label = "Vence hoy",
            daysDelta = 0,
            urgencyRank = 25
        )
        else -> {
            val remaining = abs(diffDays)
            AutomaticDueStatus(
                kind = DueBadgeKind.POR_VENCER,
                label = "Vence en $remaining ${if (remaining == 1) "día" else "días"}",
                daysDelta = -remaining,
                urgencyRank = 30 + remaining.coerceAtMost(30)
            )
        }
    }
}

enum class PaymentFilter(val label: String) {
    TODOS("Todos"),
    ATRASADOS("Atrasados"),
    POR_VENCER("Por vencer"),
    PARCIALES("Parciales"),
    PAGADOS("Pagados")
}

data class MonthlyChargeItem(
    val tenant: Tenant,
    val propertyName: String,
    val unitCode: String,
    val period: String,
    val dueDateIso: String,
    val recordedPayment: Payment?,
    val totalDueCents: Long,
    val amountPaidCents: Long,
    val balanceDueCents: Long,
    val dueStatus: AutomaticDueStatus
) {
    val isPaid: Boolean get() = dueStatus.kind == DueBadgeKind.PAGADO
    val isOverdue: Boolean
        get() = !isPaid && dueStatus.daysDelta > 0
    val isPartial: Boolean get() = dueStatus.kind == DueBadgeKind.PARCIAL
    val isDueSoon: Boolean
        get() = !isPaid && dueStatus.daysDelta <= 0
}

fun generateNextFolio(period: String, existingPaymentsForPeriod: List<Payment>): String {
    val compactPeriod = period.replace("-", "")
    val prefix = "REC-$compactPeriod-"
    val maxSeq = existingPaymentsForPeriod
        .mapNotNull { payment ->
            if (payment.folio.startsWith(prefix)) {
                payment.folio.removePrefix(prefix).toIntOrNull()
            } else {
                null
            }
        }
        .maxOrNull() ?: 0
    return String.format(Locale.US, "%s%03d", prefix, maxSeq + 1)
}
