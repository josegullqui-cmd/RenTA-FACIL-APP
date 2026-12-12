package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MonthlyChargeItem
import com.example.data.formatPeriodSpanish
import com.example.data.formatUsd
import com.example.integrations.buildWhatsAppReminderMessage
import com.example.integrations.openGoogleCalendarReminder
import com.example.integrations.openWhatsAppWithMessage
import com.example.ui.components.AutomaticDueBadge
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.FormulaBlock
import com.example.ui.components.GlassCard
import com.example.ui.components.HeroEspressoCard
import com.example.ui.theme.FormulaMonoStyle
import com.example.ui.theme.LocalRentaFacilColors
import com.example.viewmodel.RentaFacilUiState

@Composable
fun DashboardScreen(
    uiState: RentaFacilUiState,
    onOpenCollectPicker: () -> Unit,
    onCollectForItem: (MonthlyChargeItem) -> Unit,
    onGoToProperties: () -> Unit
) {
    val colors = LocalRentaFacilColors.current
    val context = LocalContext.current
    val kpis = uiState.kpis

    val marginFraction by animateFloatAsState(
        targetValue = (kpis.netMarginPercent.coerceIn(0, 100) / 100f),
        animationSpec = tween(550),
        label = "margin_progress"
    )

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Primary Espresso Hero Summary Card + Quick Collect CTA
        item {
            HeroEspressoCard(
                contentPadding = PaddingValues(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "RESUMEN · ${formatPeriodSpanish(uiState.selectedPeriod).uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.heroSubtext
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${formatUsd(kpis.netProfitCents)} USD",
                            style = MaterialTheme.typography.displaySmall,
                            color = colors.heroText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Ganancia neta • ${uiState.properties.size} prop. • ${uiState.tenants.count { it.contractStatus == "ACTIVO" }} inquilino(s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.heroSubtext
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = onOpenCollectPicker,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.heroCta,
                            contentColor = if (colors.isDark) colors.onTerracotta else Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier.testTag("dashboard_collect_button")
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Cobrar", fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Net Margin bar inside Hero Espresso card
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Margen neto del mes",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.heroSubtext
                    )
                    Text(
                        text = "${kpis.netMarginPercent}%",
                        style = FormulaMonoStyle,
                        color = colors.heroText
                    )
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { marginFraction },
                    color = colors.heroCta,
                    trackColor = colors.heroText.copy(alpha = 0.16f),
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                )
            }
        }

        // 2x2 KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    KpiSummaryCard(
                        title = "Total cobrado",
                        amount = formatUsd(kpis.totalCollectedCents),
                        icon = Icons.Rounded.AccountBalanceWallet,
                        accent = colors.emeraldSoft,
                        accentBg = colors.emeraldContainer,
                        modifier = Modifier.weight(1f)
                    )
                    KpiSummaryCard(
                        title = "Pendiente",
                        amount = formatUsd(kpis.totalPendingCents),
                        icon = Icons.Rounded.PendingActions,
                        accent = colors.gold,
                        accentBg = colors.goldContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    KpiSummaryCard(
                        title = "Gastos servicios",
                        amount = formatUsd(kpis.totalExpensesCents),
                        icon = Icons.Rounded.Bolt,
                        accent = colors.coralSoft,
                        accentBg = colors.coralContainer,
                        modifier = Modifier.weight(1f)
                    )
                    KpiSummaryCard(
                        title = "Ganancia neta",
                        amount = formatUsd(kpis.netProfitCents),
                        icon = Icons.Rounded.TrendingUp,
                        accent = colors.cyanSoft,
                        accentBg = colors.cyanContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Prioritized Automatic Alerts Header
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = if (kpis.overdueCount > 0) colors.coralSoft else colors.gold,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Alertas automáticas",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                }
                if (uiState.prioritizedAlerts.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (kpis.overdueCount > 0) colors.coralContainer else colors.goldContainer
                    ) {
                        Text(
                            text = "${uiState.prioritizedAlerts.size} activa(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (kpis.overdueCount > 0) colors.coralSoft else colors.gold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        if (uiState.properties.isEmpty()) {
            item {
                EmptyStateGlassCard(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = "Tu cartera está lista para empezar",
                    subtitle = "Agrega tu primera propiedad y sus unidades para activar el seguimiento automático de cobros y vencimientos.",
                    actionLabel = "Crear primera propiedad",
                    onAction = onGoToProperties
                )
            }
        } else if (uiState.prioritizedAlerts.isEmpty()) {
            item {
                EmptyStateGlassCard(
                    icon = Icons.Rounded.CheckCircle,
                    title = "¡Todo al día en este periodo!",
                    subtitle = "No tienes cobros vencidos ni próximos a vencer en ${formatPeriodSpanish(uiState.selectedPeriod)}."
                )
            }
        } else {
            items(uiState.prioritizedAlerts, key = { it.tenant.id + it.period }) { alert ->
                AlertChargeCard(
                    item = alert,
                    onCollect = { onCollectForItem(alert) },
                    onWhatsApp = {
                        val msg = buildWhatsAppReminderMessage(
                            tenantName = alert.tenant.fullName,
                            period = alert.period,
                            unitLabel = alert.unitCode,
                            balanceDueCents = alert.balanceDueCents,
                            dueStatus = alert.dueStatus
                        )
                        openWhatsAppWithMessage(context, alert.tenant.phone, msg)
                    },
                    onCalendar = {
                        openGoogleCalendarReminder(
                            context = context,
                            tenantName = alert.tenant.fullName,
                            propertyName = alert.propertyName,
                            unitLabel = alert.unitCode,
                            phone = alert.tenant.phone,
                            totalAmountCents = alert.balanceDueCents,
                            dueDateIso = alert.dueDateIso,
                            frequency = alert.tenant.frequencyEnum(),
                            dueDay = alert.tenant.dueDay.toInt()
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun KpiSummaryCard(
    title: String,
    amount: String,
    icon: ImageVector,
    accent: Color,
    accentBg: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalRentaFacilColors.current
    GlassCard(
        borderColor = accent.copy(alpha = 0.25f),
        contentPadding = PaddingValues(14.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(accentBg)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        AnimatedContent(
            targetState = amount,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
            label = "kpi_value"
        ) { displayed ->
            Text(
                text = displayed,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AlertChargeCard(
    item: MonthlyChargeItem,
    onCollect: () -> Unit,
    onWhatsApp: () -> Unit,
    onCalendar: () -> Unit
) {
    val colors = LocalRentaFacilColors.current
    val borderColor = if (item.isOverdue) colors.coral.copy(alpha = 0.45f) else colors.cardBorder

    GlassCard(
        borderColor = borderColor,
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                AutomaticDueBadge(dueStatus = item.dueStatus)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = item.tenant.fullName,
                    style = MaterialTheme.typography.titleLarge,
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
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatUsd(item.balanceDueCents),
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (item.isOverdue) colors.coral else colors.gold,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Corte ${item.dueDateIso}",
                    style = FormulaMonoStyle,
                    color = colors.textMuted
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        FormulaBlock(
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Total ${formatUsd(item.totalDueCents)} • Abonado ${formatUsd(item.amountPaidCents)} • Saldo ${formatUsd(item.balanceDueCents)}",
                style = FormulaMonoStyle,
                color = colors.textSecondary
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = onCollect,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.terracotta,
                    contentColor = colors.onTerracotta
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
            ) {
                Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Cobrar", style = MaterialTheme.typography.labelLarge)
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = colors.emeraldContainer,
                border = BorderStroke(1.dp, colors.emerald.copy(alpha = 0.3f))
            ) {
                IconButton(
                    onClick = onWhatsApp,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Chat,
                        contentDescription = "Recordar por WhatsApp",
                        tint = colors.emerald,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = colors.oliveContainer,
                border = BorderStroke(1.dp, colors.olive.copy(alpha = 0.3f))
            ) {
                IconButton(
                    onClick = onCalendar,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = "Agendar en Google Calendar",
                        tint = colors.olive,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}
