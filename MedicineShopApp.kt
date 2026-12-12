package com.example.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Icon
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.entity.TransactionType
import com.example.ui.components.CustomerFormDialog
import com.example.ui.components.TransactionFormDialog
import com.example.ui.screens.BackupScreen
import com.example.ui.screens.CustomerDetailScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ReportsScreen

object AppRoutes {
    const val DASHBOARD = "dashboard"
    const val CUSTOMERS = "customers"
    const val REPORTS = "reports"
    const val BACKUP = "backup"
    const val CUSTOMER_DETAIL = "customer_detail/{customerId}"

    fun customerDetail(customerId: Long): String = "customer_detail/$customerId"
}

private data class BottomNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val mainNavItems = listOf(
    BottomNavItem(
        route = AppRoutes.DASHBOARD,
        label = "ড্যাশবোর্ড",
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_dashboard"
    ),
    BottomNavItem(
        route = AppRoutes.CUSTOMERS,
        label = "গ্রাহক",
        selectedIcon = Icons.Filled.Groups,
        unselectedIcon = Icons.Outlined.Groups,
        testTag = "nav_customers"
    ),
    BottomNavItem(
        route = AppRoutes.REPORTS,
        label = "রিপোর্ট",
        selectedIcon = Icons.Filled.Assessment,
        unselectedIcon = Icons.Outlined.Assessment,
        testTag = "nav_reports"
    ),
    BottomNavItem(
        route = AppRoutes.BACKUP,
        label = "ব্যাকআপ",
        selectedIcon = Icons.Filled.Backup,
        unselectedIcon = Icons.Outlined.Backup,
        testTag = "nav_backup"
    )
)

@Composable
fun MedicineShopApp(
    viewModel: LedgerViewModel = viewModel()
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showTopLevelNav = currentRoute in mainNavItems.map { it.route }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val allCustomers by viewModel.allCustomers.collectAsStateWithLifecycle()
    val filteredCustomers by viewModel.filteredCustomers.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val customerFilter by viewModel.customerFilter.collectAsStateWithLifecycle()
    val ledgerTotals by viewModel.ledgerTotals.collectAsStateWithLifecycle()
    val todaySummary by viewModel.todaySummary.collectAsStateWithLifecycle()
    val recentTransactions by viewModel.recentTransactions.collectAsStateWithLifecycle()
    val reportState by viewModel.reportState.collectAsStateWithLifecycle()
    val backupStats by viewModel.backupStats.collectAsStateWithLifecycle()

    var showAddCustomerDialog by remember { mutableStateOf(false) }
    var quickTransactionType by remember { mutableStateOf<TransactionType?>(null) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showTopLevelNav && !useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 3.dp
                    ) {
                        mainNavItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopLevelNav && useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        mainNavItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AppRoutes.DASHBOARD,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(AppRoutes.DASHBOARD) {
                        DashboardScreen(
                            totals = ledgerTotals,
                            todaySummary = todaySummary,
                            customers = allCustomers,
                            recentTransactions = recentTransactions,
                            onAddCreditClick = {
                                if (allCustomers.isEmpty()) {
                                    viewModel.showMessage("প্রথমে একজন গ্রাহক যোগ করুন")
                                    showAddCustomerDialog = true
                                } else {
                                    quickTransactionType = TransactionType.CREDIT
                                }
                            },
                            onAddPaymentClick = {
                                if (allCustomers.isEmpty()) {
                                    viewModel.showMessage("প্রথমে একজন গ্রাহক যোগ করুন")
                                    showAddCustomerDialog = true
                                } else {
                                    quickTransactionType = TransactionType.PAYMENT
                                }
                            },
                            onAddCustomerClick = { showAddCustomerDialog = true },
                            onSeeAllCustomers = {
                                navController.navigate(AppRoutes.CUSTOMERS) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onCustomerClick = { customerId ->
                                navController.navigate(AppRoutes.customerDetail(customerId))
                            }
                        )
                    }

                    composable(AppRoutes.CUSTOMERS) {
                        val dueCount = allCustomers.count { it.balance > 0.009 }
                        val settledCount = allCustomers.count { it.balance <= 0.009 }
                        CustomersScreen(
                            customers = filteredCustomers,
                            allCustomerCount = allCustomers.size,
                            dueCustomerCount = dueCount,
                            settledCustomerCount = settledCount,
                            searchQuery = searchQuery,
                            selectedFilter = customerFilter,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onFilterChange = viewModel::updateCustomerFilter,
                            onAddCustomerClick = { showAddCustomerDialog = true },
                            onCustomerClick = { customerId ->
                                navController.navigate(AppRoutes.customerDetail(customerId))
                            }
                        )
                    }

                    composable(AppRoutes.REPORTS) {
                        ReportsScreen(
                            reportState = reportState,
                            onSelectMode = viewModel::selectReportMode,
                            onPreviousPeriod = { viewModel.shiftReportPeriod(-1) },
                            onNextPeriod = { viewModel.shiftReportPeriod(1) },
                            onResetToToday = viewModel::resetReportToToday,
                            onCustomerClick = { customerId ->
                                navController.navigate(AppRoutes.customerDetail(customerId))
                            }
                        )
                    }

                    composable(AppRoutes.BACKUP) {
                        BackupScreen(
                            stats = backupStats,
                            onGenerateBackupJson = { viewModel.generateBackupJson() },
                            onParseBackupJson = viewModel::parseBackupJson,
                            onRestoreBackup = viewModel::restoreFromBackup,
                            onClearAllData = viewModel::clearAllData,
                            onShowMessage = viewModel::showMessage
                        )
                    }

                    composable(
                        route = AppRoutes.CUSTOMER_DETAIL,
                        arguments = listOf(
                            navArgument("customerId") { type = NavType.LongType }
                        )
                    ) { entry ->
                        val customerId = entry.arguments?.getLong("customerId") ?: -1L
                        val detailState by remember(customerId) {
                            viewModel.observeCustomerDetail(customerId)
                        }.collectAsStateWithLifecycle(initialValue = CustomerDetailUiState())

                        CustomerDetailScreen(
                            detailState = detailState,
                            onBack = { navController.popBackStack() },
                            onUpdateCustomer = { name, phone, notes ->
                                viewModel.updateCustomer(customerId, name, phone, notes)
                            },
                            onDeleteCustomer = {
                                viewModel.deleteCustomer(customerId) {
                                    navController.popBackStack()
                                }
                            },
                            onAddTransaction = { type, amount, note ->
                                viewModel.addTransaction(customerId, type, amount, note)
                            },
                            onUpdateTransaction = viewModel::updateTransaction,
                            onDeleteTransaction = viewModel::deleteTransaction
                        )
                    }
                }
            }
        }
    }

    if (showAddCustomerDialog) {
        CustomerFormDialog(
            title = "নতুন গ্রাহক যোগ করুন",
            confirmLabel = "যোগ করুন",
            onDismiss = { showAddCustomerDialog = false },
            onConfirm = { name, phone, notes ->
                viewModel.addCustomer(name, phone, notes)
                showAddCustomerDialog = false
            }
        )
    }

    val activeQuickType = quickTransactionType
    if (activeQuickType != null) {
        TransactionFormDialog(
            customers = allCustomers,
            initialType = activeQuickType,
            onDismiss = { quickTransactionType = null },
            onConfirm = { customerId, type, amount, note ->
                viewModel.addTransaction(customerId, type, amount, note)
                quickTransactionType = null
            }
        )
    }
}
