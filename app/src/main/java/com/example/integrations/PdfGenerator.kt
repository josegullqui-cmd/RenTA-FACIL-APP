package com.example.integrations

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.Expense
import com.example.data.Payment
import com.example.data.evaluateAutomaticDueStatus
import com.example.data.formatPeriodSpanish
import com.example.data.formatUsd
import com.example.data.todayIsoDate
import java.io.File
import java.io.FileOutputStream

object PdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842

    fun generateAndShareReceiptPdf(
        context: Context,
        payment: Payment,
        tenantName: String,
        propertyName: String,
        unitLabel: String
    ) {
        try {
            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = document.startPage(pageInfo)
            drawReceiptPage(page.canvas, payment, tenantName, propertyName, unitLabel)
            document.finishPage(page)

            val file = savePdfToCache(context, "Recibo_${payment.folio}.pdf", document)
            document.close()
            sharePdfFile(context, file, "Recibo ${payment.folio} - $tenantName")
        } catch (e: Exception) {
            Toast.makeText(context, "No se pudo generar el recibo PDF: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    fun generateAndShareMonthlySummaryPdf(
        context: Context,
        period: String,
        totalCollectedCents: Long,
        totalPendingCents: Long,
        totalExpensesCents: Long,
        netProfitCents: Long,
        payments: List<Payment>,
        expenses: List<Expense>,
        tenantNames: Map<String, String>,
        propertyNames: Map<String, String>,
        unitLabels: Map<String, String>
    ) {
        try {
            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = document.startPage(pageInfo)
            drawMonthlySummaryPage(
                canvas = page.canvas,
                period = period,
                totalCollectedCents = totalCollectedCents,
                totalPendingCents = totalPendingCents,
                totalExpensesCents = totalExpensesCents,
                netProfitCents = netProfitCents,
                payments = payments,
                expenses = expenses,
                tenantNames = tenantNames,
                propertyNames = propertyNames,
                unitLabels = unitLabels
            )
            document.finishPage(page)

            val file = savePdfToCache(context, "Resumen_RentaFacil_$period.pdf", document)
            document.close()
            sharePdfFile(context, file, "Resumen Mensual RentaFácil - ${formatPeriodSpanish(period)}")
        } catch (e: Exception) {
            Toast.makeText(context, "No se pudo generar el resumen PDF: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    private fun drawReceiptPage(
        canvas: Canvas,
        payment: Payment,
        tenantName: String,
        propertyName: String,
        unitLabel: String
    ) {
        val bgHeader = Paint().apply { color = Color.parseColor("#0B1324") }
        val emeraldPaint = Paint().apply { color = Color.parseColor("#10B981") }
        val goldPaint = Paint().apply { color = Color.parseColor("#D97706") }
        val cardFill = Paint().apply { color = Color.parseColor("#F8FAFC") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#DCE5F2")
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }

        val titleWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitleWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 12f
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 13f
        }
        val boldValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val totalBigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#059669")
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        // Header banner
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 118f, bgHeader)
        canvas.drawRect(0f, 114f, PAGE_WIDTH.toFloat(), 118f, emeraldPaint)
        canvas.drawText("RentaFácil", 40f, 52f, titleWhite)
        canvas.drawText("COMPROBANTE DE COBRO DE ARRIENDO", 40f, 76f, subtitleWhite)
        canvas.drawText("Folio: ${payment.folio}", 400f, 52f, titleWhite.apply { textSize = 15f })
        canvas.drawText("Periodo: ${formatPeriodSpanish(payment.period)}", 400f, 76f, subtitleWhite)

        // Tenant & Property card
        val infoRect = RectF(40f, 144f, 555f, 266f)
        canvas.drawRoundRect(infoRect, 12f, 12f, cardFill)
        canvas.drawRoundRect(infoRect, 12f, 12f, borderPaint)

        canvas.drawText("INQUILINO", 60f, 170f, labelPaint)
        canvas.drawText(tenantName, 60f, 190f, boldValuePaint)

        canvas.drawText("PROPIEDAD / UNIDAD", 310f, 170f, labelPaint)
        canvas.drawText("$propertyName • $unitLabel", 310f, 190f, boldValuePaint)

        canvas.drawText("FECHA DE PAGO", 60f, 224f, labelPaint)
        canvas.drawText(payment.paymentDate, 60f, 244f, valuePaint)

        canvas.drawText("MÉTODO DE PAGO", 220f, 224f, labelPaint)
        canvas.drawText(payment.methodEnum().label, 220f, 244f, valuePaint)

        if (payment.referenceNumber.isNotBlank()) {
            canvas.drawText("REFERENCIA", 410f, 224f, labelPaint)
            canvas.drawText(payment.referenceNumber.take(18), 410f, 244f, valuePaint)
        }

        // Formula breakdown
        val formulaRect = RectF(40f, 290f, 555f, 505f)
        canvas.drawRoundRect(formulaRect, 12f, 12f, cardFill)
        canvas.drawRoundRect(formulaRect, 12f, 12f, borderPaint)

        canvas.drawText("DETALLE DEL CÁLCULO (USD)", 60f, 320f, labelPaint)

        var y = 352f
        fun drawRow(label: String, amount: String, bold: Boolean = false) {
            val paint = if (bold) boldValuePaint else valuePaint
            canvas.drawText(label, 60f, y, paint)
            val width = paint.measureText(amount)
            canvas.drawText(amount, 535f - width, y, paint)
            y += 28f
        }

        drawRow("Arriendo base mensual", formatUsd(payment.baseRentCents))
        drawRow("+ Cargos extra", formatUsd(payment.extraChargesCents))
        drawRow("− Descuentos aplicados", formatUsd(payment.discountsCents))
        canvas.drawLine(60f, y - 12f, 535f, y - 12f, borderPaint)
        y += 8f
        drawRow("Total a cobrar", formatUsd(payment.totalDueCents), bold = true)
        drawRow("Monto abonado / recibido", formatUsd(payment.amountPaidCents), bold = true)
        drawRow("Saldo pendiente", formatUsd(payment.balanceDueCents), bold = true)

        // Status highlight pill
        val dueStatus = evaluateAutomaticDueStatus(
            totalDueCents = payment.totalDueCents,
            amountPaidCents = payment.amountPaidCents,
            dueDateIso = payment.dueDate
        )
        val statusRect = RectF(40f, 530f, 555f, 608f)
        canvas.drawRoundRect(statusRect, 12f, 12f, cardFill)
        canvas.drawRoundRect(statusRect, 12f, 12f, borderPaint)

        canvas.drawText("MONTO RECIBIDO", 60f, 556f, labelPaint)
        canvas.drawText("${formatUsd(payment.amountPaidCents)} USD", 60f, 588f, totalBigPaint)

        val badgePaint = if (payment.balanceDueCents == 0L) emeraldPaint else goldPaint
        canvas.drawText("ESTADO: ${dueStatus.label.uppercase()}", 330f, 578f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = badgePaint.color
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        })

        if (payment.manualNotes.isNotBlank()) {
            canvas.drawText("NOTAS DEL PROPIETARIO", 40f, 646f, labelPaint)
            canvas.drawText(payment.manualNotes.take(90), 40f, 668f, valuePaint)
        }

        // Footer
        canvas.drawLine(40f, 780f, 555f, 780f, borderPaint)
        canvas.drawText("Generado con RentaFácil • Emisión: ${todayIsoDate()}", 40f, 804f, labelPaint)
    }

    private fun drawMonthlySummaryPage(
        canvas: Canvas,
        period: String,
        totalCollectedCents: Long,
        totalPendingCents: Long,
        totalExpensesCents: Long,
        netProfitCents: Long,
        payments: List<Payment>,
        expenses: List<Expense>,
        tenantNames: Map<String, String>,
        propertyNames: Map<String, String>,
        unitLabels: Map<String, String>
    ) {
        val bgHeader = Paint().apply { color = Color.parseColor("#0B1324") }
        val accentLine = Paint().apply { color = Color.parseColor("#06B6D4") }
        val cardFill = Paint().apply { color = Color.parseColor("#F8FAFC") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#DCE5F2")
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        val titleWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 12f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 10.5f
        }

        // Header
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 96f, bgHeader)
        canvas.drawRect(0f, 92f, PAGE_WIDTH.toFloat(), 96f, accentLine)
        canvas.drawText("RentaFácil — Resumen Mensual", 36f, 44f, titleWhite)
        canvas.drawText("Periodo: ${formatPeriodSpanish(period)} ($period)  •  Moneda: USD", 36f, 70f, subWhite)

        // 4 KPI Boxes
        val kpis = listOf(
            Triple("COBRADO", formatUsd(totalCollectedCents), Color.parseColor("#059669")),
            Triple("PENDIENTE", formatUsd(totalPendingCents), Color.parseColor("#D97706")),
            Triple("GASTOS", formatUsd(totalExpensesCents), Color.parseColor("#E11D48")),
            Triple("GANANCIA NETA", formatUsd(netProfitCents), Color.parseColor("#0891B2"))
        )
        val boxWidth = 124f
        kpis.forEachIndexed { idx, (label, amount, color) ->
            val left = 36f + idx * (boxWidth + 9f)
            val rect = RectF(left, 114f, left + boxWidth, 176f)
            canvas.drawRoundRect(rect, 10f, 10f, cardFill)
            canvas.drawRoundRect(rect, 10f, 10f, borderPaint)
            canvas.drawText(label, left + 10f, 134f, labelPaint)
            canvas.drawText(amount, left + 10f, 160f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                textSize = 15f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            })
        }

        // Payments Table
        var y = 210f
        canvas.drawText("DETALLE DE COBROS (${payments.size})", 36f, y, sectionPaint)
        y += 18f
        canvas.drawText("Folio", 36f, y, labelPaint)
        canvas.drawText("Inquilino / Unidad", 145f, y, labelPaint)
        canvas.drawText("Método", 335f, y, labelPaint)
        canvas.drawText("Cobrado", 445f, y, labelPaint)
        canvas.drawText("Saldo", 515f, y, labelPaint)
        y += 8f
        canvas.drawLine(36f, y, 559f, y, borderPaint)
        y += 16f

        if (payments.isEmpty()) {
            canvas.drawText("No se registraron cobros en este periodo.", 36f, y, rowPaint)
            y += 22f
        } else {
            payments.take(12).forEach { p ->
                val tenant = tenantNames[p.tenantId] ?: "Inquilino"
                val unit = unitLabels[p.unitId] ?: ""
                canvas.drawText(p.folio.take(16), 36f, y, rowPaint)
                canvas.drawText("$tenant ($unit)".take(28), 145f, y, rowPaint)
                canvas.drawText(p.methodEnum().label.take(16), 335f, y, rowPaint)
                canvas.drawText(formatUsd(p.amountPaidCents), 445f, y, rowPaint)
                canvas.drawText(formatUsd(p.balanceDueCents), 515f, y, rowPaint)
                y += 19f
            }
        }

        // Expenses Table
        y += 18f
        canvas.drawText("GASTOS DE SERVICIOS (${expenses.size})", 36f, y, sectionPaint)
        y += 18f
        canvas.drawText("Fecha", 36f, y, labelPaint)
        canvas.drawText("Servicio", 112f, y, labelPaint)
        canvas.drawText("Propiedad", 230f, y, labelPaint)
        canvas.drawText("Pagado por", 385f, y, labelPaint)
        canvas.drawText("Monto", 505f, y, labelPaint)
        y += 8f
        canvas.drawLine(36f, y, 559f, y, borderPaint)
        y += 16f

        if (expenses.isEmpty()) {
            canvas.drawText("No se registraron gastos de servicios en este periodo.", 36f, y, rowPaint)
        } else {
            expenses.take(10).forEach { e ->
                val prop = propertyNames[e.propertyId] ?: "Propiedad"
                canvas.drawText(e.paymentDate, 36f, y, rowPaint)
                canvas.drawText(e.categoryEnum().label.take(18), 112f, y, rowPaint)
                canvas.drawText(prop.take(22), 230f, y, rowPaint)
                canvas.drawText(e.paidByEnum().label.take(18), 385f, y, rowPaint)
                canvas.drawText(formatUsd(e.amountCents), 505f, y, rowPaint)
                y += 19f
            }
        }

        canvas.drawLine(36f, 790f, 559f, 790f, borderPaint)
        canvas.drawText("RentaFácil • Resumen financiero generado el ${todayIsoDate()}", 36f, 812f, labelPaint)
    }

    private fun savePdfToCache(context: Context, fileName: String, document: PdfDocument): File {
        val dir = File(context.cacheDir, "pdfs")
        if (!dir.exists()) dir.mkdirs()
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val file = File(dir, safeName)
        FileOutputStream(file).use { out ->
            document.writeTo(out)
        }
        return file
    }

    private fun sharePdfFile(context: Context, file: File, subject: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Compartir documento PDF"))
    }
}
