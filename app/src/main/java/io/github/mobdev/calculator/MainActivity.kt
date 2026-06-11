package io.github.mobdev.calculator

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import io.github.mobdev.calculator.databinding.AcctivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: AcctivityMainBinding

    private var firstNumber = 0.0
    private var operation = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = AcctivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        savedInstanceState?.let {
            binding.tvResult.text = it.getString("display", "0")
            firstNumber = it.getDouble("firstNumber")
            operation = it.getString("operation", "")
        }

        val numberButtons = listOf(
            binding.btn0,
            binding.btn1,
            binding.btn2,
            binding.btn3,
            binding.btn4,
            binding.btn5,
            binding.btn6,
            binding.btn7,
            binding.btn8,
            binding.btn9
        )

        numberButtons.forEach { button ->
            button.setOnClickListener {
                if (binding.tvResult.text == "0") {
                    binding.tvResult.text = button.text
                } else {
                    binding.tvResult.append(button.text)
                }
            }
        }

        binding.btnDot.setOnClickListener {
            if (!binding.tvResult.text.contains(".")) {
                binding.tvResult.append(".")
            }
        }

        binding.btnAdd.setOnClickListener { setOperation("+") }
        binding.btnSub.setOnClickListener { setOperation("-") }
        binding.btnMul.setOnClickListener { setOperation("*") }
        binding.btnDiv.setOnClickListener { setOperation("/") }

        binding.btnEq.setOnClickListener {
            calculate()
        }

        binding.btnClear.setOnClickListener {
            binding.tvResult.text = "0"
            firstNumber = 0.0
            operation = ""
        }
    }

    private fun setOperation(op: String) {
        firstNumber = binding.tvResult.text.toString().toDouble()
        operation = op
        binding.tvResult.text = "0"
    }

    private fun calculate() {
        val secondNumber = binding.tvResult.text.toString().toDouble()

        val result = when (operation) {
            "+" -> firstNumber + secondNumber
            "-" -> firstNumber - secondNumber
            "*" -> firstNumber * secondNumber
            "/" -> {
                if (secondNumber == 0.0) {
                    binding.tvResult.text = "Error"
                    return
                }
                firstNumber / secondNumber
            }
            else -> return
        }

        binding.tvResult.text = result.toString()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        outState.putString(
            "display",
            binding.tvResult.text.toString()
        )
        outState.putDouble(
            "firstNumber",
            firstNumber
        )
        outState.putString(
            "operation",
            operation
        )
    }
}