package com.example.ui.screens

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.HomeWork
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.VerifiedUser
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.AUTHORIZED_OWNER_EMAIL
import com.example.notifications.RentNotificationManager
import com.example.ui.components.ConfirmDangerDialog
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalRentaFacilColors
import com.example.viewmodel.RentaFacilUiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AccountModalSheet(
    uiState: RentaFacilUiState,
    ownerDisplayName: String?,
    onToggleDarkMode: () -> Unit,
    onUpdateNotificationSettings: (Boolean, Int, Boolean, Int, Int) -> Unit,
    onLoadSampleHouse: () -> Unit,
    onClearPortfolio: () -> Unit,
    onOpenTutorial: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalRentaFacilColors.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val prefs = uiState.preferences

    var confirmWipe by remember { mutableStateOf(false) }
    var notifEnabled by remember(prefs.notificationsEnabled) { mutableStateOf(prefs.notificationsEnabled) }
    var daysBefore by remember(prefs.notifyDaysBefore) { mutableIntStateOf(prefs.notifyDaysBefore) }
    var onDueDay by remember(prefs.notifyOnDueDay) { mutableStateOf(prefs.notifyOnDueDay) }
    var overdueInterval by remember(prefs.overdueIntervalDays) { mutableIntStateOf(prefs.overdueIntervalDays) }
    var reminderHour by remember(prefs.reminderHour) { mutableIntStateOf(prefs.reminderHour) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            RentNotificationManager.sendTestNotification(
                context,
                uiState.kpis.overdueCount,
                uiState.kpis.dueSoonCount
            )
            Toast.makeText(context, "Notificaciones activadas y alerta de prueba enviada.", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Permiso de notificaciones denegado. Puedes activarlo en Ajustes.", Toast.LENGTH_LONG).show()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardSurface
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 30.dp)
        ) {
            Text(
                text = "Mi cuenta y ajustes",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary
            )

            // Owner profile card
            GlassCard(
                containerColor = colors.cardElevated,
                borderColor = colors.emerald.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(colors.emeraldContainer)
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = colors.emeraldSoft)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ownerDisplayName?.ifBlank { "Propietario RentaFácil" } ?: "Propietario RentaFácil",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = AUTHORIZED_OWNER_EMAIL,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.emeraldSoft
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = colors.cyanSoft, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Nube privada + caché offline activo",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }

            // Theme toggle card
            GlassCard(containerColor = colors.cardElevated, modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = if (prefs.darkModeEnabled) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = null,
                            tint = colors.gold
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (prefs.darkModeEnabled) "Modo Orgánico Oscuro" else "Modo Orgánico Claro",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Tonos cálidos sin grises fríos para día y noche",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                    Switch(
                        checked = prefs.darkModeEnabled,
                        onCheckedChange = { onToggleDarkMode() },
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = colors.terracotta,
                            checkedThumbColor = colors.onTerracotta
                        ),
                        modifier = Modifier.testTag("theme_switch")
                    )
                }
            }

            // Notifications & Reminders configuration
            GlassCard(containerColor = colors.cardElevated, modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = colors.cyanSoft)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Notificaciones y recordatorios",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Alertas locales de cobros por vencer y vencidos",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                    Switch(
                        checked = notifEnabled,
                        onCheckedChange = { enabled ->
                            notifEnabled = enabled
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !RentNotificationManager.hasNotificationPermission(context)
                            ) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            onUpdateNotificationSettings(enabled, daysBefore, onDueDay, overdueInterval, reminderHour)
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = colors.cyan)
                    )
                }

                if (notifEnabled) {
                    Spacer(Modifier.height(10.dp))
                    Text("Avisar antes del corte:", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 3, 5).forEach { days ->
                            FilterChip(
                                selected = daysBefore == days,
                                onClick = {
                                    daysBefore = days
                                    onUpdateNotificationSettings(notifEnabled, days, onDueDay, overdueInterval, reminderHour)
                                },
                                label = { Text("$days día(s) antes") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.cyanContainer,
                                    selectedLabelColor = colors.cyanSoft
                                )
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text("Seguimiento de cobros vencidos:", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1 to "Cada día", 3 to "Cada 3 días").forEach { (interval, label) ->
                            FilterChip(
                                selected = overdueInterval == interval,
                                onClick = {
                                    overdueInterval = interval
                                    onUpdateNotificationSettings(notifEnabled, daysBefore, onDueDay, interval, reminderHour)
                                },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.coralContainer,
                                    selectedLabelColor = colors.coralSoft
                                )
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text("Hora preferida de aviso:", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(8, 9, 10, 18).forEach { hour ->
                            FilterChip(
                                selected = reminderHour == hour,
                                onClick = {
                                    reminderHour = hour
                                    onUpdateNotificationSettings(notifEnabled, daysBefore, onDueDay, overdueInterval, hour)
                                },
                                label = { Text(String.format("%02d:00", hour)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.goldContainer,
                                    selectedLabelColor = colors.gold
                                )
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !RentNotificationManager.hasNotificationPermission(context)
                            ) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val sent = RentNotificationManager.sendTestNotification(
                                    context,
                                    uiState.kpis.overdueCount,
                                    uiState.kpis.dueSoonCount
                                )
                                Toast.makeText(
                                    context,
                                    if (sent) "Alerta de prueba enviada a tu barra de notificaciones."
                                    else "Activa las notificaciones en ajustes del sistema.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        border = BorderStroke(1.dp, colors.cyan.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_notification_button")
                    ) {
                        Text("Enviar alerta de prueba ahora", color = colors.cyanSoft)
                    }
                }
            }

            // Portfolio management & Tutorial
            OutlinedButton(
                onClick = {
                    onDismiss()
                    onOpenTutorial()
                },
                border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("account_tutorial_button")
            ) {
                Icon(Icons.Rounded.HelpOutline, contentDescription = null, tint = colors.gold, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Abrir tutorial rápido paso a paso", color = colors.gold)
            }

            OutlinedButton(
                onClick = {
                    onLoadSampleHouse()
                    onDismiss()
                },
                border = BorderStroke(1.dp, colors.cyan.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("account_load_sample_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = colors.cyanSoft, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Cargar 1 casa de prueba", color = colors.cyanSoft)
            }

            OutlinedButton(
                onClick = { confirmWipe = true },
                border = BorderStroke(1.dp, colors.coral.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("account_wipe_portfolio_button")
            ) {
                Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = colors.coralSoft, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Borrar toda la cartera y reiniciar", color = colors.coralSoft)
            }

            HorizontalDivider(color = colors.cardBorderSubtle)

            Button(
                onClick = {
                    onDismiss()
                    onSignOut()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.coral,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("account_sign_out_button")
            ) {
                Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Cerrar sesión")
            }
        }
    }

    if (confirmWipe) {
        ConfirmDangerDialog(
            title = "Borrar toda la cartera",
            message = "Esta acción eliminará todas tus propiedades, unidades, inquilinos, cobros y gastos en la nube para empezar desde cero. ¿Deseas continuar?",
            confirmLabel = "Sí, borrar todo",
            onConfirm = {
                confirmWipe = false
                onClearPortfolio()
                onDismiss()
            },
            onDismiss = { confirmWipe = false }
        )
    }
}

private data class TutorialStep(
    val number: String,
    val title: String,
    val subtitle: String,
    val exampleBadge: String,
    val exampleDetail: String,
    val icon: ImageVector
)

@Composable
fun InteractiveTutorialDialog(
    onDismiss: () -> Unit
) {
    val colors = LocalRentaFacilColors.current
    val scope = rememberCoroutineScope()

    val steps = remember {
        listOf(
            TutorialStep(
                number = "Paso 1 de 5",
                title = "Crea tus casas y unidades",
                subtitle = "En Propiedades registra cada casa o edificio y añade sus departamentos, suites o habitaciones con su canon sugerido en dólares ($ USD).",
                exampleBadge = "Ejemplo visual",
                exampleDetail = "Residencia Norte • Unidad 101 • $420.00 USD • Disponible",
                icon = Icons.Rounded.HomeWork
            ),
            TutorialStep(
                number = "Paso 2 de 5",
                title = "Registra inquilinos en segundos",
                subtitle = "Solo pedimos lo esencial (sin edad ni garante): nombre, teléfono con teclado numérico, unidad, frecuencia de cobro, día de corte y garantía.",
                exampleBadge = "Fórmula clara",
                exampleDetail = "Base $420.00 + Extras $15.00 − Desc. $0.00 = $435.00 USD",
                icon = Icons.Rounded.People
            ),
            TutorialStep(
                number = "Paso 3 de 5",
                title = "Cobra rápido con puntuación automática",
                subtitle = "Toca Cobrar, escribe solo los números y la app coloca automáticamente el signo $ y los decimales. Soporta pago total, abono parcial y tarjeta opcional de comprobante.",
                exampleBadge = "Motor automático",
                exampleDetail = "REC-202612-001 • Estado: \"Venció hace 4 días\" separado de tus notas",
                icon = Icons.Rounded.Payments
            ),
            TutorialStep(
                number = "Paso 4 de 5",
                title = "WhatsApp +593, Calendar y Recibos PDF",
                subtitle = "Cada tarjeta incluye recordatorio o confirmación por WhatsApp (normalizado con +593 Ecuador), evento recurrente en Google Calendar y recibo PDF compartible.",
                exampleBadge = "Un toque",
                exampleDetail = "WhatsApp prellenado • Calendar recurrente • Recibo PDF listo",
                icon = Icons.Rounded.CalendarMonth
            ),
            TutorialStep(
                number = "Paso 5 de 5",
                title = "Gastos, Resumen PDF y Nube Offline",
                subtitle = "Registra planillas de luz, agua, internet o gas, genera tu Resumen Mensual PDF y trabaja sin internet: todo se sincroniza automáticamente en tu nube privada.",
                exampleBadge = "Siempre seguro",
                exampleDetail = "Acceso privado exclusivo • Alertas locales configurables en Mi cuenta",
                icon = Icons.Rounded.ReceiptLong
            )
        )
    }

    val pagerState = rememberPagerState(pageCount = { steps.size })

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GlassCard(
            containerColor = colors.cardSurface,
            borderColor = colors.cyan.copy(alpha = 0.55f),
            contentPadding = PaddingValues(18.dp),
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .testTag("interactive_tutorial_dialog")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Guía rápida RentaFácil",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar tutorial", tint = colors.textSecondary)
                }
            }

            // Hero visual banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(16.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_tutorial_finance_1796522128359),
                    contentDescription = "Ilustración tutorial RentaFácil",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, colors.background.copy(alpha = 0.78f))
                            )
                        )
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.emeraldContainer,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = steps[pagerState.currentPage].number,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.emeraldSoft,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth()
            ) { page ->
                val step = steps[page]
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(colors.cyanContainer)
                    ) {
                        Icon(step.icon, contentDescription = null, tint = colors.cyanSoft, modifier = Modifier.size(26.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = step.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = step.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.cardElevated,
                        border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = step.exampleBadge.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.gold
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = step.exampleDetail,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Page indicator dots
            Row(
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                repeat(steps.size) { idx ->
                    val active = idx == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .height(7.dp)
                            .width(if (active) 24.dp else 7.dp)
                            .clip(CircleShape)
                            .background(if (active) colors.emerald else colors.cardBorder)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(
                    onClick = {
                        if (pagerState.currentPage > 0) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        } else {
                            onDismiss()
                        }
                    }
                ) {
                    Text(
                        text = if (pagerState.currentPage > 0) "Anterior" else "Omitir",
                        color = colors.textSecondary
                    )
                }

                Button(
                    onClick = {
                        if (pagerState.currentPage < steps.lastIndex) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        } else {
                            onDismiss()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.emerald, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("tutorial_next_button")
                ) {
                    Text(
                        text = if (pagerState.currentPage < steps.lastIndex) "Siguiente" else "¡Entendido!",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
