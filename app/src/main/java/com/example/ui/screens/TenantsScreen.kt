package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BillingFrequency
import com.example.data.ContractStatus
import com.example.data.DepositStatus
import com.example.data.Property
import com.example.data.PropertyUnit
import com.example.data.Tenant
import com.example.data.UnitStatus
import com.example.data.computeDueDateForPeriod
import com.example.data.formatUsd
import com.example.data.todayIsoDate
import com.example.integrations.buildWhatsAppQuickGreeting
import com.example.integrations.dialTenantPhone
import com.example.integrations.openGoogleCalendarReminder
import com.example.integrations.openWhatsAppWithMessage
import com.example.ui.components.ConfirmDangerDialog
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.FormulaBlock
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassTextField
import com.example.ui.components.PhoneInputField
import com.example.ui.components.StrictIntegerInputField
import com.example.ui.components.UsdCurrencyInputField
import com.example.ui.theme.FormulaMonoStyle
import com.example.ui.theme.LocalRentaFacilColors
import com.example.viewmodel.RentaFacilUiState

@Composable
fun TenantsScreen(
    uiState: RentaFacilUiState,
    onSaveTenant: (Tenant, String?) -> Unit,
    onEndLease: (Tenant) -> Unit,
    onCollectForTenant: (Tenant) -> Unit,
    onGoToProperties: () -> Unit
) {
    val colors = LocalRentaFacilColors.current
    val context = LocalContext.current

    var showTenantForm by remember { mutableStateOf(false) }
    var editingTenant by remember { mutableStateOf<Tenant?>(null) }
    var endingTenant by remember { mutableStateOf<Tenant?>(null) }
    var showEndedContracts by remember { mutableStateOf(false) }

    val propertyById = remember(uiState.properties) { uiState.properties.associateBy { it.id } }
    val unitById = remember(uiState.units) { uiState.units.associateBy { it.id } }

    val visibleTenants = remember(uiState.tenants, showEndedContracts) {
        if (showEndedContracts) uiState.tenants
        else uiState.tenants.filter { it.contractStatusEnum() == ContractStatus.ACTIVO }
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
                        text = "Inquilinos y contratos",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "${uiState.tenants.count { it.contractStatusEnum() == ContractStatus.ACTIVO }} activo(s) • ${uiState.tenants.count { it.contractStatusEnum() == ContractStatus.FINALIZADO }} finalizado(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                Button(
                    onClick = {
                        editingTenant = null
                        showTenantForm = true
                    },
                    enabled = uiState.units.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.terracotta, contentColor = colors.onTerracotta),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("add_tenant_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Nuevo")
                }
            }
        }

        if (uiState.tenants.any { it.contractStatusEnum() == ContractStatus.FINALIZADO }) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !showEndedContracts,
                        onClick = { showEndedContracts = false },
                        label = { Text("Activos") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.emeraldContainer,
                            selectedLabelColor = colors.emeraldSoft
                        )
                    )
                    FilterChip(
                        selected = showEndedContracts,
                        onClick = { showEndedContracts = true },
                        label = { Text("Ver todos (con finalizados)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.cyanContainer,
                            selectedLabelColor = colors.cyanSoft
                        )
                    )
                }
            }
        }

        if (uiState.units.isEmpty()) {
            item {
                EmptyStateGlassCard(
                    icon = Icons.Rounded.People,
                    title = "Primero crea una propiedad y sus unidades",
                    subtitle = "Para asignar un inquilino necesitas al menos una unidad creada en la pestaña Propiedades.",
                    actionLabel = "Ir a Propiedades",
                    onAction = onGoToProperties
                )
            }
        } else if (visibleTenants.isEmpty()) {
            item {
                EmptyStateGlassCard(
                    icon = Icons.Rounded.People,
                    title = "Sin inquilinos activos",
                    subtitle = "Registra un inquilino con datos esenciales: teléfono, unidad, día de corte, garantía y fórmula de arriendo.",
                    actionLabel = "Registrar inquilino",
                    onAction = {
                        editingTenant = null
                        showTenantForm = true
                    }
                )
            }
        } else {
            items(visibleTenants, key = { it.id }) { tenant ->
                val propName = propertyById[tenant.propertyId]?.name ?: "Propiedad"
                val unitCode = unitById[tenant.unitId]?.code ?: "Unidad"
                val isActive = tenant.contractStatusEnum() == ContractStatus.ACTIVO

                GlassCard(
                    borderColor = if (isActive) colors.cardBorder else colors.cardBorderSubtle,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = tenant.fullName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isActive) colors.emeraldContainer else colors.cardElevated
                                ) {
                                    Text(
                                        text = tenant.contractStatusEnum().label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isActive) colors.emeraldSoft else colors.textMuted,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "$propName • Unidad $unitCode",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.cyanSoft
                            )
                            Text(
                                text = "Tel: ${tenant.phone} • Corte día ${tenant.dueDay} (${tenant.frequencyEnum().label})",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            if (tenant.occupationOrEmail.isNotBlank()) {
                                Text(
                                    text = tenant.occupationOrEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted
                                )
                            }
                            if (tenant.referenceContact.isNotBlank()) {
                                val refPhone = if (tenant.referencePhone.isNotBlank()) " (${tenant.referencePhone})" else ""
                                Text(
                                    text = "Referencia: ${tenant.referenceContact}$refPhone",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                editingTenant = tenant
                                showTenantForm = true
                            }
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Editar inquilino", tint = colors.cyanSoft)
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Formula & Guarantee summary block (#F2EBE0 + DM Mono)
                    FormulaBlock(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Canon neto (${tenant.frequencyEnum().label})",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary
                            )
                            Text(
                                text = formatUsd(tenant.netMonthlyRentCents()),
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.emerald,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Base ${formatUsd(tenant.baseRentCents)} + Extras ${formatUsd(tenant.extraChargesCents)} − Desc. ${formatUsd(tenant.discountsCents)}",
                            style = FormulaMonoStyle,
                            color = colors.textPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Garantía: ${formatUsd(tenant.depositCents)} (${tenant.depositStatusEnum().label}) • Inicio: ${tenant.startDate}" +
                                if (tenant.endDate.isNotBlank()) " • Fin: ${tenant.endDate}" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    // Quick Actions: Call, WhatsApp, Calendar (8dp), Collect (Terracotta 12dp)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.oliveContainer,
                            border = BorderStroke(1.dp, colors.olive.copy(alpha = 0.3f))
                        ) {
                            IconButton(
                                onClick = { dialTenantPhone(context, tenant.phone) },
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("dial_tenant_${tenant.id}")
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = "Llamar", tint = colors.olive, modifier = Modifier.size(19.dp))
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.emeraldContainer,
                            border = BorderStroke(1.dp, colors.emerald.copy(alpha = 0.3f))
                        ) {
                            IconButton(
                                onClick = {
                                    openWhatsAppWithMessage(
                                        context,
                                        tenant.phone,
                                        buildWhatsAppQuickGreeting(tenant.fullName, unitCode, propName)
                                    )
                                },
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("whatsapp_tenant_${tenant.id}")
                            ) {
                                Icon(Icons.Rounded.Chat, contentDescription = "WhatsApp", tint = colors.emerald, modifier = Modifier.size(19.dp))
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.goldContainer,
                            border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.3f))
                        ) {
                            IconButton(
                                onClick = {
                                    val nextDue = computeDueDateForPeriod(uiState.selectedPeriod, tenant.dueDay.toInt())
                                    openGoogleCalendarReminder(
                                        context = context,
                                        tenantName = tenant.fullName,
                                        propertyName = propName,
                                        unitLabel = unitCode,
                                        phone = tenant.phone,
                                        totalAmountCents = tenant.netMonthlyRentCents(),
                                        dueDateIso = nextDue,
                                        frequency = tenant.frequencyEnum(),
                                        dueDay = tenant.dueDay.toInt()
                                    )
                                },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = "Agendar en Calendar", tint = colors.gold, modifier = Modifier.size(19.dp))
                            }
                        }

                        if (isActive) {
                            Button(
                                onClick = { onCollectForTenant(tenant) },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.terracotta, contentColor = colors.onTerracotta),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("collect_tenant_${tenant.id}")
                            ) {
                                Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Cobrar", maxLines = 1)
                            }
                        }
                    }

                    if (isActive) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { endingTenant = tenant },
                            border = BorderStroke(1.dp, colors.coral.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .testTag("end_lease_${tenant.id}")
                        ) {
                            Icon(Icons.Rounded.Logout, contentDescription = null, tint = colors.coralSoft, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Finalizar arriendo y liberar unidad", color = colors.coralSoft, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }

    if (showTenantForm) {
        TenantFormSheet(
            properties = uiState.properties,
            units = uiState.units,
            initial = editingTenant,
            onSave = { tenant, prevUnitId ->
                onSaveTenant(tenant, prevUnitId)
                showTenantForm = false
                editingTenant = null
            },
            onDismiss = {
                showTenantForm = false
                editingTenant = null
            }
        )
    }

    endingTenant?.let { tenant ->
        val unitCode = unitById[tenant.unitId]?.code ?: "la unidad"
        ConfirmDangerDialog(
            title = "Finalizar arriendo",
            message = "¿Deseas finalizar el contrato de ${tenant.fullName}? La unidad $unitCode pasará automáticamente a estado Disponible.",
            confirmLabel = "Finalizar y liberar",
            onConfirm = {
                onEndLease(tenant)
                endingTenant = null
            },
            onDismiss = { endingTenant = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TenantFormSheet(
    properties: List<Property>,
    units: List<PropertyUnit>,
    initial: Tenant?,
    onSave: (Tenant, String?) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalRentaFacilColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var fullName by remember { mutableStateOf(initial?.fullName ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var occupationOrEmail by remember { mutableStateOf(initial?.occupationOrEmail ?: "") }
    var referenceContact by remember { mutableStateOf(initial?.referenceContact ?: "") }
    var referencePhone by remember { mutableStateOf(initial?.referencePhone ?: "") }

    var selectedPropertyId by remember {
        mutableStateOf(initial?.propertyId ?: properties.firstOrNull()?.id ?: "")
    }
    val propertyUnits = remember(units, selectedPropertyId, initial) {
        units.filter {
            it.propertyId == selectedPropertyId &&
                (it.statusEnum() != UnitStatus.OCUPADO || it.id == initial?.unitId)
        }
    }
    var selectedUnitId by remember(selectedPropertyId) {
        mutableStateOf(
            if (initial != null && initial.propertyId == selectedPropertyId) initial.unitId
            else propertyUnits.firstOrNull()?.id ?: ""
        )
    }

    var frequency by remember { mutableStateOf(initial?.frequencyEnum() ?: BillingFrequency.MENSUAL) }
    var dueDayText by remember { mutableStateOf((initial?.dueDay ?: 5L).toString()) }
    var startDate by remember { mutableStateOf(initial?.startDate?.ifBlank { todayIsoDate() } ?: todayIsoDate()) }
    var endDate by remember { mutableStateOf(initial?.endDate ?: "") }

    val initialUnitSuggested = units.firstOrNull { it.id == selectedUnitId }?.suggestedRentCents ?: 35000L
    var depositCents by remember { mutableLongStateOf(initial?.depositCents ?: initialUnitSuggested) }
    var depositStatus by remember { mutableStateOf(initial?.depositStatusEnum() ?: DepositStatus.PENDIENTE) }
    var baseRentCents by remember { mutableLongStateOf(initial?.baseRentCents ?: initialUnitSuggested) }
    var extraChargesCents by remember { mutableLongStateOf(initial?.extraChargesCents ?: 0L) }
    var discountsCents by remember { mutableLongStateOf(initial?.discountsCents ?: 0L) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val computedTotalCents = (baseRentCents + extraChargesCents - discountsCents).coerceAtLeast(0L)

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
                text = if (initial == null) "Nuevo inquilino y contrato" else "Editar inquilino",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary
            )
            Text(
                text = "Solo datos esenciales (sin edad ni garante).",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )

            GlassTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = "Nombre completo *",
                placeholder = "Ej. Andrea Paredes",
                testTag = "tenant_name_input"
            )
            PhoneInputField(
                value = phone,
                onValueChange = { phone = it },
                label = "Teléfono / WhatsApp *",
                testTag = "tenant_phone_input"
            )
            GlassTextField(
                value = occupationOrEmail,
                onValueChange = { occupationOrEmail = it },
                label = "Ocupación o correo (opcional)",
                placeholder = "Ej. Ingeniero • correo@dominio.ec",
                testTag = "tenant_occupation_input"
            )
            GlassTextField(
                value = referenceContact,
                onValueChange = { referenceContact = it },
                label = "Contacto de referencia opcional (ej. papá o familiar)",
                placeholder = "Ej. Carlos Paredes (Papá)",
                testTag = "tenant_ref_name_input"
            )
            PhoneInputField(
                value = referencePhone,
                onValueChange = { referencePhone = it },
                label = "Teléfono de referencia (opcional)",
                supportingText = null,
                testTag = "tenant_ref_phone_input"
            )

            // Property & Unit pickers
            Text("Propiedad asignada *", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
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

            Text("Unidad disponible *", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            if (propertyUnits.isEmpty()) {
                Text(
                    text = "No hay unidades disponibles en esta propiedad. Agrega una nueva o libera una existente.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.coralSoft
                )
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    propertyUnits.forEach { u ->
                        FilterChip(
                            selected = selectedUnitId == u.id,
                            onClick = {
                                selectedUnitId = u.id
                                if (initial == null && u.suggestedRentCents > 0L) {
                                    baseRentCents = u.suggestedRentCents
                                    depositCents = u.suggestedRentCents
                                }
                            },
                            label = { Text("${u.code} (${formatUsd(u.suggestedRentCents)})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.emeraldContainer,
                                selectedLabelColor = colors.emeraldSoft
                            )
                        )
                    }
                }
            }

            // Billing frequency & due day
            Text("Frecuencia de cobro", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BillingFrequency.entries.forEach { freq ->
                    FilterChip(
                        selected = frequency == freq,
                        onClick = { frequency = freq },
                        label = { Text(freq.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.goldContainer,
                            selectedLabelColor = colors.gold
                        )
                    )
                }
            }

            StrictIntegerInputField(
                value = dueDayText,
                onValueChange = { dueDayText = it },
                label = "Día de corte de pago (1–31) *",
                min = 1,
                max = 31,
                testTag = "tenant_due_day_input"
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassTextField(
                    value = startDate,
                    onValueChange = { startDate = it.take(10) },
                    label = "Inicio (AAAA-MM-DD)",
                    modifier = Modifier.weight(1f),
                    testTag = "tenant_start_date_input"
                )
                GlassTextField(
                    value = endDate,
                    onValueChange = { endDate = it.take(10) },
                    label = "Fin opcional",
                    placeholder = "AAAA-MM-DD",
                    modifier = Modifier.weight(1f),
                    testTag = "tenant_end_date_input"
                )
            }

            // Security deposit
            UsdCurrencyInputField(
                cents = depositCents,
                onCentsChange = { depositCents = it },
                label = "Depósito de garantía",
                testTag = "tenant_deposit_input"
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DepositStatus.entries.forEach { ds ->
                    FilterChip(
                        selected = depositStatus == ds,
                        onClick = { depositStatus = ds },
                        label = { Text(ds.label) }
                    )
                }
            }

            // Simple Rent Formula
            Text("Configuración del arriendo", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            UsdCurrencyInputField(
                cents = baseRentCents,
                onCentsChange = { baseRentCents = it },
                label = "Arriendo base *",
                testTag = "tenant_base_rent_input"
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                UsdCurrencyInputField(
                    cents = extraChargesCents,
                    onCentsChange = { extraChargesCents = it },
                    label = "+ Extras opc.",
                    modifier = Modifier.weight(1f),
                    testTag = "tenant_extras_input"
                )
                UsdCurrencyInputField(
                    cents = discountsCents,
                    onCentsChange = { discountsCents = it },
                    label = "− Descuentos",
                    imeAction = ImeAction.Done,
                    modifier = Modifier.weight(1f),
                    testTag = "tenant_discounts_input"
                )
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.emeraldContainer,
                border = BorderStroke(1.dp, colors.emerald.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(14.dp)
                ) {
                    Text(
                        text = "Total periódico a cobrar",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.emeraldSoft
                    )
                    Text(
                        text = "${formatUsd(computedTotalCents)} USD",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.emeraldSoft,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            validationError?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = colors.coralSoft)
            }

            Button(
                onClick = {
                    val dateRegex = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
                    when {
                        fullName.isBlank() -> {
                            validationError = "Ingresa el nombre completo del inquilino."
                            return@Button
                        }
                        phone.filter { it.isDigit() }.length < 5 -> {
                            validationError = "Ingresa un número de teléfono válido."
                            return@Button
                        }
                        selectedPropertyId.isBlank() || selectedUnitId.isBlank() -> {
                            validationError = "Selecciona una propiedad y una unidad disponible."
                            return@Button
                        }
                        !dateRegex.matches(startDate.trim()) -> {
                            validationError = "Usa el formato AAAA-MM-DD para la fecha de inicio."
                            return@Button
                        }
                        endDate.isNotBlank() && !dateRegex.matches(endDate.trim()) -> {
                            validationError = "Usa el formato AAAA-MM-DD para la fecha de fin o déjala vacía."
                            return@Button
                        }
                    }
                    onSave(
                        Tenant(
                            id = initial?.id ?: "",
                            fullName = fullName.trim(),
                            phone = phone.trim(),
                            occupationOrEmail = occupationOrEmail.trim(),
                            referenceContact = referenceContact.trim(),
                            referencePhone = referencePhone.trim(),
                            propertyId = selectedPropertyId,
                            unitId = selectedUnitId,
                            billingFrequency = frequency.code,
                            dueDay = (dueDayText.toLongOrNull() ?: 5L).coerceIn(1L, 31L),
                            startDate = startDate.trim(),
                            endDate = endDate.trim(),
                            depositCents = depositCents,
                            depositStatus = depositStatus.code,
                            baseRentCents = baseRentCents,
                            extraChargesCents = extraChargesCents,
                            discountsCents = discountsCents,
                            contractStatus = initial?.contractStatus ?: ContractStatus.ACTIVO.code
                        ),
                        initial?.unitId
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.terracotta, contentColor = colors.onTerracotta),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_tenant_button")
            ) {
                Text(if (initial == null) "Guardar inquilino" else "Actualizar contrato", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
