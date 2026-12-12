package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoorFront
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Property
import com.example.data.PropertyType
import com.example.data.PropertyUnit
import com.example.data.UnitStatus
import com.example.data.UnitType
import com.example.data.formatUsd
import com.example.ui.components.ConfirmDangerDialog
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassTextField
import com.example.ui.components.StrictIntegerInputField
import com.example.ui.components.UsdCurrencyInputField
import com.example.ui.theme.LocalRentaFacilColors
import com.example.viewmodel.RentaFacilUiState

@Composable
fun PropertiesScreen(
    uiState: RentaFacilUiState,
    onSaveProperty: (Property) -> Unit,
    onDeleteProperty: (Property) -> Unit,
    onSaveUnit: (PropertyUnit) -> Unit,
    onDeleteUnit: (String) -> Unit
) {
    val colors = LocalRentaFacilColors.current
    var editingProperty by remember { mutableStateOf<Property?>(null) }
    var showPropertyForm by remember { mutableStateOf(false) }
    var deletingProperty by remember { mutableStateOf<Property?>(null) }

    var editingUnit by remember { mutableStateOf<PropertyUnit?>(null) }
    var unitParentProperty by remember { mutableStateOf<Property?>(null) }
    var deletingUnit by remember { mutableStateOf<PropertyUnit?>(null) }

    var expandedPropertyId by remember { mutableStateOf<String?>(null) }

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
                        text = "Mis propiedades",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "${uiState.properties.size} casa(s)/edificio(s) • ${uiState.units.size} unidad(es)",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                Button(
                    onClick = {
                        editingProperty = null
                        showPropertyForm = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.terracotta,
                        contentColor = colors.onTerracotta
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("add_property_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Nueva casa")
                }
            }
        }

        if (uiState.properties.isEmpty()) {
            item {
                EmptyStateGlassCard(
                    icon = Icons.Rounded.Apartment,
                    title = "Aún no tienes propiedades registradas",
                    subtitle = "Crea tu primera casa, edificio o conjunto de suites y luego añade sus pisos o unidades arrendables.",
                    actionLabel = "Agregar propiedad",
                    onAction = {
                        editingProperty = null
                        showPropertyForm = true
                    }
                )
            }
        } else {
            items(uiState.properties, key = { it.id }) { property ->
                val propUnits = uiState.units.filter { it.propertyId == property.id }
                val occupiedCount = propUnits.count { it.statusEnum() == UnitStatus.OCUPADO }
                val isExpanded = expandedPropertyId == property.id || uiState.properties.size == 1

                GlassCard(
                    borderColor = if (isExpanded) colors.cyan.copy(alpha = 0.45f) else colors.cardBorder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.cyanContainer
                            ) {
                                Text(
                                    text = property.typeEnum().label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.cyanSoft,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = property.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.textPrimary
                            )
                            Spacer(Modifier.height(3.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${property.address}, ${property.city}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row {
                            IconButton(
                                onClick = {
                                    editingProperty = property
                                    showPropertyForm = true
                                }
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Editar propiedad", tint = colors.cyanSoft)
                            }
                            IconButton(onClick = { deletingProperty = property }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar propiedad", tint = colors.coralSoft)
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        StatMiniPill("Ocupación: $occupiedCount/${propUnits.size}", colors.emeraldSoft, colors.emeraldContainer)
                        StatMiniPill("Meta margen: ${property.targetMarginPercent}%", colors.gold, colors.goldContainer)
                    }

                    if (property.notes.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = property.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = colors.cardBorderSubtle)
                    Spacer(Modifier.height(6.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = {
                                unitParentProperty = property
                                editingUnit = null
                            },
                            border = BorderStroke(1.dp, colors.terracotta.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("add_unit_${property.id}")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.terracotta, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Agregar unidad", color = colors.terracotta, style = MaterialTheme.typography.labelLarge)
                        }

                        IconButton(
                            onClick = {
                                expandedPropertyId = if (expandedPropertyId == property.id) null else property.id
                            }
                        ) {
                            Icon(
                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = "Ver unidades",
                                tint = colors.textSecondary
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 8.dp)
                        ) {
                            if (propUnits.isEmpty()) {
                                Text(
                                    text = "Sin pisos o unidades todavía. Toca \"Agregar unidad\" para empezar.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted,
                                    modifier = Modifier.padding(vertical = 6.dp)
                                )
                            } else {
                                propUnits.forEach { unit ->
                                    UnitRowItem(
                                        unit = unit,
                                        onEdit = {
                                            unitParentProperty = property
                                            editingUnit = unit
                                        },
                                        onDelete = { deletingUnit = unit }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPropertyForm) {
        PropertyFormSheet(
            initial = editingProperty,
            onSave = {
                onSaveProperty(it)
                showPropertyForm = false
            },
            onDismiss = { showPropertyForm = false }
        )
    }

    if (unitParentProperty != null) {
        UnitFormSheet(
            property = unitParentProperty!!,
            initial = editingUnit,
            onSave = {
                onSaveUnit(it)
                unitParentProperty = null
                editingUnit = null
            },
            onDismiss = {
                unitParentProperty = null
                editingUnit = null
            }
        )
    }

    deletingProperty?.let { prop ->
        val count = uiState.units.count { it.propertyId == prop.id }
        ConfirmDangerDialog(
            title = "Eliminar propiedad",
            message = "¿Deseas eliminar \"${prop.name}\"? También se eliminarán automáticamente sus $count unidad(es) asociada(s).",
            confirmLabel = "Eliminar todo",
            onConfirm = {
                onDeleteProperty(prop)
                deletingProperty = null
            },
            onDismiss = { deletingProperty = null }
        )
    }

    deletingUnit?.let { unit ->
        ConfirmDangerDialog(
            title = "Eliminar unidad",
            message = "¿Confirmas eliminar la unidad ${unit.code} (${unit.floor})?",
            confirmLabel = "Eliminar",
            onConfirm = {
                onDeleteUnit(unit.id)
                deletingUnit = null
            },
            onDismiss = { deletingUnit = null }
        )
    }
}

@Composable
private fun StatMiniPill(label: String, fg: Color, bg: Color) {
    Surface(shape = RoundedCornerShape(50), color = bg) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun UnitRowItem(
    unit: PropertyUnit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalRentaFacilColors.current
    val (statusBg, statusFg) = when (unit.statusEnum()) {
        UnitStatus.OCUPADO -> colors.emeraldContainer to colors.emeraldSoft
        UnitStatus.DISPONIBLE -> colors.cyanContainer to colors.cyanSoft
        UnitStatus.MANTENIMIENTO -> colors.goldContainer to colors.gold
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.cardElevated,
        border = BorderStroke(1.dp, colors.cardBorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(statusBg)
            ) {
                Icon(Icons.Rounded.DoorFront, contentDescription = null, tint = statusFg, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${unit.code} • ${unit.floor}",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary
                    )
                    Surface(shape = RoundedCornerShape(50), color = statusBg) {
                        Text(
                            text = unit.statusEnum().label,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusFg,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "${unit.typeEnum().label} • Canon: ${formatUsd(unit.suggestedRentCents)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (unit.description.isNotBlank()) {
                    Text(
                        text = unit.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.Edit, contentDescription = "Editar unidad", tint = colors.cyanSoft, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar unidad", tint = colors.coralSoft, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PropertyFormSheet(
    initial: Property?,
    onSave: (Property) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalRentaFacilColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember { mutableStateOf(initial?.name ?: "") }
    var address by remember { mutableStateOf(initial?.address ?: "") }
    var city by remember { mutableStateOf(initial?.city ?: "Quito") }
    var type by remember { mutableStateOf(initial?.typeEnum() ?: PropertyType.EDIFICIO_DEPARTAMENTOS) }
    var marginText by remember { mutableStateOf((initial?.targetMarginPercent ?: 75L).toString()) }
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
                text = if (initial == null) "Nueva propiedad" else "Editar propiedad",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary
            )

            GlassTextField(
                value = name,
                onValueChange = { name = it },
                label = "Nombre de la casa o edificio *",
                placeholder = "Ej. Residencia La Carolina",
                testTag = "property_name_input"
            )
            GlassTextField(
                value = address,
                onValueChange = { address = it },
                label = "Dirección *",
                placeholder = "Ej. Av. Amazonas y Naciones Unidas",
                testTag = "property_address_input"
            )
            GlassTextField(
                value = city,
                onValueChange = { city = it },
                label = "Ciudad *",
                placeholder = "Ej. Quito, Guayaquil, Cuenca",
                testTag = "property_city_input"
            )

            Text("Tipo de propiedad", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PropertyType.entries.forEach { option ->
                    FilterChip(
                        selected = type == option,
                        onClick = { type = option },
                        label = { Text(option.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.cyanContainer,
                            selectedLabelColor = colors.cyanSoft
                        )
                    )
                }
            }

            StrictIntegerInputField(
                value = marginText,
                onValueChange = { marginText = it },
                label = "Meta de margen neto (%)",
                min = 0,
                max = 100,
                suffixText = "%",
                testTag = "property_margin_input"
            )

            GlassTextField(
                value = notes,
                onValueChange = { notes = it },
                label = "Notas operativas (opcional)",
                placeholder = "Medidores, horarios, claves de acceso...",
                singleLine = false,
                imeAction = ImeAction.Done,
                testTag = "property_notes_input"
            )

            validationError?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = colors.coralSoft)
            }

            Button(
                onClick = {
                    if (name.isBlank() || address.isBlank() || city.isBlank()) {
                        validationError = "Completa nombre, dirección y ciudad."
                        return@Button
                    }
                    onSave(
                        Property(
                            id = initial?.id ?: "",
                            name = name.trim(),
                            address = address.trim(),
                            city = city.trim(),
                            propertyType = type.code,
                            targetMarginPercent = (marginText.toLongOrNull() ?: 75L).coerceIn(0L, 100L),
                            notes = notes.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.emerald, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_property_button")
            ) {
                Text(if (initial == null) "Guardar propiedad" else "Actualizar propiedad", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun UnitFormSheet(
    property: Property,
    initial: PropertyUnit?,
    onSave: (PropertyUnit) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalRentaFacilColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var code by remember { mutableStateOf(initial?.code ?: "") }
    var floor by remember { mutableStateOf(initial?.floor ?: "Piso 1") }
    var unitType by remember { mutableStateOf(initial?.typeEnum() ?: UnitType.DEPARTAMENTO_EXCLUSIVO) }
    var rentCents by remember { mutableLongStateOf(initial?.suggestedRentCents ?: 35000L) }
    var status by remember { mutableStateOf(initial?.statusEnum() ?: UnitStatus.DISPONIBLE) }
    var description by remember { mutableStateOf(initial?.description ?: "") }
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
                text = if (initial == null) "Nueva unidad en ${property.name}" else "Editar unidad ${initial.code}",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = "Código *",
                    placeholder = "101, 2A",
                    modifier = Modifier.weight(1f),
                    testTag = "unit_code_input"
                )
                GlassTextField(
                    value = floor,
                    onValueChange = { floor = it },
                    label = "Piso *",
                    placeholder = "Piso 1",
                    modifier = Modifier.weight(1f),
                    testTag = "unit_floor_input"
                )
            }

            UsdCurrencyInputField(
                cents = rentCents,
                onCentsChange = { rentCents = it },
                label = "Canon sugerido mensual *",
                supportingText = "Teclado numérico • Puntuación automática ($ USD)",
                testTag = "unit_rent_input"
            )

            Text("Tipo de unidad", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UnitType.entries.forEach { option ->
                    FilterChip(
                        selected = unitType == option,
                        onClick = { unitType = option },
                        label = { Text(option.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.cyanContainer,
                            selectedLabelColor = colors.cyanSoft
                        )
                    )
                }
            }

            Text("Estado", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UnitStatus.entries.forEach { st ->
                    FilterChip(
                        selected = status == st,
                        onClick = { status = st },
                        label = { Text(st.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.emeraldContainer,
                            selectedLabelColor = colors.emeraldSoft
                        )
                    )
                }
            }

            GlassTextField(
                value = description,
                onValueChange = { description = it },
                label = "Descripción (opcional)",
                placeholder = "Dormitorios, parqueadero, amoblado...",
                singleLine = false,
                imeAction = ImeAction.Done,
                testTag = "unit_desc_input"
            )

            validationError?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = colors.coralSoft)
            }

            Button(
                onClick = {
                    if (code.isBlank() || floor.isBlank()) {
                        validationError = "Ingresa el código y el piso de la unidad."
                        return@Button
                    }
                    onSave(
                        PropertyUnit(
                            id = initial?.id ?: "",
                            propertyId = property.id,
                            code = code.trim(),
                            floor = floor.trim(),
                            unitType = unitType.code,
                            suggestedRentCents = rentCents,
                            status = status.code,
                            description = description.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.emerald, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_unit_button")
            ) {
                Text(if (initial == null) "Guardar unidad" else "Actualizar unidad", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
