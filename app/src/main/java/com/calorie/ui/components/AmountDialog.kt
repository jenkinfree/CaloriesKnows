package com.calorie.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.calorie.data.FoodItem
import com.calorie.data.MealType
import com.calorie.data.PortionUnits
import com.calorie.util.FoodDetails
import kotlin.math.roundToInt

/** 输入份量并实时预览热量与营养素，确认后回调克数 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AmountDialog(
    food: FoodItem,
    meal: MealType,
    onDismiss: () -> Unit,
    onConfirm: (Float) -> Unit,
    initialGrams: Float = 100f
) {
    var fieldValue by remember(food.id) {
        mutableStateOf(
            TextFieldValue(initialGrams.roundToInt().coerceAtLeast(1).toString())
        )
    }
    // 首次点入输入框时自动全选，直接输入新克数即可替换旧值
    var autoSelected by remember(food.id) { mutableStateOf(false) }
    val gramsText = fieldValue.text
    val grams = gramsText.toFloatOrNull()?.takeIf { it in 1f..5000f } ?: 0f
    val gramsInvalid = gramsText.isNotEmpty() && grams == 0f
    val factor = grams / 100f
    val detail = remember(food.id) { FoodDetails.of(food) }
    val portions = remember(food.id) { PortionUnits.forFood(food) }

    fun setGramsText(text: String) {
        fieldValue = TextFieldValue(text = text, selection = TextRange(text.length))
    }

    fun adjustGrams(delta: Float) {
        val current = gramsText.toFloatOrNull() ?: 100f
        setGramsText(formatDecimal((current + delta).coerceIn(1f, 5000f)))
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(food.emoji, fontSize = 24.sp, modifier = Modifier.decorativeEmoji())
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = food.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "每 100g 约 ${food.kcalPer100g} 千卡",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = "餐次：${meal.emoji} ${meal.label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = fieldValue,
                    onValueChange = { input ->
                        val cleaned = input.text.filter { it.isDigit() || it == '.' }.take(7)
                        if (cleaned.count { it == '.' } <= 1) setGramsText(cleaned)
                    },
                    label = { Text("食用份量") },
                    suffix = { Text("克") },
                    singleLine = true,
                    isError = gramsInvalid,
                    supportingText = if (gramsInvalid) {
                        { Text("请输入 1–5000 克") }
                    } else {
                        null
                    },
                    trailingIcon = {
                        if (gramsText.isNotEmpty()) {
                            IconButton(onClick = { setGramsText("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "清空份量")
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { if (grams > 0f) onConfirm(grams) }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { state ->
                            if (state.isFocused && !autoSelected && fieldValue.text.isNotEmpty()) {
                                fieldValue = fieldValue.copy(
                                    selection = TextRange(0, fieldValue.text.length)
                                )
                                autoSelected = true
                            }
                        },
                    shape = RoundedCornerShape(14.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = { adjustGrams(-10f) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("-10 g", fontWeight = FontWeight.Medium)
                    }
                    FilledTonalButton(
                        onClick = { adjustGrams(10f) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("+10 g", fontWeight = FontWeight.Medium)
                    }
                }
                PresetButtonRow(
                    options = listOf("50g", "100g", "150g", "200g", "300g"),
                    selected = "${gramsText}g",
                    onSelect = { setGramsText(it.removeSuffix("g")) }
                )
                if (portions.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "常见份量",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            portions.forEach { unit ->
                                FilterChip(
                                    selected = gramsText == unit.grams.toString(),
                                    onClick = { setGramsText(unit.grams.toString()) },
                                    label = { Text("${unit.label} · ${unit.grams}g") }
                                )
                            }
                        }
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "${(food.kcalPer100g * factor).roundToInt()}",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "千卡",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }
                        Text(
                            text = "蛋白质 ${formatDecimal(food.proteinPer100g * factor)}g · 碳水 ${formatDecimal(food.carbsPer100g * factor)}g · 脂肪 ${formatDecimal(food.fatPer100g * factor)}g",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "纤维 ${formatDecimal(detail.fiberPer100g * factor)}g · 糖 ${formatDecimal(detail.sugarPer100g * factor)}g · 钠 ${(detail.sodiumMgPer100g * factor).roundToInt()}mg",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (detail.gi > 0) {
                                "GI ${detail.gi}（${detail.giLabel}）· 以上均为按类别估算，仅供参考"
                            } else {
                                "几乎不含可消化碳水 · 以上均为按类别估算，仅供参考"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onConfirm(grams) },
                        enabled = grams > 0f,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("添加到${meal.label}")
                    }
                }
            }
        }
    }
}
