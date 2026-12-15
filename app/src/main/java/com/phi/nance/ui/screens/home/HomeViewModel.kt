package com.phi.nance.ui.screens.home

import kotlinx.coroutines.CancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phi.nance.domain.model.sumMoney
import com.phi.nance.data.datastore.PreferencesDataStore
import com.phi.nance.data.datastore.UserPreferences
import com.phi.nance.domain.model.Account
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.domain.usecase.AddAccountUseCase
import com.phi.nance.domain.usecase.AddTransactionUseCase
import com.phi.nance.domain.usecase.DeleteTransactionUseCase
import com.phi.nance.domain.usecase.UpdateTransactionUseCase
import com.phi.nance.domain.usecase.GetAccountsUseCase
import com.phi.nance.domain.usecase.GetFriendsUseCase
import com.phi.nance.domain.usecase.GetTransactionsUseCase
import com.phi.nance.domain.usecase.ParseQuickEntryUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class HomeUiState(
    val transactionsByDate: List<Pair<String, List<Transaction>>> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val selectedAccountId: Long = 0L,
    val monthlyExpenses: Double  = 0.0,
    val monthlyIncome: Double    = 0.0,
    val dailyExpenses: Double    = 0.0,
    val dailyIncome: Double      = 0.0,
    val yearlyExpenses: Double        = 0.0,
    val globalDailyExpenses: Double   = 0.0,
    val globalMonthlyExpenses: Double = 0.0,
    val globalYearlyExpenses: Double  = 0.0,
    val yearlyIncome: Double     = 0.0,
    val totalOwedToMe: Double    = 0.0,
    val totalIOwe: Double        = 0.0,
    val preferences: UserPreferences = UserPreferences(),
    val quickEntryText: String      = "",
    val quickEntryError: String?    = null,
    val quickEntryAccountId: Long   = 0L,
    val snackbarMessage: String?    = null,
    val capWarning: String?         = null,
    val isLoading: Boolean          = true
)

