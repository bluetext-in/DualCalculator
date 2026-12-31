package `in`.bluetext.dualcalculator.calc

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Evaluates arithmetic expressions with exact decimal arithmetic, variables,
 * parentheses, implicit multiplication, and shopkeeper-friendly percentage rules:
 * - `A + B%` -> `A + (A * B / 100)`
 * - `A - B%` -> `A - (A * B / 100)`
 * - `B%` (standalone or with `*`/`/`) -> `B / 100`
 */
object ExpressionEvaluator {

    private val MATH_CONTEXT = MathContext(16, RoundingMode.HALF_UP)
    private val HUNDRED = BigDecimal("100")

    sealed class EvalResult {
        data class Success(val value: BigDecimal, val formatted: String) : EvalResult()
        data class Error(val message: String) : EvalResult()
    }

    fun evaluate(rawExpression: String, variables: Map<String, BigDecimal>): EvalResult {
        val expr = normalizeExpression(rawExpression)
        if (expr.isEmpty()) return EvalResult.Error("")
        val tokens = try { tokenizeExpression(expr) } catch (e: IllegalArgumentException) { return EvalResult.Error(e.message ?: "Invalid expression") }
        if (tokens.isEmpty()) return EvalResult.Error("")

        val parser = Parser(tokens, variables)
        return try {
            val value = parser.parseExpression()
            if (!parser.isAtEnd()) return EvalResult.Error("Unexpected token")
            EvalResult.Success(value, formatDecimal(value))
        } catch (_: ArithmeticException) {
            EvalResult.Error("Cannot divide by zero")
        } catch (e: IllegalArgumentException) {
            EvalResult.Error(e.message ?: "Invalid expression")
        }
    }

    fun formatDecimal(value: BigDecimal): String {
        if (value.compareTo(BigDecimal.ZERO) == 0) return "0"
        val rounded = value.setScale(10, RoundingMode.HALF_UP).stripTrailingZeros()
        return if (rounded.compareTo(BigDecimal.ZERO) == 0) "0" else rounded.toPlainString()
    }

    private class Parser(private val tokens: List<ExprToken>, private val variables: Map<String, BigDecimal>) {
        private var pos = 0
        fun isAtEnd(): Boolean = pos >= tokens.size
        private fun peek(): ExprToken? = tokens.getOrNull(pos)
        private fun consume(): ExprToken = tokens[pos++]

        fun parseExpression(): BigDecimal {
            var left = parseTermWithPercentFlag().first
            while (true) {
                val op = (peek() as? ExprToken.Op)?.ch
                if (op == '+' || op == '-') {
                    consume()
                    val (right, isPercent) = parseTermWithPercentFlag()
                    val delta = if (isPercent) left.multiply(right, MATH_CONTEXT) else right
                    left = if (op == '+') left.add(delta, MATH_CONTEXT) else left.subtract(delta, MATH_CONTEXT)
                } else break
            }
            return left
        }

        private fun parseTermWithPercentFlag(): Pair<BigDecimal, Boolean> {
            val first = parsePowerWithPercentFlag()
            var result = first.first
            var singlePercent = first.second
            while (true) {
                val op = (peek() as? ExprToken.Op)?.ch
                if (op == '*' || op == '/') {
                    singlePercent = false; consume()
                    val right = parsePowerWithPercentFlag().first
                    result = if (op == '*') result.multiply(right, MATH_CONTEXT) else {
                        if (right.compareTo(BigDecimal.ZERO) == 0) throw ArithmeticException("Division by zero")
                        result.divide(right, MATH_CONTEXT)
                    }
                } else break
            }
            return result to singlePercent
        }

        private fun parsePowerWithPercentFlag(): Pair<BigDecimal, Boolean> {
            val base = parseFactorWithPercentFlag()
            if ((peek() as? ExprToken.Op)?.ch == '^') {
                consume()
                val exp = parsePowerWithPercentFlag().first
                val powVal = base.first.toDouble().pow(exp.toDouble())
                if (powVal.isNaN() || powVal.isInfinite()) throw IllegalArgumentException("Math error")
                return BigDecimal.valueOf(powVal) to false
            }
            return base
        }

        private fun parseFactorWithPercentFlag(): Pair<BigDecimal, Boolean> {
            val tok = peek() ?: throw IllegalArgumentException("Incomplete expression")
            var value = when (tok) {
                is ExprToken.Op if (tok.ch == '+' || tok.ch == '-') -> {
                    consume(); val inner = parseFactorWithPercentFlag()
                    return (if (tok.ch == '-') inner.first.negate() else inner.first) to inner.second
                }
                is ExprToken.Number -> { consume(); tok.value }
                is ExprToken.Ident -> parseIdentValue(tok)
                is ExprToken.LParen -> {
                    consume(); val inner = parseExpression()
                    if (peek() != ExprToken.RParen) throw IllegalArgumentException("Missing ')'")
                    consume(); inner
                }
                else -> throw IllegalArgumentException("Invalid syntax")
            }
            var isPercent = false
            while (true) {
                when (peek()) {
                    ExprToken.Percent -> { consume(); value = value.divide(HUNDRED, MATH_CONTEXT); isPercent = true }
                    ExprToken.Factorial -> { consume(); value = computeFactorial(value); isPercent = false }
                    else -> break
                }
            }
            return value to isPercent
        }

        private fun parseIdentValue(tok: ExprToken.Ident): BigDecimal {
            consume()
            if (tok.name.lowercase() in EXPR_FUNCTIONS && peek() == ExprToken.LParen) {
                consume(); val arg = parseExpression().toDouble()
                if (peek() != ExprToken.RParen) throw IllegalArgumentException("Missing ')'")
                consume()
                val computed = when (tok.name.lowercase()) {
                    "sqrt" -> { if (arg < 0) throw IllegalArgumentException("Invalid sqrt input"); sqrt(arg) }
                    "sin" -> sin(Math.toRadians(arg))
                    "cos" -> cos(Math.toRadians(arg))
                    "tan" -> tan(Math.toRadians(arg))
                    "log" -> { if (arg <= 0) throw IllegalArgumentException("Invalid log input"); log10(arg) }
                    "ln" -> { if (arg <= 0) throw IllegalArgumentException("Invalid ln input"); ln(arg) }
                    else -> throw IllegalArgumentException("Unknown function")
                }
                if (computed.isNaN() || computed.isInfinite()) throw IllegalArgumentException("Math error")
                return BigDecimal.valueOf(computed)
            }
            return lookupVariable(tok.name)
        }

        private fun computeFactorial(num: BigDecimal): BigDecimal {
            val stripped = num.stripTrailingZeros()
            if (stripped.scale() > 0 || stripped.signum() < 0) throw IllegalArgumentException("Invalid factorial")
            val n = try { stripped.intValueExact() } catch (_: ArithmeticException) { throw IllegalArgumentException("Number too large") }
            if (n > 170) throw IllegalArgumentException("Number too large")
            var acc = BigDecimal.ONE
            for (k in 2..n) acc = acc.multiply(BigDecimal.valueOf(k.toLong()), MATH_CONTEXT)
            return acc
        }

        private fun lookupVariable(name: String): BigDecimal {
            variables[name]?.let { return it }
            variables.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.let { return it.value }
            if (name.equals("pi", ignoreCase = true)) return BigDecimal.valueOf(Math.PI)
            if (name.equals("e", ignoreCase = true)) return BigDecimal.valueOf(Math.E)
            throw IllegalArgumentException("Variable '$name' is not set")
        }
    }
}
