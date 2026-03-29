package io.github.mobdev

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import io.github.mobdev.databinding.ActivityMainBinding
import java.text.DecimalFormat

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private var currentInput = ""
    private var firstNumber: Double? = null
    private var operator: String? = null
    private var isResultShown = false

    private val decimalFormat = DecimalFormat("#.##########")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // восстановление состояния после поворота экрана
        if (savedInstanceState != null) {
            currentInput = savedInstanceState.getString("input", "")
            operator = savedInstanceState.getString("operator")
            isResultShown = savedInstanceState.getBoolean("isResultShown", false)

            if (savedInstanceState.containsKey("first")) {
                firstNumber = savedInstanceState.getDouble("first")
            }

            binding.resultText.text = when {
                currentInput.isNotEmpty() -> currentInput
                isResultShown && firstNumber != null -> decimalFormat.format(firstNumber!!)
                firstNumber != null && operator != null -> decimalFormat.format(firstNumber!!)
                else -> "0"
            }
        }

        // кнопки цифр и точки
        val numberButtons = listOf(
            binding.btn0, binding.btn1, binding.btn2, binding.btn3, binding.btn4,
            binding.btn5, binding.btn6, binding.btn7, binding.btn8, binding.btn9, binding.btnDot
        )

        for (button in numberButtons) {
            button.setOnClickListener {
                onNumberClick(button.text.toString())
            }
        }

        // операции
        binding.btnPlus.setOnClickListener { onOperatorClick("+") }
        binding.btnMinus.setOnClickListener { onOperatorClick("-") }
        binding.btnMultiply.setOnClickListener { onOperatorClick("*") }
        binding.btnDivide.setOnClickListener { onOperatorClick("/") }

        binding.btnEquals.setOnClickListener { onEqualsClick() }
        binding.btnClear.setOnClickListener { clear() }
    }

    private fun onNumberClick(value: String) {
        if (isResultShown) {
            currentInput = ""
            isResultShown = false
        }

        // разрешаем минус только в начале числа
        if (value == "-" && currentInput.isEmpty()) {
            currentInput = "-"
            binding.resultText.text = currentInput
            return
        }

        // защита от нескольких точек
        if (value == "." && currentInput.contains(".")) return

        if (value == "." && currentInput.isEmpty()) {
            currentInput = "0."
        } else if (value != "-") {   // не добавляем минус повторно
            currentInput += value
        }

        binding.resultText.text = currentInput
    }

    private fun onOperatorClick(op: String) {
        // если сейчас пусто и можно начать отрицательное число - не делаем операцию
        if (currentInput.isEmpty() && firstNumber == null && op == "-") {
            currentInput = "-"
            binding.resultText.text = "-"
            return
        }

        if (currentInput.isEmpty() && firstNumber == null) return

        // сохраняем текущее число как firstNumber
        if (currentInput.isNotEmpty()) {
            firstNumber = currentInput.toDoubleOrNull()
        } else if (isResultShown && firstNumber != null) {
            firstNumber = firstNumber
        }

        operator = op
        currentInput = ""
        isResultShown = false

        // показываем предыдущее число пока вводим следующее
        if (firstNumber != null) {
            binding.resultText.text = decimalFormat.format(firstNumber!!)
        }
    }

    private fun onEqualsClick() {
        if (firstNumber == null || operator == null || currentInput.isEmpty()) return

        try {
            val secondNumber = currentInput.toDouble()

            var result = when (operator) {
                "+" -> firstNumber!! + secondNumber
                "-" -> firstNumber!! - secondNumber
                "*" -> firstNumber!! * secondNumber
                "/" -> {
                    if (secondNumber == 0.0) {
                        binding.resultText.text = "error"
                        clearAfterError()
                        return
                    }
                    firstNumber!! / secondNumber
                }
                else -> return
            }

            val formattedResult = decimalFormat.format(result)

            binding.resultText.text = formattedResult

            currentInput = result.toString()
            firstNumber = null
            operator = null
            isResultShown = true

        } catch (e: Exception) {
            binding.resultText.text = "error"
            clearAfterError()
        }
    }

    private fun clearAfterError() {
        currentInput = ""
        firstNumber = null
        operator = null
        isResultShown = false
    }

    private fun clear() {
        currentInput = ""
        firstNumber = null
        operator = null
        isResultShown = false
        binding.resultText.text = "0"
    }

    // сохранение состояния при повороте экрана
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        outState.putString("input", currentInput)
        outState.putString("operator", operator)
        outState.putBoolean("isResultShown", isResultShown)

        firstNumber?.let {
            outState.putDouble("first", it)
        }
    }
}