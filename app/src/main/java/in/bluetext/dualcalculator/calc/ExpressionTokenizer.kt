package `in`.bluetext.dualcalculator.calc

import java.math.BigDecimal

internal sealed class ExprToken {
    data class Number(val value: BigDecimal) : ExprToken()
    data class Ident(val name: String) : ExprToken()
    data class Op(val ch: Char) : ExprToken()
    data object LParen : ExprToken()
    data object RParen : ExprToken()
    data object Percent : ExprToken()
    data object Factorial : ExprToken()
}

internal val EXPR_FUNCTIONS = setOf("sqrt", "sin", "cos", "tan", "log", "ln")

internal fun normalizeExpression(raw: String): String = raw.trim()
    .replace('×', '*')
    .replace('÷', '/')
    .replace('−', '-')
    .replace("π", "pi")
    .replace("√", "sqrt")
    .replace(",", "")

internal fun tokenizeExpression(input: String): List<ExprToken> {
    val tokens = mutableListOf<ExprToken>()
    var i = 0
    while (i < input.length) {
        val ch = input[i]
        when {
            ch.isWhitespace() -> i++
            ch.isDigit() || ch == '.' -> {
                val start = i
                var dots = 0
                while (i < input.length && (input[i].isDigit() || input[i] == '.')) {
                    if (input[i] == '.' && ++dots > 1) throw IllegalArgumentException("Invalid number")
                    i++
                }
                val numStr = input.substring(start, i)
                if (numStr == ".") throw IllegalArgumentException("Invalid number")
                val normalizedNum = if (numStr.startsWith(".")) "0$numStr" else numStr
                maybeInsertImplicitMultiply(tokens, isLParen = false)
                tokens.add(ExprToken.Number(BigDecimal(normalizedNum)))
            }
            ch.isLetter() || ch == '_' -> {
                val start = i
                while (i < input.length && (input[i].isLetterOrDigit() || input[i] == '_')) i++
                maybeInsertImplicitMultiply(tokens, isLParen = false)
                tokens.add(ExprToken.Ident(input.substring(start, i)))
            }
            ch == '(' -> { maybeInsertImplicitMultiply(tokens, isLParen = true); tokens.add(ExprToken.LParen); i++ }
            ch == ')' -> { tokens.add(ExprToken.RParen); i++ }
            ch == '%' -> { tokens.add(ExprToken.Percent); i++ }
            ch == '!' -> { tokens.add(ExprToken.Factorial); i++ }
            ch == '+' || ch == '-' || ch == '*' || ch == '/' || ch == '^' -> { tokens.add(ExprToken.Op(ch)); i++ }
            else -> throw IllegalArgumentException("Unsupported character: $ch")
        }
    }
    return tokens
}

private fun maybeInsertImplicitMultiply(tokens: MutableList<ExprToken>, isLParen: Boolean) {
    val prev = tokens.lastOrNull() ?: return
    if (isLParen && prev is ExprToken.Ident && prev.name.lowercase() in EXPR_FUNCTIONS) return
    if (prev is ExprToken.Number || prev is ExprToken.Ident || prev is ExprToken.RParen || prev is ExprToken.Percent || prev is ExprToken.Factorial) {
        tokens.add(ExprToken.Op('*'))
    }
}
