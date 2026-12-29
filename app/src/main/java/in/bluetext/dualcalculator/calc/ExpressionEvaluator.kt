package `in`.bluetext.dualcalculator.calc

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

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

    private sealed class Token {
        data class Number(val value: BigDecimal) : Token()
        data class Ident(val name: String) : Token()
        data class Op(val ch: Char) : Token()
        data object LParen : Token()
        data object RParen : Token()
        data object Percent : Token()
        data object Factorial : Token()
    }

    fun evaluate(rawExpression: String, variables: Map<String, BigDecimal>): EvalResult {
        val expr = normalize(rawExpression)
        if (expr.isEmpty()) return EvalResult.Error("")

        val tokens = try {
            tokenize(expr)
        } catch (e: IllegalArgumentException) {
            return EvalResult.Error(e.message ?: "Invalid expression")
        }
        if (tokens.isEmpty()) return EvalResult.Error("")

        val parser = Parser(tokens, variables)
        return try {
            val value = parser.parseExpression()
            if (!parser.isAtEnd()) {
                return EvalResult.Error("Unexpected token")
            }
            EvalResult.Success(value, formatDecimal(value))
        } catch (e: ArithmeticException) {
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

    private val FUNCTIONS = setOf("sqrt", "sin", "cos", "tan", "log", "ln")

    private fun normalize(raw: String): String {
        return raw.trim()
            .replace('×', '*')
            .replace('÷', '/')
            .replace('−', '-')
            .replace("π", "pi")
            .replace("√", "sqrt")
            .replace(",", "")
    }

    private fun tokenize(input: String): List<Token> {
        val tokens = mutableListOf<Token>()
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            when {
                ch.isWhitespace() -> i++
                ch.isDigit() || ch == '.' -> {
                    val start = i
                    var dots = 0
                    while (i < input.length && (input[i].isDigit() || input[i] == '.')) {
                        if (input[i] == '.') {
                            dots++
                            if (dots > 1) throw IllegalArgumentException("Invalid number")
                        }
                        i++
                    }
                    val numStr = input.substring(start, i)
                    if (numStr == ".") throw IllegalArgumentException("Invalid number")
                    val normalizedNum = if (numStr.startsWith(".")) "0$numStr" else numStr
                    maybeInsertImplicitMultiply(tokens, isLParen = false)
                    tokens.add(Token.Number(BigDecimal(normalizedNum)))
                }
                ch.isLetter() || ch == '_' -> {
                    val start = i
                    while (i < input.length && (input[i].isLetterOrDigit() || input[i] == '_')) {
                        i++
                    }
                    maybeInsertImplicitMultiply(tokens, isLParen = false)
                    tokens.add(Token.Ident(input.substring(start, i)))
                }
                ch == '(' -> {
                    maybeInsertImplicitMultiply(tokens, isLParen = true)
                    tokens.add(Token.LParen)
                    i++
                }
                ch == ')' -> {
                    tokens.add(Token.RParen)
                    i++
                }
                ch == '%' -> {
                    tokens.add(Token.Percent)
                    i++
                }
                ch == '!' -> {
                    tokens.add(Token.Factorial)
                    i++
                }
                ch == '+' || ch == '-' || ch == '*' || ch == '/' || ch == '^' -> {
                    tokens.add(Token.Op(ch))
                    i++
                }
                else -> throw IllegalArgumentException("Unsupported character: $ch")
            }
        }
        return tokens
    }

    private fun maybeInsertImplicitMultiply(tokens: MutableList<Token>, isLParen: Boolean) {
        val prev = tokens.lastOrNull() ?: return
        if (isLParen && prev is Token.Ident && prev.name.lowercase() in FUNCTIONS) {
            return
        }
        if (prev is Token.Number || prev is Token.Ident || prev is Token.RParen || prev is Token.Percent || prev is Token.Factorial) {
            tokens.add(Token.Op('*'))
        }
    }

    private class Parser(
        private val tokens: List<Token>,
        private val variables: Map<String, BigDecimal>
    ) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= tokens.size

        private fun peek(): Token? = tokens.getOrNull(pos)

        private fun consume(): Token = tokens[pos++]

        fun parseExpression(): BigDecimal {
            var left = parseTerm()
            while (true) {
                val op = (peek() as? Token.Op)?.ch
                if (op == '+' || op == '-') {
                    consume()
                    val (right, isPercent) = parseTermWithPercentFlag()
                    val delta = if (isPercent) {
                        left.multiply(right, MATH_CONTEXT)
                    } else {
                        right
                    }
                    left = if (op == '+') {
                        left.add(delta, MATH_CONTEXT)
                    } else {
                        left.subtract(delta, MATH_CONTEXT)
                    }
                } else {
                    break
                }
            }
            return left
        }

        private fun parseTerm(): BigDecimal = parseTermWithPercentFlag().first

        /**
         * Returns the evaluated term and whether it was a single postfix-percent factor
         * (so `A + B%` applies `B%` of `A`, whereas `A + B% * 2` uses `B/100 * 2`).
         */
        private fun parseTermWithPercentFlag(): Pair<BigDecimal, Boolean> {
            val first = parsePowerWithPercentFlag()
            var result = first.first
            var singlePercent = first.second

            while (true) {
                val op = (peek() as? Token.Op)?.ch
                if (op == '*' || op == '/') {
                    singlePercent = false
                    consume()
                    val right = parsePowerWithPercentFlag().first
                    result = if (op == '*') {
                        result.multiply(right, MATH_CONTEXT)
                    } else {
                        if (right.compareTo(BigDecimal.ZERO) == 0) {
                            throw ArithmeticException("Division by zero")
                        }
                        result.divide(right, MATH_CONTEXT)
                    }
                } else {
                    break
                }
            }
            return result to singlePercent
        }

        private fun parsePowerWithPercentFlag(): Pair<BigDecimal, Boolean> {
            val base = parseFactorWithPercentFlag()
            val op = (peek() as? Token.Op)?.ch
            if (op == '^') {
                consume()
                val exp = parsePowerWithPercentFlag().first
                val powVal = Math.pow(base.first.toDouble(), exp.toDouble())
                if (powVal.isNaN() || powVal.isInfinite()) {
                    throw IllegalArgumentException("Math error")
                }
                return BigDecimal.valueOf(powVal) to false
            }
            return base
        }

        private fun parseFactorWithPercentFlag(): Pair<BigDecimal, Boolean> {
            val tok = peek() ?: throw IllegalArgumentException("Incomplete expression")
            var value = when (tok) {
                is Token.Op if (tok.ch == '+' || tok.ch == '-') -> {
                    consume()
                    val inner = parseFactorWithPercentFlag()
                    val signed = if (tok.ch == '-') inner.first.negate() else inner.first
                    return signed to inner.second
                }
                is Token.Number -> {
                    consume()
                    tok.value
                }
                is Token.Ident -> {
                    consume()
                    if (tok.name.lowercase() in FUNCTIONS && peek() == Token.LParen) {
                        consume()
                        val arg = parseExpression().toDouble()
                        if (peek() != Token.RParen) throw IllegalArgumentException("Missing ')'")
                        consume()
                        val computed = when (tok.name.lowercase()) {
                            "sqrt" -> {
                                if (arg < 0) throw IllegalArgumentException("Invalid sqrt input")
                                kotlin.math.sqrt(arg)
                            }
                            "sin" -> kotlin.math.sin(Math.toRadians(arg))
                            "cos" -> kotlin.math.cos(Math.toRadians(arg))
                            "tan" -> kotlin.math.tan(Math.toRadians(arg))
                            "log" -> {
                                if (arg <= 0) throw IllegalArgumentException("Invalid log input")
                                kotlin.math.log10(arg)
                            }
                            "ln" -> {
                                if (arg <= 0) throw IllegalArgumentException("Invalid ln input")
                                kotlin.math.ln(arg)
                            }
                            else -> throw IllegalArgumentException("Unknown function")
                        }
                        if (computed.isNaN() || computed.isInfinite()) throw IllegalArgumentException("Math error")
                        BigDecimal.valueOf(computed)
                    } else {
                        lookupVariable(tok.name)
                    }
                }
                is Token.LParen -> {
                    consume()
                    val inner = parseExpression()
                    if (peek() != Token.RParen) {
                        throw IllegalArgumentException("Missing ')'")
                    }
                    consume()
                    inner
                }
                else -> throw IllegalArgumentException("Invalid syntax")
            }

            var isPercent = false
            while (true) {
                when (peek()) {
                    Token.Percent -> {
                        consume()
                        value = value.divide(HUNDRED, MATH_CONTEXT)
                        isPercent = true
                    }
                    Token.Factorial -> {
                        consume()
                        value = computeFactorial(value)
                        isPercent = false
                    }
                    else -> break
                }
            }
            return value to isPercent
        }

        private fun computeFactorial(num: BigDecimal): BigDecimal {
            val stripped = num.stripTrailingZeros()
            if (stripped.scale() > 0 || stripped.signum() < 0) {
                throw IllegalArgumentException("Invalid factorial")
            }
            val n = try {
                stripped.intValueExact()
            } catch (_: ArithmeticException) {
                throw IllegalArgumentException("Number too large")
            }
            if (n > 170) throw IllegalArgumentException("Number too large")
            var acc = BigDecimal.ONE
            for (k in 2..n) {
                acc = acc.multiply(BigDecimal.valueOf(k.toLong()), MATH_CONTEXT)
            }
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
