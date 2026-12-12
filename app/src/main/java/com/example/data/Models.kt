package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val AUTHORIZED_OWNER_EMAIL = "josegullqui27@gmail.com"

enum class PropertyType(val code: String, val label: String) {
    EDIFICIO_DEPARTAMENTOS("EDIFICIO_DEPARTAMENTOS", "Edificio de Departamentos"),
    CASA_GRANDE_COMPARTIDA("CASA_GRANDE_COMPARTIDA", "Casa Grande Compartida"),
    CONJUNTO_SUITES("CONJUNTO_SUITES", "Conjunto de Suites");

    companion object {
        fun fromCode(raw: String): PropertyType =
            entries.firstOrNull { it.code == raw } ?: EDIFICIO_DEPARTAMENTOS
    }
}

enum class UnitType(val code: String, val label: String) {
    DEPARTAMENTO_EXCLUSIVO("DEPARTAMENTO_EXCLUSIVO", "Departamento Exclusivo"),
    SUITE_INDIVIDUAL("SUITE_INDIVIDUAL", "Suite Individual"),
    ESTUDIO_AMOBLADO("ESTUDIO_AMOBLADO", "Estudio Amoblado"),
    HABITACION_CON_BANO("HABITACION_CON_BANO", "Habitación con Baño");

    companion object {
        fun fromCode(raw: String): UnitType =
            entries.firstOrNull { it.code == raw } ?: DEPARTAMENTO_EXCLUSIVO
    }
}

enum class UnitStatus(val code: String, val label: String) {
    OCUPADO("OCUPADO", "Ocupado"),
    DISPONIBLE("DISPONIBLE", "Disponible"),
    MANTENIMIENTO("MANTENIMIENTO", "Mantenimiento");

    companion object {
        fun fromCode(raw: String): UnitStatus =
            entries.firstOrNull { it.code == raw } ?: DISPONIBLE
    }
}

enum class BillingFrequency(val code: String, val label: String, val rrule: String) {
    MENSUAL("MENSUAL", "Mensual", "FREQ=MONTHLY"),
    QUINCENAL("QUINCENAL", "Quincenal (15 días)", "FREQ=WEEKLY;INTERVAL=2"),
    SEMANAL("SEMANAL", "Semanal (7 días)", "FREQ=WEEKLY");

    companion object {
        fun fromCode(raw: String): BillingFrequency =
            entries.firstOrNull { it.code == raw } ?: MENSUAL
    }
}

enum class DepositStatus(val code: String, val label: String) {
    PENDIENTE("PENDIENTE", "Pendiente"),
    RECIBIDO("RECIBIDO", "Recibido"),
    DEVUELTO("DEVUELTO", "Devuelto"),
    APLICADO("APLICADO", "Aplicado");

    companion object {
        fun fromCode(raw: String): DepositStatus =
            entries.firstOrNull { it.code == raw } ?: PENDIENTE
    }
}

enum class ContractStatus(val code: String, val label: String) {
    ACTIVO("ACTIVO", "Activo"),
    FINALIZADO("FINALIZADO", "Finalizado");

    companion object {
        fun fromCode(raw: String): ContractStatus =
            entries.firstOrNull { it.code == raw } ?: ACTIVO
    }
}

enum class PaymentMethod(val code: String, val label: String, val supportsReference: Boolean) {
    TRANSFERENCIA_BANCARIA("TRANSFERENCIA_BANCARIA", "Transferencia Bancaria", true),
    EFECTIVO("EFECTIVO", "Efectivo", false),
    DEPOSITO("DEPOSITO", "Depósito", true),
    BILLETERA_DIGITAL("BILLETERA_DIGITAL", "Billetera Digital", true);

    companion object {
        fun fromCode(raw: String): PaymentMethod =
            entries.firstOrNull { it.code == raw } ?: TRANSFERENCIA_BANCARIA
    }
}

