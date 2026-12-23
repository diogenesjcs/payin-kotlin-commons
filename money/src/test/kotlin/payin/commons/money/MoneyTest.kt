package payin.commons.money

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.long
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test

class MoneyTest {
    private val amounts = Arb.long(-1_000_000_000_000L..1_000_000_000_000L)

    private fun brl(units: Long) = Money.of(units, "BRL")

    @Test
    fun `soma e subtração se desfazem`() =
        runBlocking<Unit> {
            checkAll(amounts, amounts) { a, b -> (brl(a) + brl(b)) - brl(b) shouldBe brl(a) }
        }

    @Test
    fun `parcelas somam o valor original e diferem no máximo uma unidade`() =
        runBlocking<Unit> {
            checkAll(amounts, Arb.int(1..48)) { total, parts ->
                val split = brl(total).split(parts)
                split.reduce(Money::plus) shouldBe brl(total)
                (split.maxOf { it.minorUnits } - split.minOf { it.minorUnits }).toInt() shouldBeLessThanOrEqual 1
            }
        }

    @Test
    fun `moedas diferentes não se misturam`() {
        shouldThrow<IllegalArgumentException> { brl(1) + Money.of(1, "USD") }
        shouldThrow<IllegalArgumentException> { brl(1) - Money.of(1, "USD") }
        shouldThrow<IllegalArgumentException> { brl(1) > Money.of(1, "USD") }
    }

    @Test
    fun `estouro falha em vez de dar a volta`() {
        shouldThrow<ArithmeticException> { brl(Long.MAX_VALUE) + brl(1) }
        shouldThrow<ArithmeticException> { brl(Long.MIN_VALUE) - brl(1) }
        shouldThrow<ArithmeticException> { brl(Long.MAX_VALUE) * 2 }
    }

    @Test
    fun `compara e recusa parcelas inválidas`() {
        brl(2) shouldBeGreaterThan brl(1)
        shouldThrow<IllegalArgumentException> { brl(10).split(0) }
    }
}
