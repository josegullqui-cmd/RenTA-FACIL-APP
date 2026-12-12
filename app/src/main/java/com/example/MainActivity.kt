package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.auth.isAuthorizedPrivateOwner
import com.example.auth.performSafeSignOut
import com.example.data.AppPreferences
import com.example.data.MonthlyChargeItem
import com.example.data.PreferencesManager
import com.example.data.RentaFacilRepository
import com.example.data.computeDueDateForPeriod
import com.example.data.evaluateAutomaticDueStatus
import com.example.integrations.PdfGenerator
import com.example.integrations.buildWhatsAppConfirmationMessage
import com.example.integrations.openWhatsAppWithMessage
import com.example.notifications.RentNotificationManager
import com.example.ui.components.GlassCard
import com.example.ui.components.PaymentCelebrationDialog
import com.example.ui.components.PeriodSelectorBar
import com.example.ui.components.TenantPickerBottomSheet
import com.example.ui.screens.AccountModalSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.FirstLaunchWelcomeScreen
import com.example.ui.screens.InteractiveTutorialDialog
import com.example.ui.screens.PaymentRegistrationSheet
import com.example.ui.screens.PaymentsScreen
import com.example.ui.screens.PropertiesScreen
import com.example.ui.screens.TenantsScreen
import com.example.ui.screens.UnauthorizedAccountScreen
import com.example.ui.theme.LocalRentaFacilColors
import com.example.ui.theme.RentaFacilTheme
import com.example.viewmodel.RentaFacilViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

