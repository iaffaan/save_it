package com.phi.nance.ui.screens.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.phi.nance.R
import com.phi.nance.domain.model.Account
import com.phi.nance.ui.components.EmptyTransactionsState
import com.phi.nance.ui.components.QuickEntryBar
import com.phi.nance.ui.components.SummaryCard
import com.phi.nance.ui.components.TransactionItem
import com.phi.nance.ui.theme.CategoryColors
import com.phi.nance.ui.theme.PhiBlue
import com.phi.nance.ui.theme.PhiBlueAccent
import com.phi.nance.ui.theme.PhiShimmer
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import com.phi.nance.ui.components.formatDate
import com.phi.nance.domain.model.Category
import com.phi.nance.domain.model.Recurrence
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.ui.components.CategoryChipRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.Alignment

// "All accounts" card gradient — premium deep-blue diagonal
private val allAccountsBrush = Brush.linearGradient(
    colors = listOf(Color(0xFF0D47A1), Color(0xFF1565C0), Color(0xFF1E88E5)),
    start  = Offset(0f, 0f),
    end    = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
)

// Per-account gradient derived from the account's accent color
private fun accountBrush(baseColor: Color): Brush {
    val darker  = lerp(baseColor, Color.Black, 0.38f)
    val lighter = lerp(baseColor, Color.White, 0.18f)
    return Brush.linearGradient(
        colors = listOf(darker, baseColor, lighter),
        start  = Offset(0f, 0f),
        end    = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
    )
}

