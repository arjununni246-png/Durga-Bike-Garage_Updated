package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.UserRole
import com.example.ui.GarageViewModel
import com.example.ui.components.GarageBottomNavBar
import com.example.ui.components.GarageNavItems
import com.example.ui.components.GarageToastBanner
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.CustomerTrackingScreen
import com.example.ui.screens.FamilyDashboardScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.NewJobScreen
import com.example.ui.screens.WorkerDashboardScreen
import com.example.ui.screens.WorkerInvoicePaymentScreen
import com.example.ui.screens.WorkersSettingsScreen
import com.example.ui.theme.DurgaGarageTheme

private object Routes {
    const val LOGIN = "login"
    const val ADMIN_DASHBOARD = "admin_dashboard"
    const val NEW_JOB = "new_job"
    const val ACCOUNTS = "accounts"
    const val WORKERS_SETTINGS = "workers_settings"
    const val FAMILY_DASHBOARD = "family_dashboard"
    const val WORKER_DASHBOARD = "worker_dashboard"
    const val WORKER_INVOICE_PAYMENT = "worker_invoice_payment/{jobId}"
    const val CUSTOMER_TRACKING = "customer_tracking/{jobId}"

    fun workerPayment(jobId: Long) = "worker_invoice_payment/$jobId"
    fun customerTracking(jobId: Long) = "customer_tracking/$jobId"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DurgaGarageTheme {
                DurgaGarageApp()
            }
        }
    }
}