enum class MainTab(
    val routeId: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    INICIO("inicio", "Inicio", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    PROPIEDADES("propiedades", "Propiedades", Icons.Rounded.Apartment, Icons.Outlined.Apartment),
    INQUILINOS("inquilinos", "Inquilinos", Icons.Rounded.People, Icons.Outlined.People),
    COBROS("cobros", "Cobros", Icons.Rounded.Payments, Icons.Outlined.Payments),
    GASTOS("gastos", "Gastos", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        RentNotificationManager.ensureChannels(this)

        setContent {
            val context = LocalContext.current
            val prefsManager = remember(context) { PreferencesManager(context.applicationContext) }
            val appPrefs by prefsManager.preferencesFlow.collectAsStateWithLifecycle(initialValue = AppPreferences())

            RentaFacilTheme(darkTheme = appPrefs.darkModeEnabled) {
                RentaFacilRoot(preferencesManager = prefsManager)
            }
        }
    }
}

@Composable
private fun RentaFacilRoot(preferencesManager: PreferencesManager) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val user = currentUser
    when {
        user == null -> {
            AuthScreen(onAuthSuccess = {})
        }
        !user.isAuthorizedPrivateOwner() -> {
            UnauthorizedAccountScreen(
                signedInEmail = user.email,
                onSignOut = {
                    performSafeSignOut(credentialManager, scope)
                }
            )
        }
        else -> {
            key(user.uid) {
                val viewModel: RentaFacilViewModel = viewModel(
                    key = user.uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val dbId = app.getString(R.string.firestore_database_id)
                            val db = RentaFacilRepository.createConfiguredFirestore(dbId)
                            RentaFacilViewModel(
                                repository = RentaFacilRepository(db),
                                preferencesManager = preferencesManager,
                                appContext = app.applicationContext,
                                currentUserId = user.uid,
                                ownerDisplayName = user.displayName
                            )
                        }
                    }
                )
                AuthenticatedRentaFacilApp(
                    viewModel = viewModel,
                    ownerDisplayName = user.displayName,
                    onSignOut = { performSafeSignOut(credentialManager, scope) }
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedRentaFacilApp(
    viewModel: RentaFacilViewModel,
    ownerDisplayName: String?,
    onSignOut: () -> Unit
) {
    val colors = LocalRentaFacilColors.current
    val context = LocalContext.current

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val celebrationEvent by viewModel.celebrationEvent.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by remember { mutableStateOf(MainTab.INICIO) }
    var showAccountSheet by remember { mutableStateOf(false) }
    var showTutorialDialog by remember { mutableStateOf(false) }
    var showTenantPicker by remember { mutableStateOf(false) }
    var activeChargeForPayment by remember { mutableStateOf<MonthlyChargeItem?>(null) }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    LaunchedEffect(uiState.preferences.notificationsEnabled, uiState.preferences.reminderHour) {
        RentNotificationManager.scheduleDailyReminderCheck(context, uiState.preferences)
    }

    BackHandler(enabled = currentTab != MainTab.INICIO) {
        currentTab = MainTab.INICIO
    }

    if (uiState.isLoading) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = colors.terracotta)
                Spacer(Modifier.height(12.dp))
                Text("Sincronizando tu cartera...", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            }
        }
        return
    }

    if (uiState.needsOnboarding) {
        FirstLaunchWelcomeScreen(
            isBusy = uiState.isBusy,
            onStartClean = { viewModel.startCleanPortfolio() },
            onLoadSampleHouse = { viewModel.loadSampleHouse() },
            onOpenTutorial = { showTutorialDialog = true }
        )
        if (showTutorialDialog) {
            InteractiveTutorialDialog(onDismiss = { showTutorialDialog = false })
        }
        return
    }

    val atmosphericModifier = Modifier
        .fillMaxSize()
        .background(colors.background)
        .drawBehind {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.glowTopStart, Color.Transparent),
                    center = Offset(size.width * 0.15f, size.height * 0.06f),
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width * 0.15f, size.height * 0.06f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.glowTopEnd, Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.12f),
                    radius = size.width * 0.65f
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.88f, size.height * 0.12f)
            )
        }

    BoxWithConstraints(modifier = atmosphericModifier) {
        val useNavigationRail = maxWidth >= 680.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail) {
                NavigationRail(
                    containerColor = colors.cardSurface,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Spacer(Modifier.height(24.dp))
                    MainTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = colors.terracotta,
                                selectedTextColor = colors.terracotta,
                                indicatorColor = colors.navPill,
                                unselectedIconColor = colors.textSecondary,
                                unselectedTextColor = colors.textSecondary
                            )
                        )
                    }
                }
            }

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    RentaFacilTopBar(
                        period = uiState.selectedPeriod,
                        darkMode = uiState.preferences.darkModeEnabled,
                        overdueCount = uiState.kpis.overdueCount,
                        onPrevPeriod = { viewModel.changePeriodBy(-1) },
                        onNextPeriod = { viewModel.changePeriodBy(1) },
                        onOpenTutorial = { showTutorialDialog = true },
                        onToggleTheme = { viewModel.toggleDarkMode() },
                        onOpenAccount = { showAccountSheet = true }
                    )
                },
                bottomBar = {
                    if (!useNavigationRail) {
                        Surface(
                            color = colors.cardSurface,
                            border = BorderStroke(1.dp, colors.cardBorder)
                        ) {
                            NavigationBar(
                                containerColor = Color.Transparent,
                                windowInsets = WindowInsets.navigationBars,
                                tonalElevation = 0.dp
                            ) {
                                MainTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tab.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = colors.terracotta,
                                            selectedTextColor = colors.terracotta,
                                            indicatorColor = colors.navPill,
                                            unselectedIconColor = colors.textSecondary,
                                            unselectedTextColor = colors.textSecondary
                                        ),
                                        modifier = Modifier.testTag("nav_${tab.routeId}")
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (uiState.errorMessage != null) {
                        GlassCard(
                            borderColor = colors.coral.copy(alpha = 0.5f),
                            containerColor = colors.coralContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = uiState.errorMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.coralSoft
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = {
                            val forward = targetState.ordinal >= initialState.ordinal
                            val slideIn = slideInHorizontally(
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                            ) { width -> if (forward) width / 8 else -width / 8 }
                            val slideOut = slideOutHorizontally(
                                animationSpec = tween(180)
                            ) { width -> if (forward) -width / 10 else width / 10 }
                            (fadeIn(tween(220)) + slideIn) togetherWith (fadeOut(tween(150)) + slideOut)
                        },
                        label = "main_tab_transition",
                        modifier = Modifier.fillMaxSize()
                    ) { tab ->
                        when (tab) {
                            MainTab.INICIO -> DashboardScreen(
                                uiState = uiState,
                                onOpenCollectPicker = { showTenantPicker = true },
                                onCollectForItem = { activeChargeForPayment = it },
                                onGoToProperties = { currentTab = MainTab.PROPIEDADES }
                            )
                            MainTab.PROPIEDADES -> PropertiesScreen(
                                uiState = uiState,
                                onSaveProperty = { viewModel.saveProperty(it) },
                                onDeleteProperty = { viewModel.deletePropertyWithUnits(it) },
                                onSaveUnit = { viewModel.saveUnit(it) },
                                onDeleteUnit = { viewModel.deleteUnit(it) }
                            )
                            MainTab.INQUILINOS -> TenantsScreen(
                                uiState = uiState,
                                onSaveTenant = { tenant, prevUnitId -> viewModel.saveTenant(tenant, prevUnitId) },
                                onEndLease = { viewModel.endTenantLease(it) },
                                onCollectForTenant = { tenant ->
                                    val existingCharge = uiState.monthlyCharges.firstOrNull { it.tenant.id == tenant.id }
                                    if (existingCharge != null) {
                                        activeChargeForPayment = existingCharge
                                    } else {
                                        val propName = uiState.properties.firstOrNull { it.id == tenant.propertyId }?.name ?: "Propiedad"
                                        val unitCode = uiState.units.firstOrNull { it.id == tenant.unitId }?.code ?: "Unidad"
                                        val dueDate = computeDueDateForPeriod(uiState.selectedPeriod, tenant.dueDay.toInt())
                                        val total = tenant.netMonthlyRentCents()
                                        activeChargeForPayment = MonthlyChargeItem(
                                            tenant = tenant,
                                            propertyName = propName,
                                            unitCode = unitCode,
                                            period = uiState.selectedPeriod,
                                            dueDateIso = dueDate,
                                            recordedPayment = null,
                                            totalDueCents = total,
                                            amountPaidCents = 0L,
                                            balanceDueCents = total,
                                            dueStatus = evaluateAutomaticDueStatus(total, 0L, dueDate)
                                        )
                                    }
                                },
                                onGoToProperties = { currentTab = MainTab.PROPIEDADES }
                            )
                            MainTab.COBROS -> PaymentsScreen(
                                uiState = uiState,
                                onSelectFilter = { viewModel.selectPaymentFilter(it) },
                                onOpenCollectPicker = { showTenantPicker = true },
                                onCollectForItem = { activeChargeForPayment = it },
                                onDeletePayment = { viewModel.deletePayment(it) }
                            )
                            MainTab.GASTOS -> ExpensesScreen(
                                uiState = uiState,
                                onSaveExpense = { viewModel.saveExpense(it) },
                                onDeleteExpense = { viewModel.deleteExpense(it) },
                                onGoToProperties = { currentTab = MainTab.PROPIEDADES }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTenantPicker) {
        TenantPickerBottomSheet(
            charges = uiState.monthlyCharges,
            onSelectCharge = { selected ->
                showTenantPicker = false
                activeChargeForPayment = selected
            },
            onDismiss = { showTenantPicker = false }
        )
    }

    activeChargeForPayment?.let { charge ->
        PaymentRegistrationSheet(
            chargeItem = charge,
            suggestedFolio = viewModel.nextFolioForCurrentPeriod(),
            onSavePayment = { payment ->
                viewModel.savePayment(payment, charge.tenant, charge.propertyName, charge.unitCode)
                activeChargeForPayment = null
            },
            onDismiss = { activeChargeForPayment = null }
        )
    }

    celebrationEvent?.let { event ->
        PaymentCelebrationDialog(
            event = event,
            onShareWhatsApp = {
                val msg = buildWhatsAppConfirmationMessage(
                    tenantName = event.tenantName,
                    period = event.payment.period,
                    unitLabel = event.unitCode,
                    payment = event.payment
                )
                openWhatsAppWithMessage(context, event.tenantPhone, msg)
            },
            onSharePdf = {
                PdfGenerator.generateAndShareReceiptPdf(
                    context = context,
                    payment = event.payment,
                    tenantName = event.tenantName,
                    propertyName = event.propertyName,
                    unitLabel = event.unitCode
                )
            },
            onDismiss = { viewModel.dismissCelebration() }
        )
    }

    if (showAccountSheet) {
        AccountModalSheet(
            uiState = uiState,
            ownerDisplayName = ownerDisplayName,
            onToggleDarkMode = { viewModel.toggleDarkMode() },
            onUpdateNotificationSettings = { enabled, days, onDue, interval, hour ->
                viewModel.updateNotificationSettings(enabled, days, onDue, interval, hour)
            },
            onLoadSampleHouse = { viewModel.loadSampleHouse() },
            onClearPortfolio = { viewModel.clearEntirePortfolio() },
            onOpenTutorial = { showTutorialDialog = true },
            onSignOut = onSignOut,
            onDismiss = { showAccountSheet = false }
        )
    }

    if (showTutorialDialog) {
        InteractiveTutorialDialog(onDismiss = { showTutorialDialog = false })
    }
}

@Composable
private fun RentaFacilTopBar(
    period: String,
    darkMode: Boolean,
    overdueCount: Int,
    onPrevPeriod: () -> Unit,
    onNextPeriod: () -> Unit,
    onOpenTutorial: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenAccount: () -> Unit
) {
    val colors = LocalRentaFacilColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.img_rentafacil_icon_1796522125470),
                    contentDescription = "Logo RentaFácil",
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, colors.cardBorder, RoundedCornerShape(10.dp))
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "RentaFácil",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    if (overdueCount > 0) {
                        Text(
                            text = "$overdueCount cobro(s) vencido(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.coral
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpenTutorial,
                    modifier = Modifier.testTag("topbar_help_button")
                ) {
                    Icon(Icons.Rounded.HelpOutline, contentDescription = "Tutorial rápido", tint = colors.olive)
                }
                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier.testTag("topbar_theme_button")
                ) {
                    Icon(
                        imageVector = if (darkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = "Cambiar modo claro u oscuro",
                        tint = colors.terracotta
                    )
                }
                IconButton(
                    onClick = onOpenAccount,
                    modifier = Modifier.testTag("topbar_account_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.terracottaContainer)
                            .border(1.dp, colors.terracotta.copy(alpha = 0.35f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = "Mi cuenta",
                            tint = colors.terracotta,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        PeriodSelectorBar(
            period = period,
            onPrevious = onPrevPeriod,
            onNext = onNextPeriod,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
