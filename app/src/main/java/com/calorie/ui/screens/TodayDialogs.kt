package com.calorie.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.calorie.data.ExerciseCatalog
import com.calorie.data.ExerciseItem
import com.calorie.data.FoodDatabase
import com.calorie.data.FoodEntry
import com.calorie.data.FoodItem
import com.calorie.data.MealType
import com.calorie.ui.components.DatePickerField
import com.calorie.ui.components.PresetButtonRow
import com.calorie.ui.components.decorativeEmoji
import com.calorie.ui.components.formatDecimal
import com.calorie.util.CalorieCalculator
import com.calorie.util.FoodDetails
import kotlin.math.roundToInt

@Composable
internal fun EditEntryDialog(
    entry: FoodEntry,
    onDismiss: () -> Unit,
    onConfirm: (Float, MealType, String) -> Unit
) {
    var gramsText by remember(entry.id) {
        mutableStateOf(entry.grams.roundToInt().coerceAtLeast(1).toString())
    }
    var meal by remember(entry.id) { mutableStateOf(entry.meal) }
    var date by remember(entry.id) { mutableStateOf(entry.date) }
    val grams = gramsText.toFloatOrNull()?.takeIf { it in 1f..5000f } ?: 0f
    val gramsInvalid = gramsText.isNotEmpty() && grams == 0f
    val factor = if (entry.grams > 0f) grams / entry.grams else 0f
    val detail = remember(entry.id) {
        val matched = FoodDatabase.foods.firstOrNull { it.name == entry.foodName }
        val food = matched ?: FoodItem(
            id = entry.id,
            name = entry.foodName,
            category = "其他",
            emoji = entry.emoji,
            kcalPer100g = if (entry.grams > 0f) (entry.kcal * 100f / entry.grams).roundToInt() else 0,
            proteinPer100g = if (entry.grams > 0f) entry.protein * 100f / entry.grams else 0f,
            carbsPer100g = if (entry.grams > 0f) entry.carbs * 100f / entry.grams else 0f,
            fatPer100g = if (entry.grams > 0f) entry.fat * 100f / entry.grams else 0f
        )
        FoodDetails.of(food)
    }
    val per100Factor = grams / 100f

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
                        Text(entry.emoji, fontSize = 24.sp, modifier = Modifier.decorativeEmoji())
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = entry.foodName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "修改日期、份量或餐次",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = "餐次",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MealType.entries.forEach { option ->
                        val selected = option == meal
                        Surface(
                            onClick = { meal = option },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            contentColor = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = option.label,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                DatePickerField(
                    date = date,
                    onDateChange = { date = it },
                    label = "记录日期"
                )
                OutlinedTextField(
                    value = gramsText,
                    onValueChange = { input ->
                        val cleaned = input.filter { it.isDigit() || it == '.' }.take(7)
                        if (cleaned.count { it == '.' } <= 1) gramsText = cleaned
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
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                PresetButtonRow(
                    options = listOf("50g", "100g", "150g", "200g", "300g"),
                    selected = "${gramsText}g",
                    onSelect = { gramsText = it.removeSuffix("g") }
                )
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
                                text = "${(entry.kcal * factor).roundToInt()}",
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
                            text = "蛋白质 ${formatDecimal(entry.protein * factor)}g · 碳水 ${formatDecimal(entry.carbs * factor)}g · 脂肪 ${formatDecimal(entry.fat * factor)}g",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "纤维 ${formatDecimal(detail.fiberPer100g * per100Factor)}g · 糖 ${formatDecimal(detail.sugarPer100g * per100Factor)}g · 钠 ${(detail.sodiumMgPer100g * per100Factor).roundToInt()}mg",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (detail.gi > 0) {
                                "GI ${detail.gi}（${detail.giLabel}）· 按类别估算，仅供参考"
                            } else {
                                "几乎不含可消化碳水 · 按类别估算，仅供参考"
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
                        onClick = { onConfirm(grams, meal, date) },
                        enabled = grams > 0f,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("保存修改")
                    }
                }
            }
        }
    }
}