private val accountEmojis = listOf("💳", "🏦", "💰", "💵", "🏧", "🪙", "💎", "👜", "🎒", "🏠")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    onNavigateToSettings: () -> Unit = {},
    viewModel: HomeViewModel = koinViewModel()
) {
    val uiState           by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollBehavior    = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val screenAlpha       = remember { Animatable(0f) }
    var showAddAccount    by rememberSaveable { mutableStateOf(false) }
    var txToDelete        by remember { mutableStateOf<Transaction?>(null) }
    var txToEdit          by remember { mutableStateOf<Transaction?>(null) }
    var showAddSheet      by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) { screenAlpha.animateTo(1f, tween(350)) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = screenAlpha.value }
            .imePadding()
    ) {
        // Ambient background gradient
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .alpha(0.38f)
                .background(
                    Brush.verticalGradient(listOf(PhiShimmer, PhiBlueAccent, Color.Transparent))
                )
        )

        Scaffold(
            modifier            = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor      = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                MediumTopAppBar(
                    title = {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            val dateAlpha = 1f - (scrollBehavior.state.collapsedFraction * 2f).coerceIn(0f, 1f)
                            Text(
                                text     = formatDate(System.currentTimeMillis(), "EEEE, d MMM", LocalLocale.current.platformLocale),
                                style    = MaterialTheme.typography.labelLarge,
                                color    = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.graphicsLayer { alpha = dateAlpha }
                            )
                            Text(
                                text  = "Save.it",
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontWeight = FontWeight.Normal
                                )
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = onNavigateToSettings) {
                            Icon(
                                painter            = painterResource(R.drawable.settings),
                                contentDescription = "Settings",
                                tint               = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor         = Color.Transparent,
                        scrolledContainerColor = Color.Transparent
                    ),
                    scrollBehavior = scrollBehavior
                )
            },
        ) { innerPadding ->
            LazyColumn(
                modifier            = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding()),
                contentPadding      = PaddingValues(vertical = 16.dp),
            ) {
                // Account carousel — chips + pager + dot indicator
                item {
                    AccountCarousel(
                        accounts              = uiState.accounts,
                        selectedAccountId     = uiState.selectedAccountId,
                        onAccountSelected     = viewModel::selectAccount,
                        onAddAccount          = { showAddAccount = true },
                        dailyExpenses         = uiState.dailyExpenses,
                        dailyIncome           = uiState.dailyIncome,
                        monthlyExpenses       = uiState.monthlyExpenses,
                        monthlyIncome         = uiState.monthlyIncome,
                        yearlyExpenses        = uiState.yearlyExpenses,
                        yearlyIncome          = uiState.yearlyIncome,
                        currency              = uiState.preferences.currency,
                        dailyCap              = uiState.preferences.dailyCap,
                        monthlyCap            = uiState.preferences.monthlyCap,
                        yearlyCap             = uiState.preferences.yearlyCap,
                        globalDailyExpenses   = uiState.globalDailyExpenses,
                        globalMonthlyExpenses = uiState.globalMonthlyExpenses,
                        globalYearlyExpenses  = uiState.globalYearlyExpenses,
                        totalOwedToMe         = uiState.totalOwedToMe,
                        totalIOwe             = uiState.totalIOwe
                    )
                }

                // Transactions grouped by date
                if (!uiState.isLoading && uiState.transactionsByDate.isEmpty()) {
                    item {
                        EmptyTransactionsState()
                    }
                } else if (!uiState.isLoading) {
                    item { Spacer(Modifier.height(16.dp)) }
                    uiState.transactionsByDate.forEach { (dateLabel, transactions) ->
                        item(key = "header_$dateLabel") {
                            Text(
                                text     = dateLabel,
                                style    = MaterialTheme.typography.bodyMedium,
                                color    = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(start = 20.dp, top = 8.dp, bottom = 6.dp)
                            )
                        }

                        items(
                            items = transactions,
                            key   = { tx -> tx.id }
                        ) { tx ->
                            val dismissState = rememberSwipeToDismissBoxState(
                                confirmValueChange = { value ->
                                    if (value == SwipeToDismissBoxValue.EndToStart) {
                                        txToDelete = tx
                                    }
                                    false
                                }
                            )
                            SwipeToDismissBox(
                                state            = dismissState,
                                modifier         = Modifier.animateItem(
                                    fadeInSpec    = tween(280),
                                    fadeOutSpec   = tween(150),
                                    placementSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                ),
                                enableDismissFromStartToEnd = false,
                                backgroundContent = {
                                    val isActive = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 16.dp, vertical = 4.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(
                                                if (isActive) Color(0xFFB71C1C)
                                                else Color(0xFFEF9A9A).copy(alpha = 0.55f)
                                            ),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        Icon(
                                            imageVector        = Icons.Default.Delete,
                                            contentDescription = "Delete",
                                            tint               = Color.White,
                                            modifier           = Modifier.padding(end = 20.dp)
                                        )
                                    }
                                }
                            ) {
                                TransactionItem(
                                    transaction = tx,
                                    currency    = uiState.preferences.currency,
                                    modifier    = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                    onClick     = { txToEdit = tx }
                                )
                            }
                        }

                        item(key = "gap_$dateLabel") {
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                }

                item { Spacer(Modifier.height(90.dp)) }
            }
        }

        // Pinned quick-entry bar
        Box(
            modifier         = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(0.96f)))
                )
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp, top = 60.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            QuickEntryBar(
                value             = uiState.quickEntryText,
                onValueChange     = viewModel::onQuickEntryChange,
                onSubmit          = viewModel::submitQuickEntry,
                error             = uiState.quickEntryError,
                accounts          = uiState.accounts,
                selectedAccountId = uiState.quickEntryAccountId,
                onAccountSelected = viewModel::setQuickEntryAccount,
                onAddTransaction  = { showAddSheet = true },
                modifier          = Modifier.fillMaxWidth()
            )
        }
    }

    if (showAddAccount) {
        AddAccountDialog(
            existingCount = uiState.accounts.size,
            onDismiss     = { showAddAccount = false },
            onConfirm     = { account ->
                viewModel.createAccount(account)
                showAddAccount = false
            }
        )
    }

    if (txToDelete != null) {
        AlertDialog(
            onDismissRequest = { txToDelete = null },
            title = { Text("Delete Transaction") },
            text  = { Text("Delete \"${txToDelete?.title}\"? This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    txToDelete?.let { viewModel.deleteTransaction(it) }
                    txToDelete = null
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { txToDelete = null }) { Text("Cancel") }
            }
        )
    }

    if (showAddSheet) {
        AddTransactionSheet(
            accounts         = uiState.accounts,
            defaultAccountId = uiState.quickEntryAccountId,
            onDismiss        = { showAddSheet = false },
            onSave           = viewModel::addTransactionManually
        )
    }

    txToEdit?.let { tx ->
        TransactionDetailSheet(
            transaction = tx,
            accounts    = uiState.accounts,
            currency    = uiState.preferences.currency,
            onDismiss   = { txToEdit = null },
            onSave      = { updated ->
                viewModel.updateTransaction(updated)
                txToEdit = null
            },
            onDelete    = { toDelete ->
                txToEdit = null
                txToDelete = toDelete
            }
        )
    }
}

// ── Account Carousel ──────────────────────────────────────────────────────────

