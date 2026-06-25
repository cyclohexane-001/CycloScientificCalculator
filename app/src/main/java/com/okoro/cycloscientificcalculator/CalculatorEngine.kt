package com.okoro.cycloscientificcalculator

import java.util.Stack
import kotlin.math.*

object CalculatorEngine {

    enum class Mode { COMP, EQN, CMPLX, BASE_N }
    enum class Base { DEC, BIN, HEX, OCT }

    var currentMode: Mode = Mode.COMP
    var currentBase: Base = Base.DEC
    var isDegreeMode: Boolean = true

    var varX: Double = 0.0
    var varY: Double = 0.0

    // ==========================================
    // 1. CORE EVALUATION ENGINE
    // ==========================================
    fun evaluate(expression: String): String {
        return try {
            val sanitized = sanitizeExpression(expression)
            val tokens = tokenize(sanitized)
            val rpn = shuntingYard(tokens)
            val result = evaluateRPN(rpn)
            if (result.isNaN() || result.isInfinite()) "Error" else formatResult(result)
        } catch (e: Exception) {
            "Error"
        }
    }

    private fun sanitizeExpression(expr: String): String {
        // We use placeholders for PI and E to prevent the tokenizer from breaking them
        // or misinterpreting the decimal points.
        return expr.replace("×", "*")
            .replace("÷", "/")
            .replace("π", Math.PI.toString())
            .replace("e", Math.E.toString())
            .replace("X", varX.toString())
            .replace("Y", varY.toString())
    }

