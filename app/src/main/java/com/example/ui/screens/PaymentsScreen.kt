package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MonthlyChargeItem
import com.example.data.Payment
import com.example.data.PaymentFilter
import com.example.data.PaymentMethod
import com.example.data.evaluateAutomaticDueStatus
import com.example.data.formatPeriodSpanish
import com.example.data.formatUsd
import com.example.data.todayIsoDate
import com.example.integrations.PdfGenerator
import com.example.integrations.buildWhatsAppConfirmationMessage
import com.example.integrations.buildWhatsAppReminderMessage
import com.example.integrations.openGoogleCalendarReminder
import com.example.integrations.openWhatsAppWithMessage
import com.example.ui.components.AutomaticDueBadge
import com.example.ui.components.ConfirmDangerDialog
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.FormulaBlock
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassTextField
import com.example.ui.components.UsdCurrencyInputField
import com.example.ui.theme.FormulaMonoStyle
import com.example.ui.theme.LocalRentaFacilColors
import com.example.viewmodel.RentaFacilUiState

@Composable
fun PaymentsScreen(
    uiState: RentaFacilUiState,
    onSelectFilter: (PaymentFilter) -> Unit,
    onOpenCollectPicker: () -> Unit,
    onCollectForItem: (MonthlyChargeItem) -> Unit,
    onDeletePayment: (String) -> Unit
) {
    val colors = LocalRentaFacilColors.current
    val context = LocalContext.current
    var deletingPayment by remember { mutableStateOf<Payment?>(null) }

    val counts = remember(uiState.monthlyCharges) {
        mapOf(
            PaymentFilter.TODOS to uiState.monthlyCharges.size,
            PaymentFilter.ATRASADOS to uiState.monthlyCharges.count { it.isOverdue },
            PaymentFilter.POR_VENCER to uiState.monthlyCharges.count { !it.isPaid && !it.isOverdue && !it.isPartial },
            PaymentFilter.PARCIALES to uiState.monthlyCharges.count { it.isPartial },
            PaymentFilter.PAGADOS to uiState.monthlyCharges.count { it.isPaid }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cobros mensuales",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "${formatPeriodSpanish(uiState.selectedPeriod)} • Cobrado ${formatUsd(uiState.kpis.totalCollectedCents)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                Button(
                    onClick = onOpenCollectPicker,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.terracotta, contentColor = colors.onTerracotta),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("payments_collect_button")
                ) {
                    Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Cobrar")
                }
            }
        }

        // Filter row
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                PaymentFilter.entries.forEach { filter ->
                    val count = counts[filter] ?: 0
                    val selected = uiState.selectedPaymentFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectFilter(filter) },
                        label = { Text("${filter.label} ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = when (filter) {
                                PaymentFilter.ATRASADOS -> colors.coralContainer
                                PaymentFilter.PAGADOS -> colors.emeraldContainer
                                PaymentFilter.PARCIALES -> colors.goldContainer
                                else -> colors.cyanContainer
                            },
                            selectedLabelColor = when (filter) {
                                PaymentFilter.ATRASADOS -> colors.coralSoft
                                PaymentFilter.PAGADOS -> colors.emeraldSoft
                                PaymentFilter.PARCIALES -> colors.gold
                                else -> colors.cyanSoft
                            }
                        ),
                        modifier = Modifier.testTag("filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        if (uiState.filteredCharges.isEmpty()) {
            item {
                EmptyStateGlassCard(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "No hay cobros en esta categoría",
                    subtitle = if (uiState.monthlyCharges.isEmpty()) {
                        "Registra inquilinos activos o usa el botón Cobrar para crear tu primer recibo del periodo."
                    } else {
                        "Cambia el filtro superior para ver los demás cobros de ${formatPeriodSpanish(uiState.selectedPeriod)}."
                    },
                    actionLabel = if (uiState.tenants.any { it.contractStatus == "ACTIVO" }) "Cobrar ahora" else null,
                    onAction = if (uiState.tenants.any { it.contractStatus == "ACTIVO" }) onOpenCollectPicker else null
                )
            }
        } else {
            items(uiState.filteredCharges, key = { it.tenant.id + it.period }) { item ->
                ChargeReceiptCard(
                    item = item,
                    onCollectOrEdit = { onCollectForItem(item) },
                    onSharePdf = {
                        item.recordedPayment?.let { payment ->
                            PdfGenerator.generateAndShareReceiptPdf(
                                context = context,
                                payment = payment,
                                tenantName = item.tenant.fullName,
                                propertyName = item.propertyName,
                                unitLabel = item.unitCode
                            )
                        }
                    },
                    onWhatsApp = {
                        val recorded = item.recordedPayment
                        val message = if (item.isPaid && recorded != null) {
                            buildWhatsAppConfirmationMessage(
                                tenantName = item.tenant.fullName,
                                period = item.period,
                                unitLabel = item.unitCode,
                                payment = recorded
                            )
                        } else {
                            buildWhatsAppReminderMessage(
                                tenantName = item.tenant.fullName,
                                period = item.period,
                                unitLabel = item.unitCode,
                                balanceDueCents = item.balanceDueCents,
                                dueStatus = item.dueStatus
                            )
                        }
                        openWhatsAppWithMessage(context, item.tenant.phone, message)
                    },
                    onCalendar = {
                        openGoogleCalendarReminder(
                            context = context,
                            tenantName = item.tenant.fullName,
                            propertyName = item.propertyName,
                            unitLabel = item.unitCode,
                            phone = item.tenant.phone,
                            totalAmountCents = item.totalDueCents,
                            dueDateIso = item.dueDateIso,
                            frequency = item.tenant.frequencyEnum(),
                            dueDay = item.tenant.dueDay.toInt(),
                            extraNote = item.recordedPayment?.folio?.let { "Folio: $it" } ?: ""
                        )
                    },
                    onDelete = item.recordedPayment?.let { p -> { deletingPayment = p } }
                )
            }
        }
    }

    deletingPayment?.let { payment ->
        ConfirmDangerDialog(
            title = "Eliminar registro de cobro",
            message = "¿Confirmas eliminar el comprobante ${payment.folio} por ${formatUsd(payment.amountPaidCents)}?",
            confirmLabel = "Eliminar",
            onConfirm = {
                onDeletePayment(payment.id)
                deletingPayment = null
            },
            onDismiss = { deletingPayment = null }
        )
    }
}