@Composable
private fun AccountCarousel(
    accounts: List<Account>,
    selectedAccountId: Long,
    onAccountSelected: (Long) -> Unit,
    onAddAccount: () -> Unit,
    dailyExpenses: Double,
    dailyIncome: Double,
    monthlyExpenses: Double,
    monthlyIncome: Double,
    yearlyExpenses: Double,
    yearlyIncome: Double,
    currency: String,
    dailyCap: Double,
    monthlyCap: Double,
    yearlyCap: Double,
    globalDailyExpenses: Double,
    globalMonthlyExpenses: Double,
    globalYearlyExpenses: Double,
    totalOwedToMe: Double,
    totalIOwe: Double
) {
    // null = "All" page; each account = its own page
    val pages: List<Account?> = remember(accounts) { listOf<Account?>(null) + accounts }
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope      = rememberCoroutineScope()

    // Pager scroll → ViewModel
    LaunchedEffect(pagerState.settledPage) {
        val id = pages.getOrNull(pagerState.settledPage)?.id ?: 0L
        if (id != selectedAccountId) onAccountSelected(id)
    }

    // ViewModel selection → Pager scroll
    LaunchedEffect(selectedAccountId, pages) {
        val target = pages.indexOfFirst { (it?.id ?: 0L) == selectedAccountId }.coerceAtLeast(0)
        if (pagerState.settledPage != target) pagerState.animateScrollToPage(target)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {

        // Chip row
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding        = PaddingValues(horizontal = 16.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedAccountId == 0L,
                    onClick  = {
                        onAccountSelected(0L)
                        scope.launch { pagerState.animateScrollToPage(0) }
                    },
                    label = { Text("All") }
                )
            }
            itemsIndexed(accounts, key = { _, a -> a.id }) { idx, account ->
                FilterChip(
                    selected = selectedAccountId == account.id,
                    onClick  = {
                        onAccountSelected(account.id)
                        scope.launch { pagerState.animateScrollToPage(idx + 1) }
                    },
                    label = { Text(account.name) }
                )
            }
            item {
                AssistChip(onClick = onAddAccount, label = { Text("+ New") })
            }
        }

        // Card pager — contentPadding peek shows adjacent cards
        HorizontalPager(
            state          = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing    = 12.dp,
            modifier       = Modifier.fillMaxWidth()
        ) { page ->
            val account = pages.getOrNull(page)
            val brush   = if (account == null) allAccountsBrush
                          else accountBrush(CategoryColors[account.colorIndex % CategoryColors.size])

            // Parallax: adjacent cards scale down and fade slightly
            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                .let { if (it < 0) -it else it }
                .coerceIn(0f, 1f)
            val cardScale  = 1f - pageOffset * 0.06f
            val cardAlpha  = 1f - pageOffset * 0.45f

            SummaryCard(
                dailyExpenses         = dailyExpenses,
                dailyIncome           = dailyIncome,
                monthlyExpenses       = monthlyExpenses,
                monthlyIncome         = monthlyIncome,
                yearlyExpenses        = yearlyExpenses,
                yearlyIncome          = yearlyIncome,
                currency              = currency,
                dailyCap              = dailyCap,
                monthlyCap            = monthlyCap,
                yearlyCap             = yearlyCap,
                globalDailyExpenses   = globalDailyExpenses,
                globalMonthlyExpenses = globalMonthlyExpenses,
                globalYearlyExpenses  = globalYearlyExpenses,
                totalOwedToMe         = totalOwedToMe,
                totalIOwe             = totalIOwe,
                brush                 = brush,
                modifier        = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = cardScale
                        scaleY = cardScale
                        alpha  = cardAlpha
                    }
            )
        }

        // Animated pill-dot indicator
        Row(
            modifier              = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            pages.forEachIndexed { idx, _ ->
                val selected = pagerState.currentPage == idx
                val width by animateDpAsState(
                    targetValue   = if (selected) 20.dp else 6.dp,
                    animationSpec = tween(300),
                    label         = "dot_w_$idx"
                )
                val color by animateColorAsState(
                    targetValue   = if (selected) Color(0xFF1977D2) else Color(0xFFBBDEFB),
                    animationSpec = tween(300),
                    label         = "dot_c_$idx"
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .size(width = width, height = 6.dp)
                        .clip(CircleShape)
                        .background(color)
                )
            }
        }
    }
}

// ── Add account dialog ────────────────────────────────────────────────────────

