package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class UserRole { ADMIN, WORKER, FAMILY }

enum class JobStatus(val label: String) {
    IN_SERVICE("In Service"),
    READY("Ready"),
    DELIVERED("Delivered")
}

enum class PaymentMethod(val label: String) {
    QR_CODE("QR Code"),
    CASH("Cash"),
    AT_PICKUP("At Pickup")
}

enum class PeriodFilter(val label: String, val titleLabel: String) {
    DAILY("Daily", "Net Profit (Today)"),
    WEEKLY("Weekly", "Net Profit (This Week)"),
    MONTHLY("Monthly", "Net Profit (January)"),
    YEARLY("Yearly", "Net Profit (FY 2026–27)")
}

data class InvoiceLineItem(
    val name: String,
    val price: Int
)

@Entity(tableName = "bike_jobs")
data class BikeJobEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val jobCode: String,
    val invoiceCode: String,
    val customerName: String,
    val customerPhone: String,
    val vehicleNumber: String,
    val brand: String,
    val model: String,
    val odometerKm: String,
    val servicesSummary: String,
    val lineItemsSerialized: String,
    val totalBill: Int,
    val status: String,
    val workerName: String,
    val approxReadyText: String,
    val completedTimeText: String = "",
    val receivedTimeText: String = "09:30 AM",
    val servicedTimeText: String = "03:45 PM",
    val testRideTimeText: String = "04:50 PM",
    val invoiceTimeText: String = "05:10 PM",
    val updatedAgoText: String = "Just now",
    val paymentMethod: String = PaymentMethod.QR_CODE.name,
    val paymentNote: String = "",
    val autoSmsEnabled: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val jobStatus: JobStatus
        get() = runCatching { JobStatus.valueOf(status) }.getOrDefault(JobStatus.IN_SERVICE)

    val parsedPaymentMethod: PaymentMethod
        get() = runCatching { PaymentMethod.valueOf(paymentMethod) }.getOrDefault(PaymentMethod.QR_CODE)

    val lineItems: List<InvoiceLineItem>
        get() = lineItemsSerialized
            .split("||")
            .mapNotNull { entry ->
                val parts = entry.split("::")
                if (parts.size == 2) {
                    val price = parts[1].toIntOrNull() ?: return@mapNotNull null
                    InvoiceLineItem(parts[0], price)
                } else null
            }

    val fullVehicleTitle: String
        get() = if (model.startsWith(brand, ignoreCase = true)) model else "$brand $model"
}

@Entity(tableName = "workers")
data class WorkerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val phone: String,
    val isActive: Boolean = true,
    val totalBikesRepaired: Int = 0,
    val repairedToday: Int = 0
)

@Entity(tableName = "family_members")
data class FamilyMemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val phone: String,
    val isApproved: Boolean = true
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val amount: Int,
    val category: String,
    val timeText: String,
    val billLabel: String = "",
    val billUri: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "service_catalog")
data class ServiceCatalogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val category: String,
    val price: Int
)

@Entity(tableName = "garage_settings")
data class GarageSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val autoSmsTracking: Boolean = true,
    val autoSendInvoice: Boolean = true,
    val adminIdHash: String = "",
    val adminPasswordHash: String = "",
    val adminSalt: String = ""
)

data class FinancialSummary(
    val revenue: Int,
    val expenses: Int,
    val profit: Int,
    val marginPercent: Int
)

object BikeCatalog {
    val brandModels: Map<String, List<String>> = linkedMapOf(
        "Honda" to listOf("Activa 6G", "CB Shine 125", "Unicorn 160", "Dio", "Hornet 2.0", "SP 125"),
        "Royal Enfield" to listOf("Classic 350", "Hunter 350", "Bullet 350", "Meteor 350", "Himalayan 450"),
        "Hero" to listOf("Splendor Plus", "HF Deluxe", "Passion Pro", "Glamour 125", "Xtreme 125R"),
        "Bajaj" to listOf("Pulsar NS200", "Pulsar 150", "Platina 110", "Avenger 220", "Chetak EV"),
        "TVS" to listOf("Apache RTR 160", "Jupiter 125", "NTorq 125", "Raider 125", "iQube EV"),
        "Yamaha" to listOf("R15 V4", "MT-15 V2", "FZ-S FI", "RayZR 125", "Aerox 155"),
        "Suzuki" to listOf("Access 125", "Burgman Street", "Gixxer SF", "Avenis 125"),
        "KTM" to listOf("Duke 200", "Duke 250", "RC 200", "Adventure 390"),
        "Ather / Ola EV" to listOf("Ather 450X", "Ather Rizta", "Ola S1 Pro", "Ola S1 Air")
    )

    val brands: List<String> = brandModels.keys.toList()
    val serviceCategories: List<String> = listOf("General", "Engine", "Brakes", "Electrical", "Suspension", "Body & Wash")
    val expenseCategories: List<String> = listOf("Parts", "Consumables", "Misc")
    val etaOptions: List<String> = listOf(
        "Today, 4:30 PM",
        "Today, 5:30 PM",
        "Today, 6:15 PM",
        "Today, 6:45 PM",
        "Today, 7:30 PM",
        "Tomorrow, 11:00 AM"
    )
}
