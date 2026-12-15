package com.phi.nance.ui.screens.analytics

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.phi.nance.ui.components.formatCurrency
import ir.ehsannarmani.compose_charts.LineChart
import ir.ehsannarmani.compose_charts.PieChart
import ir.ehsannarmani.compose_charts.RowChart
import ir.ehsannarmani.compose_charts.models.BarProperties
import ir.ehsannarmani.compose_charts.models.Bars
import ir.ehsannarmani.compose_charts.models.DotProperties
import ir.ehsannarmani.compose_charts.models.Line
import ir.ehsannarmani.compose_charts.models.Pie
import kotlin.math.roundToInt
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(viewModel: AnalyticsViewModel = koinViewModel()) {
    val state          by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val screenAlpha    = remember { Animatable(0f) }

    LaunchedEffect(Unit) { screenAlpha.animateTo(1f, tween(350)) }

    // compose-charts requires SnapshotStateList for entry animations
    val expensePies = remember { mutableStateListOf<Pie>() }
    val incomePies  = remember { mutableStateListOf<Pie>() }
    val bars        = remember { mutableStateListOf<Bars>() }
    val lines       = remember { mutableStateListOf<Line>() }

    LaunchedEffect(state.expensePieChartData) {
        expensePies.clear()
        expensePies.addAll(state.expensePieChartData.map { it.toPie() })
    }
    LaunchedEffect(state.incomePieChartData) {
        incomePies.clear()
        incomePies.addAll(state.incomePieChartData.map { it.toPie() })
    }
    LaunchedEffect(state.incomeVsExpenseData) {
        bars.clear()
        bars.addAll(state.incomeVsExpenseData.map { it.toBars() })
    }
    LaunchedEffect(state.expenseCategoriesComparison) {
        lines.clear()
        lines.addAll(state.expenseCategoriesComparison.map { it.toLine() })
    }

    Scaffold(
        modifier = Modifier
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .graphicsLayer { alpha = screenAlpha.value },
        topBar = {
            LargeTopAppBar(
                title  = { Text("Analytics", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor         = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                scrollBehavior = scrollBehavior
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier            = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding      = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Avg monthly summary cards
            item {
                Row(
                    modifier              = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AvgSummaryCard(
                        title    = "Avg Monthly\nExpenses",
                        value    = formatCurrency(state.avgMonthlyExpenditure, state.currency),
                        brush    = Brush.linearGradient(listOf(Color(0xFFB83B18), Color(0xFFFA6539))),
                        modifier = Modifier.weight(1f)
                    )
                    AvgSummaryCard(
                        title    = "Avg Monthly\nIncome",
                        value    = formatCurrency(state.avgMonthlyIncome, state.currency),
                        brush    = Brush.linearGradient(listOf(Color(0xFF0B7AD4), Color(0xFF4FAEFF))),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Category expense trends — only shown when 2+ months of data exist
            if (lines.isNotEmpty() && (lines.firstOrNull()?.values?.size ?: 0) > 1) {
                item { SectionTitle("Expense Category Trends") }
                item {
                    AnalyticCard {
                        LineChart(
                            data     = lines,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .padding(horizontal = 8.dp)
                        )
                    }
                }
            }

            // Income vs Expenses per month — horizontal bar chart
            if (bars.isNotEmpty()) {
                item { SectionTitle("Income vs Expenses") }
                item {
                    AnalyticCard {
                        RowChart(
                            data          = bars,
                            modifier      = Modifier
                                .fillMaxWidth()
                                .height((bars.size * 60).coerceAtLeast(60).dp),
                            barProperties = BarProperties(
                                thickness = 20.dp,
                                spacing   = 4.dp
                            )
                        )
                    }
                }
            }

            // Expense distribution donut
            if (expensePies.isNotEmpty()) {
                item { SectionTitle("Expense Distribution") }
                item {
                    AnalyticCard {
                        PieChart(
                            data               = expensePies,
                            modifier           = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            style              = Pie.Style.Stroke(width = 50.dp),
                            scaleAnimEnterSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                        )
                    }
                }
            }

            // Income distribution donut
            if (incomePies.isNotEmpty()) {
                item { SectionTitle("Income Distribution") }
                item {
                    AnalyticCard {
                        PieChart(
                            data               = incomePies,
                            modifier           = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            style              = Pie.Style.Stroke(width = 50.dp),
                            scaleAnimEnterSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}

// ── Chart data extension helpers (mirrors PennyPal's Util.kt) ────────────────

private fun PieChartData.toPie() = Pie(
    label = "(${data.roundToInt()}%) $label",
    data  = data,
    color = color
)

private fun IncomeVsExpenseData.toBars() = Bars(
    label  = label,
    values = listOf(
        Bars.Data(
            label = "Income",
            value = income,
            color = Brush.horizontalGradient(listOf(Color(0xFF0B7AD4), Color(0xFF4FAEFF)))
        ),
        Bars.Data(
            label = "Expense",
            value = expense,
            color = Brush.horizontalGradient(listOf(Color(0xFFB83B18), Color(0xFFFA6539)))
        )
    )
)

private fun ExpenseCategoriesComparison.toLine() = Line(
    label         = label,
    values        = values,
    color         = SolidColor(color),
    curvedEdges   = true,
    dotProperties = DotProperties(
        enabled     = true,
        color       = SolidColor(Color.White),
        strokeWidth = 4.dp,
        radius      = 7.dp,
        strokeColor = SolidColor(color)
    )
)

// ── UI component helpers ──────────────────────────────────────────────────────

@Composable
private fun AvgSummaryCard(
    title: String,
    value: String,
    brush: Brush,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.extraLarge)
            .background(brush)
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text  = title,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.8f)
            )
            Text(
                text       = value,
                style      = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color      = Color.White
            )
        }
    }
}

@Composable
private fun AnalyticCard(content: @Composable () -> Unit) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape    = MaterialTheme.shapes.extraLarge,
        colors   = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Box(modifier = Modifier.padding(16.dp)) { content() }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text       = text,
        style      = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold
    )
}