    private fun tokenize(expr: String): List<String> {
        val tokens = mutableListOf<String>()
        var i = 0
        while (i < expr.length) {
            val c = expr[i]

            // 1. Numbers (Handles integers and decimals)
            if (c.isDigit() || c == '.') {
                val sb = StringBuilder()
                while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) {
                    sb.append(expr[i])
                    i++
                }
                tokens.add(sb.toString())
                continue
            }

            // 2. Word-based Functions (sin, cos, log, etc.)
            if (c.isLetter() && c != 'P' && c != 'C') {
                val sb = StringBuilder()
                while (i < expr.length && expr[i].isLetter()) {
                    sb.append(expr[i])
                    i++
                }
                tokens.add(sb.toString())
                continue
            }

            // 3. Operators (Including symbols like ! and %)
            // We explicitly check for every operator to avoid missing any
            if ("+-*/^()!%PC√".contains(c.toString())) {
                tokens.add(c.toString())
                i++
                continue
            }

            i++ // Skip spaces or unrecognized chars
        }
        return tokens
    }

    private fun shuntingYard(tokens: List<String>): List<String> {
        val output = mutableListOf<String>()
        val operators = Stack<String>()

        val precedence = mapOf(
            "+" to 1, "-" to 1,
            "*" to 2, "/" to 2, "P" to 2, "C" to 2,
            "^" to 3,
            "!" to 4, "%" to 4 // High precedence for these
        )

        val functions = setOf("sin", "cos", "tan", "asin", "acos", "atan", "ln", "log", "abs", "√")

        var expectUnary = true

        for (token in tokens) {
            when {
                token.toDoubleOrNull() != null -> {
                    output.add(token)
                    expectUnary = false
                }
                functions.contains(token) -> {
                    operators.push(token)
                    expectUnary = true
                }
                token == "(" -> {
                    operators.push(token)
                    expectUnary = true
                }
                token == ")" -> {
                    while (operators.isNotEmpty() && operators.peek() != "(") {
                        output.add(operators.pop())
                    }
                    if (operators.isNotEmpty()) operators.pop()
                    if (operators.isNotEmpty() && functions.contains(operators.peek())) {
                        output.add(operators.pop())
                    }
                    expectUnary = false
                }
                precedence.containsKey(token) -> {
                    // Unary minus handling
                    if (token == "-" && expectUnary) {
                        operators.push("unary-")
                        continue
                    }
                    while (operators.isNotEmpty() && precedence.containsKey(operators.peek()) &&
                        precedence[operators.peek()]!! >= precedence[token]!!
                    ) {
                        output.add(operators.pop())
                    }
                    operators.push(token)
                    expectUnary = true
                }
            }
        }
        while (operators.isNotEmpty()) output.add(operators.pop())
        return output
    }

    private fun evaluateRPN(rpn: List<String>): Double {
        val stack = Stack<Double>()

        for (token in rpn) {
            val num = token.toDoubleOrNull()
            if (num != null) {
                stack.push(num)
                continue
            }

            when (token) {
                "unary-" -> if (stack.isNotEmpty()) stack.push(-stack.pop())
                "!" -> if (stack.isNotEmpty()) stack.push(factorial(stack.pop()))
                "%" -> if (stack.isNotEmpty()) stack.push(stack.pop() / 100.0)

                "+", "-", "*", "/", "^", "P", "C" -> {
                    if (stack.size >= 2) {
                        val b = stack.pop()
                        val a = stack.pop()
                        when (token) {
                            "+" -> stack.push(a + b)
                            "-" -> stack.push(a - b)
                            "*" -> stack.push(a * b)
                            "/" -> stack.push(if (b == 0.0) Double.NaN else a / b)
                            "^" -> stack.push(a.pow(b))
                            "P" -> stack.push(permutation(a, b))
                            "C" -> stack.push(combination(a, b))
                        }
                    }
                }

                "√" -> if (stack.isNotEmpty()) stack.push(sqrt(stack.pop()))
                "sin" -> if (stack.isNotEmpty()) stack.push(if (isDegreeMode) sin(Math.toRadians(stack.pop())) else sin(stack.pop()))
                "cos" -> if (stack.isNotEmpty()) stack.push(if (isDegreeMode) cos(Math.toRadians(stack.pop())) else cos(stack.pop()))
                "tan" -> if (stack.isNotEmpty()) stack.push(if (isDegreeMode) tan(Math.toRadians(stack.pop())) else tan(stack.pop()))
                "asin" -> if (stack.isNotEmpty()) { val rad = asin(stack.pop()); stack.push(if (isDegreeMode) Math.toDegrees(rad) else rad) }
                "acos" -> if (stack.isNotEmpty()) { val rad = acos(stack.pop()); stack.push(if (isDegreeMode) Math.toDegrees(rad) else rad) }
                "atan" -> if (stack.isNotEmpty()) { val rad = atan(stack.pop()); stack.push(if (isDegreeMode) Math.toDegrees(rad) else rad) }
                "ln" -> if (stack.isNotEmpty()) stack.push(ln(stack.pop()))
                "log" -> if (stack.isNotEmpty()) stack.push(log10(stack.pop()))
                "abs" -> if (stack.isNotEmpty()) stack.push(abs(stack.pop()))
            }
        }
        return if (stack.size == 1) stack.pop() else Double.NaN
    }

    // ==========================================
    // 2. MATH UTILITIES
    // ==========================================
    private fun formatResult(value: Double): String {
        if (value == value.toLong().toDouble()) return value.toLong().toString()
        return String.format("%.8f", value).trimEnd('0').trimEnd('.')
    }

    private fun factorial(n: Double): Double {
        if (n < 0 || n != floor(n)) return Double.NaN
        if (n > 170) return Double.POSITIVE_INFINITY
        var result = 1.0
        for (i in 1..n.toInt()) result *= i
        return result
    }

    private fun permutation(n: Double, r: Double): Double {
        if (n < r || n < 0 || r < 0 || n != floor(n) || r != floor(r)) return 0.0
        return factorial(n) / factorial(n - r)
    }

    private fun combination(n: Double, r: Double): Double {
        if (n < r || n < 0 || r < 0 || n != floor(n) || r != floor(r)) return 0.0
        return factorial(n) / (factorial(r) * factorial(n - r))
    }

    fun evaluateComplex(expression: String): String = if (expression.contains("i")) "Complex Result" else evaluate(expression)

    fun convertBaseN(expression: String, targetBase: Base): String {
        return try {
            val num = expression.toInt(10)
            when (targetBase) {
                Base.BIN -> Integer.toBinaryString(num)
                Base.HEX -> Integer.toHexString(num).uppercase()
                Base.OCT -> Integer.toOctalString(num)
                Base.DEC -> num.toString()
            }
        } catch (e: Exception) { "Error" }
    }

    fun solveQuadratic(a: Double, b: Double, c: Double): String {
        val discriminant = b * b - 4 * a * c
        return when {
            discriminant > 0 -> "X1=${formatResult((-b + sqrt(discriminant)) / (2 * a))}, X2=${formatResult((-b - sqrt(discriminant)) / (2 * a))}"
            discriminant == 0.0 -> "X=${formatResult(-b / (2 * a))}"
            else -> "Complex Roots"
        }
    }

    fun solveSimultaneous(a1: Double, b1: Double, c1: Double, a2: Double, b2: Double, c2: Double): String {
        val det = a1 * b2 - a2 * b1
        if (det == 0.0) return "No Unique Solution"
        return "X=${formatResult((c1 * b2 - c2 * b1) / det)}, Y=${formatResult((a1 * c2 - a2 * c1) / det)}"
    }
}