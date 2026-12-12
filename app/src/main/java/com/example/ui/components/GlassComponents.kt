package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AutomaticDueStatus
import com.example.data.DueBadgeKind
import com.example.data.MonthlyChargeItem
import com.example.data.UsdAutoCurrencyVisualTransformation
import com.example.data.centsToRawDigits
import com.example.data.digitsOnlyToCents
import com.example.data.formatPeriodSpanish
import com.example.data.formatUsd
import androidx.compose.ui.unit.Dp
import com.example.ui.theme.FormulaMonoStyle
import com.example.ui.theme.LocalRentaFacilColors
import com.example.viewmodel.PaymentCelebrationEvent
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = LocalRentaFacilColors.current.cardBorder,
    containerColor: Color = LocalRentaFacilColors.current.cardSurface,
    cornerRadius: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val baseModifier = modifier
        .clip(shape)
        .background(containerColor)
        .border(1.dp, borderColor, shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    Column(
        modifier = baseModifier.padding(contentPadding),
        content = content
    )
}

@Composable
fun HeroEspressoCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalRentaFacilColors.current
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(colors.heroSurface, colors.heroSurfaceAccent)
                )
            )
            .border(1.dp, colors.heroBorder, shape)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun FormulaBlock(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalRentaFacilColors.current
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.cardElevated)
            .border(1.dp, colors.cardBorderSubtle, shape)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun UsdCurrencyInputField(
    cents: Long,
    onCentsChange: (Long) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    imeAction: ImeAction = ImeAction.Next,
    testTag: String = "usd_input"
) {
    val colors = LocalRentaFacilColors.current
    var rawDigits by remember(cents) {
        mutableStateOf(centsToRawDigits(cents))
    }

    OutlinedTextField(
        value = rawDigits,
        onValueChange = { incoming ->
            val filtered = incoming.filter { it.isDigit() }.take(10)
            rawDigits = filtered
            onCentsChange(digitsOnlyToCents(filtered))
        },
        label = { Text(label) },
        supportingText = supportingText?.let { text -> { Text(text, style = MaterialTheme.typography.bodySmall) } },
        singleLine = true,
        visualTransformation = remember { UsdAutoCurrencyVisualTransformation() },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = imeAction
        ),
        suffix = {
            Text(
                text = "USD",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted
            )
        },
        textStyle = MaterialTheme.typography.titleMedium.copy(color = colors.textPrimary),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.terracotta,
            unfocusedBorderColor = colors.cardBorder,
            focusedLabelColor = colors.terracotta,
            unfocusedLabelColor = colors.textSecondary,
            focusedContainerColor = colors.cardElevated.copy(alpha = 0.7f),
            unfocusedContainerColor = colors.cardElevated.copy(alpha = 0.45f)
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
fun PhoneInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    supportingText: String? = "Solo números • Ecuador (+593) automático en WhatsApp",
    imeAction: ImeAction = ImeAction.Next,
    testTag: String = "phone_input"
) {
    val colors = LocalRentaFacilColors.current
    OutlinedTextField(
        value = value,
        onValueChange = { incoming ->
            val cleaned = buildString {
                incoming.forEachIndexed { idx, ch ->
                    if (ch.isDigit() || (ch == '+' && idx == 0)) append(ch)
                }
            }.take(16)
            onValueChange(cleaned)
        },
        label = { Text(label) },
        supportingText = supportingText?.let { text -> { Text(text, style = MaterialTheme.typography.bodySmall) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Phone,
            imeAction = imeAction
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.terracotta,
            unfocusedBorderColor = colors.cardBorder,
            focusedLabelColor = colors.terracotta,
            unfocusedLabelColor = colors.textSecondary,
            focusedContainerColor = colors.cardElevated.copy(alpha = 0.7f),
            unfocusedContainerColor = colors.cardElevated.copy(alpha = 0.45f)
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
fun StrictIntegerInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    min: Int,
    max: Int,
    modifier: Modifier = Modifier,
    suffixText: String? = null,
    imeAction: ImeAction = ImeAction.Next,
    testTag: String = "int_input"
) {
    val colors = LocalRentaFacilColors.current
    OutlinedTextField(
        value = value,
        onValueChange = { incoming ->
            val digits = incoming.filter { it.isDigit() }.take(3)
            if (digits.isEmpty()) {
                onValueChange("")
            } else {
                val parsed = digits.toIntOrNull() ?: min
                onValueChange(parsed.coerceAtMost(max).toString())
            }
        },
        label = { Text(label) },
        singleLine = true,
        suffix = suffixText?.let { { Text(it, color = colors.textMuted) } },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = imeAction
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.terracotta,
            unfocusedBorderColor = colors.cardBorder,
            focusedLabelColor = colors.terracotta,
            unfocusedLabelColor = colors.textSecondary,
            focusedContainerColor = colors.cardElevated.copy(alpha = 0.7f),
            unfocusedContainerColor = colors.cardElevated.copy(alpha = 0.45f)
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 4,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    testTag: String = "text_input"
) {
    val colors = LocalRentaFacilColors.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it, color = colors.textMuted) } },
        singleLine = singleLine,
        maxLines = maxLines,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = imeAction
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.terracotta,
            unfocusedBorderColor = colors.cardBorder,
            focusedLabelColor = colors.terracotta,
            unfocusedLabelColor = colors.textSecondary,
            focusedContainerColor = colors.cardElevated.copy(alpha = 0.7f),
            unfocusedContainerColor = colors.cardElevated.copy(alpha = 0.45f)
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
fun PeriodSelectorBar(
    period: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalRentaFacilColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.navPill,
        border = BorderStroke(1.dp, colors.cardBorder),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            IconButton(
                onClick = onPrevious,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("period_prev_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Mes anterior",
                    tint = colors.textPrimary
                )
            }
            AnimatedContent(
                targetState = period,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(150)) },
                label = "period_transition"
            ) { currentPeriod ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = colors.terracotta,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatPeriodSpanish(currentPeriod),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = currentPeriod,
                            style = FormulaMonoStyle,
                            color = colors.textMuted,
                            maxLines = 1
                        )
                    }
                }
            }
            IconButton(
                onClick = onNext,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("period_next_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Mes siguiente",
                    tint = colors.textPrimary
                )
            }
        }
    }
}

