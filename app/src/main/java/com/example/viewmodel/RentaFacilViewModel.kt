package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppPreferences
import com.example.data.ContractStatus
import com.example.data.DueBadgeKind
import com.example.data.Expense
import com.example.data.ExpensePaidBy
import com.example.data.MonthlyChargeItem
import com.example.data.Payment
import com.example.data.PaymentFilter
import com.example.data.PreferencesManager
import com.example.data.Property
import com.example.data.PropertyUnit
import com.example.data.RentaFacilRepository
import com.example.data.Tenant
import com.example.data.UserProfile
import com.example.data.computeDueDateForPeriod
import com.example.data.currentPeriodIso
import com.example.data.evaluateAutomaticDueStatus
import com.example.data.formatUsd
import com.example.data.generateNextFolio
import com.example.data.shiftPeriod
import com.example.notifications.RentNotificationManager
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardKpis(
    val totalCollectedCents: Long = 0L,
    val totalPendingCents: Long = 0L,
    val totalExpensesCents: Long = 0L,
    val netProfitCents: Long = 0L,
    val netMarginPercent: Int = 0,
    val overdueCount: Int = 0,
    val dueSoonCount: Int = 0
)

data class PaymentCelebrationEvent(
    val payment: Payment,
    val tenantName: String,
    val propertyName: String,
    val unitCode: String,
    val tenantPhone: String
)

data class RentaFacilUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val userProfile: UserProfile? = null,
    val selectedPeriod: String = currentPeriodIso(),
    val selectedPaymentFilter: PaymentFilter = PaymentFilter.TODOS,
    val properties: List<Property> = emptyList(),
    val units: List<PropertyUnit> = emptyList(),
    val tenants: List<Tenant> = emptyList(),
    val payments: List<Payment> = emptyList(),
    val expenses: List<Expense> = emptyList(),
    val periodPayments: List<Payment> = emptyList(),
    val periodExpenses: List<Expense> = emptyList(),
    val monthlyCharges: List<MonthlyChargeItem> = emptyList(),
    val filteredCharges: List<MonthlyChargeItem> = emptyList(),
    val prioritizedAlerts: List<MonthlyChargeItem> = emptyList(),
    val kpis: DashboardKpis = DashboardKpis(),
    val preferences: AppPreferences = AppPreferences(),
    val isBusy: Boolean = false
) {
    val needsOnboarding: Boolean
        get() = !isLoading &&
            userProfile?.onboardingCompleted != true &&
            properties.isEmpty() &&
            tenants.isEmpty()
}

private data class FirestoreBundle(
    val profile: UserProfile?,
    val properties: List<Property>,
    val units: List<PropertyUnit>,
    val tenants: List<Tenant>,
    val payments: List<Payment>,
    val expenses: List<Expense>
)

private sealed interface BundleStreamState {
    data object Loading : BundleStreamState
    data class Ready(val bundle: FirestoreBundle) : BundleStreamState
    data class Error(val message: String) : BundleStreamState
}