@Composable
private fun ChargeReceiptCard(
    item: MonthlyChargeItem,
    onCollectOrEdit: () -> Unit,
    onSharePdf: () -> Unit,
    onWhatsApp: () -> Unit,
    onCalendar: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val colors = LocalRentaFacilColors.current
    val recorded = item.recordedPayment
    val progress = if (item.totalDueCents > 0L) {
        (item.amountPaidCents.toFloat() / item.totalDueCents.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val borderColor = when {
        item.isOverdue -> colors.coral.copy(alpha = 0.55f)
        item.isPaid -> colors.emerald.copy(alpha = 0.45f)
        item.isPartial -> colors.gold.copy(alpha = 0.5f)
        else -> colors.cardBorder
    }

    GlassCard(borderColor = borderColor, modifier = Modifier.fillMaxWidth()) {
        // Header: Folio + Automatic Due Badge (strictly separate from manual notes)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            AutomaticDueBadge(dueStatus = item.dueStatus)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (recorded != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.navPill,
                        border = BorderStroke(1.dp, colors.cardBorder)
                    ) {
                        Text(
                            text = recorded.folio,
                            style = FormulaMonoStyle,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    Text(
                        text = "Sin registro",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar cobro", tint = colors.coralSoft, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.tenant.fullName,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.propertyName} • Unidad ${item.unitCode} • Vence ${item.dueDateIso}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatUsd(item.totalDueCents),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (item.balanceDueCents == 0L) "Pagado completo"
                    else "Saldo: ${formatUsd(item.balanceDueCents)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (item.balanceDueCents == 0L) colors.emeraldSoft else colors.coralSoft
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // FormulaBlock (#F2EBE0) containing progress bar & DM Mono financial breakdown
        val base = recorded?.baseRentCents ?: item.tenant.baseRentCents
        val extras = recorded?.extraChargesCents ?: item.tenant.extraChargesCents
        val discounts = recorded?.discountsCents ?: item.tenant.discountsCents
        FormulaBlock(modifier = Modifier.fillMaxWidth()) {
            LinearProgressIndicator(
                progress = { progress },
                color = when {
                    item.isPaid -> colors.emerald
                    item.isPartial -> colors.gold
                    else -> colors.coral
                },
                trackColor = colors.cardBorderSubtle,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Base ${formatUsd(base)} + Extras ${formatUsd(extras)} − Desc. ${formatUsd(discounts)} = ${formatUsd(item.totalDueCents)}",
                style = FormulaMonoStyle,
                color = colors.textPrimary
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Abonado: ${formatUsd(item.amountPaidCents)}" +
                    if (recorded != null) " • ${recorded.methodEnum().label}" +
                        (if (recorded.referenceNumber.isNotBlank()) " • Ref: ${recorded.referenceNumber}" else "")
                    else "",
                style = FormulaMonoStyle,
                color = colors.textSecondary
            )
        }

        if (recorded != null && recorded.manualNotes.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.navPill,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Nota del propietario: ${recorded.manualNotes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = colors.cardBorderSubtle)
        Spacer(Modifier.height(10.dp))

        // Card Actions
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = onCollectOrEdit,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (item.isPaid) colors.navPill else colors.terracotta,
                    contentColor = if (item.isPaid) colors.textPrimary else colors.onTerracotta
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
            ) {
                Text(
                    text = when {
                        item.isPaid -> "Editar recibo"
                        item.isPartial -> "Abonar saldo"
                        else -> "Cobrar"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1
                )
            }

            if (recorded != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.terracottaContainer,
                    border = BorderStroke(1.dp, colors.terracotta.copy(alpha = 0.3f))
                ) {
                    IconButton(onClick = onSharePdf, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Compartir recibo PDF", tint = colors.terracotta, modifier = Modifier.size(19.dp))
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = colors.emeraldContainer,
                border = BorderStroke(1.dp, colors.emerald.copy(alpha = 0.3f))
            ) {
                IconButton(onClick = onWhatsApp, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Rounded.Chat, contentDescription = "WhatsApp", tint = colors.emerald, modifier = Modifier.size(19.dp))
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.goldContainer,
                border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.4f))
            ) {
                IconButton(onClick = onCalendar, modifier = Modifier.size(42.dp)) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = "Google Calendar", tint = colors.gold, modifier = Modifier.size(19.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PaymentRegistrationSheet(
    chargeItem: MonthlyChargeItem,
    suggestedFolio: String,
    onSavePayment: (Payment) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalRentaFacilColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val existing = chargeItem.recordedPayment

    val folio = existing?.folio?.ifBlank { suggestedFolio } ?: suggestedFolio
    var baseRentCents by remember { mutableLongStateOf(existing?.baseRentCents ?: chargeItem.tenant.baseRentCents) }
    var extraChargesCents by remember { mutableLongStateOf(existing?.extraChargesCents ?: chargeItem.tenant.extraChargesCents) }
    var discountsCents by remember { mutableLongStateOf(existing?.discountsCents ?: chargeItem.tenant.discountsCents) }

    val totalDueCents = (baseRentCents + extraChargesCents - discountsCents).coerceAtLeast(0L)
    var amountPaidCents by remember {
        mutableLongStateOf(existing?.amountPaidCents ?: totalDueCents)
    }
    val balanceDueCents = (totalDueCents - amountPaidCents).coerceAtLeast(0L)

    var paymentMethod by remember {
        mutableStateOf(existing?.methodEnum() ?: PaymentMethod.TRANSFERENCIA_BANCARIA)
    }
    var referenceNumber by remember { mutableStateOf(existing?.referenceNumber ?: "") }
    var paymentDate by remember { mutableStateOf(existing?.paymentDate?.ifBlank { todayIsoDate() } ?: todayIsoDate()) }
    var manualNotes by remember { mutableStateOf(existing?.manualNotes ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val liveDueStatus = remember(totalDueCents, amountPaidCents, chargeItem.dueDateIso) {
        evaluateAutomaticDueStatus(
            totalDueCents = totalDueCents,
            amountPaidCents = amountPaidCents,
            dueDateIso = chargeItem.dueDateIso
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardSurface
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (existing == null) "Registrar cobro" else "Actualizar cobro",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "${chargeItem.tenant.fullName} • ${chargeItem.propertyName} (${chargeItem.unitCode})",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                Surface(shape = RoundedCornerShape(50), color = colors.goldContainer) {
                    Text(
                        text = folio,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.gold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Automatic Due Status Indicator (completely separate from owner's manual notes)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.cardElevated,
                border = BorderStroke(1.dp, colors.cardBorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Column {
                        Text(
                            text = "Estado automático (fecha corte ${chargeItem.dueDateIso})",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                        Spacer(Modifier.height(4.dp))
                        AutomaticDueBadge(dueStatus = liveDueStatus)
                    }
                    Text(
                        text = formatPeriodSpanish(chargeItem.period),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.cyanSoft
                    )
                }
            }

            // Transparent live formula
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.emeraldContainer.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, colors.emerald.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "FÓRMULA TRANSPARENTE",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.emeraldSoft
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${formatUsd(baseRentCents)} + ${formatUsd(extraChargesCents)} − ${formatUsd(discountsCents)} = ${formatUsd(totalDueCents)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Abonado: ${formatUsd(amountPaidCents)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.emeraldSoft
                        )
                        Text(
                            text = "Saldo pendiente: ${formatUsd(balanceDueCents)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (balanceDueCents == 0L) colors.emeraldSoft else colors.gold
                        )
                    }
                }
            }

            // Formula inputs (strict numeric keypad with automatic USD punctuation)
            UsdCurrencyInputField(
                cents = baseRentCents,
                onCentsChange = { baseRentCents = it },
                label = "Arriendo base",
                testTag = "pay_base_input"
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                UsdCurrencyInputField(
                    cents = extraChargesCents,
                    onCentsChange = { extraChargesCents = it },
                    label = "+ Extras opc.",
                    modifier = Modifier.weight(1f),
                    testTag = "pay_extras_input"
                )
                UsdCurrencyInputField(
                    cents = discountsCents,
                    onCentsChange = { discountsCents = it },
                    label = "− Descuentos",
                    modifier = Modifier.weight(1f),
                    testTag = "pay_discounts_input"
                )
            }

            // Amount Paid + Quick chips (Full payment vs Partial)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AssistChip(
                    onClick = { amountPaidCents = totalDueCents },
                    label = { Text("Pago completo (${formatUsd(totalDueCents)})") }
                )
                AssistChip(
                    onClick = { amountPaidCents = totalDueCents / 2L },
                    label = { Text("50%") }
                )
            }

            UsdCurrencyInputField(
                cents = amountPaidCents,
                onCentsChange = { amountPaidCents = it.coerceAtMost(totalDueCents) },
                label = "Monto cobrado / abonado *",
                supportingText = if (balanceDueCents == 0L) "Pago completo • Saldo $0.00" else "Abono parcial • Saldo restante ${formatUsd(balanceDueCents)}",
                testTag = "pay_amount_paid_input"
            )

            // Payment Method Selection
            Text("Método de pago", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaymentMethod.entries.forEach { method ->
                    FilterChip(
                        selected = paymentMethod == method,
                        onClick = { paymentMethod = method },
                        label = { Text(method.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.cyanContainer,
                            selectedLabelColor = colors.cyanSoft
                        ),
                        modifier = Modifier.testTag("method_${method.name.lowercase()}")
                    )
                }
            }

            // Animated highlighted optional card for Reference / Voucher Number
            AnimatedVisibility(
                visible = paymentMethod.supportsReference,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.cyanContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, colors.cyan.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = colors.cyanSoft,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Comprobante / Referencia (opcional)",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.cyanSoft
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        GlassTextField(
                            value = referenceNumber,
                            onValueChange = { referenceNumber = it },
                            label = "Número de referencia / comprobante",
                            placeholder = "Ej. PICH-847291 o DEUNA-4091",
                            testTag = "pay_reference_input"
                        )
                    }
                }
            }

            GlassTextField(
                value = paymentDate,
                onValueChange = { paymentDate = it.take(10) },
                label = "Fecha de pago (AAAA-MM-DD)",
                testTag = "pay_date_input"
            )

            // Owner's optional manual notes (completely separate from automatic overdue engine)
            GlassTextField(
                value = manualNotes,
                onValueChange = { manualNotes = it },
                label = "Notas manuales del propietario (opcional)",
                placeholder = "Ej. Acordó completar el saldo el sábado...",
                singleLine = false,
                imeAction = ImeAction.Done,
                testTag = "pay_manual_notes_input"
            )

            validationError?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = colors.coralSoft)
            }

            Button(
                onClick = {
                    val dateRegex = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
                    if (!dateRegex.matches(paymentDate.trim())) {
                        validationError = "Usa el formato AAAA-MM-DD para la fecha de pago."
                        return@Button
                    }
                    onSavePayment(
                        Payment(
                            id = existing?.id ?: "",
                            period = chargeItem.period,
                            tenantId = chargeItem.tenant.id,
                            propertyId = chargeItem.tenant.propertyId,
                            unitId = chargeItem.tenant.unitId,
                            folio = folio,
                            baseRentCents = baseRentCents,
                            extraChargesCents = extraChargesCents,
                            discountsCents = discountsCents,
                            totalDueCents = totalDueCents,
                            amountPaidCents = amountPaidCents,
                            balanceDueCents = balanceDueCents,
                            paymentMethod = paymentMethod.code,
                            referenceNumber = if (paymentMethod.supportsReference) referenceNumber.trim() else "",
                            paymentDate = paymentDate.trim(),
                            dueDate = chargeItem.dueDateIso,
                            manualNotes = manualNotes.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.terracotta, contentColor = colors.onTerracotta),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_save_payment_button")
            ) {
                Text(
                    text = if (balanceDueCents == 0L) "Confirmar cobro completo" else "Guardar abono parcial",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