@Composable
internal fun SaveComboDialog(
    meal: MealType,
    itemCount: Int,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember(meal) { mutableStateOf("${meal.label}组合") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "保存为组合",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "将${meal.emoji} ${meal.label}的 $itemCount 条记录保存为组合，之后在“添加食物”页可一键记入任意一天。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(16) },
                    label = { Text("组合名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onConfirm(name) },
                        enabled = name.isNotBlank(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("保存")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExerciseDialog(
    weightKg: Float,
    customExercises: List<ExerciseItem>,
    onAddCustom: (String, String, Float) -> ExerciseItem,
    onDeleteCustom: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (ExerciseItem, Int) -> Unit
) {
    val allItems = remember(customExercises) { ExerciseCatalog.items + customExercises }
    val categoryOptions = remember(customExercises) {
        listOf("全部") + ExerciseCatalog.categories +
            if (customExercises.isNotEmpty()) listOf("自定义") else emptyList()
    }
    var category by remember { mutableStateOf("全部") }
    val effectiveCategory = if (category == "自定义" && customExercises.isEmpty()) "全部" else category
    val items = remember(allItems, effectiveCategory) {
        when (effectiveCategory) {
            "全部" -> allItems
            "自定义" -> allItems.filter { it.isCustom }
            else -> allItems.filter { !it.isCustom && it.category == effectiveCategory }
        }
    }
    var selected by remember { mutableStateOf<ExerciseItem?>(null) }
    var minutesText by remember { mutableStateOf("30") }
    var showCustomForm by remember { mutableStateOf(false) }
    val minutes = minutesText.toIntOrNull()?.takeIf { it in 1..600 } ?: 0
    val minutesInvalid = minutesText.isNotEmpty() && minutes == 0
    val kcal = selected?.let { CalorieCalculator.exerciseKcal(it.met, minutes, weightKg) } ?: 0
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
                Text(
                    text = "记录运动",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "按当前体重 ${formatDecimal(weightKg)}kg 与运动强度（MET）估算，仅供参考",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    categoryOptions.forEach { option ->
                        FilterChip(
                            selected = effectiveCategory == option,
                            onClick = { category = option },
                            label = { Text(option) }
                        )
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items.forEach { item ->
                        FilterChip(
                            selected = selected?.id == item.id,
                            onClick = { selected = item },
                            label = { Text("${item.emoji} ${item.name}") }
                        )
                    }
                    FilterChip(
                        selected = showCustomForm,
                        onClick = { showCustomForm = !showCustomForm },
                        label = { Text("＋ 自定义") }
                    )
                }
                if (showCustomForm) {
                    CustomExerciseForm(
                        weightKg = weightKg,
                        customExercises = customExercises,
                        onAddCustom = onAddCustom,
                        onDeleteCustom = { id ->
                            if (selected?.id == id) selected = null
                            onDeleteCustom(id)
                        },
                        onCreated = { item ->
                            selected = item
                            showCustomForm = false
                        }
                    )
                }
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { minutesText = it.filter(Char::isDigit).take(3) },
                    label = { Text("运动时长") },
                    suffix = { Text("分钟") },
                    singleLine = true,
                    isError = minutesInvalid,
                    supportingText = if (minutesInvalid) {
                        { Text("请输入 1–600 分钟") }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                PresetButtonRow(
                    options = listOf("15分", "30分", "45分", "60分", "90分"),
                    selected = "${minutesText}分",
                    onSelect = { minutesText = it.removeSuffix("分") }
                )
                selected?.let { item ->
                    if (minutes > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${item.emoji} ${item.name} · $minutes 分钟",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "约 $kcal 千卡",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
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
                        onClick = { selected?.let { onConfirm(it, minutes) } },
                        enabled = selected != null && minutes > 0,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("保存")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CustomExerciseForm(
    weightKg: Float,
    customExercises: List<ExerciseItem>,
    onAddCustom: (String, String, Float) -> ExerciseItem,
    onDeleteCustom: (String) -> Unit,
    onCreated: (ExerciseItem) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf("💪") }
    var metText by remember { mutableStateOf("6.0") }
    val met = metText.toFloatOrNull()?.takeIf { it in 1f..20f }
    val metInvalid = metText.isNotEmpty() && met == null
    val emojiChoices = listOf("💪", "🏃", "🚴", "🏊", "🧘", "🕺", "🥾")
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "新建自定义运动",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(10) },
                label = { Text("运动名称") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            Text(
                text = "图标",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                emojiChoices.forEach { choice ->
                    FilterChip(
                        selected = emoji == choice,
                        onClick = { emoji = choice },
                        label = { Text(choice) }
                    )
                }
            }
            OutlinedTextField(
                value = metText,
                onValueChange = { input ->
                    val cleaned = input.filter { it.isDigit() || it == '.' }.take(4)
                    if (cleaned.count { it == '.' } <= 1) metText = cleaned
                },
                label = { Text("强度（MET）") },
                singleLine = true,
                isError = metInvalid,
                supportingText = {
                    when {
                        metInvalid -> Text("请输入 1–20 之间的数值")
                        met != null -> Text(
                            "约 ${formatDecimal(CalorieCalculator.exerciseKcalPerMinute(met, weightKg))} 千卡/分钟 · 快走约 3.8、慢跑约 7、跳绳约 11"
                        )
                        else -> Text("1 MET 约为静息耗能，范围 1–20")
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            Button(
                onClick = {
                    val m = met ?: return@Button
                    if (name.isBlank()) return@Button
                    val created = onAddCustom(name, emoji, m)
                    name = ""
                    onCreated(created)
                },
                enabled = name.isNotBlank() && met != null,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("添加并选中")
            }
            if (customExercises.isNotEmpty()) {
                Text(
                    text = "已自定义（${customExercises.size}）",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                customExercises.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${item.emoji} ${item.name} · MET ${formatDecimal(item.met)}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onDeleteCustom(item.id) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "删除自定义运动",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
