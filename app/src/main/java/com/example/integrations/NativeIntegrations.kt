package com.example.integrations

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import android.widget.Toast
import com.example.data.AutomaticDueStatus
import com.example.data.BillingFrequency
import com.example.data.DueBadgeKind
import com.example.data.Payment
import com.example.data.formatPeriodSpanish
import com.example.data.formatUsd
import com.example.data.normalizeEcuadorWhatsAppPhone
import java.net.URLEncoder
import java.util.Calendar

fun dialTenantPhone(context: Context, phone: String) {
    val clean = phone.filter { it.isDigit() || it == '+' }
    if (clean.isBlank()) {
        Toast.makeText(context, "Este inquilino no tiene un teléfono válido.", Toast.LENGTH_SHORT).show()
        return
    }
    try {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean"))
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "No se pudo abrir la app de llamadas.", Toast.LENGTH_SHORT).show()
    }
}

fun openWhatsAppWithMessage(context: Context, rawPhone: String, message: String) {
    val normalized = normalizeEcuadorWhatsAppPhone(rawPhone)
    if (normalized.isBlank()) {
        Toast.makeText(context, "Número telefónico inválido para WhatsApp.", Toast.LENGTH_SHORT).show()
        return
    }
    try {
        val encoded = URLEncoder.encode(message, "UTF-8")
        val uri = Uri.parse("https://wa.me/$normalized?text=$encoded")
        val intent = Intent(Intent.ACTION_VIEW, uri)
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "No se pudo abrir WhatsApp en este dispositivo.", Toast.LENGTH_SHORT).show()
    }
}

fun buildWhatsAppReminderMessage(
    tenantName: String,
    period: String,
    unitLabel: String,
    balanceDueCents: Long,
    dueStatus: AutomaticDueStatus
): String {
    val periodText = formatPeriodSpanish(period)
    val amountText = formatUsd(balanceDueCents)
    val timingPhrase = when (dueStatus.kind) {
        DueBadgeKind.VENCIDO -> "vencio hace ${dueStatus.daysDelta} ${if (dueStatus.daysDelta == 1) "dia" else "dias"}"
        DueBadgeKind.VENCE_HOY -> "vence hoy"
        DueBadgeKind.POR_VENCER -> {
            val left = kotlin.math.abs(dueStatus.daysDelta)
            "vence en $left ${if (left == 1) "dia" else "dias"}"
        }
        DueBadgeKind.PARCIAL -> {
            if (dueStatus.daysDelta > 0) "tiene un saldo parcial vencido hace ${dueStatus.daysDelta} dias"
            else "tiene un saldo parcial pendiente"
        }
        DueBadgeKind.PAGADO -> "se encuentra al dia"
    }
    return "Hola $tenantName, te saludo cordialmente. Te recuerdo que el arriendo de $periodText correspondiente a la unidad $unitLabel ($timingPhrase) tiene un saldo pendiente de $amountText USD. Por favor comparteme el comprobante cuando realices el pago. Muchas gracias."
}

fun buildWhatsAppConfirmationMessage(
    tenantName: String,
    period: String,
    unitLabel: String,
    payment: Payment
): String {
    val periodText = formatPeriodSpanish(period)
    val paidText = formatUsd(payment.amountPaidCents)
    val methodText = payment.methodEnum().label
    val refLine = if (payment.referenceNumber.isNotBlank()) {
        "\nReferencia / Comprobante: ${payment.referenceNumber}"
    } else ""
    val balanceLine = if (payment.balanceDueCents > 0L) {
        "\nSaldo pendiente: ${formatUsd(payment.balanceDueCents)} USD"
    } else {
        "\nEstado: Pagado completo"
    }
    return "Hola $tenantName, confirmo la recepcion de tu pago de arriendo de $periodText (Unidad $unitLabel).\nMonto recibido: $paidText USD\nMetodo: $methodText$refLine\nFolio de recibo: ${payment.folio}$balanceLine\nMuchas gracias por tu puntualidad."
}

fun buildWhatsAppQuickGreeting(
    tenantName: String,
    unitLabel: String,
    propertyName: String
): String {
    return "Hola $tenantName, te escribo respecto a la unidad $unitLabel en $propertyName. Quedo atento por cualquier consulta."
}

fun openGoogleCalendarReminder(
    context: Context,
    tenantName: String,
    propertyName: String,
    unitLabel: String,
    phone: String,
    totalAmountCents: Long,
    dueDateIso: String,
    frequency: BillingFrequency,
    dueDay: Int,
    extraNote: String = ""
) {
    val parts = dueDateIso.split("-")
    val cal = Calendar.getInstance()
    if (parts.size == 3) {
        val y = parts[0].toIntOrNull() ?: cal.get(Calendar.YEAR)
        val m = (parts[1].toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
        val d = parts[2].toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)
        cal.set(y, m.coerceIn(0, 11), d.coerceIn(1, 31), 9, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)
    }
    val startMillis = cal.timeInMillis
    val endMillis = startMillis + 30 * 60 * 1000L

    val rrule = when (frequency) {
        BillingFrequency.MENSUAL -> "FREQ=MONTHLY;BYMONTHDAY=${dueDay.coerceIn(1, 28)}"
        BillingFrequency.QUINCENAL -> "FREQ=WEEKLY;INTERVAL=2"
        BillingFrequency.SEMANAL -> "FREQ=WEEKLY"
    }

    val description = buildString {
        appendLine("Propiedad: $propertyName")
        appendLine("Unidad: $unitLabel")
        appendLine("Monto total: ${formatUsd(totalAmountCents)} USD")
        appendLine("Periodicidad: ${frequency.label}")
        appendLine("Teléfono inquilino: $phone")
        if (extraNote.isNotBlank()) {
            appendLine("Notas: $extraNote")
        }
    }.trim()

    try {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, "Cobro arriendo - $tenantName")
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
            putExtra(CalendarContract.Events.DESCRIPTION, description)
            putExtra(CalendarContract.Events.EVENT_LOCATION, "$propertyName - $unitLabel")
            putExtra(CalendarContract.Events.RRULE, rrule)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "No se encontró una app de calendario compatible.", Toast.LENGTH_SHORT).show()
    }
}
