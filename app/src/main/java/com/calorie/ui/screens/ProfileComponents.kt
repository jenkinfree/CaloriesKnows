package com.calorie.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.calorie.data.Goal
import com.calorie.data.MacroPreset
import com.calorie.data.UserProfile
import com.calorie.data.WeightRecord
import com.calorie.ui.components.formatDecimal
import com.calorie.util.CalorieCalculator
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TargetWeightCard(
    profile: UserProfile,
    weights: List<WeightRecord>,
    onUpdateProfile: (UserProfile) -> Unit
) {
    val targetWeight = profile.targetWeightKg
    SectionCard(
        title = "目标体重",
        subtitle = if (targetWeight != null) "目标 ${formatDecimal(targetWeight)} kg" else "未设置"
    ) {
        if (targetWeight == null) {
            Text(
                text = "设定目标体重后，会根据当前目标方向与每日热量差估算达成日期，并展示进度。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = {
                    val initial = when (profile.goal) {
                        Goal.LOSE -> ((profile.weightKg - 5f) * 10f).roundToInt() / 10f
                        Goal.GAIN -> ((profile.weightKg + 3f) * 10f).roundToInt() / 10f
                        Goal.KEEP -> profile.weightKg
                    }
                    onUpdateProfile(profile.copy(targetWeightKg = initial.coerceIn(25f, 300f)))
                },
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("设置目标体重")
            }
        } else {
            StepperRow(
                label = "目标体重",
                value = formatDecimal(targetWeight),
                unit = "kg",
                onMinus = {
                    val next = ((targetWeight - 0.5f) * 10f).roundToInt() / 10f
                    onUpdateProfile(profile.copy(targetWeightKg = next.coerceIn(25f, 300f)))
                },
                onPlus = {
                    val next = ((targetWeight + 0.5f) * 10f).roundToInt() / 10f
                    onUpdateProfile(profile.copy(targetWeightKg = next.coerceIn(25f, 300f)))
                },
                onSet = { v ->
                    val next = ((v * 10f).roundToInt() / 10f).coerceIn(25f, 300f)
                    onUpdateProfile(profile.copy(targetWeightKg = next))
                }
            )
            val startWeight = weights.firstOrNull()?.weightKg ?: profile.weightKg
            val currentWeight = profile.weightKg
            val total = startWeight - targetWeight
            val done = startWeight - currentWeight
            val progress = when {
                abs(total) < 0.05f -> if (abs(currentWeight - targetWeight) < 0.05f) 1f else 0f
                else -> (done / total).coerceIn(0f, 1f)
            }
            val remaining = currentWeight - targetWeight
            val reached = abs(remaining) < 0.05f
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (reached) {
                            "已达成目标体重"
                        } else {
                            "当前 ${formatDecimal(currentWeight)}kg · 距目标还差 ${formatDecimal(abs(remaining))}kg"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${(progress * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    gapSize = 0.dp,
                    drawStopIndicator = {}
                )
                Text(
                    text = "起点 ${formatDecimal(startWeight)}kg（最早体重记录） → 目标 ${formatDecimal(targetWeight)}kg",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            val eta = CalorieCalculator.targetWeightEta(profile)
            val etaText = when {
                reached -> "已达成目标，保持当前习惯即可"
                eta != null -> "预计达成：${eta.format(DateTimeFormatter.ofPattern("yyyy年M月d日"))}"
                else -> "当前目标方向 / 热量目标无法达成该体重，可调整目标方向或自定义每日目标"
            }
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = etaText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "按每公斤体重约 7700 千卡热量差估算，仅供参考",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
            }
            TextButton(onClick = { onUpdateProfile(profile.copy(targetWeightKg = null)) }) {
                Text("清除目标体重")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MacroRatioCard(
    profile: UserProfile,
    target: Int,
    onUpdateProfile: (UserProfile) -> Unit,
    customProtein: String,
    customCarbs: String,
    customFat: String,
    onCustomProteinChange: (String) -> Unit,
    onCustomCarbsChange: (String) -> Unit,
    onCustomFatChange: (String) -> Unit
) {
    SectionCard(
        title = "营养素供能比",
        subtitle = "蛋白质 ${profile.proteinPct}% · 碳水 ${profile.carbsPct}% · 脂肪 ${profile.fatPct}%"
    ) {
        val macros = CalorieCalculator.macroTargets(target, profile)
        Text(
            text = "蛋白质 ${profile.proteinPct}% · 碳水 ${profile.carbsPct}% · 脂肪 ${profile.fatPct}%  →  约 ${macros.proteinG}g / ${macros.carbsG}g / ${macros.fatG}g",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MacroPreset.entries.forEach { preset ->
                FilterChip(
                    selected = profile.macroPreset == preset,
                    onClick = { onUpdateProfile(profile.copy(macroPreset = preset)) },
                    label = { Text(preset.label) }
                )
            }
        }
        Text(
            text = when (profile.macroPreset) {
                MacroPreset.BALANCED -> "均衡：蛋白质 25% / 碳水 50% / 脂肪 25%，适合日常维持"
                MacroPreset.HIGH_PROTEIN -> "高蛋白：蛋白质 35% / 碳水 40% / 脂肪 25%，适合增肌与运动人群"
                MacroPreset.LOW_CARB -> "低碳水：蛋白质 30% / 碳水 30% / 脂肪 40%，适合控糖与减脂"
                MacroPreset.CUSTOM -> "按自己的习惯设置三项比例，合计需为 100%"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (profile.macroPreset == MacroPreset.CUSTOM) {
            val proteinValue = customProtein.toIntOrNull()
            val carbsValue = customCarbs.toIntOrNull()
            val fatValue = customFat.toIntOrNull()
            val sum = (proteinValue ?: 0) + (carbsValue ?: 0) + (fatValue ?: 0)
            val valid = proteinValue != null && carbsValue != null && fatValue != null &&
                proteinValue in 5..80 && carbsValue in 5..80 && fatValue in 5..80 && sum == 100
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RatioInputField(
                    label = "蛋白质",
                    value = customProtein,
                    onValueChange = { onCustomProteinChange(it.filter(Char::isDigit).take(2)) },
                    modifier = Modifier.weight(1f)
                )
                RatioInputField(
                    label = "碳水",
                    value = customCarbs,
                    onValueChange = { onCustomCarbsChange(it.filter(Char::isDigit).take(2)) },
                    modifier = Modifier.weight(1f)
                )
                RatioInputField(
                    label = "脂肪",
                    value = customFat,
                    onValueChange = { onCustomFatChange(it.filter(Char::isDigit).take(2)) },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (sum == 100) "合计 100%" else "合计 $sum%，需调整为 100%",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (sum == 100) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        onUpdateProfile(
                            profile.copy(
                                macroPreset = MacroPreset.CUSTOM,
                                customProteinPct = proteinValue ?: 25,
                                customCarbsPct = carbsValue ?: 50,
                                customFatPct = fatValue ?: 25
                            )
                        )
                    },
                    enabled = valid,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("保存比例")
                }
            }
        }
    }
}

@Composable
internal fun RatioInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        suffix = { Text("%") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
        shape = RoundedCornerShape(12.dp)
    )
}

@Composable
internal fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
internal fun ReminderTimeRow(label: String, time: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = time,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReminderTimeDialog(
    title: String,
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val parts = initial.split(":")
    val state = rememberTimePickerState(
        initialHour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 8,
        initialMinute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0,
        is24Hour = true
    )
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth()
                )
                TimePicker(state = state)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onConfirm("%02d:%02d".format(state.hour, state.minute)) },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("确定")
                    }
                }
            }
        }
    }
}

