package payin.commons.money

import java.util.Currency

/**
 * Valor em unidades mínimas da moeda (centavos, no real), como manda a ADR-0021. Não há conversão de ponto
 * flutuante: quem recebe `10.50` decide a conversão antes de chegar aqui.
 *
 * Toda operação falha em estouro ([ArithmeticException]) e em moedas diferentes ([IllegalArgumentException]).
 */
data class Money(
    val minorUnits: Long,
    val currency: Currency,
) : Comparable<Money> {
    operator fun plus(other: Money) = copy(minorUnits = Math.addExact(minorUnits, sameCurrency(other).minorUnits))

    operator fun minus(other: Money) = copy(minorUnits = Math.subtractExact(minorUnits, sameCurrency(other).minorUnits))

    operator fun times(factor: Long) = copy(minorUnits = Math.multiplyExact(minorUnits, factor))

    override fun compareTo(other: Money) = minorUnits.compareTo(sameCurrency(other).minorUnits)

    /** Divide em [parts] parcelas cuja soma é exatamente este valor; a sobra vai para as primeiras. */
    fun split(parts: Int): List<Money> {
        require(parts > 0) { "número de parcelas deve ser positivo" }
        val share = Math.floorDiv(minorUnits, parts.toLong())
        val rest = Math.floorMod(minorUnits, parts.toLong())
        return List(parts) { copy(minorUnits = if (it < rest) share + 1 else share) }
    }

    override fun toString() = "$minorUnits ${currency.currencyCode}"

    private fun sameCurrency(other: Money): Money {
        require(currency == other.currency) { "moedas diferentes: $currency e ${other.currency}" }
        return other
    }

    companion object {
        fun of(
            minorUnits: Long,
            currencyCode: String,
        ) = Money(minorUnits, Currency.getInstance(currencyCode))
    }
}
