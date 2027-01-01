package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BikeJobEntity
import com.example.data.ExpenseEntity
import com.example.data.FamilyMemberEntity
import com.example.data.FinancialSummary
import com.example.data.GarageDatabase
import com.example.data.GarageRepository
import com.example.data.GarageSettingsEntity
import com.example.data.JobStatus
import com.example.data.PaymentMethod
import com.example.data.PeriodFilter
import com.example.data.ServiceCatalogEntity
import com.example.data.UserRole
import com.example.data.WorkerEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.random.Random

data class SessionState(
    val isSignedIn: Boolean = false,
    val role: UserRole = UserRole.ADMIN,
    val isAdminAuthorizedForRegistration: Boolean = false,
    val activeWorkerName: String = "Worker",
    val activeFamilyName: String = "Family Member"
)

data class GarageKpis(
    val inServiceCount: Int = 0,
    val readyCount: Int = 0,
    val deliveredCount: Int = 0,
    val totalCount: Int = 0,
    val repairedToday: Int = 0,
    val repairedMonth: Int = 0
)

class GarageViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: GarageRepository = GarageRepository(
        GarageDatabase.getInstance(application).garageDao()
    )

    val jobs: StateFlow<List<BikeJobEntity>> = repository.jobsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val workers: StateFlow<List<WorkerEntity>> = repository.workersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val familyMembers: StateFlow<List<FamilyMemberEntity>> = repository.familyMembersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expenses: StateFlow<List<ExpenseEntity>> = repository.expensesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val services: StateFlow<List<ServiceCatalogEntity>> = repository.servicesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<GarageSettingsEntity> = repository.settingsFlow
        .combine(MutableStateFlow(GarageSettingsEntity())) { db, fallback -> db ?: fallback }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GarageSettingsEntity())

    private val _session = MutableStateFlow(SessionState())
    val session: StateFlow<SessionState> = _session.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _pendingOtp = MutableStateFlow<String?>(null)
    val pendingOtp: StateFlow<String?> = _pendingOtp.asStateFlow()

    private val _periodFilter = MutableStateFlow(PeriodFilter.DAILY)
    val periodFilter: StateFlow<PeriodFilter> = _periodFilter.asStateFlow()

    val kpis: StateFlow<GarageKpis> = combine(jobs, workers) { jobList, workerList ->
        val inService = jobList.count { it.jobStatus == JobStatus.IN_SERVICE }
        val ready = jobList.count { it.jobStatus == JobStatus.READY }
        val delivered = jobList.count { it.jobStatus == JobStatus.DELIVERED }
        val repairedToday = workerList.sumOf { it.repairedToday }
        val repairedMonth = workerList.sumOf { it.totalBikesRepaired }
        GarageKpis(
            inServiceCount = inService,
            readyCount = ready,
            deliveredCount = delivered,
            totalCount = inService + ready + delivered,
            repairedToday = repairedToday,
            repairedMonth = repairedMonth
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GarageKpis())

    private fun startOfPeriodMillis(period: PeriodFilter): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        when (period) {
            PeriodFilter.DAILY -> Unit
            PeriodFilter.WEEKLY -> cal.add(Calendar.DAY_OF_YEAR, -6)
            PeriodFilter.MONTHLY -> cal.set(Calendar.DAY_OF_MONTH, 1)
            PeriodFilter.YEARLY -> cal.set(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    private fun calculateSummary(
        expList: List<ExpenseEntity>,
        jobList: List<BikeJobEntity>,
        period: PeriodFilter
    ): FinancialSummary {
        val cutoff = startOfPeriodMillis(period)
        val totalExp = expList.filter { it.createdAtMillis >= cutoff }.sumOf { it.amount }
        val totalRev = jobList
            .filter {
                it.createdAtMillis >= cutoff &&
                    (it.jobStatus == JobStatus.READY || it.jobStatus == JobStatus.DELIVERED)
            }
            .sumOf { it.totalBill }
        val profit = totalRev - totalExp
        val margin = if (totalRev > 0) ((profit.toFloat() / totalRev.toFloat()) * 100f).toInt().coerceIn(0, 100) else 0
        return FinancialSummary(totalRev, totalExp, profit, margin)
    }

    val dailyFinancials: StateFlow<FinancialSummary> = combine(expenses, jobs) { expList, jobList ->
        calculateSummary(expList, jobList, PeriodFilter.DAILY)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        FinancialSummary(0, 0, 0, 0)
    )

    val selectedPeriodFinancials: StateFlow<FinancialSummary> = combine(
        periodFilter,
        expenses,
        jobs
    ) { period, expList, jobList ->
        calculateSummary(expList, jobList, period)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        FinancialSummary(0, 0, 0, 0)
    )

    init {
        viewModelScope.launch {
            repository.seedInitialDataIfEmpty()
        }
    }

    fun observeJob(jobId: Long) = repository.observeJobById(jobId)

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun dismissToast() {
        _toastMessage.value = null
    }

    fun setPeriod(period: PeriodFilter) {
        _periodFilter.value = period
    }

    fun signInAdmin(adminId: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            if (adminId.isBlank()) {
                showToast("Enter Admin Name ID")
                return@launch
            }
            if (password.isBlank()) {
                showToast("Enter Admin password")
                return@launch
            }
            val valid = repository.verifyAdminCredentials(adminId, password)
            if (!valid) {
                showToast("Invalid Admin Name ID or password")
                return@launch
            }
            _session.value = _session.value.copy(
                isSignedIn = true,
                role = UserRole.ADMIN,
                isAdminAuthorizedForRegistration = true
            )
            showToast("Signed in as Admin — Full Access enabled")
            onSuccess()
        }
    }

    fun sendOtp(phone: String) {
        if (phone.isBlank()) {
            showToast("Enter a mobile number first")
            return
        }
        val code = Random.nextInt(1000, 9999).toString()
        _pendingOtp.value = code
        showToast("OTP $code sent to ${phone.trim()}")
    }

    fun signInWorker(phone: String, otp: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            if (phone.isBlank()) {
                showToast("Enter your registered mobile number")
                return@launch
            }
            val expected = _pendingOtp.value
            if (otp.length != 4 && expected != null && otp != expected) {
                showToast("Enter the 4-digit OTP sent to your phone")
                return@launch
            }
            val worker = repository.findWorkerByPhone(phone)
            if (worker == null) {
                showToast("Mobile number not registered. Ask Admin to add you.")
                return@launch
            }
            _pendingOtp.value = null
            _session.value = _session.value.copy(
                isSignedIn = true,
                role = UserRole.WORKER,
                activeWorkerName = worker.name
            )
            showToast("Signed in as Worker (${worker.name})")
            onSuccess()
        }
    }

    fun signInFamily(phone: String, otp: String, onSuccess: () -> Unit) {
        if (phone.isBlank()) {
            showToast("Enter your registered family mobile number")
            return
        }
        val expected = _pendingOtp.value
        if (otp.length != 4 && expected != null && otp != expected) {
            showToast("Enter the 4-digit OTP sent to your phone")
            return
        }
        val matched = familyMembers.value.firstOrNull {
            it.phone.replace(" ", "").replace("+91", "") == phone.replace(" ", "").replace("+91", "")
        }
        if (matched == null) {
            showToast("Mobile number not approved. Ask Admin to add you.")
            return
        }
        _pendingOtp.value = null
        _session.value = _session.value.copy(
            isSignedIn = true,
            role = UserRole.FAMILY,
            activeFamilyName = matched.name
        )
        showToast("Signed in as Family — Live updates enabled")
        onSuccess()
    }

    fun signOut() {
        _session.value = SessionState()
    }

    fun createJob(
        customerName: String,
        customerPhone: String,
        vehicleNumber: String,
        brand: String,
        model: String,
        odometerKm: String,
        selectedServices: List<ServiceCatalogEntity>,
        workerName: String,
        approxReadyText: String,
        autoSmsEnabled: Boolean,
        onCreated: (BikeJobEntity) -> Unit
    ) {
        viewModelScope.launch {
            val cleanCustomer = customerName.trim()
            val cleanPhone = customerPhone.trim()
            val cleanPlate = vehicleNumber.trim()
            if (cleanCustomer.isBlank() || cleanPlate.isBlank()) {
                showToast("Enter customer name and vehicle number")
                return@launch
            }
            val job = repository.createJob(
                customerName = cleanCustomer,
                customerPhone = cleanPhone,
                vehicleNumber = cleanPlate,
                brand = brand,
                model = model,
                odometerKm = odometerKm,
                selectedServices = selectedServices,
                workerName = workerName,
                approxReadyText = approxReadyText,
                autoSmsEnabled = autoSmsEnabled
            )
            showToast(
                if (autoSmsEnabled && cleanPhone.isNotBlank()) {
                    "Job ${job.jobCode} created! Tracking link sent to $cleanPhone"
                } else {
                    "Job ${job.jobCode} created for $cleanPlate"
                }
            )
            onCreated(job)
        }
    }

    fun updateJobEta(jobId: Long, vehicleNumber: String, newEta: String) {
        viewModelScope.launch {
            repository.updateJobEta(jobId, newEta)
            showToast("ETA updated for $vehicleNumber — customer notified")
        }
    }

    fun markJobReady(
        jobId: Long,
        customerName: String,
        paymentMethod: PaymentMethod,
        paymentNote: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            repository.markJobReady(jobId, paymentMethod, paymentNote)
            val statusMsg = if (paymentMethod == PaymentMethod.AT_PICKUP) {
                "Marked Ready (Payment Pending) — Invoice SMS sent to $customerName!"
            } else {
                "Marked Ready & Paid (${paymentMethod.label}) — Invoice PDF link sent!"
            }
            showToast(statusMsg)
            onDone()
        }
    }

    fun addExpense(title: String, amount: Int, category: String, billLabel: String, billUri: String) {
        viewModelScope.launch {
            if (amount <= 0) {
                showToast("Enter a valid expense amount")
                return@launch
            }
            val cleanTitle = title.trim().ifBlank { "Workshop Supply" }
            repository.addExpense(cleanTitle, amount, category, billLabel, billUri)
            showToast("Added expense: $cleanTitle")
        }
    }

    fun registerWorker(name: String, phone: String) {
        viewModelScope.launch {
            val cleanName = name.trim()
            val cleanPhone = phone.trim()
            if (cleanName.isBlank() || cleanPhone.isBlank()) {
                showToast("Enter worker name and mobile number")
                return@launch
            }
            repository.registerWorker(cleanName, cleanPhone)
            showToast("$cleanName registered for OTP login")
        }
    }

    fun registerFamilyMember(name: String, phone: String) {
        viewModelScope.launch {
            val cleanName = name.trim()
            val cleanPhone = phone.trim()
            if (cleanName.isBlank() || cleanPhone.isBlank()) {
                showToast("Enter family member name and mobile number")
                return@launch
            }
            repository.registerFamilyMember(cleanName, cleanPhone)
                .onSuccess {
                    val count = familyMembers.value.size + 1
                    showToast("$cleanName added ($count/${GarageRepository.MAX_FAMILY_MEMBERS} Family Members)")
                }
                .onFailure {
                    showToast(it.message ?: "Unable to add family member")
                }
        }
    }

    fun addCatalogService(name: String, category: String, price: Int) {
        viewModelScope.launch {
            val cleanName = name.trim()
            if (cleanName.isBlank() || price <= 0) {
                showToast("Enter a service name and valid price")
                return@launch
            }
            repository.addService(cleanName, category, price)
                .onSuccess {
                    val total = services.value.size + 1
                    showToast("Added \"$cleanName\" ($total/${GarageRepository.MAX_CATALOG_SERVICES})")
                }
                .onFailure {
                    showToast(it.message ?: "Unable to add service")
                }
        }
    }

    fun importBulkCsvServices() {
        viewModelScope.launch {
            val added = repository.importSampleCsvServices()
            showToast("CSV template imported — $added services added")
        }
    }

    fun updateSmsSettings(autoSms: Boolean, autoInvoice: Boolean) {
        viewModelScope.launch {
            repository.updateSmsSettings(autoSms, autoInvoice)
        }
    }

    fun updateAdminDetails(currentPw: String, newAdminId: String, newPw: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.updateAdminCredentials(currentPw, newAdminId, newPw)
                .onSuccess {
                    showToast("Admin details updated securely")
                    onSuccess()
                }
                .onFailure {
                    showToast(it.message ?: "Current password is incorrect")
                }
        }
    }

    fun catalogTotalCount(currentListSize: Int): Int = currentListSize
}
