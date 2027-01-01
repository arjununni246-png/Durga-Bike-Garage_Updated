package com.example.data

import kotlinx.coroutines.flow.Flow
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GarageRepository(private val dao: GarageDao) {

    val jobsFlow: Flow<List<BikeJobEntity>> = dao.observeJobs()
    val workersFlow: Flow<List<WorkerEntity>> = dao.observeWorkers()
    val familyMembersFlow: Flow<List<FamilyMemberEntity>> = dao.observeFamilyMembers()
    val expensesFlow: Flow<List<ExpenseEntity>> = dao.observeExpenses()
    val servicesFlow: Flow<List<ServiceCatalogEntity>> = dao.observeServices()
    val settingsFlow: Flow<GarageSettingsEntity?> = dao.observeSettings()

    fun observeJobById(id: Long): Flow<BikeJobEntity?> = dao.observeJobById(id)

    suspend fun getJobById(id: Long): BikeJobEntity? = dao.getJobById(id)

    suspend fun seedInitialDataIfEmpty() {
        if (dao.getSettings() == null) {
            val defaultSalt = "dbg_v1_salt"
            dao.upsertSettings(
                GarageSettingsEntity(
                    id = 1,
                    autoSmsTracking = true,
                    autoSendInvoice = true,
                    adminIdHash = CredentialHasher.sha256("9447930246", defaultSalt),
                    adminPasswordHash = CredentialHasher.sha256("Arjun@2027", defaultSalt),
                    adminSalt = defaultSalt
                )
            )
        }

        // Keep only generic 2W service catalog items for intake selection.
        // No customer details, jobs, expenses, workers, or family members are pre-seeded.
        if (dao.getServiceCount() == 0) {
            val baseServices = listOf(
                ServiceCatalogEntity(name = "General Service", category = "General", price = 850),
                ServiceCatalogEntity(name = "Engine Oil", category = "Engine", price = 720),
                ServiceCatalogEntity(name = "Brake Pad / Shoe", category = "Brakes", price = 680),
                ServiceCatalogEntity(name = "Chain & Sprocket", category = "General", price = 1450),
                ServiceCatalogEntity(name = "Clutch & Gear", category = "Engine", price = 950),
                ServiceCatalogEntity(name = "Battery / Wiring", category = "Electrical", price = 550),
                ServiceCatalogEntity(name = "Foam Wash", category = "Body & Wash", price = 200),
                ServiceCatalogEntity(name = "Coolant Flush & Refill", category = "Engine", price = 450),
                ServiceCatalogEntity(name = "Front Fork Oil Seal", category = "Suspension", price = 650),
                ServiceCatalogEntity(name = "Spark Plug Replacement", category = "Electrical", price = 220),
                ServiceCatalogEntity(name = "Air Filter Cleaning", category = "General", price = 180)
            )
            dao.insertServices(baseServices)
        }
    }

    suspend fun verifyAdminCredentials(adminId: String, password: String): Boolean {
        val settings = dao.getSettings() ?: return false
        val idHash = CredentialHasher.sha256(adminId.trim(), settings.adminSalt)
        val pwHash = CredentialHasher.sha256(password, settings.adminSalt)
        return idHash == settings.adminIdHash && pwHash == settings.adminPasswordHash
    }

    suspend fun updateAdminCredentials(currentPassword: String, newAdminId: String, newPassword: String): Result<Unit> {
        val settings = dao.getSettings() ?: return Result.failure(IllegalStateException("Settings not initialized"))
        val currHash = CredentialHasher.sha256(currentPassword, settings.adminSalt)
        if (currHash != settings.adminPasswordHash) {
            return Result.failure(IllegalArgumentException("Current password is incorrect"))
        }
        val updatedIdHash = if (newAdminId.isNotBlank()) {
            CredentialHasher.sha256(newAdminId.trim(), settings.adminSalt)
        } else settings.adminIdHash
        val updatedPwHash = if (newPassword.isNotBlank()) {
            CredentialHasher.sha256(newPassword, settings.adminSalt)
        } else settings.adminPasswordHash

        dao.upsertSettings(
            settings.copy(
                adminIdHash = updatedIdHash,
                adminPasswordHash = updatedPwHash
            )
        )
        return Result.success(Unit)
    }

    suspend fun updateSmsSettings(autoSms: Boolean, autoInvoice: Boolean) {
        val settings = dao.getSettings() ?: return
        dao.upsertSettings(settings.copy(autoSmsTracking = autoSms, autoSendInvoice = autoInvoice))
    }

    suspend fun findWorkerByPhone(phone: String): WorkerEntity? = dao.getWorkerByPhone(phone)

    suspend fun createJob(
        customerName: String,
        customerPhone: String,
        vehicleNumber: String,
        brand: String,
        model: String,
        odometerKm: String,
        selectedServices: List<ServiceCatalogEntity>,
        workerName: String,
        approxReadyText: String,
        autoSmsEnabled: Boolean
    ): BikeJobEntity {
        val count = dao.getJobCount()
        val seq = 1001 + count
        val lineItems = if (selectedServices.isEmpty()) {
            listOf(InvoiceLineItem("General Service & Checkup", 850))
        } else {
            selectedServices.map { InvoiceLineItem(it.name, it.price) }
        }
        val serialized = lineItems.joinToString("||") { "${it.name}::${it.price}" }
        val total = lineItems.sumOf { it.price }
        val summary = lineItems.joinToString(", ") { it.name }
        val nowTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())

        val entity = BikeJobEntity(
            jobCode = "#DBG-$seq",
            invoiceCode = "INV-2027-$seq",
            customerName = customerName.trim(),
            customerPhone = customerPhone.trim(),
            vehicleNumber = vehicleNumber.trim().uppercase(Locale.getDefault()),
            brand = brand,
            model = model,
            odometerKm = odometerKm.trim().ifBlank { "0" },
            servicesSummary = summary,
            lineItemsSerialized = serialized,
            totalBill = total,
            status = JobStatus.IN_SERVICE.name,
            workerName = workerName.ifBlank { "Unassigned" },
            approxReadyText = approxReadyText,
            receivedTimeText = nowTime,
            servicedTimeText = "In Progress",
            testRideTimeText = "Pending",
            invoiceTimeText = "Pending",
            updatedAgoText = "Just now",
            paymentMethod = PaymentMethod.AT_PICKUP.name,
            autoSmsEnabled = autoSmsEnabled,
            createdAtMillis = System.currentTimeMillis()
        )
        val newId = dao.insertJob(entity)
        return entity.copy(id = newId)
    }

    suspend fun updateJobEta(jobId: Long, newEta: String) {
        val job = dao.getJobById(jobId) ?: return
        dao.updateJob(job.copy(approxReadyText = newEta, updatedAgoText = "Just now"))
    }

    suspend fun markJobReady(
        jobId: Long,
        paymentMethod: PaymentMethod,
        paymentNote: String
    ) {
        val job = dao.getJobById(jobId) ?: return
        val wasInService = job.jobStatus == JobStatus.IN_SERVICE
        val nowTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
        dao.updateJob(
            job.copy(
                status = JobStatus.READY.name,
                completedTimeText = "Completed $nowTime",
                servicedTimeText = job.servicedTimeText.takeIf { it != "In Progress" && it != "Pending" } ?: nowTime,
                testRideTimeText = nowTime,
                invoiceTimeText = nowTime,
                updatedAgoText = "Just now",
                paymentMethod = paymentMethod.name,
                paymentNote = paymentNote.trim()
            )
        )
        if (wasInService) {
            val worker = dao.getWorkerByName(job.workerName)
            if (worker != null) {
                dao.updateWorker(
                    worker.copy(
                        totalBikesRepaired = worker.totalBikesRepaired + 1,
                        repairedToday = worker.repairedToday + 1
                    )
                )
            }
        }
    }

    suspend fun addExpense(title: String, amount: Int, category: String, billLabel: String, billUri: String) {
        val nowTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
        dao.insertExpense(
            ExpenseEntity(
                title = title.trim(),
                amount = amount,
                category = category,
                timeText = nowTime,
                billLabel = billLabel,
                billUri = billUri,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun registerWorker(name: String, phone: String): WorkerEntity {
        val entity = WorkerEntity(
            name = name.trim(),
            phone = phone.trim(),
            isActive = true,
            totalBikesRepaired = 0,
            repairedToday = 0
        )
        val id = dao.insertWorker(entity)
        return entity.copy(id = id)
    }

    suspend fun registerFamilyMember(name: String, phone: String): Result<FamilyMemberEntity> {
        val count = dao.getFamilyMemberCount()
        if (count >= MAX_FAMILY_MEMBERS) {
            return Result.failure(IllegalStateException("Maximum $MAX_FAMILY_MEMBERS family members reached"))
        }
        val entity = FamilyMemberEntity(name = name.trim(), phone = phone.trim(), isApproved = true)
        val id = dao.insertFamilyMember(entity)
        return Result.success(entity.copy(id = id))
    }

    suspend fun addService(name: String, category: String, price: Int): Result<ServiceCatalogEntity> {
        val currentTotal = dao.getServiceCount()
        if (currentTotal >= MAX_CATALOG_SERVICES) {
            return Result.failure(IllegalStateException("Maximum 1,000 services reached"))
        }
        val entity = ServiceCatalogEntity(name = name.trim(), category = category, price = price)
        val id = dao.insertService(entity)
        return Result.success(entity.copy(id = id))
    }

    suspend fun importSampleCsvServices(): Int {
        val samples = listOf(
            ServiceCatalogEntity(name = "Wheel Alignment & Balancing", category = "Suspension", price = 350),
            ServiceCatalogEntity(name = "Throttle Body Cleaning", category = "Engine", price = 520),
            ServiceCatalogEntity(name = "LED Headlight Assembly", category = "Electrical", price = 1450),
            ServiceCatalogEntity(name = "Teflon Ceramic Coating", category = "Body & Wash", price = 1800)
        )
        dao.insertServices(samples)
        return samples.size
    }

    companion object {
        const val MAX_FAMILY_MEMBERS = 25
        const val MAX_CATALOG_SERVICES = 1000
    }
}

fun formatRupees(amount: Int): String {
    val format = NumberFormat.getIntegerInstance(Locale("en", "IN"))
    return "₹${format.format(amount)}"
}

fun formatNumberIn(amount: Int): String {
    val format = NumberFormat.getIntegerInstance(Locale("en", "IN"))
    return format.format(amount)
}
