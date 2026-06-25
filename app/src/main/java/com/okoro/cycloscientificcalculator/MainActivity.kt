package com.okoro.cycloscientificcalculator

import android.content.res.ColorStateList
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var tvFormulaDisplay: TextView
    private lateinit var tvMainDisplay: TextView
    private lateinit var btnShift: Button
    private lateinit var btnMode: Button
    private lateinit var btnOpenBracket: Button
    private lateinit var btnCloseBracket: Button

    private var rawExpression = ""
    private var cursorPosition = 0

    private var isShiftActive = false
    private var lastCalculation = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvFormulaDisplay = findViewById(R.id.tvFormulaDisplay)
        tvMainDisplay = findViewById(R.id.tvMainDisplay)
        btnShift = findViewById(R.id.btnShift)
        btnMode = findViewById(R.id.btnMode)
        btnOpenBracket = findViewById(R.id.btnOpenBracket)
        btnCloseBracket = findViewById(R.id.btnCloseBracket)

        btnMode.text = "MODE: COMP"
        CalculatorEngine.currentMode = CalculatorEngine.Mode.COMP
        updateDisplay()

        val buttonIds = mapOf(
            R.id.btn0 to "0", R.id.btn1 to "1", R.id.btn2 to "2", R.id.btn3 to "3",
            R.id.btn4 to "4", R.id.btn5 to "5", R.id.btn6 to "6", R.id.btn7 to "7",
            R.id.btn8 to "8", R.id.btn9 to "9", R.id.btnDot to ".",
            R.id.btnAdd to "+", R.id.btnSub to "-", R.id.btnMult to "×", R.id.btnDiv to "÷",
            R.id.btnSqrt to "√(", R.id.btnPower to "^", R.id.btnPi to "π", R.id.btnE to "e"
        )

        for ((id, value) in buttonIds) {
            findViewById<Button>(id).setOnClickListener {
                insertAtCursor(value)
            }
        }

        findViewById<Button>(R.id.btnLeft).setOnClickListener {
            if (cursorPosition > 0) {
                cursorPosition--
                updateDisplay()
            }
        }

        findViewById<Button>(R.id.btnRight).setOnClickListener {
            if (cursorPosition < rawExpression.length) {
                cursorPosition++
                updateDisplay()
            }
        }

        findViewById<Button>(R.id.btnFraction).setOnClickListener {
            insertAtCursor("/")
        }

        findViewById<Button>(R.id.btnExpX).setOnClickListener {
            insertAtCursor("×10^")
        }

        findViewById<Button>(R.id.btnVarX).setOnClickListener {
            if (isShiftActive) {
                val textValue = tvMainDisplay.text.toString().replace("|", "")
                CalculatorEngine.varX = textValue.toDoubleOrNull() ?: 0.0
                Toast.makeText(this, "Stored in X", Toast.LENGTH_SHORT).show()
                resetShiftState()
            } else {
                insertAtCursor("X")
            }
        }

        findViewById<Button>(R.id.btnVarY).setOnClickListener {
            if (isShiftActive) {
                val textValue = tvMainDisplay.text.toString().replace("|", "")
                CalculatorEngine.varY = textValue.toDoubleOrNull() ?: 0.0
                Toast.makeText(this, "Stored in Y", Toast.LENGTH_SHORT).show()
                resetShiftState()
            } else {
                insertAtCursor("Y")
            }
        }

        btnOpenBracket.setOnClickListener {
            insertAtCursor(if (CalculatorEngine.currentMode == CalculatorEngine.Mode.EQN) "," else "(")
        }

        btnCloseBracket.setOnClickListener {
            insertAtCursor(if (CalculatorEngine.currentMode == CalculatorEngine.Mode.EQN) "," else ")")
        }

        // ==========================================
        // UNIFIED TRIG & BASE_N MODIFIER HANDLERS
        // ==========================================
        findViewById<Button>(R.id.btnSin).setOnClickListener {
            when (CalculatorEngine.currentMode) {
                CalculatorEngine.Mode.COMP -> {
                    insertAtCursor(if (isShiftActive) "asin(" else "sin(")
                    resetShiftState()
                }
                CalculatorEngine.Mode.BASE_N -> handleBaseSwitch(CalculatorEngine.Base.BIN, "BIN")
                else -> { /* Safe Fallback */ }
            }
        }

        findViewById<Button>(R.id.btnCos).setOnClickListener {
            when (CalculatorEngine.currentMode) {
                CalculatorEngine.Mode.COMP -> {
                    insertAtCursor(if (isShiftActive) "acos(" else "cos(")
                    resetShiftState()
                }
                CalculatorEngine.Mode.BASE_N -> handleBaseSwitch(CalculatorEngine.Base.HEX, "HEX")
                else -> { /* Safe Fallback */ }
            }
        }

        findViewById<Button>(R.id.btnTan).setOnClickListener {
            when (CalculatorEngine.currentMode) {
                CalculatorEngine.Mode.COMP -> {
                    insertAtCursor(if (isShiftActive) "atan(" else "tan(")
                    resetShiftState()
                }
                CalculatorEngine.Mode.BASE_N -> handleBaseSwitch(CalculatorEngine.Base.OCT, "OCT")
                else -> { /* Safe Fallback */ }
            }
        }

        findViewById<Button>(R.id.btnLn).setOnClickListener {
            when (CalculatorEngine.currentMode) {
                CalculatorEngine.Mode.COMP -> {
                    insertAtCursor(if (isShiftActive) "e^(" else "ln(")
                    resetShiftState()
                }
                CalculatorEngine.Mode.BASE_N -> handleBaseSwitch(CalculatorEngine.Base.DEC, "DEC")
                else -> { /* Safe Fallback */ }
            }
        }

        // ==========================================
        // ADVANCED SCIENTIFIC ENGINE UTILITIES
        // ==========================================
        findViewById<Button>(R.id.btnLog).setOnClickListener {
            if (CalculatorEngine.currentMode == CalculatorEngine.Mode.COMP) {
                insertAtCursor("log(")
            }
        }

        findViewById<Button>(R.id.btnAbs).setOnClickListener {
            if (CalculatorEngine.currentMode == CalculatorEngine.Mode.COMP) {
                insertAtCursor("abs(")
            }
        }

        findViewById<Button>(R.id.btnPermutation).setOnClickListener {
            if (CalculatorEngine.currentMode == CalculatorEngine.Mode.COMP) {
                insertAtCursor("P")
            }
        }

        findViewById<Button>(R.id.btnCombination).setOnClickListener {
            if (CalculatorEngine.currentMode == CalculatorEngine.Mode.COMP) {
                insertAtCursor("C")
            }
        }

        findViewById<Button>(R.id.btnFactorial).setOnClickListener {
            if (CalculatorEngine.currentMode == CalculatorEngine.Mode.COMP) {
                insertAtCursor("!")
            }
        }

        findViewById<Button>(R.id.btnPercentage).setOnClickListener {
            if (CalculatorEngine.currentMode == CalculatorEngine.Mode.COMP) {
                insertAtCursor("%")
            }
        }

        findViewById<Button>(R.id.btnHistory).setOnClickListener {
            if (CalculatorEngine.currentMode == CalculatorEngine.Mode.COMP && lastCalculation.isNotEmpty()) {
                rawExpression = lastCalculation
                cursorPosition = rawExpression.length
                updateDisplay()
            }
        }

        findViewById<Button>(R.id.btnDel).setOnClickListener {
            if (cursorPosition > 0) {
                val leftPart = rawExpression.substring(0, cursorPosition)
                val rightPart = rawExpression.substring(cursorPosition)

                var dropCount = 1
                when {
                    leftPart.endsWith("asin(") || leftPart.endsWith("acos(") || leftPart.endsWith("atan(") -> dropCount = 5
                    leftPart.endsWith("sin(") || leftPart.endsWith("cos(") || leftPart.endsWith("tan(") -> dropCount = 4
                    leftPart.endsWith("ln(") || leftPart.endsWith("√(") || leftPart.endsWith("e^(") || leftPart.endsWith("log(") || leftPart.endsWith("abs(") -> dropCount = 4
                    leftPart.endsWith("10^") -> dropCount = 4
                }

                rawExpression = leftPart.dropLast(dropCount) + rightPart
                cursorPosition -= dropCount
                updateDisplay()
            }
        }

        findViewById<Button>(R.id.btnAC).setOnClickListener {
            rawExpression = ""
            cursorPosition = 0
            tvMainDisplay.text = "0"
            tvFormulaDisplay.text = ""
        }

        findViewById<Button>(R.id.btnEqual).setOnClickListener {
            if (rawExpression.isEmpty()) return@setOnClickListener

            tvFormulaDisplay.text = "$rawExpression ="

            when (CalculatorEngine.currentMode) {
                CalculatorEngine.Mode.COMP -> {
                    val result = CalculatorEngine.evaluate(rawExpression)
                    lastCalculation = rawExpression
                    tvMainDisplay.text = result
                    rawExpression = if (result.contains("Error")) "" else result
                    cursorPosition = rawExpression.length
                }
                CalculatorEngine.Mode.CMPLX -> {
                    val result = CalculatorEngine.evaluateComplex(rawExpression)
                    tvMainDisplay.text = result
                    rawExpression = ""
                    cursorPosition = 0
                }
                CalculatorEngine.Mode.EQN -> {
                    executeEquationParsing(rawExpression)
                }
                CalculatorEngine.Mode.BASE_N -> {
                    Toast.makeText(this, "Use designated base switch keys!", Toast.LENGTH_SHORT).show()
                }
            }
        }

        setupModifiers()
    }

    private fun insertAtCursor(value: String) {
        val leftPart = rawExpression.substring(0, cursorPosition)
        val rightPart = rawExpression.substring(cursorPosition)
        rawExpression = leftPart + value + rightPart
        cursorPosition += value.length
        updateDisplay()
    }

    private fun updateDisplay() {
        if (rawExpression.isEmpty()) {
            tvMainDisplay.text = "|"
            return
        }
        val leftVisual = rawExpression.substring(0, cursorPosition)
        val rightVisual = rawExpression.substring(cursorPosition)
        tvMainDisplay.text = "$leftVisual|$rightVisual"
    }

    private fun setupModifiers() {
        btnShift.setOnClickListener {
            isShiftActive = !isShiftActive
            if (isShiftActive) {
                btnShift.backgroundTintList = ColorStateList.valueOf(getColor(android.R.color.holo_orange_dark))
                findViewById<Button>(R.id.btnSin).text = "asin"
                findViewById<Button>(R.id.btnCos).text = "acos"
                findViewById<Button>(R.id.btnTan).text = "atan"
                findViewById<Button>(R.id.btnLn).text = "e^x"
                findViewById<Button>(R.id.btnVarX).text = "STO X"
                findViewById<Button>(R.id.btnVarY).text = "STO Y"
            } else {
                resetShiftState()
            }
        }

        btnMode.setOnClickListener {
            rawExpression = ""
            cursorPosition = 0
            tvMainDisplay.text = "0"
            tvFormulaDisplay.text = ""
            resetShiftState()

            btnOpenBracket.text = "("
            btnCloseBracket.text = ")"
            findViewById<Button>(R.id.btnDot).text = "."
            findViewById<Button>(R.id.btnSin).text = "sin"
            findViewById<Button>(R.id.btnCos).text = "cos"
            findViewById<Button>(R.id.btnTan).text = "tan"
            findViewById<Button>(R.id.btnLn).text = "ln"

            when (CalculatorEngine.currentMode) {
                CalculatorEngine.Mode.COMP -> {
                    CalculatorEngine.currentMode = CalculatorEngine.Mode.EQN
                    btnMode.text = "MODE: EQN"
                    tvFormulaDisplay.text = "Quad: a,b,c | Sim: a1,b1,c1,a2,b2,c2"
                    btnOpenBracket.text = ","
                    btnCloseBracket.text = ","
                }
                CalculatorEngine.Mode.EQN -> {
                    CalculatorEngine.currentMode = CalculatorEngine.Mode.CMPLX
                    btnMode.text = "MODE: CMPLX"
                    tvFormulaDisplay.text = "Complex Mode Active"
                    findViewById<Button>(R.id.btnDot).text = "i"
                }
                CalculatorEngine.Mode.CMPLX -> {
                    CalculatorEngine.currentMode = CalculatorEngine.Mode.BASE_N
                    btnMode.text = "MODE: BASE-N (DEC)"
                    CalculatorEngine.currentBase = CalculatorEngine.Base.DEC

                    findViewById<Button>(R.id.btnSin).text = "BIN"
                    findViewById<Button>(R.id.btnCos).text = "HEX"
                    findViewById<Button>(R.id.btnTan).text = "OCT"
                    findViewById<Button>(R.id.btnLn).text = "DEC"
                }
                CalculatorEngine.Mode.BASE_N -> {
                    CalculatorEngine.currentMode = CalculatorEngine.Mode.COMP
                    btnMode.text = "MODE: COMP"
                }
            }
            updateDisplay()
        }
    }

    private fun handleBaseSwitch(target: CalculatorEngine.Base, label: String) {
        if (rawExpression.isNotEmpty()) {
            val converted = CalculatorEngine.convertBaseN(rawExpression, target)
            rawExpression = if (converted == "Error") "" else converted
            cursorPosition = rawExpression.length
        }
        CalculatorEngine.currentBase = target
        btnMode.text = "MODE: BASE-N ($label)"
        updateDisplay()
    }

    private fun executeEquationParsing(input: String) {
        try {
            val params = input.split(",")
            if (params.size == 3) {
                val res = CalculatorEngine.solveQuadratic(params[0].toDouble(), params[1].toDouble(), params[2].toDouble())
                tvMainDisplay.text = res
            } else if (params.size == 6) {
                val res = CalculatorEngine.solveSimultaneous(
                    params[0].toDouble(), params[1].toDouble(), params[2].toDouble(),
                    params[3].toDouble(), params[4].toDouble(), params[5].toDouble()
                )
                tvMainDisplay.text = res
            } else {
                tvMainDisplay.text = "Err: Need 3 or 6 parameters"
            }
        } catch (e: Exception) {
            tvMainDisplay.text = "Input Parse Error"
        }
        rawExpression = ""
        cursorPosition = 0
    }

    private fun resetShiftState() {
        isShiftActive = false
        btnShift.backgroundTintList = ColorStateList.valueOf(getColor(android.R.color.holo_orange_dark))
        findViewById<Button>(R.id.btnVarX).text = "X"
        findViewById<Button>(R.id.btnVarY).text = "Y"
        if (CalculatorEngine.currentMode == CalculatorEngine.Mode.COMP) {
            findViewById<Button>(R.id.btnSin).text = "sin"
            findViewById<Button>(R.id.btnCos).text = "cos"
            findViewById<Button>(R.id.btnTan).text = "tan"
            findViewById<Button>(R.id.btnLn).text = "ln"
        }
    }
}