class HomeViewModel(
    private val getTransactions: GetTransactionsUseCase,
    private val addTransaction: AddTransactionUseCase,
    private val parseQuickEntry: ParseQuickEntryUseCase,
    private val preferencesDataStore: PreferencesDataStore,
    private val getFriends: GetFriendsUseCase,
    private val getAccounts: GetAccountsUseCase,
    private val addAccountUseCase: AddAccountUseCase,
    private val deleteTransactionUseCase: DeleteTransactionUseCase,
    private val updateTransactionUseCase: UpdateTransactionUseCase
) : ViewModel() {

    private val _quickEntryText      = MutableStateFlow("")
    private val _quickEntryError     = MutableStateFlow<String?>(null)
    private val _snackbarMessage     = MutableStateFlow<String?>(null)
    private val _selectedAccountId   = MutableStateFlow(0L)
    private val _quickEntryAccountId = MutableStateFlow(0L)

    // Kept as an eager StateFlow so submitQuickEntry can read current accounts synchronously
    private val accountsState = getAccounts()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        // Seed a default "Main" account if the DB is empty
        viewModelScope.launch {
            getAccounts().take(1).collect { accounts ->
                if (accounts.isEmpty()) {
                    addAccountUseCase(Account(name = "Main", colorIndex = 0))
                }
            }
        }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        combine(
            getTransactions(),
            preferencesDataStore.userPreferences
        ) { txns, prefs -> txns to prefs },
        combine(
            _quickEntryText,
            _quickEntryError,
            _snackbarMessage
        ) { t, e, s -> Triple(t, e, s) },
        getFriends(),
        combine(accountsState, _selectedAccountId, _quickEntryAccountId) { accs, selId, qeId ->
            val resolvedQeId = when {
                qeId   > 0L -> qeId
                selId  > 0L -> selId
                else        -> accs.firstOrNull()?.id ?: 0L
            }
            Triple(accs, selId, resolvedQeId)
        }
    ) { (txns, prefs), (quickText, quickError, snackbar), friends, (accounts, selectedAccountId, quickEntryAccountId) ->

        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()

        cal.set(Calendar.MONTH, Calendar.JANUARY)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0);      cal.set(Calendar.MILLISECOND, 0)
        val yearStart = cal.timeInMillis

        cal.time = Date(now)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0);      cal.set(Calendar.MILLISECOND, 0)
        val monthStart = cal.timeInMillis

        cal.time = Date(now)
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0);      cal.set(Calendar.MILLISECOND, 0)
        val dayStart = cal.timeInMillis

        // Global (all-account) expenses — used for cap comparison
        val allExpenses = txns.filter { it.type == TransactionType.EXPENSE }
        val globalDailyExpenses   = allExpenses.filter { it.timestamp >= dayStart   }.sumMoney { it.amount }
        val globalMonthlyExpenses = allExpenses.filter { it.timestamp >= monthStart }.sumMoney { it.amount }
        val globalYearlyExpenses  = allExpenses.filter { it.timestamp >= yearStart  }.sumMoney { it.amount }

        // Account-filtered for display counter
        val filtered = if (selectedAccountId == 0L) txns
                       else txns.filter { it.accountId == selectedAccountId }

        val expenses = filtered.filter { it.type == TransactionType.EXPENSE }
        val income   = filtered.filter { it.type == TransactionType.INCOME  }

        val yearlyExpenses  = expenses.filter { it.timestamp >= yearStart  }.sumMoney { it.amount }
        val monthlyExpenses = expenses.filter { it.timestamp >= monthStart }.sumMoney { it.amount }
        val dailyExpenses   = expenses.filter { it.timestamp >= dayStart   }.sumMoney { it.amount }

        val yearlyIncome  = income.filter { it.timestamp >= yearStart  }.sumMoney { it.amount }
        val monthlyIncome = income.filter { it.timestamp >= monthStart }.sumMoney { it.amount }
        val dailyIncome   = income.filter { it.timestamp >= dayStart   }.sumMoney { it.amount }

        val active   = friends.filter { !it.settled }
        val owedToMe = active.filter { it.amountOwed > 0 }.sumOf {  it.amountOwed }
        val iOwe     = active.filter { it.amountOwed < 0 }.sumOf { -it.amountOwed }

        val capWarning = buildCapWarning(prefs, globalDailyExpenses, globalMonthlyExpenses, globalYearlyExpenses)

        HomeUiState(
            transactionsByDate = groupByDate(filtered),
            accounts           = accounts,
            selectedAccountId  = selectedAccountId,
            monthlyExpenses    = monthlyExpenses,
            monthlyIncome         = monthlyIncome,
            dailyExpenses         = dailyExpenses,
            dailyIncome           = dailyIncome,
            yearlyExpenses        = yearlyExpenses,
            yearlyIncome          = yearlyIncome,
            globalDailyExpenses   = globalDailyExpenses,
            globalMonthlyExpenses = globalMonthlyExpenses,
            globalYearlyExpenses  = globalYearlyExpenses,
            totalOwedToMe      = owedToMe,
            totalIOwe          = iOwe,
            preferences        = prefs,
            quickEntryText      = quickText,
            quickEntryError     = quickError,
            quickEntryAccountId = quickEntryAccountId,
            snackbarMessage     = snackbar,
            capWarning         = capWarning,
            isLoading          = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch { deleteTransactionUseCase(transaction) }
    }

    fun updateTransaction(transaction: Transaction) {
        viewModelScope.launch { updateTransactionUseCase(transaction) }
    }

    fun selectAccount(id: Long) { _selectedAccountId.value = id }

    fun setQuickEntryAccount(id: Long) { _quickEntryAccountId.value = id }

    fun addTransactionManually(transaction: Transaction) {
        viewModelScope.launch { addTransaction(transaction) }
    }

    fun createAccount(account: Account) {
        viewModelScope.launch { addAccountUseCase(account) }
    }

    fun onQuickEntryChange(text: String) {
        _quickEntryText.value = text
        _quickEntryError.value = null
    }

    // Both the IME and the submit button dispatch on the main thread.
    private var savingQuickEntry = false

    fun submitQuickEntry() {
        if (savingQuickEntry) return
        val text = _quickEntryText.value
        val transaction = when (val result = parseQuickEntry(text)) {
            is ParseQuickEntryUseCase.ParseResult.Invalid -> {
                _quickEntryError.value = result.message
                return
            }
            is ParseQuickEntryUseCase.ParseResult.Valid -> result.transaction
        }
        val accountId = _quickEntryAccountId.value.takeIf { it > 0 }
            ?: _selectedAccountId.value.takeIf { it > 0 }
            ?: accountsState.value.firstOrNull()?.id ?: 0L

        savingQuickEntry = true
        viewModelScope.launch {
            try {
                addTransaction(transaction.copy(accountId = accountId))
                if (_quickEntryText.value == text) onQuickEntryChange("")
                _snackbarMessage.value = "\"${transaction.title}\" added"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _snackbarMessage.value = "Could not save transaction. Please try again."
            } finally {
                savingQuickEntry = false
            }
        }
    }

    fun clearSnackbar() = _snackbarMessage.update { null }

    private fun groupByDate(
        txns: List<Transaction>
    ): List<Pair<String, List<Transaction>>> {
        if (txns.isEmpty()) return emptyList()

        val today     = Calendar.getInstance()
        val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val weekFmt   = SimpleDateFormat("EEE, d MMM", Locale.getDefault())
        val oldFmt    = SimpleDateFormat("d MMM yyyy",  Locale.getDefault())

        return txns
            .sortedByDescending { it.timestamp }
            .groupBy { tx ->
                val c = Calendar.getInstance().apply { timeInMillis = tx.timestamp }
                c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0)
                c.set(Calendar.SECOND, 0);       c.set(Calendar.MILLISECOND, 0)
                c.timeInMillis
            }
            .entries
            .sortedByDescending { it.key }
            .map { (dayTs, dayTxns) ->
                val c = Calendar.getInstance().apply { timeInMillis = dayTs }
                val label = when {
                    isSameDay(c, today)     -> "Today"
                    isSameDay(c, yesterday) -> "Yesterday"
                    c.get(Calendar.YEAR) == today.get(Calendar.YEAR) ->
                        weekFmt.format(c.time)
                    else -> oldFmt.format(c.time)
                }
                label to dayTxns.sortedByDescending { it.timestamp }
            }
    }

    private fun isSameDay(a: Calendar, b: Calendar) =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
        a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

    private fun buildCapWarning(
        prefs: UserPreferences,
        daily: Double,
        monthly: Double,
        yearly: Double
    ): String? {
        if (prefs.monthlyCap > 0 && monthly >= prefs.monthlyCap * 0.9)
            return "Monthly cap: ${fmt(monthly)} / ${fmt(prefs.monthlyCap)}"
        if (prefs.yearlyCap  > 0 && yearly  >= prefs.yearlyCap  * 0.9)
            return "Yearly cap: ${fmt(yearly)} / ${fmt(prefs.yearlyCap)}"
        if (prefs.dailyCap   > 0 && daily   >= prefs.dailyCap   * 0.9)
            return "Daily cap: ${fmt(daily)} / ${fmt(prefs.dailyCap)}"
        return null
    }

    private fun fmt(v: Double) =
        if (v % 1.0 == 0.0) v.toLong().toString() else "%.2f".format(v)
}
