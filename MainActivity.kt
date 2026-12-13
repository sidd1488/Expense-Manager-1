package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.firebase.ExpenseRepository
import com.example.data.firebase.signOutGoogle
import com.example.data.model.Transaction
import com.example.data.worker.RecurringTransactionWorker
import com.example.ui.components.BalanceExpenseSheet
import com.example.ui.components.EmptyStateBox
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.AddTransactionScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BudgetsScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.CategoryEditScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.PartiesScreen
import com.example.ui.screens.RecurringTransactionsScreen
import com.example.ui.screens.ReportDetailScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.ExpenseManagerTheme
import com.example.ui.theme.ExpenseTheme
import com.example.ui.viewmodel.ExpenseViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private object Routes {
    const val HOME = "home"
    const val TRANSACTIONS = "transactions"
    const val REPORTS = "reports"
    const val MORE = "more"
    const val ADD_TRANSACTION = "add_transaction?id={id}"
    const val REPORT_DETAIL = "report_detail"
    const val CATEGORIES = "categories"
    const val CATEGORY_EDIT = "category_edit?id={id}&type={type}"
    const val ACCOUNTS = "accounts"
    const val BUDGETS = "budgets"
    const val PARTIES = "parties"
    const val RECURRING = "recurring"

    fun addTransaction(id: String? = null) =
        if (id != null) "add_transaction?id=$id" else "add_transaction"

    fun categoryEdit(id: String? = null, type: String = "expense") =
        if (id != null) "category_edit?id=$id&type=$type" else "category_edit?type=$type"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ExpenseManagerRoot()
        }
    }
}

@Composable
private fun ExpenseManagerRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        ExpenseManagerTheme(themeMode = "system") {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        }
    } else {
        key(user.uid) {
            AuthenticatedExpenseApp(
                currentUserId = user.uid,
                userEmail = user.email
            )
        }
    }
}

