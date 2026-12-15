package com.phi.nance.ui.screens.analytics

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phi.nance.domain.model.sumMoney
import com.phi.nance.data.datastore.PreferencesDataStore
import com.phi.nance.domain.model.Category
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.domain.usecase.GetTransactionsUseCase
import com.phi.nance.ui.theme.CategoryColors
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class PieChartData(val label: String, val data: Double, val color: Color)

data class IncomeVsExpenseData(
    val label: String,
    val income: Double,
    val expense: Double
)

data class ExpenseCategoriesComparison(
    val label: String,
    val values: List<Double>,
    val color: Color
)

data class AnalyticsUiState(
    val avgMonthlyExpenditure: Double = 0.0,
    val avgMonthlyIncome: Double = 0.0,
    val expensePieChartData: List<PieChartData> = emptyList(),
    val incomePieChartData: List<PieChartData> = emptyList(),
    val incomeVsExpenseData: List<IncomeVsExpenseData> = emptyList(),
    val expenseCategoriesComparison: List<ExpenseCategoriesComparison> = emptyList(),
    val currency: String = "USD"
)

class AnalyticsViewModel(
    private val getTransactions: GetTransactionsUseCase,
    private val preferencesDataStore: PreferencesDataStore
) : ViewModel() {

    val uiState: StateFlow<AnalyticsUiState> = combine(
        getTransactions(),
        preferencesDataStore.userPreferences
    ) { transactions, prefs ->
        if (transactions.isEmpty()) return@combine AnalyticsUiState(currency = prefs.currency)

        val sortKeyFmt = SimpleDateFormat("yyyy-MM", Locale.getDefault())
        val labelFmt   = SimpleDateFormat("MMM yy",  Locale.getDefault())
        val cal        = Calendar.getInstance()

        fun sortKey(ts: Long): String { cal.timeInMillis = ts; return sortKeyFmt.format(cal.time) }
        fun label(ts: Long): String   { cal.timeInMillis = ts; return labelFmt.format(cal.time)   }

        val withKey    = transactions.map { it to sortKey(it.timestamp) }
        val keyToLabel = transactions.associate { sortKey(it.timestamp) to label(it.timestamp) }

        val expenses = transactions.filter { it.type == TransactionType.EXPENSE }
        val income   = transactions.filter { it.type == TransactionType.INCOME  }

        // Monthly aggregates
        val monthlyExpense = withKey
            .filter { (tx, _) -> tx.type == TransactionType.EXPENSE }
            .groupBy { (_, k) -> k }
            .mapValues { e -> e.value.sumMoney { (tx, _) -> tx.amount } }

        val monthlyIncome = withKey
            .filter { (tx, _) -> tx.type == TransactionType.INCOME }
            .groupBy { (_, k) -> k }
            .mapValues { e -> e.value.sumMoney { (tx, _) -> tx.amount } }

        val avgExpense = if (monthlyExpense.isEmpty()) 0.0 else monthlyExpense.values.average()
        val avgIncome  = if (monthlyIncome.isEmpty())  0.0 else monthlyIncome.values.average()

        // Chronological month sequence
        val sortedKeys = withKey.map { (_, k) -> k }.distinct().sorted()

        // Per-month income vs expense
        val incomeVsExpense = sortedKeys.map { key ->
            IncomeVsExpenseData(
                label   = keyToLabel[key] ?: key,
                income  = monthlyIncome[key]  ?: 0.0,
                expense = monthlyExpense[key] ?: 0.0
            )
        }

        // Pie charts (percentage breakdown)
        val totalExpense = expenses.sumMoney { it.amount }
        val totalIncome  = income.sumMoney { it.amount }

        val expensePie = expenses
            .groupBy { Category.fromSlug(it.category) }
            .map { (cat, txs) ->
                val pct = if (totalExpense > 0) txs.sumMoney { it.amount } / totalExpense * 100 else 0.0
                PieChartData(
                    label = cat.label,
                    data  = pct,
                    color = CategoryColors[cat.ordinal % CategoryColors.size]
                )
            }
            .filter { it.data > 0 }
            .sortedByDescending { it.data }

        val incomePie = income
            .groupBy { Category.fromSlug(it.category) }
            .map { (cat, txs) ->
                val pct = if (totalIncome > 0) txs.sumMoney { it.amount } / totalIncome * 100 else 0.0
                PieChartData(
                    label = cat.label,
                    data  = pct,
                    color = CategoryColors[cat.ordinal % CategoryColors.size]
                )
            }
            .filter { it.data > 0 }
            .sortedByDescending { it.data }

        // Category spending trends per month (for line chart)
        val expenseCategories = expenses
            .map { Category.fromSlug(it.category) }
            .distinctBy { it.ordinal }

        val categoryTrends = expenseCategories.map { cat ->
            val values = sortedKeys.map { key ->
                withKey.filter { (tx, k) ->
                    k == key &&
                    tx.type == TransactionType.EXPENSE &&
                    Category.fromSlug(tx.category) == cat
                }.sumMoney { (tx, _) -> tx.amount }
            }
            ExpenseCategoriesComparison(
                label  = cat.label,
                values = values,
                color  = CategoryColors[cat.ordinal % CategoryColors.size]
            )
        }

        AnalyticsUiState(
            avgMonthlyExpenditure       = avgExpense,
            avgMonthlyIncome            = avgIncome,
            expensePieChartData         = expensePie,
            incomePieChartData          = incomePie,
            incomeVsExpenseData         = incomeVsExpense,
            expenseCategoriesComparison = categoryTrends,
            currency                    = prefs.currency
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AnalyticsUiState())
}
