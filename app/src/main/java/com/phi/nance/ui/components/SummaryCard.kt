package com.phi.nance.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutQuart
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phi.nance.ui.theme.GradientEnd
import com.phi.nance.ui.theme.GradientStart
import com.phi.nance.ui.theme.IncomeGreenDark
import com.phi.nance.ui.theme.PhiShimmer

private enum class SummaryPeriod(val tab: String, val spentLabel: String) {
    TODAY("Today", "spent today"),
    MONTH("Month", "spent this month"),
    YEAR ("Year",  "spent this year")
}

@Composable
fun SummaryCard(
    dailyExpenses: Double,
    dailyIncome: Double,
    monthlyExpenses: Double,
    monthlyIncome: Double,
    yearlyExpenses: Double,
    yearlyIncome: Double,
    currency: String,
    dailyCap: Double              = 0.0,
    monthlyCap: Double            = 0.0,
    yearlyCap: Double             = 0.0,
    globalDailyExpenses: Double   = 0.0,
    globalMonthlyExpenses: Double = 0.0,
    globalYearlyExpenses: Double  = 0.0,
    totalOwedToMe: Double = 0.0,
    totalIOwe: Double     = 0.0,
    brush: Brush?         = null,
    modifier: Modifier    = Modifier
) {
    var activePeriod by remember { mutableStateOf(SummaryPeriod.TODAY) }
    var cardSize     by remember { mutableStateOf(IntSize.Zero) }

    // ── Compute current period values ────────────────────────────────────────
    val expense = when (activePeriod) {
        SummaryPeriod.TODAY -> dailyExpenses
        SummaryPeriod.MONTH -> monthlyExpenses
        SummaryPeriod.YEAR  -> yearlyExpenses
    }
    val cap = when (activePeriod) {
        SummaryPeriod.TODAY -> dailyCap
        SummaryPeriod.MONTH -> monthlyCap
        SummaryPeriod.YEAR  -> yearlyCap
    }

    // Global (all-account) spending used for the cap bar so limits stay account-agnostic
    val capExpense = when (activePeriod) {
        SummaryPeriod.TODAY -> globalDailyExpenses
        SummaryPeriod.MONTH -> globalMonthlyExpenses
        SummaryPeriod.YEAR  -> globalYearlyExpenses
    }

    // ── Animated expense counter ─────────────────────────────────────────────
    val animatedExpense = remember { Animatable(0f) }
    LaunchedEffect(expense) {
        animatedExpense.animateTo(
            targetValue   = expense.toFloat(),
            animationSpec = tween(durationMillis = 650, easing = EaseOutQuart)
        )
    }

    // ── Animated bar progress — smooth ease-out, no bounce ───────────────────
    val targetBarProgress = if (cap > 0.0) (capExpense / cap).coerceIn(0.0, 1.0).toFloat() else 0f
    val springBarProgress by animateFloatAsState(
        targetValue   = targetBarProgress,
        animationSpec = tween(durationMillis = 700, easing = EaseOutQuart),
        label = "bar_progress"
    )

    // ── Shimmer ──────────────────────────────────────────────────────────────
    val shimmerTransition = rememberInfiniteTransition(label = "summary_shimmer")
    val shimmerOffset by shimmerTransition.animateFloat(
        initialValue  = -2f * cardSize.width.toFloat(),
        targetValue   =  2f * cardSize.width.toFloat(),
        animationSpec = infiniteRepeatable(
            animation  = tween(2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )

    val backgroundBrush = Brush.linearGradient(
        colors = listOf(GradientStart, GradientEnd),
        start  = Offset(0f, 0f),
        end    = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
    )
    val shimmerBrush = Brush.linearGradient(
        colors   = listOf(Color.Transparent, PhiShimmer.copy(alpha = 0.18f), Color.Transparent),
        start    = Offset(shimmerOffset, 0f),
        end      = Offset(shimmerOffset + cardSize.width.toFloat(), cardSize.height.toFloat()),
        tileMode = TileMode.Clamp
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(brush ?: backgroundBrush)
            .onGloballyPositioned { cardSize = it.size }
    ) {
        Box(modifier = Modifier.matchParentSize().background(shimmerBrush))

        Column(modifier = Modifier.padding(24.dp)) {

            // ── Period selector tabs ─────────────────────────────────────────
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SummaryPeriod.entries.forEach { period ->
                    val selected = period == activePeriod
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) Color.Black.copy(0.25f) else Color.Transparent)
                            .clickable { activePeriod = period }
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text  = period.tab,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) Color.White else Color.White.copy(0.5f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // ── Animated counter ─────────────────────────────────────────────
            Text(
                text  = formatCurrency(if (animatedExpense.isRunning) animatedExpense.value.toDouble() else expense, currency),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize   = 40.sp
                ),
                color = Color.White
            )

            Spacer(Modifier.height(4.dp))

            // ── Spending cap bar — animated appearance and progress ──────────
            AnimatedVisibility(
                visible = cap > 0.0,
                enter   = expandVertically(
                              animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                          ) + fadeIn(tween(300)),
                exit    = shrinkVertically(tween(250)) + fadeOut(tween(200))
            ) {
                Column {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "${(springBarProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White
                        )
                        Text(
                            formatCurrency(cap, currency),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { springBarProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(CircleShape)
                            .background(Color.Black)
                            .padding(1.dp),
                        color = Color.White,
                        trackColor = Color.Black,
                        drawStopIndicator = {},
                        strokeCap = StrokeCap.Round
                    )
                }
            }
        }
    }
}
