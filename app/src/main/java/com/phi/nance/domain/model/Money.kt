package com.phi.nance.domain.model

import java.math.BigDecimal
import java.math.RoundingMode

// Keep the existing Double storage boundary. Round legacy values once per transaction.
fun Double.minorUnits(): BigDecimal =
    BigDecimal.valueOf(this).movePointRight(2).setScale(0, RoundingMode.HALF_UP)

fun <T> Iterable<T>.sumMoney(amount: (T) -> Double): Double =
    sumOf { amount(it).takeIf(Double::isFinite)?.minorUnits() ?: BigDecimal.ZERO }.movePointLeft(2).toDouble()
