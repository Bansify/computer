package com.bansify.computer.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.sqrt

@Composable
fun CalculatorApp() {
    var display by remember { mutableStateOf("0") }
    var expression by remember { mutableStateOf("") }
    var storedValue by remember { mutableStateOf<Double?>(null) }
    var pendingOp by remember { mutableStateOf<String?>(null) }
    var resetOnNextDigit by remember { mutableStateOf(false) }
    val history = remember { mutableStateListOf<String>() }

    fun formatNum(v: Double): String {
        if (v.isNaN() || v.isInfinite()) return "Error"
        return if (v == v.toLong().toDouble()) v.toLong().toString()
        else String.format("%.8f", v).trimEnd('0').trimEnd('.')
    }

    fun inputDigit(d: String) {
        if (display == "Error" || resetOnNextDigit) {
            display = if (d == ".") "0." else d
            resetOnNextDigit = false
        } else {
            if (d == "." && display.contains(".")) return
            display = if (display == "0" && d != ".") d else display + d
        }
    }

    fun evaluate() {
        val left = storedValue ?: return
        val op = pendingOp ?: return
        val right = display.toDoubleOrNull() ?: return
        val result = when (op) {
            "+" -> left + right
            "-" -> left - right
            "×" -> left * right
            "÷" -> if (right == 0.0) Double.NaN else left / right
            else -> right
        }
        val formatted = formatNum(result)
        val exprStr = "${formatNum(left)} $op ${formatNum(right)} = $formatted"
        history.add(0, exprStr)
        if (history.size > 12) history.removeAt(history.lastIndex)
        expression = "${formatNum(left)} $op ${formatNum(right)} ="
        display = formatted
        storedValue = null
        pendingOp = null
        resetOnNextDigit = true
    }

    fun applyOperator(op: String) {
        val current = display.toDoubleOrNull() ?: return
        if (storedValue != null && pendingOp != null && !resetOnNextDigit) {
            evaluate()
        }
        storedValue = display.toDoubleOrNull() ?: current
        pendingOp = op
        expression = "${formatNum(storedValue!!)} $op"
        resetOnNextDigit = true
    }

    fun applyUnary(kind: String) {
        val cur = display.toDoubleOrNull() ?: return
        val res = when (kind) {
            "%" -> cur / 100.0
            "x²" -> cur * cur
            "√" -> if (cur < 0) Double.NaN else sqrt(cur)
            "±" -> -cur
            else -> cur
        }
        display = formatNum(res)
        resetOnNextDigit = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Expression + Display
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = expression.ifBlank { history.firstOrNull() ?: "Standard" },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = display,
                fontSize = 36.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.testTag("calculator_display")
            )
        }

        val rows = listOf(
            listOf("%", "CE", "C", "⌫"),
            listOf("x²", "√", "±", "÷"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "-"),
            listOf("1", "2", "3", "+"),
            listOf("00", "0", ".", "=")
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    row.forEach { key ->
                        val isEquals = key == "="
                        val isOp = key in setOf("+", "-", "×", "÷", "%", "CE", "C", "⌫", "x²", "√", "±")
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when {
                                        isEquals -> MaterialTheme.colorScheme.primary
                                        isOp -> MaterialTheme.colorScheme.surfaceVariant
                                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    }
                                )
                                .clickable {
                                    when (key) {
                                        "C" -> {
                                            display = "0"
                                            expression = ""
                                            storedValue = null
                                            pendingOp = null
                                            resetOnNextDigit = false
                                        }
                                        "CE" -> display = "0"
                                        "⌫" -> display = if (display.length <= 1) "0" else display.dropLast(1)
                                        "=", -> evaluate()
                                        "+", "-", "×", "÷" -> applyOperator(key)
                                        "%", "x²", "√", "±" -> applyUnary(key)
                                        else -> inputDigit(key)
                                    }
                                }
                                .testTag("calc_key_$key"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = key,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                color = if (isEquals) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
