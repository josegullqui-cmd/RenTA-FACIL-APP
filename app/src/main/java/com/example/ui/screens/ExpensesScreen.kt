package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Villa
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.ExpensePaidBy
import com.example.data.Property
import com.example.data.formatPeriodSpanish
import com.example.data.formatUsd
import com.example.data.todayIsoDate
import com.example.integrations.PdfGenerator
import com.example.ui.components.ConfirmDangerDialog
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassTextField
import com.example.ui.components.HeroEspressoCard
import com.example.ui.components.UsdCurrencyInputField
import com.example.ui.theme.FormulaMonoStyle
import com.example.ui.theme.LocalRentaFacilColors
import com.example.viewmodel.RentaFacilUiState

@Composable
fun ExpensesScreen(
    uiState: RentaFacilUiState,
    onSaveExpense: (Expense) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onGoToProperties: () -> Unit
) {
    val colors = LocalRentaFacilColors.current
    val context = LocalContext.current

    var showExpenseForm by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<Expense?>(null) }
    var deletingExpense by remember { mutableStateOf<Expense?>(null) }

    val propertyNames = remember(uiState.properties) { uiState.properties.associate { it.id to it.name } }
    val tenantNames = remember(uiState.tenants) { uiState.tenants.associate { it.id to it.fullName } }
    val unitLabels = remember(uiState.units) { uiState.units.associate { it.id to it.code } }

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
                        text = "Gastos de servicios",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "${formatPeriodSpanish(uiState.selectedPeriod)} • Propietario: ${formatUsd(uiState.kpis.totalExpensesCents)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                Button(
                    onClick = {
                        editingExpense = null
                        showExpenseForm = true
                    },
                    enabled = uiState.properties.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.terracotta, contentColor = colors.onTerracotta),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("add_expense_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Gasto")
                }
            }
        }

        // Monthly Summary PDF Export Hero Espresso Card
        item {
            HeroEspressoCard(
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "REPORTE MENSUAL · ${formatPeriodSpanish(uiState.selectedPeriod).uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.heroSubtext
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Resumen Mensual PDF",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.heroText
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Ingresos ${formatUsd(uiState.kpis.totalCollectedCents)} • Gastos ${formatUsd(uiState.kpis.totalExpensesCents)} • Neto ${formatUsd(uiState.kpis.netProfitCents)}",
                    style = FormulaMonoStyle,
                    color = colors.heroSubtext
                )
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        PdfGenerator.generateAndShareMonthlySummaryPdf(
                            context = context,
                            period = uiState.selectedPeriod,
                            totalCollectedCents = uiState.kpis.totalCollectedCents,
                            totalPendingCents = uiState.kpis.totalPendingCents,
                            totalExpensesCents = uiState.kpis.totalExpensesCents,
                            netProfitCents = uiState.kpis.netProfitCents,
                            payments = uiState.periodPayments,
                            expenses = uiState.periodExpenses,
                            tenantNames = tenantNames,
                            propertyNames = propertyNames,
                            unitLabels = unitLabels
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.heroCta,
                        contentColor = if (colors.isDark) colors.onTerracotta else Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("export_monthly_pdf_button")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Generar y compartir Resumen PDF", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (uiState.properties.isEmpty()) {
            item {
                EmptyStateGlassCard(
                    icon = Icons.Rounded.Receipt,
                    title = "Crea una propiedad primero",
                    subtitle = "Los gastos de luz, agua, internet, gas y áreas comunes se asocian a cada una de tus propiedades.",
                    actionLabel = "Ir a Propiedades",
                    onAction = onGoToProperties
                )
            }
        } else if (uiState.periodExpenses.isEmpty()) {
            item {
                EmptyStateGlassCard(
                    icon = Icons.Rounded.Bolt,
                    title = "Sin gastos registrados en ${formatPeriodSpanish(uiState.selectedPeriod)}",
                    subtitle = "Lleva control exacto de planillas de luz, agua, fibra, teléfono, gas y mantenimiento para calcular tu ganancia neta real.",
                    actionLabel = "Registrar primer gasto",
                    onAction = {
                        editingExpense = null
                        showExpenseForm = true
                    }
                )
            }
        } else {
            items(uiState.periodExpenses, key = { it.id }) { expense ->
                val propName = propertyNames[expense.propertyId] ?: "Propiedad"
                val isOwnerPaid = expense.paidByEnum() == ExpensePaidBy.PROPIETARIO

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isOwnerPaid) colors.coralContainer else colors.cyanContainer)
                        ) {
                            Icon(
                                imageVector = categoryIcon(expense.categoryEnum()),
                                contentDescription = null,
                                tint = if (isOwnerPaid) colors.coralSoft else colors.cyanSoft,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = expense.categoryEnum().label,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "$propName • ${expense.paymentDate}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            Spacer(Modifier.height(4.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isOwnerPaid) colors.coralContainer else colors.emeraldContainer
                            ) {
                                Text(
                                    text = expense.paidByEnum().label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isOwnerPaid) colors.coralSoft else colors.emeraldSoft,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            if (expense.meterReference.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Medidor / Cuenta: ${expense.meterReference}",
                                    style = FormulaMonoStyle,
                                    color = colors.textMuted
                                )
                            }
                            if (expense.notes.isNotBlank()) {
                                Text(
                                    text = expense.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = formatUsd(expense.amountCents),
                                style = MaterialTheme.typography.titleLarge,
                                color = if (isOwnerPaid) colors.coralSoft else colors.cyanSoft,
                                fontWeight = FontWeight.Bold
                            )
                            Row {
                                IconButton(
                                    onClick = {
                                        editingExpense = expense
                                        showExpenseForm = true
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Editar gasto", tint = colors.cyanSoft, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { deletingExpense = expense },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar gasto", tint = colors.coralSoft, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExpenseForm) {
        ExpenseFormSheet(
            period = uiState.selectedPeriod,
            properties = uiState.properties,
            initial = editingExpense,
            onSave = {
                onSaveExpense(it)
                showExpenseForm = false
                editingExpense = null
            },
            onDismiss = {
                showExpenseForm = false
                editingExpense = null
            }
        )
    }

    deletingExpense?.let { exp ->
        ConfirmDangerDialog(
            title = "Eliminar gasto",
            message = "¿Deseas eliminar el gasto de ${exp.categoryEnum().label} por ${formatUsd(exp.amountCents)}?",
            confirmLabel = "Eliminar",
            onConfirm = {
                onDeleteExpense(exp.id)
                deletingExpense = null
            },
            onDismiss = { deletingExpense = null }
        )
    }
}

private fun categoryIcon(category: ExpenseCategory): ImageVector = when (category) {
    ExpenseCategory.LUZ_ELECTRICA -> Icons.Rounded.Bolt
    ExpenseCategory.AGUA_POTABLE -> Icons.Rounded.WaterDrop
    ExpenseCategory.INTERNET_FIBRA -> Icons.Rounded.Router
    ExpenseCategory.TELEFONO_FIJO -> Icons.Rounded.Phone
    ExpenseCategory.GAS -> Icons.Rounded.LocalFireDepartment
    ExpenseCategory.AREAS_COMUNES -> Icons.Rounded.Villa
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ExpenseFormSheet(
    period: String,
    properties: List<Property>,
    initial: Expense?,
    onSave: (Expense) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalRentaFacilColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedPropertyId by remember { mutableStateOf(initial?.propertyId ?: properties.firstOrNull()?.id ?: "") }
    var category by remember { mutableStateOf(initial?.categoryEnum() ?: ExpenseCategory.LUZ_ELECTRICA) }
    var amountCents by remember { mutableLongStateOf(initial?.amountCents ?: 0L) }
    var paymentDate by remember { mutableStateOf(initial?.paymentDate?.ifBlank { todayIsoDate() } ?: todayIsoDate()) }
    var meterReference by remember { mutableStateOf(initial?.meterReference ?: "") }
    var paidBy by remember { mutableStateOf(initial?.paidByEnum() ?: ExpensePaidBy.PROPIETARIO) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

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
            Text(
                text = if (initial == null) "Nuevo gasto de servicio" else "Editar gasto",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary
            )

            Text("Propiedad *", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                properties.forEach { prop ->
                    FilterChip(
                        selected = selectedPropertyId == prop.id,
                        onClick = { selectedPropertyId = prop.id },
                        label = { Text(prop.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.cyanContainer,
                            selectedLabelColor = colors.cyanSoft
                        )
                    )
                }
            }

            Text("Categoría del servicio", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExpenseCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.goldContainer,
                            selectedLabelColor = colors.gold
                        )
                    )
                }
            }

            UsdCurrencyInputField(
                cents = amountCents,
                onCentsChange = { amountCents = it },
                label = "Monto del gasto *",
                supportingText = "Teclado numérico • Puntuación automática ($ USD)",
                testTag = "expense_amount_input"
            )

            GlassTextField(
                value = paymentDate,
                onValueChange = { paymentDate = it.take(10) },
                label = "Fecha de pago (AAAA-MM-DD)",
                testTag = "expense_date_input"
            )

            GlassTextField(
                value = meterReference,
                onValueChange = { meterReference = it },
                label = "Referencia de medidor / planilla (opcional)",
                placeholder = "Ej. EEQ-204981",
                testTag = "expense_meter_input"
            )

            Text("Pagado por", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExpensePaidBy.entries.forEach { pb ->
                    FilterChip(
                        selected = paidBy == pb,
                        onClick = { paidBy = pb },
                        label = { Text(pb.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.emeraldContainer,
                            selectedLabelColor = colors.emeraldSoft
                        )
                    )
                }
            }

            GlassTextField(
                value = notes,
                onValueChange = { notes = it },
                label = "Notas (opcional)",
                singleLine = false,
                imeAction = ImeAction.Done,
                testTag = "expense_notes_input"
            )

            validationError?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = colors.coralSoft)
            }

            Button(
                onClick = {
                    val dateRegex = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
                    when {
                        selectedPropertyId.isBlank() -> {
                            validationError = "Selecciona una propiedad."
                            return@Button
                        }
                        amountCents <= 0L -> {
                            validationError = "Ingresa un monto mayor a $0.00."
                            return@Button
                        }
                        !dateRegex.matches(paymentDate.trim()) -> {
                            validationError = "Usa el formato AAAA-MM-DD para la fecha."
                            return@Button
                        }
                    }
                    onSave(
                        Expense(
                            id = initial?.id ?: "",
                            period = initial?.period ?: period,
                            propertyId = selectedPropertyId,
                            category = category.code,
                            amountCents = amountCents,
                            paymentDate = paymentDate.trim(),
                            meterReference = meterReference.trim(),
                            paidBy = paidBy.code,
                            notes = notes.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.terracotta, contentColor = colors.onTerracotta),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_expense_button")
            ) {
                Text(if (initial == null) "Guardar gasto" else "Actualizar gasto", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
