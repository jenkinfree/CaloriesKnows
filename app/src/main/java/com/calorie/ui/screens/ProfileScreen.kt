package com.calorie.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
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
import androidx.core.content.ContextCompat
import com.calorie.data.ActivityLevel
import com.calorie.data.FoodEntry
import com.calorie.data.FoodItem
import com.calorie.data.Gender
import com.calorie.data.Goal
import com.calorie.data.MacroPreset
import com.calorie.data.ReminderSettings
import com.calorie.data.UserProfile
import com.calorie.data.WeightRecord
import com.calorie.ui.components.decorativeEmoji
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
fun ProfileScreen(
    profile: UserProfile,
    entries: List<FoodEntry>,
    weights: List<WeightRecord>,
    reminderSettings: ReminderSettings,
    backupBusy: Boolean,
    customFoods: List<FoodItem>,
    onUpdateProfile: (UserProfile) -> Unit,
    onUpdateReminders: (ReminderSettings) -> Unit,
    onUpdateCustomFood: (String, String, String, Int, Float, Float, Float) -> Unit,
    onDeleteCustomFood: (String) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onMessage: (String) -> Unit,
    onClearToday: () -> Unit,
    onClearAll: () -> Unit
) {
    val context = LocalContext.current
    var showClearToday by remember { mutableStateOf(false) }
    var showClearAll by remember { mutableStateOf(false) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    var timeField by remember { mutableStateOf<ReminderTimeField?>(null) }
    var editingCustomFood by remember { mutableStateOf<FoodItem?>(null) }
    var customProtein by remember(profile.customProteinPct) {
        mutableStateOf(profile.customProteinPct.toString())
    }
    var customCarbs by remember(profile.customCarbsPct) {
        mutableStateOf(profile.customCarbsPct.toString())
    }
    var customFat by remember(profile.customFatPct) {
        mutableStateOf(profile.customFatPct.toString())
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingImportUri = uri
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            onMessage("未授予通知权限，提醒将不会弹出")
        }
    }
    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val bmr = CalorieCalculator.bmr(profile)
    val tdee = CalorieCalculator.tdee(profile)
    val recommended = CalorieCalculator.recommendedTarget(profile)
    val target = CalorieCalculator.dailyTarget(profile)
    val bmi = CalorieCalculator.bmi(profile)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column {
            Text(
                text = "我的",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "填写身体数据，自动估算每日热量目标",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        TargetResultCard(target = target, bmi = bmi)

        SectionCard(
            title = "身体数据",
            subtitle = "${profile.gender.label} · ${profile.age} 岁 · ${profile.heightCm}cm · ${formatDecimal(profile.weightKg)}kg"
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "性别",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    Gender.entries.forEach { gender ->
                        FilterChip(
                            selected = profile.gender == gender,
                            onClick = { onUpdateProfile(profile.copy(gender = gender)) },
                            label = { Text(gender.label) }
                        )
                    }
                }
            }
            StepperRow(
                label = "年龄",
                value = "${profile.age}",
                unit = "岁",
                onMinus = {
                    onUpdateProfile(profile.copy(age = (profile.age - 1).coerceIn(10, 120)))
                },
                onPlus = {
                    onUpdateProfile(profile.copy(age = (profile.age + 1).coerceIn(10, 120)))
                },
                onSet = { v ->
                    onUpdateProfile(profile.copy(age = v.roundToInt().coerceIn(10, 120)))
                }
            )
            StepperRow(
                label = "身高",
                value = "${profile.heightCm}",
                unit = "cm",
                onMinus = {
                    onUpdateProfile(profile.copy(heightCm = (profile.heightCm - 1).coerceIn(100, 250)))
                },
                onPlus = {
                    onUpdateProfile(profile.copy(heightCm = (profile.heightCm + 1).coerceIn(100, 250)))
                },
                onSet = { v ->
                    onUpdateProfile(profile.copy(heightCm = v.roundToInt().coerceIn(100, 250)))
                }
            )
            StepperRow(
                label = "体重",
                value = formatDecimal(profile.weightKg),
                unit = "kg",
                onMinus = {
                    val next = ((profile.weightKg - 0.5f) * 10f).roundToInt() / 10f
                    onUpdateProfile(profile.copy(weightKg = next.coerceIn(25f, 300f)))
                },
                onPlus = {
                    val next = ((profile.weightKg + 0.5f) * 10f).roundToInt() / 10f
                    onUpdateProfile(profile.copy(weightKg = next.coerceIn(25f, 300f)))
                },
                onSet = { v ->
                    val next = ((v * 10f).roundToInt() / 10f).coerceIn(25f, 300f)
                    onUpdateProfile(profile.copy(weightKg = next))
                }
            )
        }

        SectionCard(title = "活动水平", subtitle = profile.activityLevel.label) {
            ActivityLevel.entries.forEach { level ->
                val selected = profile.activityLevel == level
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            }
                        )
                        .clickable { onUpdateProfile(profile.copy(activityLevel = level)) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = selected, onClick = null)
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = level.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${level.desc} · 系数 ×${level.factor}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        SectionCard(title = "目标方向", subtitle = profile.goal.label) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                Goal.entries.forEach { goal ->
                    FilterChip(
                        selected = profile.goal == goal,
                        onClick = { onUpdateProfile(profile.copy(goal = goal)) },
                        label = { Text(goal.label) }
                    )
                }
            }
            Text(
                text = "${profile.goal.label}：${profile.goal.desc}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        TargetWeightCard(
            profile = profile,
            weights = weights,
            onUpdateProfile = onUpdateProfile
        )

        MacroRatioCard(
            profile = profile,
            target = target,
            onUpdateProfile = onUpdateProfile,
            customProtein = customProtein,
            customCarbs = customCarbs,
            customFat = customFat,
            onCustomProteinChange = { customProtein = it },
            onCustomCarbsChange = { customCarbs = it },
            onCustomFatChange = { customFat = it }
        )

        SectionCard(
            title = "自定义食物",
            subtitle = if (customFoods.isEmpty()) "暂无" else "共 ${customFoods.size} 种",
            initiallyExpanded = false
        ) {
            if (customFoods.isEmpty()) {
                Text(
                    text = "还没有自定义食物，可在「添加食物」页点击右下角「自定义食物」创建。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = "修改自定义食物的营养数值仅影响之后添加的记录，已记录的历史条目保持不变。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                customFoods.forEachIndexed { index, food ->
                    if (index > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = food.emoji,
                                fontSize = 20.sp,
                                modifier = Modifier.decorativeEmoji()
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = food.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${food.kcalPer100g} 千卡/100g · 蛋白 ${formatDecimal(food.proteinPer100g)}g · 碳水 ${formatDecimal(food.carbsPer100g)}g · 脂肪 ${formatDecimal(food.fatPer100g)}g",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { editingCustomFood = food },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "编辑 ${food.name}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = { onDeleteCustomFood(food.id) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "删除 ${food.name}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        SectionCard(
            title = "提醒设置",
            subtitle = buildList {
                if (reminderSettings.mealEnabled) add("用餐提醒")
                if (reminderSettings.waterEnabled) add("喝水提醒")
            }.joinToString(" · ").ifEmpty { "未开启" },
            initiallyExpanded = false
        ) {
            SettingSwitchRow(
                title = "用餐提醒",
                subtitle = "按设定时间提醒记录早餐、午餐、晚餐",
                checked = reminderSettings.mealEnabled,
                onCheckedChange = { checked ->
                    if (checked) ensureNotificationPermission()
                    onUpdateReminders(reminderSettings.copy(mealEnabled = checked))
                }
            )
            if (reminderSettings.mealEnabled) {
                ReminderTimeRow("🌅 早餐", reminderSettings.breakfastTime) {
                    timeField = ReminderTimeField.BREAKFAST
                }
                ReminderTimeRow("☀️ 午餐", reminderSettings.lunchTime) {
                    timeField = ReminderTimeField.LUNCH
                }
                ReminderTimeRow("🌙 晚餐", reminderSettings.dinnerTime) {
                    timeField = ReminderTimeField.DINNER
                }
            }
            HorizontalDivider(
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.padding(vertical = 2.dp)
            )
            SettingSwitchRow(
                title = "喝水提醒",
                subtitle = "从开始时间起定时提醒喝水，最晚 21:00",
                checked = reminderSettings.waterEnabled,
                onCheckedChange = { checked ->
                    if (checked) ensureNotificationPermission()
                    onUpdateReminders(reminderSettings.copy(waterEnabled = checked))
                }
            )
            if (reminderSettings.waterEnabled) {
                ReminderTimeRow("💧 开始时间", reminderSettings.waterStartTime) {
                    timeField = ReminderTimeField.WATER_START
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "喝水提醒间隔",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        listOf(1, 2, 3).forEach { hours ->
                            FilterChip(
                                selected = reminderSettings.waterIntervalHours == hours,
                                onClick = {
                                    onUpdateReminders(reminderSettings.copy(waterIntervalHours = hours))
                                },
                                label = { Text("每 $hours 小时") }
                            )
                        }
                    }
                }
            }
            Text(
                text = "提醒仅在本机生效，重启后自动恢复；长时间未收到提醒可能与系统省电策略有关。",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SectionCard(
            title = "热量计算",
            subtitle = "BMR $bmr · TDEE $tdee 千卡 · 推荐 $recommended 千卡",
            initiallyExpanded = false
        ) {
            InfoRow(label = "基础代谢 BMR", value = "$bmr 千卡")
            InfoRow(label = "每日总消耗 TDEE", value = "$tdee 千卡")
            InfoRow(label = "系统推荐摄入", value = "$recommended 千卡")
            HorizontalDivider(
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.padding(vertical = 4.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "自定义每日目标",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "开启后可手动设置摄入目标",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = profile.customTargetKcal != null,
                    onCheckedChange = { checked ->
                        onUpdateProfile(
                            profile.copy(
                                customTargetKcal = if (checked) recommended else null
                            )
                        )
                    }
                )
            }
            val custom = profile.customTargetKcal
            if (custom != null) {
                StepperRow(
                    label = "目标调整",
                    value = "$custom",
                    unit = "千卡",
                    onMinus = {
                        onUpdateProfile(
                            profile.copy(customTargetKcal = (custom - 50).coerceAtLeast(800))
                        )
                    },
                    onPlus = {
                        onUpdateProfile(
                            profile.copy(customTargetKcal = (custom + 50).coerceAtMost(6000))
                        )
                    },
                    onSet = { v ->
                        val next = ((v / 50f).roundToInt() * 50).coerceIn(800, 6000)
                        onUpdateProfile(profile.copy(customTargetKcal = next))
                    }
                )
                TextButton(onClick = { onUpdateProfile(profile.copy(customTargetKcal = null)) }) {
                    Text("恢复系统推荐值")
                }
            }
        }

        SectionCard(
            title = "数据管理",
            subtitle = "共 ${entries.size} 条饮食记录",
            initiallyExpanded = false
        ) {
            Text(
                text = "当前共有 ${entries.size} 条饮食记录，所有数据仅保存在本机，建议定期导出备份。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = {
                    exportLauncher.launch("calorie_backup_${CalorieCalculator.todayDate()}.json")
                },
                enabled = !backupBusy,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (backupBusy) "正在处理，请稍候…" else "导出备份（JSON）")
            }
            OutlinedButton(
                onClick = { importLauncher.launch(arrayOf("*/*")) },
                enabled = !backupBusy,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (backupBusy) "正在处理，请稍候…" else "从备份恢复")
            }
            Text(
                text = "备份包含个人资料、饮食记录、运动、自定义食物、饮水、体重、收藏、组合、提醒设置、轻断食状态与历史、身体围度与体脂，可用于换机迁移或防止数据丢失。",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = { showClearToday = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("清空今日饮食记录")
            }
            OutlinedButton(
                onClick = { showClearAll = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text("清空全部饮食记录")
            }
        }

        Spacer(Modifier.size(8.dp))
    }

    if (showClearToday) {
        AlertDialog(
            onDismissRequest = { showClearToday = false },
            title = { Text("清空今日记录？") },
            text = { Text("今天的所有饮食记录将被删除，且无法恢复。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearToday()
                        showClearToday = false
                    }
                ) {
                    Text("清空", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearToday = false }) {
                    Text("取消")
                }
            }
        )
    }

    if (showClearAll) {
        AlertDialog(
            onDismissRequest = { showClearAll = false },
            title = { Text("清空全部记录？") },
            text = { Text("所有历史饮食记录都将被删除，且无法恢复。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAll()
                        showClearAll = false
                    }
                ) {
                    Text("清空", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAll = false }) {
                    Text("取消")
                }
            }
        )
    }

    pendingImportUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImportUri = null },
            title = { Text("从备份恢复？") },
            text = { Text("当前本机的全部数据将被备份文件中的内容覆盖，恢复后无法撤销。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onImportBackup(uri)
                        pendingImportUri = null
                    }
                ) {
                    Text("恢复", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportUri = null }) { Text("取消") }
            }
        )
    }

    timeField?.let { field ->
        val initial = when (field) {
            ReminderTimeField.BREAKFAST -> reminderSettings.breakfastTime
            ReminderTimeField.LUNCH -> reminderSettings.lunchTime
            ReminderTimeField.DINNER -> reminderSettings.dinnerTime
            ReminderTimeField.WATER_START -> reminderSettings.waterStartTime
        }
        ReminderTimeDialog(
            title = field.title,
            initial = initial,
            onDismiss = { timeField = null },
            onConfirm = { time ->
                val updated = when (field) {
                    ReminderTimeField.BREAKFAST -> reminderSettings.copy(breakfastTime = time)
                    ReminderTimeField.LUNCH -> reminderSettings.copy(lunchTime = time)
                    ReminderTimeField.DINNER -> reminderSettings.copy(dinnerTime = time)
                    ReminderTimeField.WATER_START -> reminderSettings.copy(waterStartTime = time)
                }
                onUpdateReminders(updated)
                timeField = null
            }
        )
    }

    editingCustomFood?.let { food ->
        CustomFoodDialog(
            existingNames = customFoods.map { it.name.trim() }.toSet(),
            editingFood = food,
            onDismiss = { editingCustomFood = null },
            onSave = { name, emoji, kcal, protein, carbs, fat ->
                onUpdateCustomFood(food.id, name, emoji, kcal, protein, carbs, fat)
                editingCustomFood = null
            }
        )
    }
}

private enum class ReminderTimeField(val title: String) {
    BREAKFAST("早餐提醒时间"),
    LUNCH("午餐提醒时间"),
    DINNER("晚餐提醒时间"),
    WATER_START("喝水开始时间")
}

