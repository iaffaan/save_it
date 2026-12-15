package com.phi.nance

import com.phi.nance.domain.model.TransactionType
import com.phi.nance.domain.model.sumMoney
import com.phi.nance.domain.usecase.ParseQuickEntryUseCase
import com.phi.nance.domain.usecase.ParseQuickEntryUseCase.ParseResult
import com.phi.nance.ui.components.formatAmount
import com.phi.nance.ui.components.formatDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickEntryTest {
    private val parse = ParseQuickEntryUseCase()
    private fun valid(text: String) = (parse(text) as ParseResult.Valid).transaction
    private fun invalid(text: String) = assertTrue(parse(text) is ParseResult.Invalid)

    @Test fun expense() = assertEquals(TransactionType.EXPENSE, valid("120 Coffee #food").type)
    @Test fun decimal() = assertEquals(250.50, valid("250.50 Groceries #shopping").amount, 0.0)
    @Test fun income() = assertEquals(TransactionType.INCOME, valid("-5000 Salary").type)
    @Test fun magnitude() = assertEquals(0.01, valid("Refund -0.01").amount, 0.0)
    @Test fun incomeTag() = assertEquals(TransactionType.INCOME, valid("Salary 5000 #INCOME").type)
    @Test fun flexibleOrder() = assertEquals("food", valid("#FoOd Lunch 150").category)
    @Test fun noTag() = assertEquals("other", valid("120 Bus").category)
    @Test fun lastCategory() = assertEquals("health", valid("120 Tea #food #health").category)
    @Test fun spaces() = assertEquals("Late lunch", valid("  150   Late\t lunch #food  ").title)
    @Test fun numericTitlePart() = assertEquals("Bus 42", valid("15 Bus 42").title)
    @Test fun blank() = invalid("   ")
    @Test fun zero() = invalid("0 Coffee")
    @Test fun negativeZero() = invalid("-0.00 Salary")
    @Test fun missingTitle() = invalid("120 #food")
    @Test fun missingAmount() = invalid("Coffee")
    @Test fun malformed() = invalid("12.5.6 Food")
    @Test fun extraPlaces() = invalid("1.234 Rice")
    @Test fun invalidCategory() = invalid("50 Lunch #fooood")
    @Test fun emptyCategory() = invalid("50 Lunch #")
    @Test fun excessive() = invalid("1000000000 Rent")
    @Test fun hugeNumber() = invalid("9".repeat(1000) + " Lunch")
    @Test fun upperLimit() = assertEquals(999999999.99, valid("999999999.99 House").amount, 0.0)
    @Test fun sumInPaise() = assertEquals(0.3, listOf(0.1, 0.2).sumMoney { it }, 0.0)
    @Test fun nonFiniteLegacyValue() =
        assertEquals(1.0, listOf(1.0, Double.NaN).sumMoney { it }, 0.0)
    @Test fun legacyRounding() = assertEquals("1.01", formatAmount(1.005, Locale.US))
    @Test fun amountDisplay() = assertEquals("1,250.50", formatAmount(1250.5, Locale.US))
    @Test fun dateDisplay() = assertEquals("2021", formatDate(1625097600000L, "yyyy", Locale.US))
}
