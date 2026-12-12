package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Calendar
import java.util.Locale

class RentaFacilRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        createConfiguredFirestore(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        fun createConfiguredFirestore(databaseId: String): FirebaseFirestore {
            val instance = FirebaseFirestore.getInstance(databaseId)
            try {
                val settings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                    .build()
                instance.firestoreSettings = settings
            } catch (_: IllegalStateException) {
                // Firestore instance already started with settings; reuse safely.
            }
            return instance
        }
    }

    private fun requireAuthorizedUid(): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("Debes iniciar sesión con Google para continuar.")
        if (!user.email.equals(AUTHORIZED_OWNER_EMAIL, ignoreCase = true) || !user.isEmailVerified) {
            throw SecurityException("Acceso privado exclusivo para $AUTHORIZED_OWNER_EMAIL.")
        }
        return user.uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    // --- REALTIME SNAPSHOT OBSERVERS ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            userDoc(userId).snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observeProperties(userId: String): Flow<List<Property>> = observeSubcollection(
        userId = userId,
        subcollection = "properties",
        clazz = Property::class.java
    )

    fun observeUnits(userId: String): Flow<List<PropertyUnit>> = observeSubcollection(
        userId = userId,
        subcollection = "units",
        clazz = PropertyUnit::class.java
    )

    fun observeTenants(userId: String): Flow<List<Tenant>> = observeSubcollection(
        userId = userId,
        subcollection = "tenants",
        clazz = Tenant::class.java
    )

    fun observePayments(userId: String): Flow<List<Payment>> = observeSubcollection(
        userId = userId,
        subcollection = "payments",
        clazz = Payment::class.java
    )

    fun observeExpenses(userId: String): Flow<List<Expense>> = observeSubcollection(
        userId = userId,
        subcollection = "expenses",
        clazz = Expense::class.java
    )

    private fun <T> observeSubcollection(
        userId: String,
        subcollection: String,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val path = "users/$userId/$subcollection"
        emitAll(
            userDoc(userId).collection(subcollection)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    private fun logStreamError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(toLog, operationType, path)
        }
    }

    // --- USER PROFILE & ONBOARDING ---

    suspend fun ensureOwnerProfile(displayName: String?): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireAuthorizedUid()
            path = "users/$uid"
            val docRef = userDoc(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("email", AUTHORIZED_OWNER_EMAIL)
                    if (!displayName.isNullOrBlank()) put("displayName", displayName.trim().take(120))
                    put("onboardingCompleted", false)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun markOnboardingCompleted(): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireAuthorizedUid()
            path = "users/$uid"
            val docRef = userDoc(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "email" to AUTHORIZED_OWNER_EMAIL,
                        "onboardingCompleted" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "onboardingCompleted" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- PROPERTIES & UNITS CRUD ---

    suspend fun saveProperty(property: Property): Result<Unit> {
        var path = "users/properties"
        return try {
            val uid = requireAuthorizedUid()
            require(property.name.isNotBlank()) { "El nombre de la propiedad es obligatorio." }
            require(property.address.isNotBlank()) { "La dirección es obligatoria." }
            require(property.city.isNotBlank()) { "La ciudad es obligatoria." }
            val collection = userDoc(uid).collection("properties")
            if (property.id.isBlank()) {
                val ref = collection.document()
                path = ref.path
                ref.set(property.toCreateMap()).await()
            } else {
                val ref = collection.document(property.id)
                path = ref.path
                ref.update(property.toUpdateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePropertyWithUnits(
        propertyId: String,
        associatedUnitIds: List<String>
    ): Result<Unit> {
        var path = "users/properties/$propertyId"
        return try {
            val uid = requireAuthorizedUid()
            require(propertyId.isNotBlank()) { "ID de propiedad inválido." }
            path = "users/$uid/properties/$propertyId"
            val batch = db.batch()
            associatedUnitIds.forEach { unitId ->
                batch.delete(userDoc(uid).collection("units").document(unitId))
            }
            batch.delete(userDoc(uid).collection("properties").document(propertyId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveUnit(unit: PropertyUnit): Result<Unit> {
        var path = "users/units"
        return try {
            val uid = requireAuthorizedUid()
            require(unit.propertyId.isNotBlank()) { "Selecciona una propiedad." }
            require(unit.code.isNotBlank()) { "El código de la unidad es obligatorio." }
            require(unit.floor.isNotBlank()) { "El piso es obligatorio." }
            val collection = userDoc(uid).collection("units")
            if (unit.id.isBlank()) {
                val ref = collection.document()
                path = ref.path
                ref.set(unit.toCreateMap()).await()
            } else {
                val ref = collection.document(unit.id)
                path = ref.path
                ref.update(unit.toUpdateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUnit(unitId: String): Result<Unit> {
        var path = "users/units/$unitId"
        return try {
            val uid = requireAuthorizedUid()
            require(unitId.isNotBlank()) { "ID de unidad inválido." }
            val ref = userDoc(uid).collection("units").document(unitId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- TENANTS & CONTRACTS CRUD ---

    suspend fun saveTenantAndSyncUnit(
        tenant: Tenant,
        previousUnitId: String? = null
    ): Result<Unit> {
        var path = "users/tenants"
        return try {
            val uid = requireAuthorizedUid()
            require(tenant.fullName.isNotBlank()) { "El nombre del inquilino es obligatorio." }
            require(tenant.phone.filter { it.isDigit() }.length >= 5) { "Ingresa un número telefónico válido." }
            require(tenant.propertyId.isNotBlank() && tenant.unitId.isNotBlank()) {
                "Debes asignar una propiedad y una unidad."
            }
            val tenantsCol = userDoc(uid).collection("tenants")
            val unitsCol = userDoc(uid).collection("units")
            val batch = db.batch()

            if (tenant.id.isBlank()) {
                val ref = tenantsCol.document()
                path = ref.path
                batch.set(ref, tenant.toCreateMap())
            } else {
                val ref = tenantsCol.document(tenant.id)
                path = ref.path
                batch.update(ref, tenant.toUpdateMap())
            }

            if (!previousUnitId.isNullOrBlank() && previousUnitId != tenant.unitId) {
                batch.update(
                    unitsCol.document(previousUnitId),
                    mapOf(
                        "status" to UnitStatus.DISPONIBLE.code,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val desiredUnitStatus = if (tenant.contractStatusEnum() == ContractStatus.ACTIVO) {
                UnitStatus.OCUPADO.code
            } else {
                UnitStatus.DISPONIBLE.code
            }
            batch.update(
                unitsCol.document(tenant.unitId),
                mapOf(
                    "status" to desiredUnitStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun endTenantLeaseAndReleaseUnit(tenant: Tenant): Result<Unit> {
        var path = "users/tenants/${tenant.id}"
        return try {
            val uid = requireAuthorizedUid()
            require(tenant.id.isNotBlank()) { "ID de inquilino inválido." }
            path = "users/$uid/tenants/${tenant.id}"
            val batch = db.batch()
            batch.update(
                userDoc(uid).collection("tenants").document(tenant.id),
                mapOf(
                    "contractStatus" to ContractStatus.FINALIZADO.code,
                    "endDate" to todayIsoDate(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (tenant.unitId.isNotBlank()) {
                batch.update(
                    userDoc(uid).collection("units").document(tenant.unitId),
                    mapOf(
                        "status" to UnitStatus.DISPONIBLE.code,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- PAYMENTS CRUD ---

    suspend fun savePayment(payment: Payment): Result<Payment> {
        var path = "users/payments"
        return try {
            val uid = requireAuthorizedUid()
            require(payment.tenantId.isNotBlank()) { "Selecciona un inquilino." }
            require(payment.folio.isNotBlank()) { "El folio del recibo es obligatorio." }
            val collection = userDoc(uid).collection("payments")
            val savedId: String
            if (payment.id.isBlank()) {
                val ref = collection.document()
                savedId = ref.id
                path = ref.path
                ref.set(payment.toCreateMap()).await()
            } else {
                val ref = collection.document(payment.id)
                savedId = ref.id
                path = ref.path
                ref.update(payment.toUpdateMap()).await()
            }
            Result.success(payment.copy(id = savedId))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePayment(paymentId: String): Result<Unit> {
        var path = "users/payments/$paymentId"
        return try {
            val uid = requireAuthorizedUid()
            require(paymentId.isNotBlank()) { "ID de cobro inválido." }
            val ref = userDoc(uid).collection("payments").document(paymentId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- EXPENSES CRUD ---

    suspend fun saveExpense(expense: Expense): Result<Unit> {
        var path = "users/expenses"
        return try {
            val uid = requireAuthorizedUid()
            require(expense.propertyId.isNotBlank()) { "Selecciona una propiedad." }
            require(expense.amountCents > 0L) { "Ingresa un monto mayor a $0.00." }
            val collection = userDoc(uid).collection("expenses")
            if (expense.id.isBlank()) {
                val ref = collection.document()
                path = ref.path
                ref.set(expense.toCreateMap()).await()
            } else {
                val ref = collection.document(expense.id)
                path = ref.path
                ref.update(expense.toUpdateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(expenseId: String): Result<Unit> {
        var path = "users/expenses/$expenseId"
        return try {
            val uid = requireAuthorizedUid()
            require(expenseId.isNotBlank()) { "ID de gasto inválido." }
            val ref = userDoc(uid).collection("expenses").document(expenseId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- SAMPLE HOUSE LOADER (1 property, 3 units, 2 tenants, 2 payments, 2 expenses) ---

    suspend fun loadSampleHouse(activePeriod: String): Result<Unit> {
        var path = "users/sample"
        return try {
            val uid = requireAuthorizedUid()
            val root = userDoc(uid)
            path = root.path

            val today = todayIsoDate()
            val cal = Calendar.getInstance()
            val todayDay = cal.get(Calendar.DAY_OF_MONTH)
            val overdueDueDay = (todayDay - 4).coerceAtLeast(1)
            val paidDueDay = (todayDay - 1).coerceAtLeast(1)

            val propId = "demo_prop_${System.currentTimeMillis()}"
            val unit1Id = "demo_unit1_${System.currentTimeMillis()}"
            val unit2Id = "demo_unit2_${System.currentTimeMillis()}"
            val unit3Id = "demo_unit3_${System.currentTimeMillis()}"
            val tenant1Id = "demo_ten1_${System.currentTimeMillis()}"
            val tenant2Id = "demo_ten2_${System.currentTimeMillis()}"
            val pay1Id = "demo_pay1_${System.currentTimeMillis()}"
            val pay2Id = "demo_pay2_${System.currentTimeMillis()}"
            val exp1Id = "demo_exp1_${System.currentTimeMillis()}"
            val exp2Id = "demo_exp2_${System.currentTimeMillis()}"

            val compactPeriod = activePeriod.replace("-", "")
            val batch = db.batch()

            // Ensure profile marked onboarded
            val profileSnap = root.get().await()
            if (!profileSnap.exists()) {
                batch.set(
                    root,
                    mapOf(
                        "userId" to uid,
                        "email" to AUTHORIZED_OWNER_EMAIL,
                        "onboardingCompleted" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    root,
                    mapOf(
                        "onboardingCompleted" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // 1 Property
            val prop = Property(
                name = "Residencia Mirador Norte",
                address = "Av. República del Salvador N34-120",
                city = "Quito",
                propertyType = PropertyType.EDIFICIO_DEPARTAMENTOS.code,
                targetMarginPercent = 78L,
                notes = "Casa de muestra con 3 unidades independientes y medidores separados."
            )
            batch.set(root.collection("properties").document(propId), prop.toCreateMap())

            // 3 Units
            val u1 = PropertyUnit(
                propertyId = propId,
                code = "101",
                floor = "Piso 1",
                unitType = UnitType.DEPARTAMENTO_EXCLUSIVO.code,
                suggestedRentCents = 42000L,
                status = UnitStatus.OCUPADO.code,
                description = "Departamento de 2 dormitorios con parqueadero."
            )
            val u2 = PropertyUnit(
                propertyId = propId,
                code = "201",
                floor = "Piso 2",
                unitType = UnitType.SUITE_INDIVIDUAL.code,
                suggestedRentCents = 32000L,
                status = UnitStatus.OCUPADO.code,
                description = "Suite luminosa con vista al parque y cocina equipada."
            )
            val u3 = PropertyUnit(
                propertyId = propId,
                code = "301",
                floor = "Piso 3",
                unitType = UnitType.ESTUDIO_AMOBLADO.code,
                suggestedRentCents = 26000L,
                status = UnitStatus.DISPONIBLE.code,
                description = "Estudio moderno recién pintado, listo para arrendar."
            )
            batch.set(root.collection("units").document(unit1Id), u1.toCreateMap())
            batch.set(root.collection("units").document(unit2Id), u2.toCreateMap())
            batch.set(root.collection("units").document(unit3Id), u3.toCreateMap())

            // 2 Tenants
            val t1 = Tenant(
                fullName = "Andrea Paredes",
                phone = "0994821034",
                occupationOrEmail = "Diseñadora • andrea.paredes@ejemplo.ec",
                referenceContact = "Jorge Paredes (Papá)",
                referencePhone = "0981122334",
                propertyId = propId,
                unitId = unit1Id,
                billingFrequency = BillingFrequency.MENSUAL.code,
                dueDay = paidDueDay.toLong(),
                startDate = "${activePeriod.take(4)}-01-05",
                endDate = "${activePeriod.take(4)}-12-31",
                depositCents = 42000L,
                depositStatus = DepositStatus.RECIBIDO.code,
                baseRentCents = 42000L,
                extraChargesCents = 1500L,
                discountsCents = 0L,
                contractStatus = ContractStatus.ACTIVO.code
            )
            val t2 = Tenant(
                fullName = "Mateo Villacís",
                phone = "0987654321",
                occupationOrEmail = "Ingeniero de Software",
                referenceContact = "Elena Villacís (Hermana)",
                referencePhone = "0993344556",
                propertyId = propId,
                unitId = unit2Id,
                billingFrequency = BillingFrequency.MENSUAL.code,
                dueDay = overdueDueDay.toLong(),
                startDate = "${activePeriod.take(4)}-03-01",
                endDate = "${activePeriod.take(4)}-12-31",
                depositCents = 32000L,
                depositStatus = DepositStatus.RECIBIDO.code,
                baseRentCents = 32000L,
                extraChargesCents = 0L,
                discountsCents = 1000L,
                contractStatus = ContractStatus.ACTIVO.code
            )
            batch.set(root.collection("tenants").document(tenant1Id), t1.toCreateMap())
            batch.set(root.collection("tenants").document(tenant2Id), t2.toCreateMap())

            // 2 Payments (1 Paid, 1 Partial/Overdue so owner sees both states immediately)
            val p1 = Payment(
                period = activePeriod,
                tenantId = tenant1Id,
                propertyId = propId,
                unitId = unit1Id,
                folio = "REC-$compactPeriod-001",
                baseRentCents = 42000L,
                extraChargesCents = 1500L,
                discountsCents = 0L,
                totalDueCents = 43500L,
                amountPaidCents = 43500L,
                balanceDueCents = 0L,
                paymentMethod = PaymentMethod.TRANSFERENCIA_BANCARIA.code,
                referenceNumber = "PICH-847291",
                paymentDate = today,
                dueDate = computeDueDateForPeriod(activePeriod, paidDueDay),
                manualNotes = "Transferencia puntual desde Banco Pichincha."
            )
            val p2 = Payment(
                period = activePeriod,
                tenantId = tenant2Id,
                propertyId = propId,
                unitId = unit2Id,
                folio = "REC-$compactPeriod-002",
                baseRentCents = 32000L,
                extraChargesCents = 0L,
                discountsCents = 1000L,
                totalDueCents = 31000L,
                amountPaidCents = 15000L,
                balanceDueCents = 16000L,
                paymentMethod = PaymentMethod.BILLETERA_DIGITAL.code,
                referenceNumber = "DEUNA-40912",
                paymentDate = today,
                dueDate = computeDueDateForPeriod(activePeriod, overdueDueDay),
                manualNotes = "Abono inicial; completa saldo este fin de semana."
            )
            batch.set(root.collection("payments").document(pay1Id), p1.toCreateMap())
            batch.set(root.collection("payments").document(pay2Id), p2.toCreateMap())

            // 2 Expenses
            val e1 = Expense(
                period = activePeriod,
                propertyId = propId,
                category = ExpenseCategory.LUZ_ELECTRICA.code,
                amountCents = 3640L,
                paymentDate = today,
                meterReference = "EEQ-204981",
                paidBy = ExpensePaidBy.PROPIETARIO.code,
                notes = "Planilla eléctrica pasillos y bomba de agua."
            )
            val e2 = Expense(
                period = activePeriod,
                propertyId = propId,
                category = ExpenseCategory.INTERNET_FIBRA.code,
                amountCents = 2999L,
                paymentDate = today,
                meterReference = "NET-88310",
                paidBy = ExpensePaidBy.PROPIETARIO.code,
                notes = "Fibra óptica compartida 300 Mbps."
            )
            batch.set(root.collection("expenses").document(exp1Id), e1.toCreateMap())
            batch.set(root.collection("expenses").document(exp2Id), e2.toCreateMap())

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- CLEAR ENTIRE PORTFOLIO (Reset for clean restart) ---

    suspend fun clearEntirePortfolio(): Result<Unit> {
        var path = "users/clear"
        return try {
            val uid = requireAuthorizedUid()
            val root = userDoc(uid)
            path = root.path
            val subcollections = listOf("payments", "expenses", "tenants", "units", "properties")
            for (colName in subcollections) {
                val snap = root.collection(colName).get().await()
                if (!snap.isEmpty) {
                    val chunks = snap.documents.chunked(400)
                    for (chunk in chunks) {
                        val batch = db.batch()
                        chunk.forEach { doc -> batch.delete(doc.reference) }
                        batch.commit().await()
                    }
                }
            }
            // Reset onboarding so owner can choose clean start or sample again if desired
            val profileSnap = root.get().await()
            if (profileSnap.exists()) {
                root.update(
                    mapOf(
                        "onboardingCompleted" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
