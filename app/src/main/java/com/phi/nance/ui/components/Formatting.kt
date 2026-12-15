package com.phi.nance.ui.components

import com.phi.nance.domain.model.minorUnits
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatAmount(amount: Double, locale: Locale = Locale.getDefault()): String {
    if (!amount.isFinite()) return "—"
    val rounded = amount.minorUnits().movePointLeft(2)
    return NumberFormat.getNumberInstance(locale).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = if (rounded.stripTrailingZeros().scale() > 0) 2 else 0
    }.format(rounded)
}

fun formatCurrency(amount: Double, currency: String): String = "$currency ${formatAmount(amount)}"

fun formatDate(timestamp: Long, pattern: String, locale: Locale = Locale.getDefault()): String =
    SimpleDateFormat(pattern, locale).format(Date(timestamp))