@Composable
fun DurgaGarageApp(viewModel: GarageViewModel = viewModel()) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.LOGIN

    val session by viewModel.session.collectAsStateWithLifecycle()
    val jobs by viewModel.jobs.collectAsStateWithLifecycle()
    val workers by viewModel.workers.collectAsStateWithLifecycle()
    val familyMembers by viewModel.familyMembers.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val services by viewModel.services.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val kpis by viewModel.kpis.collectAsStateWithLifecycle()
    val dailyFinancials by viewModel.dailyFinancials.collectAsStateWithLifecycle()
    val periodFilter by viewModel.periodFilter.collectAsStateWithLifecycle()
    val periodFinancials by viewModel.selectedPeriodFinancials.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val showAdminBottomBar = currentRoute in setOf(
        Routes.ADMIN_DASHBOARD,
        Routes.NEW_JOB,
        Routes.ACCOUNTS,
        Routes.WORKERS_SETTINGS
    ) && session.role == UserRole.ADMIN

    val showWorkerBottomBar = currentRoute in setOf(
        Routes.WORKER_DASHBOARD,
        Routes.NEW_JOB
    ) && session.role == UserRole.WORKER

    val hasBottomBar = showAdminBottomBar || showWorkerBottomBar

    val handleSignOut: () -> Unit = {
        viewModel.signOut()
        navController.navigate(Routes.LOGIN) {
            popUpTo(0) { inclusive = true }
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                NavHost(
                    navController = navController,
                    startDestination = Routes.LOGIN,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(Routes.LOGIN) {
                        LoginScreen(
                            familyCount = familyMembers.size,
                            isAdminAuthorizedForRegistration = session.isAdminAuthorizedForRegistration,
                            onSignInAdmin = { id, pw ->
                                viewModel.signInAdmin(id, pw) {
                                    navController.navigate(Routes.ADMIN_DASHBOARD) {
                                        popUpTo(Routes.LOGIN) { inclusive = true }
                                    }
                                }
                            },
                            onSendOtp = viewModel::sendOtp,
                            onSignInWorker = { phone, otp ->
                                viewModel.signInWorker(phone, otp) {
                                    navController.navigate(Routes.WORKER_DASHBOARD) {
                                        popUpTo(Routes.LOGIN) { inclusive = true }
                                    }
                                }
                            },
                            onSignInFamily = { phone, otp ->
                                viewModel.signInFamily(phone, otp) {
                                    navController.navigate(Routes.FAMILY_DASHBOARD) {
                                        popUpTo(Routes.LOGIN) { inclusive = true }
                                    }
                                }
                            },
                            onRegisterWorker = viewModel::registerWorker,
                            onRegisterFamily = viewModel::registerFamilyMember,
                            onShowToast = viewModel::showToast
                        )
                    }

                    composable(Routes.ADMIN_DASHBOARD) {
                        AdminDashboardScreen(
                            kpis = kpis,
                            workers = workers,
                            jobs = jobs,
                            onOpenCustomerTracking = { jobId ->
                                navController.navigate(Routes.customerTracking(jobId))
                            },
                            onUpdateEta = viewModel::updateJobEta,
                            onShowToast = viewModel::showToast,
                            onSignOut = handleSignOut
                        )
                    }

                    composable(Routes.NEW_JOB) {
                        NewJobScreen(
                            role = session.role,
                            activeWorkerName = session.activeWorkerName,
                            workers = workers,
                            services = services,
                            catalogTotalCount = viewModel.catalogTotalCount(services.size),
                            onCreateJob = { name, phone, plate, brand, model, odo, selectedServices, worker, eta, autoSms ->
                                viewModel.createJob(
                                    customerName = name,
                                    customerPhone = phone,
                                    vehicleNumber = plate,
                                    brand = brand,
                                    model = model,
                                    odometerKm = odo,
                                    selectedServices = selectedServices,
                                    workerName = worker,
                                    approxReadyText = eta,
                                    autoSmsEnabled = autoSms
                                ) {
                                    val dest = if (session.role == UserRole.WORKER) Routes.WORKER_DASHBOARD else Routes.ADMIN_DASHBOARD
                                    navController.navigate(dest) {
                                        popUpTo(dest) { inclusive = true }
                                    }
                                }
                            }
                        )
                    }

                    composable(Routes.ACCOUNTS) {
                        AccountsScreen(
                            period = periodFilter,
                            summary = periodFinancials,
                            expenses = expenses,
                            onSelectPeriod = viewModel::setPeriod,
                            onAddExpense = viewModel::addExpense
                        )
                    }

                    composable(Routes.WORKERS_SETTINGS) {
                        WorkersSettingsScreen(
                            workers = workers,
                            services = services,
                            catalogTotalCount = viewModel.catalogTotalCount(services.size),
                            settings = settings,
                            onRegisterWorker = viewModel::registerWorker,
                            onAddService = viewModel::addCatalogService,
                            onImportBulkCsv = viewModel::importBulkCsvServices,
                            onUpdateSmsSettings = viewModel::updateSmsSettings,
                            onUpdateAdminDetails = viewModel::updateAdminDetails,
                            onSignOut = handleSignOut
                        )
                    }

                    composable(Routes.FAMILY_DASHBOARD) {
                        FamilyDashboardScreen(
                            kpis = kpis,
                            dailyFinancials = dailyFinancials,
                            workers = workers,
                            jobs = jobs,
                            onOpenTrackingPreview = { jobId ->
                                navController.navigate(Routes.customerTracking(jobId))
                            },
                            onRefresh = { viewModel.showToast("Live garage status updated") },
                            onSignOut = handleSignOut
                        )
                    }

                    composable(Routes.WORKER_DASHBOARD) {
                        val workerRecord = workers.firstOrNull { it.name == session.activeWorkerName }
                        val assignedJobs = jobs.filter { it.workerName == session.activeWorkerName }
                        WorkerDashboardScreen(
                            workerName = session.activeWorkerName,
                            workerRecord = workerRecord,
                            assignedJobs = assignedJobs,
                            onUpdateEta = viewModel::updateJobEta,
                            onOpenCollectPayment = { jobId ->
                                navController.navigate(Routes.workerPayment(jobId))
                            },
                            onSignOut = handleSignOut
                        )
                    }

                    composable(
                        route = Routes.WORKER_INVOICE_PAYMENT,
                        arguments = listOf(navArgument("jobId") { type = NavType.LongType })
                    ) { entry ->
                        val jobId = entry.arguments?.getLong("jobId") ?: -1L
                        val job by viewModel.observeJob(jobId).collectAsStateWithLifecycle(initialValue = null)
                        WorkerInvoicePaymentScreen(
                            job = job,
                            workerName = session.activeWorkerName,
                            onBack = { navController.popBackStack() },
                            onConfirmReady = { id, customer, method, note ->
                                viewModel.markJobReady(id, customer, method, note) {
                                    navController.popBackStack()
                                }
                            }
                        )
                    }

                    composable(
                        route = Routes.CUSTOMER_TRACKING,
                        arguments = listOf(navArgument("jobId") { type = NavType.LongType })
                    ) { entry ->
                        val jobId = entry.arguments?.getLong("jobId") ?: -1L
                        val job by viewModel.observeJob(jobId).collectAsStateWithLifecycle(initialValue = null)
                        CustomerTrackingScreen(
                            job = job,
                            onBack = { navController.popBackStack() },
                            onShowToast = viewModel::showToast
                        )
                    }
                }

                if (showAdminBottomBar) {
                    GarageBottomNavBar(
                        items = GarageNavItems.adminItems,
                        currentRoute = currentRoute,
                        onSelect = { item ->
                            if (currentRoute != item.route) {
                                navController.navigate(item.route) {
                                    popUpTo(Routes.ADMIN_DASHBOARD) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        }
                    )
                } else if (showWorkerBottomBar) {
                    GarageBottomNavBar(
                        items = GarageNavItems.workerItems,
                        currentRoute = currentRoute,
                        onSelect = { item ->
                            when {
                                item.route == "locked_accounts" -> viewModel.showToast("Accounts locked — Admin access only")
                                item.route == "locked_settings" -> viewModel.showToast("Settings locked — Admin access only")
                                currentRoute != item.route -> {
                                    navController.navigate(item.route) {
                                        popUpTo(Routes.WORKER_DASHBOARD) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            }
                        }
                    )
                }
            }

            // Floating Toast Pill matching Stitch design
            GarageToastBanner(
                message = toastMessage,
                onDismiss = viewModel::dismissToast,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .then(
                        if (hasBottomBar) Modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = 80.dp)
                        else Modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = 20.dp)
                    )
            )
        }
    }
}
