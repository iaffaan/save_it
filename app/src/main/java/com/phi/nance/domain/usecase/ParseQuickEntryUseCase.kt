package com.phi.nance.domain.usecase

import com.phi.nance.domain.model.Category
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import java.math.BigDecimal

/** Tokens may appear in any order. The first number is the amount, later numbers belong to the title. */
class ParseQuickEntryUseCase {
    sealed interface ParseResult {
        data class Valid(val transaction: Transaction) : ParseResult
        data class Invalid(val message: String) : ParseResult
    }

    private val number = Regex("""-?[0-9]+(?:[.][0-9]{1,2})?""")
    private val numericToken = Regex("""[+.,0-9-]+""")
    private val whitespace = Regex("""[\s\p{Z}]+""")
    private val maxAmount = BigDecimal("999999999.99")

    operator fun invoke(input: String): ParseResult {
        if (input.isBlank()) return ParseResult.Invalid("Enter an amount and title")
        var amount: BigDecimal? = null
        var category = Category.OTHER
        var income = false
        val title = mutableListOf<String>()

        for (token in input.trim().split(whitespace)) {
            when {
                token.equals("#income", ignoreCase = true) -> income = true
                token.startsWith('#') -> {
                    val slug = token.drop(1)
                    category = Category.entries.firstOrNull { it.name.equals(slug, ignoreCase = true) }
                        ?: return ParseResult.Invalid("Unknown category. Try #food or #shopping")
                }
                amount == null && number.matches(token) -> {
                    if (token.length > 32) return ParseResult.Invalid("Amount is too large")
                    val value = BigDecimal(token)
                    if (value.signum() == 0) return ParseResult.Invalid("Amount must be greater than zero")
                    if (value.abs() > maxAmount) return ParseResult.Invalid("Maximum amount is $maxAmount")
                    income = income || value.signum() < 0
                    amount = value.abs()
                }
                numericToken.matches(token) && token.any { it.isDigit() } && !number.matches(token) ->
                    return ParseResult.Invalid("Use an amount like 120 or 250.50")
                else -> title += token
            }
        }

        val value = amount ?: return ParseResult.Invalid("Add an amount, e.g. 120 coffee #food")
        if (title.isEmpty()) return ParseResult.Invalid("Add a transaction title")
        return ParseResult.Valid(
            Transaction(
                amount = value.toDouble(),
                title = title.joinToString(" "),
                category = category.name.lowercase(),
                type = if (income) TransactionType.INCOME else TransactionType.EXPENSE
            )
        )
    }
}