class RentaFacilViewModel(
    private val repository: RentaFacilRepository,
    private val preferencesManager: PreferencesManager,
    private val appContext: Context,
    private val currentUserId: String,
    ownerDisplayName: String?
) : ViewModel() {

    private val _selectedPeriod = MutableStateFlow(currentPeriodIso())
    private val _selectedPaymentFilter = MutableStateFlow(PaymentFilter.TODOS)
    private val _isBusy = MutableStateFlow(false)

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _celebrationEvent = MutableStateFlow<PaymentCelebrationEvent?>(null)
    val celebrationEvent: StateFlow<PaymentCelebrationEvent?> = _celebrationEvent.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureOwnerProfile(ownerDisplayName)
        }
    }

    private fun <T> Flow<T>.unwrapFirestoreErrors(label: String): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing $label", firestoreError ?: error)
        throw (firestoreError ?: error)
    }

    private val firestoreBundleState: StateFlow<BundleStreamState> = combine(
        repository.observeUserProfile(currentUserId).unwrapFirestoreErrors("profile"),
        repository.observeProperties(currentUserId).unwrapFirestoreErrors("properties"),
        repository.observeUnits(currentUserId).unwrapFirestoreErrors("units"),
        repository.observeTenants(currentUserId).unwrapFirestoreErrors("tenants"),
        repository.observePayments(currentUserId).unwrapFirestoreErrors("payments"),
        repository.observeExpenses(currentUserId).unwrapFirestoreErrors("expenses")
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        BundleStreamState.Ready(
            FirestoreBundle(
                profile = values[0] as UserProfile?,
                properties = (values[1] as List<Property>).sortedBy { it.name.lowercase() },
                units = (values[2] as List<PropertyUnit>).sortedBy { it.code.lowercase() },
                tenants = (values[3] as List<Tenant>).sortedBy { it.fullName.lowercase() },
                payments = (values[4] as List<Payment>).sortedByDescending { it.paymentDate },
                expenses = (values[5] as List<Expense>).sortedByDescending { it.paymentDate }
            )
        ) as BundleStreamState
    }.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        emit(BundleStreamState.Error(root.localizedMessage ?: "Error de sincronización con Firestore."))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = BundleStreamState.Loading
    )

    val uiState: StateFlow<RentaFacilUiState> = combine(
        firestoreBundleState,
        _selectedPeriod,
        _selectedPaymentFilter,
        preferencesManager.preferencesFlow,
        _isBusy
    ) { bundleState, period, paymentFilter, prefs, busy ->
        when (bundleState) {
            is BundleStreamState.Loading -> RentaFacilUiState(
                isLoading = true,
                selectedPeriod = period,
                selectedPaymentFilter = paymentFilter,
                preferences = prefs,
                isBusy = busy
            )
            is BundleStreamState.Error -> RentaFacilUiState(
                isLoading = false,
                errorMessage = bundleState.message,
                selectedPeriod = period,
                selectedPaymentFilter = paymentFilter,
                preferences = prefs,
                isBusy = busy
            )
            is BundleStreamState.Ready -> buildUiState(
                bundle = bundleState.bundle,
                period = period,
                filter = paymentFilter,
                prefs = prefs,
                isBusy = busy
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = RentaFacilUiState(isLoading = true)
    )

    private fun buildUiState(
        bundle: FirestoreBundle,
        period: String,
        filter: PaymentFilter,
        prefs: AppPreferences,
        isBusy: Boolean
    ): RentaFacilUiState {
        val propertyById = bundle.properties.associateBy { it.id }
        val unitById = bundle.units.associateBy { it.id }
        val tenantById = bundle.tenants.associateBy { it.id }

        val periodPayments = bundle.payments.filter { it.period == period }
        val periodExpenses = bundle.expenses.filter { it.period == period }
        val paymentByTenant = periodPayments.associateBy { it.tenantId }

        val activeTenants = bundle.tenants.filter { it.contractStatusEnum() == ContractStatus.ACTIVO }
        val charges = mutableListOf<MonthlyChargeItem>()

        // Project all active tenants for this period (recorded OR awaiting payment)
        activeTenants.forEach { tenant ->
            val recorded = paymentByTenant[tenant.id]
            val dueDateIso = recorded?.dueDate?.ifBlank { null }
                ?: computeDueDateForPeriod(period, tenant.dueDay.toInt())
            val totalDue = recorded?.totalDueCents ?: tenant.netMonthlyRentCents()
            val amountPaid = recorded?.amountPaidCents ?: 0L
            val balanceDue = (totalDue - amountPaid).coerceAtLeast(0L)
            val status = evaluateAutomaticDueStatus(
                totalDueCents = totalDue,
                amountPaidCents = amountPaid,
                dueDateIso = dueDateIso
            )
            charges.add(
                MonthlyChargeItem(
                    tenant = tenant,
                    propertyName = propertyById[tenant.propertyId]?.name ?: "Propiedad",
                    unitCode = unitById[tenant.unitId]?.code ?: "Unidad",
                    period = period,
                    dueDateIso = dueDateIso,
                    recordedPayment = recorded,
                    totalDueCents = totalDue,
                    amountPaidCents = amountPaid,
                    balanceDueCents = balanceDue,
                    dueStatus = status
                )
            )
        }

        // Also include payments recorded for finalized tenants in that period
        periodPayments.forEach { payment ->
            if (activeTenants.none { it.id == payment.tenantId }) {
                val tenant = tenantById[payment.tenantId] ?: Tenant(
                    id = payment.tenantId,
                    fullName = "Inquilino",
                    propertyId = payment.propertyId,
                    unitId = payment.unitId,
                    contractStatus = ContractStatus.FINALIZADO.code
                )
                val status = evaluateAutomaticDueStatus(
                    totalDueCents = payment.totalDueCents,
                    amountPaidCents = payment.amountPaidCents,
                    dueDateIso = payment.dueDate
                )
                charges.add(
                    MonthlyChargeItem(
                        tenant = tenant,
                        propertyName = propertyById[payment.propertyId]?.name ?: "Propiedad",
                        unitCode = unitById[payment.unitId]?.code ?: "Unidad",
                        period = period,
                        dueDateIso = payment.dueDate,
                        recordedPayment = payment,
                        totalDueCents = payment.totalDueCents,
                        amountPaidCents = payment.amountPaidCents,
                        balanceDueCents = payment.balanceDueCents,
                        dueStatus = status
                    )
                )
            }
        }

        val sortedCharges = charges.sortedBy { it.dueStatus.urgencyRank }

        val filteredCharges = when (filter) {
            PaymentFilter.TODOS -> sortedCharges
            PaymentFilter.ATRASADOS -> sortedCharges.filter { it.isOverdue }
            PaymentFilter.POR_VENCER -> sortedCharges.filter {
                !it.isPaid && !it.isOverdue && !it.isPartial
            }
            PaymentFilter.PARCIALES -> sortedCharges.filter { it.isPartial }
            PaymentFilter.PAGADOS -> sortedCharges.filter { it.isPaid }
        }

        val alerts = sortedCharges.filter { item ->
            !item.isPaid && (
                item.dueStatus.kind == DueBadgeKind.VENCIDO ||
                    item.dueStatus.kind == DueBadgeKind.VENCE_HOY ||
                    item.dueStatus.kind == DueBadgeKind.PARCIAL ||
                    (item.dueStatus.kind == DueBadgeKind.POR_VENCER &&
                        kotlin.math.abs(item.dueStatus.daysDelta) <= prefs.notifyDaysBefore.coerceAtLeast(5))
                )
        }

        val totalCollected = sortedCharges.sumOf { it.amountPaidCents }
        val totalPending = sortedCharges.sumOf { it.balanceDueCents }
        val ownerExpenses = periodExpenses
            .filter { it.paidByEnum() == ExpensePaidBy.PROPIETARIO }
            .sumOf { it.amountCents }
        val netProfit = totalCollected - ownerExpenses
        val marginPct = if (totalCollected > 0L) {
            ((netProfit * 100L) / totalCollected).toInt().coerceIn(-100, 100)
        } else 0

        val overdueCount = sortedCharges.count { it.isOverdue }
        val dueSoonCount = sortedCharges.count {
            !it.isPaid && !it.isOverdue && kotlin.math.abs(it.dueStatus.daysDelta) <= prefs.notifyDaysBefore
        }

        // Keep lightweight offline notification cache synced
        syncOfflineAlertCache(overdueCount, dueSoonCount, alerts.firstOrNull())

        return RentaFacilUiState(
            isLoading = false,
            errorMessage = null,
            userProfile = bundle.profile,
            selectedPeriod = period,
            selectedPaymentFilter = filter,
            properties = bundle.properties,
            units = bundle.units,
            tenants = bundle.tenants,
            payments = bundle.payments,
            expenses = bundle.expenses,
            periodPayments = periodPayments,
            periodExpenses = periodExpenses,
            monthlyCharges = sortedCharges,
            filteredCharges = filteredCharges,
            prioritizedAlerts = alerts,
            kpis = DashboardKpis(
                totalCollectedCents = totalCollected,
                totalPendingCents = totalPending,
                totalExpensesCents = ownerExpenses,
                netProfitCents = netProfit,
                netMarginPercent = marginPct,
                overdueCount = overdueCount,
                dueSoonCount = dueSoonCount
            ),
            preferences = prefs,
            isBusy = isBusy
        )
    }

    private fun syncOfflineAlertCache(
        overdueCount: Int,
        dueSoonCount: Int,
        topAlert: MonthlyChargeItem?
    ) {
        viewModelScope.launch {
            val headline = when {
                overdueCount > 0 -> "RentaFácil • $overdueCount cobro(s) vencido(s)"
                dueSoonCount > 0 -> "RentaFácil • $dueSoonCount cobro(s) por vencer"
                else -> ""
            }
            val body = topAlert?.let {
                "${it.tenant.fullName} (${it.unitCode}): ${it.dueStatus.label} • Saldo ${formatUsd(it.balanceDueCents)}"
            } ?: ""
            preferencesManager.updateCachedAlerts(overdueCount, dueSoonCount, headline, body)
        }
    }

    // --- PERIOD, FILTER & PREFERENCES ACTIONS ---

    fun changePeriodBy(deltaMonths: Int) {
        _selectedPeriod.value = shiftPeriod(_selectedPeriod.value, deltaMonths)
    }

    fun selectPeriod(period: String) {
        _selectedPeriod.value = period
    }

    fun selectPaymentFilter(filter: PaymentFilter) {
        _selectedPaymentFilter.value = filter
    }

    fun toggleDarkMode() {
        viewModelScope.launch {
            val current = uiState.value.preferences.darkModeEnabled
            preferencesManager.setDarkMode(!current)
        }
    }

    fun updateNotificationSettings(
        enabled: Boolean,
        daysBefore: Int,
        onDueDay: Boolean,
        overdueIntervalDays: Int,
        reminderHour: Int
    ) {
        viewModelScope.launch {
            preferencesManager.updateNotificationSettings(
                enabled = enabled,
                daysBefore = daysBefore,
                onDueDay = onDueDay,
                overdueIntervalDays = overdueIntervalDays,
                reminderHour = reminderHour
            )
            val updated = preferencesManager.getSnapshot()
            RentNotificationManager.scheduleDailyReminderCheck(appContext, updated)
            _snackbarMessage.value = if (enabled) {
                "Recordatorios locales configurados (${reminderHour}:00)."
            } else {
                "Notificaciones locales pausadas."
            }
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun dismissCelebration() {
        _celebrationEvent.value = null
    }

    fun nextFolioForCurrentPeriod(): String {
        val state = uiState.value
        return generateNextFolio(state.selectedPeriod, state.periodPayments)
    }

    // --- ONBOARDING, SAMPLE & PORTFOLIO RESET ---

    fun startCleanPortfolio() {
        runBusyAction("¡Listo! Empezamos en limpio con tus propiedades reales.") {
            repository.markOnboardingCompleted()
        }
    }

    fun loadSampleHouse() {
        val period = _selectedPeriod.value
        runBusyAction("Casa de prueba cargada (1 propiedad, 3 unidades, 2 inquilinos, 2 cobros y 2 gastos).") {
            repository.loadSampleHouse(period)
        }
    }

    fun clearEntirePortfolio() {
        runBusyAction("Cartera borrada correctamente. Puedes iniciar de nuevo.") {
            repository.clearEntirePortfolio()
        }
    }

    // --- CRUD ACTIONS ---

    fun saveProperty(property: Property) {
        val label = if (property.id.isBlank()) "Propiedad creada." else "Propiedad actualizada."
        runBusyAction(label) { repository.saveProperty(property) }
    }

    fun deletePropertyWithUnits(property: Property) {
        val unitIds = uiState.value.units.filter { it.propertyId == property.id }.map { it.id }
        runBusyAction("Propiedad y ${unitIds.size} unidad(es) eliminadas.") {
            repository.deletePropertyWithUnits(property.id, unitIds)
        }
    }

    fun saveUnit(unit: PropertyUnit) {
        val label = if (unit.id.isBlank()) "Unidad agregada." else "Unidad actualizada."
        runBusyAction(label) { repository.saveUnit(unit) }
    }

    fun deleteUnit(unitId: String) {
        runBusyAction("Unidad eliminada.") { repository.deleteUnit(unitId) }
    }

    fun saveTenant(tenant: Tenant, previousUnitId: String?) {
        val label = if (tenant.id.isBlank()) "Inquilino y contrato registrados." else "Inquilino actualizado."
        runBusyAction(label) { repository.saveTenantAndSyncUnit(tenant, previousUnitId) }
    }

    fun endTenantLease(tenant: Tenant) {
        runBusyAction("Arriendo finalizado y unidad liberada a Disponible.") {
            repository.endTenantLeaseAndReleaseUnit(tenant)
        }
    }

    fun savePayment(payment: Payment, tenant: Tenant, propertyName: String, unitCode: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.savePayment(payment)
            _isBusy.value = false
            result.onSuccess { savedPayment ->
                _celebrationEvent.value = PaymentCelebrationEvent(
                    payment = savedPayment,
                    tenantName = tenant.fullName,
                    propertyName = propertyName,
                    unitCode = unitCode,
                    tenantPhone = tenant.phone
                )
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "No se pudo guardar el cobro."
            }
        }
    }

    fun deletePayment(paymentId: String) {
        runBusyAction("Cobro eliminado.") { repository.deletePayment(paymentId) }
    }

    fun saveExpense(expense: Expense) {
        val label = if (expense.id.isBlank()) "Gasto registrado." else "Gasto actualizado."
        runBusyAction(label) { repository.saveExpense(expense) }
    }

    fun deleteExpense(expenseId: String) {
        runBusyAction("Gasto eliminado.") { repository.deleteExpense(expenseId) }
    }

    private fun runBusyAction(successMessage: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = block()
            _isBusy.value = false
            result.onSuccess {
                _snackbarMessage.value = successMessage
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Ocurrió un error al guardar."
            }
        }
    }

    private companion object {
        const val TAG = "RentaFacilVM"
    }
}