@Composable
private fun AuthenticatedExpenseApp(
    currentUserId: String,
    userEmail: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: ExpenseViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ExpenseViewModel(ExpenseRepository(db), currentUserId)
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val activeReport by viewModel.activeReport.collectAsStateWithLifecycle()
    val txPrefill by viewModel.txPrefill.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(currentUserId) {
        RecurringTransactionWorker.scheduleDaily(context)
    }

    LaunchedEffect(viewModel) {
        viewModel.toastMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val themeMode = (uiState as? UiState.Success)?.data?.settings?.theme ?: "system"

    ExpenseManagerTheme(themeMode = themeMode) {
        val colors = ExpenseTheme.colors

        when (val state = uiState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.bg),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(color = colors.primary)
                        Text("Syncing your ledger…", color = colors.sub, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.bg)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStateBox(
                        iconKey = "ellipsis-horizontal",
                        title = "Unable to sync data",
                        subtitle = state.message,
                        actionLabel = "Sign out",
                        onAction = { signOutGoogle(credentialManager, scope) }
                    )
                }
            }

            is UiState.Success -> {
                val appState = state.data
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route
                val showBottomBar = currentRoute in setOf(Routes.HOME, Routes.TRANSACTIONS, Routes.REPORTS, Routes.MORE)
                var pendingBalanceExpense by remember { mutableStateOf<Transaction?>(null) }

                fun navigateTab(route: String) {
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }

                if (pendingBalanceExpense != null) {
                    BalanceExpenseSheet(
                        expense = pendingBalanceExpense!!,
                        state = appState,
                        busy = busy,
                        onSaveIncome = { incomeTx ->
                            viewModel.saveTransaction(incomeTx, false) {
                                pendingBalanceExpense = null
                                viewModel.emitToast("Expense balanced with income")
                            }
                        },
                        onOpenFullIncomeForm = { prefill ->
                            pendingBalanceExpense = null
                            viewModel.setTransactionPrefill(prefill)
                            navController.navigate(Routes.addTransaction())
                        },
                        onDismiss = { pendingBalanceExpense = null }
                    )
                }

                Scaffold(
                    containerColor = colors.bg,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        if (showBottomBar) {
                            ExpenseBottomBar(
                                currentRoute = currentRoute ?: Routes.HOME,
                                onSelectTab = ::navigateTab,
                                onAddClick = {
                                    viewModel.setTransactionPrefill(null)
                                    navController.navigate(Routes.addTransaction())
                                }
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = if (showBottomBar) 0.dp else innerPadding.calculateBottomPadding())
                            .then(if (showBottomBar) Modifier.windowInsetsPadding(WindowInsets.statusBars) else Modifier)
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = Routes.HOME
                        ) {
                            composable(Routes.HOME) {
                                HomeScreen(
                                    state = appState,
                                    onOpenBudgets = { navController.navigate(Routes.BUDGETS) },
                                    onOpenAccounts = { navController.navigate(Routes.ACCOUNTS) },
                                    onOpenParties = { navController.navigate(Routes.PARTIES) },
                                    onOpenTransactions = { navigateTab(Routes.TRANSACTIONS) },
                                    onQuickAdd = { prefill ->
                                        viewModel.setTransactionPrefill(prefill)
                                        navController.navigate(Routes.addTransaction())
                                    },
                                    onEditTransaction = { id ->
                                        viewModel.setTransactionPrefill(null)
                                        navController.navigate(Routes.addTransaction(id))
                                    },
                                    onOpenReport = { cfg ->
                                        viewModel.openReport(cfg, null, false)
                                        navController.navigate(Routes.REPORT_DETAIL)
                                    },
                                    onLoadSampleData = { viewModel.loadSampleData() }
                                )
                            }

                            composable(Routes.TRANSACTIONS) {
                                TransactionsScreen(
                                    state = appState,
                                    onEditTransaction = { id -> navController.navigate(Routes.addTransaction(id)) }
                                )
                            }

                            composable(Routes.REPORTS) {
                                ReportsScreen(
                                    state = appState,
                                    onOpenReport = { cfg, savedId, builder ->
                                        viewModel.openReport(cfg, savedId, builder)
                                        navController.navigate(Routes.REPORT_DETAIL)
                                    },
                                    onDeleteSavedReport = { id -> viewModel.deleteReport(id) },
                                    onOpenParties = { navController.navigate(Routes.PARTIES) }
                                )
                            }

                            composable(Routes.MORE) {
                                MoreScreen(
                                    state = appState,
                                    userEmail = userEmail,
                                    onOpenCategories = { navController.navigate(Routes.CATEGORIES) },
                                    onOpenAccounts = { navController.navigate(Routes.ACCOUNTS) },
                                    onOpenBudgets = { navController.navigate(Routes.BUDGETS) },
                                    onOpenParties = { navController.navigate(Routes.PARTIES) },
                                    onOpenRecurring = { navController.navigate(Routes.RECURRING) },
                                    onSelectCurrency = { viewModel.updateCurrency(it) },
                                    onSelectTheme = { viewModel.updateTheme(it) },
                                    onLoadSampleData = { viewModel.loadSampleData() },
                                    onClearAll = { viewModel.clearAllTransactions() },
                                    onSignOut = { signOutGoogle(credentialManager, scope) },
                                    onToast = { viewModel.emitToast(it) }
                                )
                            }

                            composable(
                                route = Routes.ADD_TRANSACTION,
                                arguments = listOf(navArgument("id") {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                })
                            ) { entry ->
                                val editId = entry.arguments?.getString("id")
                                AddTransactionScreen(
                                    state = appState,
                                    editTxId = editId,
                                    prefill = if (editId == null) txPrefill else null,
                                    busy = busy,
                                    onSave = { tx, isEdit ->
                                        viewModel.saveTransaction(tx, isEdit) {
                                            viewModel.setTransactionPrefill(null)
                                            navController.popBackStack()
                                            if (!isEdit && tx.type == "expense") {
                                                pendingBalanceExpense = tx
                                            }
                                        }
                                    },
                                    onDelete = { id ->
                                        viewModel.deleteTransaction(id) {
                                            viewModel.setTransactionPrefill(null)
                                            navController.popBackStack()
                                        }
                                    },
                                    onCreateCategory = { type ->
                                        navController.navigate(Routes.categoryEdit(type = type))
                                    },
                                    onBack = {
                                        viewModel.setTransactionPrefill(null)
                                        navController.popBackStack()
                                    }
                                )
                            }

                            composable(Routes.REPORT_DETAIL) {
                                ReportDetailScreen(
                                    state = appState,
                                    initialConfig = activeReport.config,
                                    initialSavedId = activeReport.savedId,
                                    startBuilderOpen = activeReport.startBuilderOpen,
                                    busy = busy,
                                    onSaveReport = { name, cfg, savedId, onSaved ->
                                        viewModel.saveReport(name, cfg, savedId, onSaved)
                                    },
                                    onEditTransaction = { id -> navController.navigate(Routes.addTransaction(id)) },
                                    onToast = { viewModel.emitToast(it) },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(Routes.CATEGORIES) {
                                CategoriesScreen(
                                    state = appState,
                                    onAddCategory = { type -> navController.navigate(Routes.categoryEdit(type = type)) },
                                    onEditCategory = { id -> navController.navigate(Routes.categoryEdit(id = id)) },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(
                                route = Routes.CATEGORY_EDIT,
                                arguments = listOf(
                                    navArgument("id") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    },
                                    navArgument("type") {
                                        type = NavType.StringType
                                        defaultValue = "expense"
                                    }
                                )
                            ) { entry ->
                                val editId = entry.arguments?.getString("id")
                                val defType = entry.arguments?.getString("type") ?: "expense"
                                CategoryEditScreen(
                                    state = appState,
                                    editCategoryId = editId,
                                    defaultType = defType,
                                    busy = busy,
                                    onSave = { cat, isEdit ->
                                        viewModel.saveCategory(cat, isEdit) {
                                            navController.popBackStack()
                                        }
                                    },
                                    onDelete = { id ->
                                        viewModel.deleteCategory(id) {
                                            navController.popBackStack()
                                        }
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(Routes.ACCOUNTS) {
                                AccountsScreen(
                                    state = appState,
                                    busy = busy,
                                    onSaveAccount = { acc, isEdit, done ->
                                        viewModel.saveAccount(acc, isEdit, done)
                                    },
                                    onDeleteAccount = { id, done ->
                                        viewModel.deleteAccount(id, done)
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(Routes.BUDGETS) {
                                BudgetsScreen(
                                    state = appState,
                                    busy = busy,
                                    onSaveBudget = { catId, amount, done ->
                                        viewModel.saveBudget(catId, amount, done)
                                    },
                                    onRemoveBudget = { catId, done ->
                                        viewModel.removeBudget(catId, done)
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(Routes.PARTIES) {
                                PartiesScreen(
                                    state = appState,
                                    busy = busy,
                                    onSaveParty = { party, isEdit, prevName, done ->
                                        viewModel.saveParty(party, isEdit, prevName, done)
                                    },
                                    onDeleteParty = { id, done ->
                                        viewModel.deleteParty(id, done)
                                    },
                                    onRecordTransaction = { prefill ->
                                        viewModel.setTransactionPrefill(prefill)
                                        navController.navigate(Routes.addTransaction())
                                    },
                                    onEditTransaction = { id ->
                                        viewModel.setTransactionPrefill(null)
                                        navController.navigate(Routes.addTransaction(id))
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(Routes.RECURRING) {
                                RecurringTransactionsScreen(
                                    state = appState,
                                    busy = busy,
                                    onSaveRule = { rule, isEdit, done ->
                                        viewModel.saveRecurringRule(rule, isEdit, done)
                                    },
                                    onToggleRule = { ruleId, active ->
                                        viewModel.toggleRecurringRule(ruleId, active)
                                    },
                                    onDeleteRule = { ruleId, done ->
                                        viewModel.deleteRecurringRule(ruleId, done)
                                    },
                                    onRunDueNow = { viewModel.processDueRecurringNow() },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpenseBottomBar(
    currentRoute: String,
    onSelectTab: (String) -> Unit,
    onAddClick: () -> Unit
) {
    val colors = ExpenseTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 14.dp, end = 14.dp, bottom = 10.dp, top = 8.dp)
    ) {
        Surface(
            color = colors.card.copy(alpha = if (colors.isDark) 0.96f else 0.98f),
            shape = RoundedCornerShape(28.dp),
            shadowElevation = if (colors.isDark) 10.dp else 12.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, colors.border.copy(alpha = 0.9f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomTabItem(
                    label = "Home",
                    icon = Icons.Rounded.Home,
                    selected = currentRoute == Routes.HOME,
                    onClick = { onSelectTab(Routes.HOME) },
                    modifier = Modifier.weight(1f),
                    testTag = "tab_home"
                )
                BottomTabItem(
                    label = "Activity",
                    icon = Icons.AutoMirrored.Rounded.ListAlt,
                    selected = currentRoute == Routes.TRANSACTIONS,
                    onClick = { onSelectTab(Routes.TRANSACTIONS) },
                    modifier = Modifier.weight(1f),
                    testTag = "tab_transactions"
                )
                Spacer(Modifier.weight(0.95f))
                BottomTabItem(
                    label = "Reports",
                    icon = Icons.Rounded.BarChart,
                    selected = currentRoute == Routes.REPORTS,
                    onClick = { onSelectTab(Routes.REPORTS) },
                    modifier = Modifier.weight(1f),
                    testTag = "tab_reports"
                )
                BottomTabItem(
                    label = "More",
                    icon = Icons.Rounded.GridView,
                    selected = currentRoute == Routes.MORE,
                    onClick = { onSelectTab(Routes.MORE) },
                    modifier = Modifier.weight(1f),
                    testTag = "tab_more"
                )
            }
        }

        // Glowing Gradient Center "+" Action Button
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-18).dp)
                .size(62.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = CircleShape,
                    ambientColor = colors.primary,
                    spotColor = colors.transfer
                )
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(colors.primary, colors.transfer)
                    )
                )
                .border(3.5.dp, colors.bg, CircleShape)
                .testTag("add_transaction_fab")
                .clickable(onClick = onAddClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Add transaction",
                tint = Color.White,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

@Composable
private fun BottomTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    val colors = ExpenseTheme.colors
    val tint = if (selected) colors.primary else colors.sub
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) colors.primarySoft.copy(alpha = if (colors.isDark) 0.55f else 0.72f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            maxLines = 1
        )
    }
}
