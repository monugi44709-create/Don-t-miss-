package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CurrencyCatalog
import com.example.data.model.NumberFormatStyle
import com.example.domain.CalculatorEngine
import com.example.domain.LocalAppStrings
import com.example.domain.NumberFormatter
import com.example.ui.theme.NumericStyles

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorSheet(
    initialAmount: String,
    fromCode: String,
    toCode: String,
    exchangeRate: Double,
    numberFormat: NumberFormatStyle,
    onApplyValue: (Double) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val strings = LocalAppStrings.current
    var expression by remember { mutableStateOf(initialAmount.ifBlank { "0" }) }
    val evaluated = remember(expression) { CalculatorEngine.evaluate(expression) }
    val previewAmount = evaluated ?: 0.0
    val convertedPreview = if (exchangeRate > 0.0) previewAmount * exchangeRate else 0.0
    val fromInfo = remember(fromCode) { CurrencyCatalog.get(fromCode) }
    val toInfo = remember(toCode) { CurrencyCatalog.get(toCode) }

    fun appendToken(token: String) {
        val operators = setOf("+", "-", "×", "÷")
        expression = when {
            expression == "0" && token !in operators && token != "." && token != "%" -> token
            token in operators && expression.lastOrNull()?.toString() in operators -> {
                expression.dropLast(1) + token
            }
            else -> expression + token
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.calculator,
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            Spacer(Modifier.height(8.dp))

            // Readout Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(
                        text = expression,
                        style = NumericStyles.inputAmount,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        modifier = Modifier.testTag("calculator_expression_text"),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (evaluated != null) {
                            "${fromInfo.flag} ${NumberFormatter.formatAmount(previewAmount, numberFormat)} $fromCode"
                        } else {
                            "Invalid expression"
                        },
                        style = NumericStyles.rateBody,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (exchangeRate > 0.0 && evaluated != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "≈ ${toInfo.flag} ${toInfo.symbol}${NumberFormatter.formatAmount(convertedPreview, numberFormat)} $toCode",
                            style = NumericStyles.rateLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            val rows = listOf(
                listOf("C", "%", "÷", "⌫"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "-"),
                listOf("1", "2", "3", "+"),
                listOf("00", "0", ".", "="),
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        row.forEach { key ->
                            val isOperator = key in setOf("+", "-", "×", "÷", "%")
                            val isEquals = key == "="
                            val isClear = key == "C"
                            val bg = when {
                                isEquals -> MaterialTheme.colorScheme.primary
                                isOperator -> MaterialTheme.colorScheme.primaryContainer
                                isClear -> MaterialTheme.colorScheme.errorContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                            }
                            val fg = when {
                                isEquals -> MaterialTheme.colorScheme.onPrimary
                                isOperator -> MaterialTheme.colorScheme.onPrimaryContainer
                                isClear -> MaterialTheme.colorScheme.onErrorContainer
                                else -> MaterialTheme.colorScheme.onSurface
                            }

                            Surface(
                                onClick = {
                                    when (key) {
                                        "C" -> expression = "0"
                                        "⌫" -> expression = if (expression.length <= 1) "0" else expression.dropLast(1)
                                        "=" -> {
                                            evaluated?.let {
                                                expression = CalculatorEngine.formatCalculatorResult(it)
                                            }
                                        }
                                        else -> appendToken(key)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp)
                                    .testTag("calc_key_$key"),
                                shape = RoundedCornerShape(16.dp),
                                color = bg,
                                border = if (!isEquals) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)) else null,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    if (key == "⌫") {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                            contentDescription = "Backspace",
                                            tint = fg,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    } else {
                                        Text(
                                            text = key,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = fg,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = {
                    if (evaluated != null && evaluated >= 0.0) {
                        onApplyValue(evaluated)
                        onDismiss()
                    }
                },
                enabled = evaluated != null && evaluated >= 0.0,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("calc_apply_button"),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(
                    text = "Use ${fromInfo.symbol}${NumberFormatter.formatAmount(previewAmount, numberFormat)} $fromCode",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