enum class ExpenseCategory(val code: String, val label: String) {
    LUZ_ELECTRICA("LUZ_ELECTRICA", "Luz Eléctrica"),
    AGUA_POTABLE("AGUA_POTABLE", "Agua Potable"),
    INTERNET_FIBRA("INTERNET_FIBRA", "Internet Fibra"),
    TELEFONO_FIJO("TELEFONO_FIJO", "Teléfono Fijo"),
    GAS("GAS", "Gas"),
    AREAS_COMUNES("AREAS_COMUNES", "Áreas Comunes");

    companion object {
        fun fromCode(raw: String): ExpenseCategory =
            entries.firstOrNull { it.code == raw } ?: LUZ_ELECTRICA
    }
}

enum class ExpensePaidBy(val code: String, val label: String) {
    PROPIETARIO("PROPIETARIO", "Propietario"),
    COMPENSADO_INQUILINO("COMPENSADO_INQUILINO", "Compensado por Inquilino");

    companion object {
        fun fromCode(raw: String): ExpensePaidBy =
            entries.firstOrNull { it.code == raw } ?: PROPIETARIO
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val onboardingCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Property(
    @DocumentId val id: String = "",
    val name: String = "",
    val address: String = "",
    val city: String = "",
    val propertyType: String = PropertyType.EDIFICIO_DEPARTAMENTOS.code,
    val targetMarginPercent: Long = 75L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun typeEnum(): PropertyType = PropertyType.fromCode(propertyType)

    fun toCreateMap(): Map<String, Any> = buildMap {
        put("name", name.trim().take(120))
        put("address", address.trim().take(240))
        put("city", city.trim().take(100))
        put("propertyType", PropertyType.fromCode(propertyType).code)
        put("targetMarginPercent", targetMarginPercent.coerceIn(0L, 100L))
        if (notes.isNotBlank()) put("notes", notes.trim().take(1000))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "name" to name.trim().take(120),
        "address" to address.trim().take(240),
        "city" to city.trim().take(100),
        "propertyType" to PropertyType.fromCode(propertyType).code,
        "targetMarginPercent" to targetMarginPercent.coerceIn(0L, 100L),
        "notes" to notes.trim().take(1000),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class PropertyUnit(
    @DocumentId val id: String = "",
    val propertyId: String = "",
    val code: String = "",
    val floor: String = "",
    val unitType: String = UnitType.DEPARTAMENTO_EXCLUSIVO.code,
    val suggestedRentCents: Long = 0L,
    val status: String = UnitStatus.DISPONIBLE.code,
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun typeEnum(): UnitType = UnitType.fromCode(unitType)
    fun statusEnum(): UnitStatus = UnitStatus.fromCode(status)

    fun toCreateMap(): Map<String, Any> = buildMap {
        put("propertyId", propertyId)
        put("code", code.trim().take(40))
        put("floor", floor.trim().take(40))
        put("unitType", UnitType.fromCode(unitType).code)
        put("suggestedRentCents", suggestedRentCents.coerceIn(0L, 1_000_000_000L))
        put("status", UnitStatus.fromCode(status).code)
        if (description.isNotBlank()) put("description", description.trim().take(600))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "code" to code.trim().take(40),
        "floor" to floor.trim().take(40),
        "unitType" to UnitType.fromCode(unitType).code,
        "suggestedRentCents" to suggestedRentCents.coerceIn(0L, 1_000_000_000L),
        "status" to UnitStatus.fromCode(status).code,
        "description" to description.trim().take(600),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Tenant(
    @DocumentId val id: String = "",
    val fullName: String = "",
    val phone: String = "",
    val occupationOrEmail: String = "",
    val referenceContact: String = "",
    val referencePhone: String = "",
    val propertyId: String = "",
    val unitId: String = "",
    val billingFrequency: String = BillingFrequency.MENSUAL.code,
    val dueDay: Long = 5L,
    val startDate: String = "",
    val endDate: String = "",
    val depositCents: Long = 0L,
    val depositStatus: String = DepositStatus.PENDIENTE.code,
    val baseRentCents: Long = 0L,
    val extraChargesCents: Long = 0L,
    val discountsCents: Long = 0L,
    val contractStatus: String = ContractStatus.ACTIVO.code,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun frequencyEnum(): BillingFrequency = BillingFrequency.fromCode(billingFrequency)
    fun depositStatusEnum(): DepositStatus = DepositStatus.fromCode(depositStatus)
    fun contractStatusEnum(): ContractStatus = ContractStatus.fromCode(contractStatus)
    fun netMonthlyRentCents(): Long = (baseRentCents + extraChargesCents - discountsCents).coerceAtLeast(0L)

    fun toCreateMap(): Map<String, Any> = buildMap {
        put("fullName", fullName.trim().take(120))
        put("phone", phone.trim().take(30))
        if (occupationOrEmail.isNotBlank()) put("occupationOrEmail", occupationOrEmail.trim().take(160))
        if (referenceContact.isNotBlank()) put("referenceContact", referenceContact.trim().take(160))
        if (referencePhone.isNotBlank()) put("referencePhone", referencePhone.trim().take(30))
        put("propertyId", propertyId)
        put("unitId", unitId)
        put("billingFrequency", BillingFrequency.fromCode(billingFrequency).code)
        put("dueDay", dueDay.coerceIn(1L, 31L))
        put("startDate", startDate.trim().take(10))
        if (endDate.isNotBlank()) put("endDate", endDate.trim().take(10))
        put("depositCents", depositCents.coerceIn(0L, 1_000_000_000L))
        put("depositStatus", DepositStatus.fromCode(depositStatus).code)
        put("baseRentCents", baseRentCents.coerceIn(0L, 1_000_000_000L))
        put("extraChargesCents", extraChargesCents.coerceIn(0L, 1_000_000_000L))
        put("discountsCents", discountsCents.coerceIn(0L, 1_000_000_000L))
        put("contractStatus", ContractStatus.fromCode(contractStatus).code)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "fullName" to fullName.trim().take(120),
        "phone" to phone.trim().take(30),
        "occupationOrEmail" to occupationOrEmail.trim().take(160),
        "referenceContact" to referenceContact.trim().take(160),
        "referencePhone" to referencePhone.trim().take(30),
        "propertyId" to propertyId,
        "unitId" to unitId,
        "billingFrequency" to BillingFrequency.fromCode(billingFrequency).code,
        "dueDay" to dueDay.coerceIn(1L, 31L),
        "startDate" to startDate.trim().take(10),
        "endDate" to endDate.trim().take(10),
        "depositCents" to depositCents.coerceIn(0L, 1_000_000_000L),
        "depositStatus" to DepositStatus.fromCode(depositStatus).code,
        "baseRentCents" to baseRentCents.coerceIn(0L, 1_000_000_000L),
        "extraChargesCents" to extraChargesCents.coerceIn(0L, 1_000_000_000L),
        "discountsCents" to discountsCents.coerceIn(0L, 1_000_000_000L),
        "contractStatus" to ContractStatus.fromCode(contractStatus).code,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Payment(
    @DocumentId val id: String = "",
    val period: String = "",
    val tenantId: String = "",
    val propertyId: String = "",
    val unitId: String = "",
    val folio: String = "",
    val baseRentCents: Long = 0L,
    val extraChargesCents: Long = 0L,
    val discountsCents: Long = 0L,
    val totalDueCents: Long = 0L,
    val amountPaidCents: Long = 0L,
    val balanceDueCents: Long = 0L,
    val paymentMethod: String = PaymentMethod.TRANSFERENCIA_BANCARIA.code,
    val referenceNumber: String = "",
    val paymentDate: String = "",
    val dueDate: String = "",
    val manualNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun methodEnum(): PaymentMethod = PaymentMethod.fromCode(paymentMethod)

    fun toCreateMap(): Map<String, Any> = buildMap {
        put("period", period.trim().take(7))
        put("tenantId", tenantId)
        put("propertyId", propertyId)
        put("unitId", unitId)
        put("folio", folio.trim().take(40))
        put("baseRentCents", baseRentCents.coerceIn(0L, 1_000_000_000L))
        put("extraChargesCents", extraChargesCents.coerceIn(0L, 1_000_000_000L))
        put("discountsCents", discountsCents.coerceIn(0L, 1_000_000_000L))
        put("totalDueCents", totalDueCents.coerceIn(0L, 1_000_000_000L))
        put("amountPaidCents", amountPaidCents.coerceIn(0L, 1_000_000_000L))
        put("balanceDueCents", balanceDueCents.coerceIn(0L, 1_000_000_000L))
        put("paymentMethod", PaymentMethod.fromCode(paymentMethod).code)
        if (referenceNumber.isNotBlank()) put("referenceNumber", referenceNumber.trim().take(120))
        put("paymentDate", paymentDate.trim().take(10))
        put("dueDate", dueDate.trim().take(10))
        if (manualNotes.isNotBlank()) put("manualNotes", manualNotes.trim().take(800))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "period" to period.trim().take(7),
        "propertyId" to propertyId,
        "unitId" to unitId,
        "baseRentCents" to baseRentCents.coerceIn(0L, 1_000_000_000L),
        "extraChargesCents" to extraChargesCents.coerceIn(0L, 1_000_000_000L),
        "discountsCents" to discountsCents.coerceIn(0L, 1_000_000_000L),
        "totalDueCents" to totalDueCents.coerceIn(0L, 1_000_000_000L),
        "amountPaidCents" to amountPaidCents.coerceIn(0L, 1_000_000_000L),
        "balanceDueCents" to balanceDueCents.coerceIn(0L, 1_000_000_000L),
        "paymentMethod" to PaymentMethod.fromCode(paymentMethod).code,
        "referenceNumber" to referenceNumber.trim().take(120),
        "paymentDate" to paymentDate.trim().take(10),
        "dueDate" to dueDate.trim().take(10),
        "manualNotes" to manualNotes.trim().take(800),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Expense(
    @DocumentId val id: String = "",
    val period: String = "",
    val propertyId: String = "",
    val category: String = ExpenseCategory.LUZ_ELECTRICA.code,
    val amountCents: Long = 0L,
    val paymentDate: String = "",
    val meterReference: String = "",
    val paidBy: String = ExpensePaidBy.PROPIETARIO.code,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): ExpenseCategory = ExpenseCategory.fromCode(category)
    fun paidByEnum(): ExpensePaidBy = ExpensePaidBy.fromCode(paidBy)

    fun toCreateMap(): Map<String, Any> = buildMap {
        put("period", period.trim().take(7))
        put("propertyId", propertyId)
        put("category", ExpenseCategory.fromCode(category).code)
        put("amountCents", amountCents.coerceIn(0L, 1_000_000_000L))
        put("paymentDate", paymentDate.trim().take(10))
        if (meterReference.isNotBlank()) put("meterReference", meterReference.trim().take(120))
        put("paidBy", ExpensePaidBy.fromCode(paidBy).code)
        if (notes.isNotBlank()) put("notes", notes.trim().take(800))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "period" to period.trim().take(7),
        "propertyId" to propertyId,
        "category" to ExpenseCategory.fromCode(category).code,
        "amountCents" to amountCents.coerceIn(0L, 1_000_000_000L),
        "paymentDate" to paymentDate.trim().take(10),
        "meterReference" to meterReference.trim().take(120),
        "paidBy" to ExpensePaidBy.fromCode(paidBy).code,
        "notes" to notes.trim().take(800),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}
