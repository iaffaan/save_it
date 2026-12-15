package com.phi.nance.ui.components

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.phi.nance.domain.model.Category
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.ui.theme.CardBlack
import com.phi.nance.ui.theme.IncomeGreenDark
import com.phi.nance.ui.theme.PhiBlue
import com.phi.nance.ui.theme.PhiBlueDeep
import com.phi.nance.ui.theme.PhiBlueLight

@Composable
fun TransactionItem(
    transaction: Transaction,
    currency: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    val category     = Category.fromSlug(transaction.category)
    val isExpense    = transaction.type == TransactionType.EXPENSE
    val amountColor  = if (isExpense) MaterialTheme.colorScheme.error else IncomeGreenDark
    val amountPrefix = if (isExpense) "−" else "+"
    val timeStr      = formatDate(transaction.timestamp, "h:mm a")

    Row(
        modifier          = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardBlack)
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter           = painterResource(category.iconRes),
            contentDescription = category.label,
            tint              = PhiBlue,
            modifier          = Modifier.size(20.dp)
        )

        Spacer(Modifier.width(16.dp))

        // Title + subtitle
        Column(
            modifier            = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text       = transaction.title,
                style      = MaterialTheme.typography.bodyLarge,
                maxLines   = 1,
                overflow   = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text  = "${category.label} · $timeStr",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.width(12.dp))

        // Amount — right-aligned
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier
                .background(amountColor.copy(0.1f), CircleShape)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text       = amountPrefix + formatCurrency(transaction.amount, currency),
                style      = MaterialTheme.typography.bodySmall,
                color      = amountColor
            )
        }
    }
}