@Composable
internal fun TargetResultCard(target: Int, bmi: Float) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "每日摄入目标",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "$target",
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "千卡 / 天",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                        modifier = Modifier.padding(bottom = 7.dp)
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "BMI",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
                Text(
                    text = "%.1f".format(bmi),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = CalorieCalculator.bmiLabel(bmi),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
internal fun SectionCard(
    title: String,
    subtitle: String? = null,
    initiallyExpanded: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { expanded = !expanded }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "收起$title" else "展开$title",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            if (expanded) {
                content()
            }
        }
    }
}

@Composable
internal fun StepperRow(
    label: String,
    value: String,
    unit: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    onSet: ((Float) -> Unit)? = null
) {
    var showInput by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        StepperButton(
            icon = Icons.Rounded.Remove,
            contentDescription = "减少$label",
            onAction = onMinus
        )
        Text(
            text = "$value $unit",
            modifier = Modifier
                .widthIn(min = 92.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(enabled = onSet != null) { showInput = true }
                .padding(horizontal = 8.dp, vertical = 6.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold
        )
        StepperButton(
            icon = Icons.Rounded.Add,
            contentDescription = "增加$label",
            onAction = onPlus
        )
    }
    if (showInput && onSet != null) {
        StepperInputDialog(
            title = label,
            initial = value,
            unit = unit,
            onDismiss = { showInput = false },
            onConfirm = { v ->
                onSet(v)
                showInput = false
            }
        )
    }
}

@Composable
internal fun StepperButton(
    icon: ImageVector,
    contentDescription: String,
    onAction: () -> Unit
) {
    val currentOnAction by rememberUpdatedState(onAction)
    val haptics = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        currentOnAction()
                        coroutineScope {
                            val repeatJob = launch {
                                delay(400)
                                while (isActive) {
                                    currentOnAction()
                                    delay(120)
                                }
                            }
                            tryAwaitRelease()
                            repeatJob.cancel()
                        }
                    }
                )
            }
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
internal fun StepperInputDialog(
    title: String,
    initial: String,
    unit: String,
    onDismiss: () -> Unit,
    onConfirm: (Float) -> Unit
) {
    var text by remember(initial) { mutableStateOf(initial) }
    val parsed = text.toFloatOrNull()
    val canConfirm = parsed != null && parsed > 0f
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("设置$title") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { input ->
                    val cleaned = input.filter { it.isDigit() || it == '.' }.take(7)
                    if (cleaned.count { it == '.' } <= 1) text = cleaned
                },
                label = { Text(title) },
                suffix = { Text(unit) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { if (canConfirm) onConfirm(parsed!!) }
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = { parsed?.let(onConfirm) },
                enabled = canConfirm
            ) {
                Text("确定")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@Composable
internal fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}