@Composable
private fun AddAccountDialog(
    existingCount: Int,
    onDismiss: () -> Unit,
    onConfirm: (Account) -> Unit
) {
    var name           by remember { mutableStateOf("") }
    var selectedEmoji  by remember { mutableStateOf(accountEmojis.first()) }
    var colorIndex     by remember { mutableIntStateOf(existingCount % CategoryColors.size) }
    var initialBalance by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Account") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {

                Text(
                    "Icon",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(accountEmojis) { emoji ->
                        FilterChip(
                            selected = selectedEmoji == emoji,
                            onClick  = { selectedEmoji = emoji },
                            label    = { Text(emoji) }
                        )
                    }
                }

                OutlinedTextField(
                    value           = name,
                    onValueChange   = { name = it },
                    label           = { Text("Account Name") },
                    placeholder     = { Text("e.g. Cash, Bank, Savings") },
                    singleLine      = true,
                    modifier        = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                )

                Text(
                    "Color",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CategoryColors.forEachIndexed { idx, color ->
                        val selected = colorIndex == idx
                        Box(
                            modifier = Modifier
                                .size(if (selected) 30.dp else 26.dp)
                                .clip(CircleShape)
                                .background(color)
                                .then(
                                    if (selected) Modifier.border(
                                        2.dp,
                                        MaterialTheme.colorScheme.onBackground,
                                        CircleShape
                                    )
                                    else Modifier
                                )
                                .clickable { colorIndex = idx }
                        )
                    }
                }

                OutlinedTextField(
                    value           = initialBalance,
                    onValueChange   = { initialBalance = it },
                    label           = { Text("Initial Balance (optional)") },
                    placeholder     = { Text("0.00") },
                    singleLine      = true,
                    modifier        = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        Account(
                            name           = name.trim(),
                            colorIndex     = colorIndex,
                            initialBalance = initialBalance.toDoubleOrNull() ?: 0.0
                        )
                    )
                },
                enabled = name.isNotBlank()
            ) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// ── Add Transaction Sheet ─────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddTransactionSheet(
    accounts: List<Account>,
    defaultAccountId: Long,
    onDismiss: () -> Unit,
    onSave: (Transaction) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var amount       by remember { mutableStateOf("") }
    var title        by remember { mutableStateOf("") }
    var note         by remember { mutableStateOf("") }
    var category     by remember { mutableStateOf(Category.OTHER) }
    var type         by remember { mutableStateOf(TransactionType.EXPENSE) }
    var recurrence   by remember { mutableStateOf(Recurrence.NONE) }
    var accountId    by remember { mutableLongStateOf(defaultAccountId) }
    var timestamp    by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var amountError  by remember { mutableStateOf<String?>(null) }
    var titleError   by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest    = onDismiss,
        sheetState          = sheetState,
        contentWindowInsets = { WindowInsets(0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                "Add Transaction",
                style    = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            Spacer(Modifier.height(4.dp))

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth(0.7f).align(Alignment.CenterHorizontally)) {
                TransactionType.entries.forEachIndexed { i, t ->
                    SegmentedButton(
                        selected = type == t,
                        onClick  = { type = t },
                        shape    = SegmentedButtonDefaults.itemShape(i, TransactionType.entries.size,
                            RoundedCornerShape(12.dp)),
                        label    = { Text(t.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            OutlinedTextField(
                value           = title,
                onValueChange   = { title = it; titleError = null },
                label           = { Text("Title") },
                placeholder     = { Text("e.g. Pizza, Uber, Salary") },
                singleLine      = true,
                isError         = titleError != null,
                shape           = RoundedCornerShape(12.dp),
                supportingText  = titleError?.let { msg -> { Text(msg) } },
                modifier        = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value           = amount,
                onValueChange   = { amount = it; amountError = null },
                label           = { Text("Amount") },
                placeholder     = { Text("0.00") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine      = true,
                shape           = RoundedCornerShape(12.dp),
                isError         = amountError != null,
                supportingText  = amountError?.let { msg -> { Text(msg) } },
                modifier        = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(8.dp))

            Text("Category", style = MaterialTheme.typography.bodyMedium)
            CategoryChipRow(selected = category, onSelect = { category = it })

            Spacer(Modifier.height(4.dp))

            if (accounts.size > 1) {
                Text("Account", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    accounts.forEach { account ->
                        val accentColor = CategoryColors.getOrElse(account.colorIndex) { CategoryColors.first() }
                        FilterChip(
                            selected    = accountId == account.id,
                            onClick     = { accountId = account.id },
                            label       = { Text(account.name) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            OutlinedTextField(
                value         = formatDate(timestamp, "d MMM yyyy", LocalLocale.current.platformLocale),
                onValueChange = {},
                readOnly      = true,
                label         = { Text("Date") },
                trailingIcon  = {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(painter = painterResource(R.drawable.calendar), contentDescription = "Pick date")
                    }
                },
                shape         = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true }
            )

            OutlinedTextField(
                value         = note,
                onValueChange = { note = it },
                label         = { Text("Notes (optional)") },
                minLines      = 2,
                shape         = RoundedCornerShape(12.dp),
                maxLines      = 4,
                modifier      = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = {
                    val amt = amount.toDoubleOrNull()
                    if (amt == null || amt <= 0.0) { amountError = "Enter a valid amount"; return@Button }
                    if (title.isBlank()) { titleError = "Description is required"; return@Button }
                    onSave(
                        Transaction(
                            amount     = amt,
                            title      = title.trim(),
                            category   = category.name.lowercase(),
                            type       = type,
                            note       = note.trim(),
                            recurrence = recurrence,
                            timestamp  = timestamp,
                            accountId  = accountId
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Add Transaction")
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = timestamp)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { timestamp = it }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

// ── Transaction Detail / Edit Sheet ──────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionDetailSheet(
    transaction: Transaction,
    accounts: List<Account>,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (Transaction) -> Unit,
    onDelete: (Transaction) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var amount       by remember { mutableStateOf(
        if (transaction.amount % 1.0 == 0.0) transaction.amount.toLong().toString()
        else "%.2f".format(transaction.amount)
    ) }
    var title        by remember { mutableStateOf(transaction.title) }
    var note         by remember { mutableStateOf(transaction.note) }
    var category     by remember { mutableStateOf(Category.fromSlug(transaction.category)) }
    var type         by remember { mutableStateOf(transaction.type) }
    var recurrence   by remember { mutableStateOf(transaction.recurrence) }
    var accountId    by remember { mutableLongStateOf(transaction.accountId) }
    var timestamp    by remember { mutableLongStateOf(transaction.timestamp) }
    var showDatePicker by remember { mutableStateOf(false) }
    var amountError  by remember { mutableStateOf<String?>(null) }
    var titleError   by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest    = onDismiss,
        sheetState          = sheetState,
        contentWindowInsets = { WindowInsets(0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Text("Edit Transaction", style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = { onDelete(transaction) }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                TransactionType.entries.forEachIndexed { i, t ->
                    SegmentedButton(
                        selected = type == t,
                        onClick  = { type = t },
                        shape    = SegmentedButtonDefaults.itemShape(i, TransactionType.entries.size),
                        label    = { Text(t.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }

            OutlinedTextField(
                value           = amount,
                onValueChange   = { amount = it; amountError = null },
                label           = { Text("Amount") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine      = true,
                isError         = amountError != null,
                supportingText  = amountError?.let { msg -> { Text(msg) } },
                modifier        = Modifier.fillMaxWidth(),
                textStyle       = MaterialTheme.typography.headlineMedium
            )

            OutlinedTextField(
                value           = title,
                onValueChange   = { title = it; titleError = null },
                label           = { Text("Description") },
                singleLine      = true,
                isError         = titleError != null,
                supportingText  = titleError?.let { msg -> { Text(msg) } },
                modifier        = Modifier.fillMaxWidth()
            )

            Text("Category", style = MaterialTheme.typography.labelLarge)
            CategoryChipRow(selected = category, onSelect = { category = it })

            if (accounts.size > 1) {
                Text("Account", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    accounts.forEach { account ->
                        val accentColor = CategoryColors.getOrElse(account.colorIndex) { CategoryColors.first() }
                        FilterChip(
                            selected    = accountId == account.id,
                            onClick     = { accountId = account.id },
                            label       = { Text(account.name) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(accentColor)
                                )
                            }
                        )
                    }
                }
            }

            Text("Recurrence", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Recurrence.entries.forEach { r ->
                    FilterChip(
                        selected = recurrence == r,
                        onClick  = { recurrence = r },
                        label    = { Text(r.label) }
                    )
                }
            }

            OutlinedTextField(
                value         = formatDate(timestamp, "d MMM yyyy"),
                onValueChange = {},
                readOnly      = true,
                label         = { Text("Date") },
                trailingIcon  = {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(Icons.Default.CalendarToday, contentDescription = "Pick date")
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true }
            )

            OutlinedTextField(
                value         = note,
                onValueChange = { note = it },
                label         = { Text("Note (optional)") },
                minLines      = 2,
                maxLines      = 4,
                modifier      = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val amt = amount.toDoubleOrNull()
                    if (amt == null || amt <= 0.0) { amountError = "Enter a valid amount"; return@Button }
                    if (title.isBlank()) { titleError = "Description is required"; return@Button }
                    onSave(
                        transaction.copy(
                            amount     = amt,
                            title      = title.trim(),
                            category   = category.name.lowercase(),
                            type       = type,
                            note       = note.trim(),
                            recurrence = recurrence,
                            timestamp  = timestamp,
                            accountId  = accountId
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Changes")
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = timestamp)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { timestamp = it }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