@Composable
fun AutomaticDueBadge(
    dueStatus: AutomaticDueStatus,
    modifier: Modifier = Modifier
) {
    val colors = LocalRentaFacilColors.current
    val (bg, fg, shouldPulse) = when (dueStatus.kind) {
        DueBadgeKind.PAGADO -> Triple(colors.emeraldContainer, colors.emeraldSoft, false)
        DueBadgeKind.PARCIAL -> Triple(colors.goldContainer, colors.gold, dueStatus.daysDelta > 0)
        DueBadgeKind.VENCE_HOY -> Triple(colors.goldContainer, colors.gold, true)
        DueBadgeKind.POR_VENCER -> Triple(colors.cyanContainer, colors.cyanSoft, false)
        DueBadgeKind.VENCIDO -> Triple(colors.coralContainer, colors.coralSoft, true)
    }

    val pulseAlpha = if (shouldPulse) {
        val infiniteTransition = rememberInfiniteTransition(label = "overdue_pulse")
        infiniteTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(950, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dot_alpha"
        ).value
    } else 1f

    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(fg.copy(alpha = pulseAlpha))
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = dueStatus.label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EmptyStateGlassCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalRentaFacilColors.current
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp, horizontal = 8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(colors.terracottaContainer)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.terracotta,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.terracotta,
                        contentColor = colors.onTerracotta
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun ConfirmDangerDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalRentaFacilColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardSurface,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        icon = {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = colors.coral
            )
        },
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.coral,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_danger_button")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = colors.textSecondary)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TenantPickerBottomSheet(
    charges: List<MonthlyChargeItem>,
    onSelectCharge: (MonthlyChargeItem) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalRentaFacilColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    val filtered = remember(charges, query) {
        if (query.isBlank()) charges
        else charges.filter {
            it.tenant.fullName.contains(query, ignoreCase = true) ||
                it.unitCode.contains(query, ignoreCase = true) ||
                it.propertyName.contains(query, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardSurface,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "¿A qué inquilino deseas cobrar?",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Ordenados por urgencia de vencimiento del periodo actual.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
            Spacer(Modifier.height(14.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Buscar por nombre, unidad o casa...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))

            if (filtered.isEmpty()) {
                Text(
                    text = "No hay inquilinos activos disponibles para cobrar en este periodo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.heightIn(max = 400.dp)
                ) {
                    items(filtered, key = { it.tenant.id + it.period }) { item ->
                        GlassCard(
                            containerColor = colors.cardElevated,
                            borderColor = if (item.isOverdue) colors.coral.copy(alpha = 0.5f) else colors.cardBorder,
                            onClick = { onSelectCharge(item) },
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pick_tenant_${item.tenant.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.tenant.fullName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.propertyName} • Unidad ${item.unitCode}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (item.isPaid) formatUsd(item.amountPaidCents) else formatUsd(item.balanceDueCents),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (item.isPaid) colors.emeraldSoft else colors.gold
                                    )
                                    AutomaticDueBadge(dueStatus = item.dueStatus)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PaymentCelebrationDialog(
    event: PaymentCelebrationEvent,
    onShareWhatsApp: () -> Unit,
    onSharePdf: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalRentaFacilColors.current
    val isFullPayment = event.payment.balanceDueCents == 0L
    val targetFraction = if (event.payment.totalDueCents > 0L) {
        (event.payment.amountPaidCents.toFloat() / event.payment.totalDueCents.toFloat()).coerceIn(0f, 1f)
    } else 1f

    var startAnim by remember { mutableStateOf(false) }
    LaunchedEffect(event.payment.id) { startAnim = true }

    val progress by animateFloatAsState(
        targetValue = if (startAnim) targetFraction else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "payment_ring_progress"
    )
    val checkReveal by animateFloatAsState(
        targetValue = if (startAnim) 1f else 0f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "check_reveal"
    )

    val accentColor = if (isFullPayment) colors.emerald else colors.gold
    val accentSoft = if (isFullPayment) colors.emeraldSoft else colors.goldSoft

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GlassCard(
            containerColor = colors.cardSurface,
            borderColor = accentColor.copy(alpha = 0.55f),
            cornerRadius = 24.dp,
            contentPadding = PaddingValues(22.dp),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .testTag("payment_celebration_dialog")
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isFullPayment) colors.emeraldContainer else colors.goldContainer
                ) {
                    Text(
                        text = event.payment.folio,
                        style = FormulaMonoStyle,
                        color = accentSoft,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar", tint = colors.textSecondary)
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Animated ring + sparkles + check / percentage
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(124.dp)
                ) {
                    Canvas(modifier = Modifier.size(124.dp)) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val radius = size.minDimension * 0.36f
                        val stroke = 9.dp.toPx()

                        // Decorative sparkles around ring
                        for (i in 0 until 8) {
                            val angleRad = Math.toRadians((i * 45.0) - 20.0)
                            val dist = radius + (18.dp.toPx() * checkReveal)
                            val dotCenter = Offset(
                                x = center.x + (cos(angleRad) * dist).toFloat(),
                                y = center.y + (sin(angleRad) * dist).toFloat()
                            )
                            drawCircle(
                                color = if (i % 2 == 0) accentSoft.copy(alpha = 0.7f * checkReveal)
                                else colors.gold.copy(alpha = 0.6f * checkReveal),
                                radius = (3.5f * checkReveal).dp.toPx(),
                                center = dotCenter
                            )
                        }

                        // Background track
                        drawCircle(
                            color = accentColor.copy(alpha = 0.16f),
                            radius = radius,
                            center = center,
                            style = Stroke(width = stroke)
                        )

                        // Animated arc
                        drawArc(
                            brush = Brush.sweepGradient(listOf(accentColor, accentSoft, colors.cyan, accentColor)),
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            topLeft = Offset(center.x - radius, center.y - radius),
                            size = Size(radius * 2, radius * 2),
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )

                        if (isFullPayment) {
                            // Animated checkmark path
                            val p1 = Offset(center.x - radius * 0.36f, center.y + radius * 0.02f)
                            val p2 = Offset(center.x - radius * 0.08f, center.y + radius * 0.28f)
                            val p3 = Offset(center.x + radius * 0.38f, center.y - radius * 0.24f)

                            val firstLeg = (checkReveal * 2f).coerceIn(0f, 1f)
                            val secondLeg = ((checkReveal - 0.5f) * 2f).coerceIn(0f, 1f)
                            if (firstLeg > 0f) {
                                drawLine(
                                    color = accentSoft,
                                    start = p1,
                                    end = Offset(
                                        p1.x + (p2.x - p1.x) * firstLeg,
                                        p1.y + (p2.y - p1.y) * firstLeg
                                    ),
                                    strokeWidth = 6.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                            if (secondLeg > 0f) {
                                drawLine(
                                    color = accentSoft,
                                    start = p2,
                                    end = Offset(
                                        p2.x + (p3.x - p2.x) * secondLeg,
                                        p2.y + (p3.y - p2.y) * secondLeg
                                    ),
                                    strokeWidth = 6.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }

                    if (!isFullPayment) {
                        Text(
                            text = "${(progress * 100).toInt()}%",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.gold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (isFullPayment) "¡Cobro registrado!" else "Abono parcial guardado",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${event.tenantName} • ${event.propertyName} (${event.unitCode})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.cardElevated,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Text(
                            text = "MONTO RECIBIDO",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                        Text(
                            text = "${formatUsd(event.payment.amountPaidCents)} USD",
                            style = MaterialTheme.typography.headlineMedium,
                            color = accentSoft
                        )
                        if (!isFullPayment) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Saldo pendiente: ${formatUsd(event.payment.balanceDueCents)} USD",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.coralSoft
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = event.payment.methodEnum().label +
                                if (event.payment.referenceNumber.isNotBlank()) " • Ref: ${event.payment.referenceNumber}" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                Button(
                    onClick = onShareWhatsApp,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.emerald,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("celebration_whatsapp_button")
                ) {
                    Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Enviar confirmación por WhatsApp")
                }

                Spacer(Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onSharePdf,
                    border = BorderStroke(1.dp, colors.terracotta.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("celebration_pdf_button")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = colors.terracotta, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Compartir recibo PDF", color = colors.terracotta)
                }

                Spacer(Modifier.height(6.dp))
                TextButton(onClick = onDismiss) {
                    Text("Listo", color = colors.textSecondary)
                }
            }
        }
    }
}
