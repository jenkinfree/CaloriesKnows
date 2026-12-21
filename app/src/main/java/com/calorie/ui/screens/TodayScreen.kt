package com.calorie.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.calorie.data.ExerciseCatalog
import com.calorie.data.ExerciseEntry
import com.calorie.data.ExerciseItem
import com.calorie.data.FASTING_PLAN_HOURS
import com.calorie.data.FastingRecord
import com.calorie.data.FastingState
import com.calorie.data.FoodDatabase
import com.calorie.data.FoodEntry
import com.calorie.data.FoodItem
import com.calorie.data.Goal
import com.calorie.data.MealType
import com.calorie.data.BodyRecord
import com.calorie.data.UserProfile
import com.calorie.data.WeightRecord
import com.calorie.ui.components.MacroBar
import com.calorie.ui.components.PresetButtonRow
import com.calorie.ui.components.decorativeEmoji
import com.calorie.ui.components.formatDecimal
import com.calorie.ui.components.formatGrams
import com.calorie.ui.theme.LocalAppColors
import com.calorie.util.CalorieCalculator
import com.calorie.util.FoodDetails
import com.calorie.util.MacroTargets
import com.calorie.util.MealRecommender
import com.calorie.util.MealSuggestion
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    profile: UserProfile,
    entries: List<FoodEntry>,
    selectedDate: String,
    waterMl: Int,
    waterTarget: Int,
    hasPreviousDayEntries: Boolean,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onSelectToday: () -> Unit,
    onPickDate: (String) -> Unit,
    onAddFood: (MealType?) -> Unit,
    onPhotoScan: () -> Unit,
    onDeleteEntry: (String) -> Unit,
    onUpdateEntry: (String, Float, MealType, String) -> Unit,
    onCopyPreviousDay: () -> Unit,
    onAddWater: (Int) -> Unit,
    onResetWater: () -> Unit,
    onSaveMealAsCombo: (MealType, String, String) -> Unit,
    fasting: FastingState,
    onStartFasting: () -> Unit,
    onEndFasting: () -> Unit,
    onUpdateFastingPlan: (Int) -> Unit,
    onDeleteFastingRecord: (Long) -> Unit,
    onAddSuggestedMeal: (List<Pair<FoodItem, Int>>, MealType) -> Unit,
    exercises: List<ExerciseEntry>,
    onAddExercise: (ExerciseItem, Int) -> Unit,
    onDeleteExercise: (String) -> Unit,
    customExercises: List<ExerciseItem>,
    onAddCustomExercise: (String, String, Float) -> ExerciseItem,
    onDeleteCustomExercise: (String) -> Unit,
    showProfileOnboarding: Boolean = false,
    onOpenProfile: () -> Unit = {},
    onDismissProfileOnboarding: () -> Unit = {},
    weights: List<WeightRecord> = emptyList(),
    bodyRecords: List<BodyRecord> = emptyList(),
    onRecordWeight: (Float, String, String?) -> Unit = { _, _, _ -> },
    onRecordBody: (Float?, Float?, Float?, Float?, String, String?) -> Unit =
        { _, _, _, _, _, _ -> }
) {
    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* 是否授予由系统决定，未授权时仅不弹出断食结束通知 */ }
    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val isToday = CalorieCalculator.isToday(selectedDate)
    val dayEntries = entries.filter { it.date == selectedDate }
    val totalKcal = dayEntries.sumOf { it.kcal }
    val dayExercises = exercises.filter { it.date == selectedDate }
    val exerciseKcal = dayExercises.sumOf { it.kcal }
    val netKcal = (totalKcal - exerciseKcal).coerceAtLeast(0)
    val target = CalorieCalculator.dailyTarget(profile)
    val macros = CalorieCalculator.macroTargets(target, profile)
    val protein = dayEntries.sumOf { it.protein.toDouble() }.toFloat()
    val carbs = dayEntries.sumOf { it.carbs.toDouble() }.toFloat()
    val fat = dayEntries.sumOf { it.fat.toDouble() }.toFloat()
    val proteinSources = remember(dayEntries) { macroSourcesOf(dayEntries) { it.protein } }
    val carbsSources = remember(dayEntries) { macroSourcesOf(dayEntries) { it.carbs } }
    val fatSources = remember(dayEntries) { macroSourcesOf(dayEntries) { it.fat } }
    val remainingKcal = target - totalKcal + exerciseKcal
    val remainingProtein = (macros.proteinG - protein).coerceAtLeast(0f)
    var suggestedMealType by remember { mutableStateOf(CalorieCalculator.defaultMealForNow()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            suggestedMealType = CalorieCalculator.defaultMealForNow()
        }
    }
    var suggestionVariant by remember { mutableStateOf(0) }
    val suggestion = remember(
        isToday, remainingKcal, remainingProtein, suggestionVariant, suggestedMealType
    ) {
        if (isToday && remainingKcal >= 120) {
            MealRecommender.suggest(
                remainingKcal = remainingKcal,
                remainingProtein = remainingProtein,
                meal = suggestedMealType,
                variant = suggestionVariant
            )
        } else {
            null
        }
    }
    var editingEntry by remember { mutableStateOf<FoodEntry?>(null) }
    var comboMeal by remember { mutableStateOf<MealType?>(null) }
    var showExerciseDialog by remember { mutableStateOf(false) }
    var showWeightDialog by remember { mutableStateOf(false) }
    var showBodyDialog by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (isToday) "今日饮食" else "历史记录",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${CalorieCalculator.dateTitle(selectedDate)} · ${profile.goal.label}计划",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = onPhotoScan,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "拍照识别",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            item {
                DateSwitcher(
                    selectedDate = selectedDate,
                    isToday = isToday,
                    hasPreviousDayEntries = hasPreviousDayEntries,
                    onPreviousDay = onPreviousDay,
                    onNextDay = onNextDay,
                    onSelectToday = onSelectToday,
                    onOpenDatePicker = { showDatePicker = true },
                    onCopyPreviousDay = onCopyPreviousDay
                )
            }
            if (isToday && showProfileOnboarding) {
                item {
                    ProfileOnboardingCard(
                        onOpenProfile = onOpenProfile,
                        onDismiss = onDismissProfileOnboarding
                    )
                }
            }
            item {
                SummaryCard(
                    totalKcal = totalKcal,
                    netKcal = netKcal,
                    exerciseKcal = exerciseKcal,
                    target = target,
                    remaining = target - totalKcal + exerciseKcal,
                    goal = profile.goal
                )
            }
            item {
                MacroCard(
                    protein = protein,
                    carbs = carbs,
                    fat = fat,
                    targets = macros,
                    proteinSources = proteinSources,
                    carbsSources = carbsSources,
                    fatSources = fatSources
                )
            }
            if (dayEntries.isEmpty()) {
                item { EmptyHint(isToday = isToday) }
            }
            items(MealType.entries) { meal ->
                MealSection(
                    meal = meal,
                    date = selectedDate,
                    entries = dayEntries.filter { it.meal == meal },
                    onAdd = { onAddFood(meal) },
                    onDelete = onDeleteEntry,
                    onEdit = { editingEntry = it },
                    onSaveCombo = { comboMeal = meal }
                )
            }
            if (suggestion != null) {
                item {
                    MealSuggestionCard(
                        suggestion = suggestion,
                        meal = suggestedMealType,
                        onShuffle = { suggestionVariant += 1 },
                        onAdd = {
                            onAddSuggestedMeal(
                                suggestion.items.map { it.food to it.grams },
                                suggestedMealType
                            )
                        }
                    )
                }
            }
            item {
                WaterCard(
                    waterMl = waterMl,
                    targetMl = waterTarget,
                    onAddWater = onAddWater,
                    onResetWater = onResetWater
                )
            }
            if (isToday) {
                item {
                    FastingCard(
                        fasting = fasting,
                        onStart = {
                            ensureNotificationPermission()
                            onStartFasting()
                        },
                        onEnd = onEndFasting,
                        onSelectPlan = onUpdateFastingPlan,
                        onDeleteRecord = onDeleteFastingRecord
                    )
                }
            }
            item {
                ExerciseCard(
                    entries = dayExercises,
                    totalKcal = exerciseKcal,
                    onAdd = { showExerciseDialog = true },
                    onDelete = onDeleteExercise
                )
            }
            item {
                BodyQuickCard(
                    weights = weights,
                    bodyRecords = bodyRecords,
                    onRecordWeight = { showWeightDialog = true },
                    onRecordBody = { showBodyDialog = true }
                )
            }
            item {
                FilledTonalButton(
                    onClick = { onAddFood(null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("记录一餐", fontWeight = FontWeight.SemiBold)
                }
            }
    }

    editingEntry?.let { entry ->
        EditEntryDialog(
            entry = entry,
            onDismiss = { editingEntry = null },
            onConfirm = { grams, meal, newDate ->
                onUpdateEntry(entry.id, grams, meal, newDate)
                editingEntry = null
            }
        )
    }

    comboMeal?.let { meal ->
        SaveComboDialog(
            meal = meal,
            itemCount = dayEntries.count { it.meal == meal },
            onDismiss = { comboMeal = null },
            onConfirm = { name ->
                onSaveMealAsCombo(meal, name, meal.emoji)
                comboMeal = null
            }
        )
    }

    if (showWeightDialog) {
        WeightDialog(
            initialDate = CalorieCalculator.todayDate(),
            originalDate = null,
            fallbackWeight = weights.lastOrNull()?.weightKg ?: profile.weightKg,
            records = weights,
            onDismiss = { showWeightDialog = false },
            onConfirm = { weight, date ->
                onRecordWeight(weight, date, null)
                showWeightDialog = false
            }
        )
    }

    if (showBodyDialog) {
        BodyDialog(
            initialDate = CalorieCalculator.todayDate(),
            originalDate = null,
            records = bodyRecords,
            onDismiss = { showBodyDialog = false },
            onConfirm = { fat, waist, hip, chest, date ->
                onRecordBody(fat, waist, hip, chest, date, null)
                showBodyDialog = false
            }
        )
    }

    if (showExerciseDialog) {
        ExerciseDialog(
            weightKg = profile.weightKg,
            customExercises = customExercises,
            onAddCustom = onAddCustomExercise,
            onDeleteCustom = onDeleteCustomExercise,
            onDismiss = { showExerciseDialog = false },
            onConfirm = { item, minutes ->
                onAddExercise(item, minutes)
                showExerciseDialog = false
            }
        )
    }

    if (showDatePicker) {
        val todayUtcMillis = remember {
            LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = LocalDate.parse(selectedDate)
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    utcTimeMillis <= todayUtcMillis

                override fun isSelectableYear(year: Int): Boolean = year <= LocalDate.now().year
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .toString()
                            onPickDate(picked)
                        }
                        showDatePicker = false
                    },
                    enabled = datePickerState.selectedDateMillis != null
                ) {
                    Text("确定")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("取消")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun ProfileOnboardingCard(
    onOpenProfile: () -> Unit,
    onDismiss: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "完善资料，生成专属每日目标",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                text = "当前使用的是默认示例数据（28 岁 · 172cm · 65kg）。在「我的」填写真实情况后，会按 BMR / TDEE 重新计算每日推荐摄入与三大营养素目标。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = onOpenProfile,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("去完善资料", fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = onDismiss) {
                    Text(
                        text = "暂不",
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(
    totalKcal: Int,
    netKcal: Int,
    exerciseKcal: Int,
    target: Int,
    remaining: Int,
    goal: Goal
) {
    val over = remaining < 0
    val fraction = if (target <= 0) 0f else (netKcal.toFloat() / target).coerceIn(0f, 1f)
    val colors = LocalAppColors.current
    val largeFont = LocalDensity.current.fontScale >= 1.3f
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(colors.summaryStart, colors.summaryEnd)))
                .padding(20.dp)
        ) {
            // 大字体或窄屏时改为上下堆叠，避免右侧剩余热量提示被挤压截断
            val stacked = largeFont || maxWidth < 270.dp
            if (stacked) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SummaryRing(netKcal, exerciseKcal, over, fraction)
                    SummaryTargetInfo(totalKcal, exerciseKcal, target, remaining, over, goal, Modifier.fillMaxWidth())
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SummaryRing(netKcal, exerciseKcal, over, fraction)
                    Spacer(Modifier.width(18.dp))
                    SummaryTargetInfo(totalKcal, exerciseKcal, target, remaining, over, goal, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SummaryRing(
    netKcal: Int,
    exerciseKcal: Int,
    over: Boolean,
    fraction: Float
) {
    val colors = LocalAppColors.current
    val numberSize = with(LocalDensity.current) { 30.dp.toSp() }
    val labelSize = with(LocalDensity.current) { 11.dp.toSp() }
    Box(contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(132.dp)) {
            val stroke = 14.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(inset, inset)
            drawArc(
                color = colors.onSummary.copy(alpha = 0.25f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            if (fraction > 0f) {
                drawArc(
                    color = if (over) colors.summaryOver else colors.onSummary,
                    startAngle = -90f,
                    sweepAngle = 360f * fraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        Column(
            modifier = Modifier.padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "$netKcal",
                color = colors.onSummary,
                fontSize = numberSize,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (exerciseKcal > 0) "净摄入 / 千卡" else "已摄入 / 千卡",
                color = colors.onSummary.copy(alpha = 0.85f),
                fontSize = labelSize,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SummaryTargetInfo(
    totalKcal: Int,
    exerciseKcal: Int,
    target: Int,
    remaining: Int,
    over: Boolean,
    goal: Goal,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "每日目标",
            color = colors.onSummary.copy(alpha = 0.85f),
            fontSize = 12.sp
        )
        Text(
            text = "$target 千卡",
            color = colors.onSummary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Surface(
            color = colors.onSummary.copy(alpha = 0.2f),
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(
                text = if (over) "超出 ${-remaining} 千卡" else "还可摄入 $remaining 千卡",
                color = colors.onSummary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
        if (exerciseKcal > 0) {
            Text(
                text = "摄入 $totalKcal − 运动 $exerciseKcal 千卡",
                color = colors.onSummary.copy(alpha = 0.85f),
                fontSize = 11.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
        // 目标名称与说明分行展示，避免窄栏内长说明被省略
        Text(
            text = "🎯 ${goal.label}计划",
            color = colors.onSummary.copy(alpha = 0.85f),
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = goal.desc,
            color = colors.onSummary.copy(alpha = 0.85f),
            fontSize = 11.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BodyQuickCard(
    weights: List<WeightRecord>,
    bodyRecords: List<BodyRecord>,
    onRecordWeight: () -> Unit,
    onRecordBody: () -> Unit
) {
    val latestWeight = weights.lastOrNull()
    val latestBody = bodyRecords.lastOrNull()
    val summaryParts = buildList {
        latestWeight?.let { add("体重 ${formatDecimal(it.weightKg)} kg") }
        latestBody?.bodyFatPct?.let { add("体脂 ${formatDecimal(it)}%") }
        latestBody?.waistCm?.let { add("腰围 ${formatDecimal(it)} cm") }
    }
    val summary = if (summaryParts.isEmpty()) {
        "暂无记录，可记录今日数据或选择日期补记"
    } else {
        summaryParts.joinToString(" · ")
    }
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "体重与围度",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onRecordWeight,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "记录体重",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                FilledTonalButton(
                    onClick = onRecordBody,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "记录围度",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun WaterCard(
    waterMl: Int,
    targetMl: Int,
    onAddWater: (Int) -> Unit,
    onResetWater: () -> Unit
) {
    val fraction = if (targetMl <= 0) 0f else (waterMl.toFloat() / targetMl).coerceIn(0f, 1f)
    val accent = LocalAppColors.current.water
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("💧", fontSize = 18.sp, modifier = Modifier.decorativeEmoji())
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "饮水记录",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                if (waterMl > 0) {
                    TextButton(onClick = onResetWater) {
                        Text("清零", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "$waterMl",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "/ $targetMl ml",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = accent,
                trackColor = accent.copy(alpha = 0.22f),
                gapSize = 0.dp,
                drawStopIndicator = {}
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(200, 300, 500).forEach { ml ->
                    Surface(
                        onClick = { onAddWater(ml) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = accent.copy(alpha = 0.12f),
                        contentColor = accent
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+${ml}ml",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseCard(
    entries: List<ExerciseEntry>,
    totalKcal: Int,
    onAdd: () -> Unit,
    onDelete: (String) -> Unit
) {
    val accent = LocalAppColors.current.exercise
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🏃", fontSize = 18.sp, modifier = Modifier.decorativeEmoji())
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "运动消耗",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                if (totalKcal > 0) {
                    Text(
                        text = "-$totalKcal 千卡",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )
                    Spacer(Modifier.width(4.dp))
                }
                TextButton(onClick = onAdd) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("记录")
                }
            }
            if (entries.isEmpty()) {
                Text(
                    text = "还没有运动记录，记录后会自动抵扣当日摄入热量",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            } else {
                entries.forEach { entry ->
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(entry.emoji, fontSize = 20.sp, modifier = Modifier.decorativeEmoji())
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = entry.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${entry.minutes} 分钟",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${entry.kcal}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = " 千卡",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        IconButton(
                            onClick = { onDelete(entry.id) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "删除运动记录",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class MacroSourceItem(val name: String, val emoji: String, val amount: Float)

private data class MacroDetail(
    val label: String,
    val color: Color,
    val amount: Float,
    val target: Int,
    val items: List<MacroSourceItem>
)

/** 汇总当日各食物对某营养素的贡献量，按含量降序排列 */
private fun macroSourcesOf(entries: List<FoodEntry>, selector: (FoodEntry) -> Float): List<MacroSourceItem> =
    entries.groupBy { it.foodName }
        .map { (name, list) ->
            MacroSourceItem(
                name = name,
                emoji = list.first().emoji,
                amount = list.sumOf { selector(it).toDouble() }.toFloat()
            )
        }
        .filter { it.amount > 0.05f }
        .sortedByDescending { it.amount }

/** 进度条下方的来源摘要：列出前三种食物，更多则显示总数 */
private fun macroSourceSummary(items: List<MacroSourceItem>): String? {
    if (items.isEmpty()) return null
    val top = items.take(3).joinToString(" · ") { "${it.name} ${formatDecimal(it.amount)}g" }
    val more = if (items.size > 3) " 等 ${items.size} 种" else ""
    return "来源：$top$more"
}

@Composable
private fun MacroCard(
    protein: Float,
    carbs: Float,
    fat: Float,
    targets: MacroTargets,
    proteinSources: List<MacroSourceItem>,
    carbsSources: List<MacroSourceItem>,
    fatSources: List<MacroSourceItem>
) {
    val proteinColor = MaterialTheme.colorScheme.tertiary
    val carbsColor = MaterialTheme.colorScheme.secondary
    val fatColor = MaterialTheme.colorScheme.primary
    var selectedMacro by remember { mutableStateOf<MacroDetail?>(null) }
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "三大营养素",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            MacroBar(
                label = "蛋白质",
                value = protein,
                target = targets.proteinG,
                color = proteinColor,
                sourceSummary = macroSourceSummary(proteinSources),
                onClick = {
                    selectedMacro = MacroDetail("蛋白质", proteinColor, protein, targets.proteinG, proteinSources)
                }
            )
            MacroBar(
                label = "碳水化合物",
                value = carbs,
                target = targets.carbsG,
                color = carbsColor,
                sourceSummary = macroSourceSummary(carbsSources),
                onClick = {
                    selectedMacro = MacroDetail("碳水化合物", carbsColor, carbs, targets.carbsG, carbsSources)
                }
            )
            MacroBar(
                label = "脂肪",
                value = fat,
                target = targets.fatG,
                color = fatColor,
                sourceSummary = macroSourceSummary(fatSources),
                onClick = {
                    selectedMacro = MacroDetail("脂肪", fatColor, fat, targets.fatG, fatSources)
                }
            )
        }
    }
    selectedMacro?.let { detail ->
        MacroSourceDialog(detail = detail, onDismiss = { selectedMacro = null })
    }
}

@Composable
private fun MacroSourceDialog(
    detail: MacroDetail,
    onDismiss: () -> Unit
) {
    val total = detail.items.sumOf { it.amount.toDouble() }.toFloat()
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${detail.label}来源",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${formatDecimal(detail.amount)} / ${detail.target} g",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = detail.color
                    )
                }
                if (detail.items.isEmpty()) {
                    Text(
                        text = "当日饮食中暂无${detail.label}来源",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "共 ${detail.items.size} 种食物提供，按含量从高到低排列",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    detail.items.forEach { item ->
                        val share = if (total <= 0f) 0f else (item.amount / total).coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(item.emoji, fontSize = 15.sp, modifier = Modifier.decorativeEmoji())
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "${formatDecimal(item.amount)} g",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "${formatDecimal(share * 100f)}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = detail.color
                                )
                            }
                            LinearProgressIndicator(
                                progress = { share },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                                color = detail.color,
                                trackColor = detail.color.copy(alpha = 0.22f),
                                gapSize = 0.dp,
                                drawStopIndicator = {}
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("关闭")
                    }
                }
            }
        }
    }
}

@Composable
private fun MealSuggestionCard(
    suggestion: MealSuggestion,
    meal: MealType,
    onShuffle: () -> Unit,
    onAdd: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🍽️", fontSize = 18.sp, modifier = Modifier.decorativeEmoji())
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${suggestion.title} · 按剩余热量",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onShuffle) {
                    Text("换一个", style = MaterialTheme.typography.labelMedium)
                }
            }
            Text(
                text = "搭配约 ${suggestion.totalKcal} 千卡 · 蛋白质 ${formatDecimal(suggestion.totalProtein)}g · 碳水 ${formatDecimal(suggestion.totalCarbs)}g · 脂肪 ${formatDecimal(suggestion.totalFat)}g",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            suggestion.items.forEach { item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(item.food.emoji, fontSize = 18.sp, modifier = Modifier.decorativeEmoji())
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = item.food.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${item.grams}g · 蛋白质 ${formatDecimal(item.protein)}g",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${item.kcal} 千卡",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Button(
                onClick = onAdd,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("一键记入${meal.label}", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FastingCard(
    fasting: FastingState,
    onStart: () -> Unit,
    onEnd: () -> Unit,
    onSelectPlan: (Int) -> Unit,
    onDeleteRecord: (Long) -> Unit
) {
    val accent = LocalAppColors.current.fasting
    val planOptions = FASTING_PLAN_HOURS
    val activeStart = fasting.activeStartAt
    var showAllHistory by rememberSaveable { mutableStateOf(false) }
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("⏳", fontSize = 18.sp, modifier = Modifier.decorativeEmoji())
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "轻断食",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${fasting.planHours}:${24 - fasting.planHours}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = accent
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                planOptions.forEach { hours ->
                    FilterChip(
                        selected = fasting.planHours == hours,
                        onClick = { onSelectPlan(hours) },
                        label = { Text("${hours}:${24 - hours}") }
                    )
                }
            }
            if (activeStart != null) {
                FastingProgress(
                    activeStart = activeStart,
                    planHours = fasting.planHours,
                    accent = accent,
                    onEnd = onEnd
                )
            } else {
                val last = fasting.history.firstOrNull()
                Text(
                    text = if (last == null) {
                        "选择方案后点击开始，断食期间只喝水、无糖茶或黑咖啡；达到目标时长会发送通知提醒"
                    } else {
                        val lastMin = ((last.endAt - last.startAt).coerceAtLeast(0L) / 60_000L).toInt()
                        "上次断食 ${formatFastingDuration(lastMin)}（${last.planHours}:${24 - last.planHours}）· 已累计 ${fasting.history.size} 次"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onStart,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = LocalAppColors.current.onFasting
                    )
                ) {
                    Text("开始断食", fontWeight = FontWeight.SemiBold)
                }
            }
            if (fasting.history.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "断食记录",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "累计 ${fasting.history.size} 次",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val shownRecords = if (showAllHistory) fasting.history else fasting.history.take(3)
                shownRecords.forEach { record ->
                    FastingHistoryRow(
                        record = record,
                        accent = accent,
                        onDelete = { onDeleteRecord(record.startAt) }
                    )
                }
                if (fasting.history.size > 3) {
                    TextButton(
                        onClick = { showAllHistory = !showAllHistory },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(if (showAllHistory) "收起" else "查看全部 ${fasting.history.size} 条")
                    }
                }
            }
        }
    }
}

/** 单条断食历史：展示起止时间、持续时长与目标达成情况，并支持删除 */
@Composable
private fun FastingHistoryRow(
    record: FastingRecord,
    accent: Color,
    onDelete: () -> Unit
) {
    val minutes = ((record.endAt - record.startAt).coerceAtLeast(0L) / 60_000L).toInt()
    val reached = minutes >= record.planHours * 60
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = formatFastingDuration(minutes),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (reached) "已达成目标" else "未满 ${record.planHours} 小时",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (reached) accent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "${formatFastingRange(record.startAt, record.endAt)} · ${record.planHours}:${24 - record.planHours}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "删除断食记录",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatFastingRange(startAt: Long, endAt: Long): String {
    val zone = ZoneId.systemDefault()
    val start = Instant.ofEpochMilli(startAt).atZone(zone)
    val end = Instant.ofEpochMilli(endAt).atZone(zone)
    val dateFmt = DateTimeFormatter.ofPattern("M月d日 HH:mm", Locale.getDefault())
    val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
    return if (start.toLocalDate() == end.toLocalDate()) {
        "${dateFmt.format(start)} - ${timeFmt.format(end)}"
    } else {
        "${dateFmt.format(start)} - ${dateFmt.format(end)}"
    }
}

/** 断食进行中：独立持有每秒刷新的计时状态，避免整张卡片每秒重组 */
@Composable
private fun FastingProgress(
    activeStart: Long,
    planHours: Int,
    accent: Color,
    onEnd: () -> Unit
) {
    var now by remember(activeStart) { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(activeStart) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val elapsedMin = ((now - activeStart).coerceAtLeast(0L) / 60_000L).toInt()
    val targetMin = planHours * 60
    val fraction = (elapsedMin.toFloat() / targetMin).coerceIn(0f, 1f)
    val remainMin = (targetMin - elapsedMin).coerceAtLeast(0)
    val reached = elapsedMin >= targetMin
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = formatFastingDuration(elapsedMin),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = if (reached) "已达成目标" else "还需 ${formatFastingDuration(remainMin)}",
                style = MaterialTheme.typography.labelMedium,
                color = if (reached) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 3.dp)
            )
        }
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = accent,
            trackColor = accent.copy(alpha = 0.22f),
            gapSize = 0.dp,
            drawStopIndicator = {}
        )
        Text(
            text = if (reached) {
                "目标已完成，可以在计划时间结束断食"
            } else {
                "目标结束时间 ${formatClock(activeStart + targetMin * 60_000L)}"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Button(
            onClick = onEnd,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = accent,
                contentColor = LocalAppColors.current.onFasting
            )
        ) {
            Text("结束断食", fontWeight = FontWeight.SemiBold)
        }
    }
}

private fun formatFastingDuration(totalMinutes: Int): String {
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0) "${hours} 小时 ${minutes} 分" else "${minutes} 分钟"
}

private fun formatClock(timestamp: Long): String {
    val time = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalTime()
    return String.format(java.util.Locale.US, "%02d:%02d", time.hour, time.minute)
}

@Composable
private fun EmptyHint(isToday: Boolean) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("🍽️", fontSize = 32.sp, modifier = Modifier.decorativeEmoji())
            Text(
                text = if (isToday) "今天还没有饮食记录" else "这一天还没有饮食记录",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = if (isToday) "点击下方按钮，记录你的第一餐" else "点击下方按钮补记，或点击日期回到今天",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MealSection(
    meal: MealType,
    date: String,
    entries: List<FoodEntry>,
    onAdd: () -> Unit,
    onDelete: (String) -> Unit,
    onEdit: (FoodEntry) -> Unit,
    onSaveCombo: () -> Unit
) {
    val total = entries.sumOf { it.kcal }
    // 有记录时默认收起；新增食物后自动收起，点击头部可展开 / 收起
    var expanded by rememberSaveable(meal.name, date) { mutableStateOf(entries.isEmpty()) }
    var lastCount by remember(meal.name, date) { mutableStateOf(entries.size) }
    LaunchedEffect(entries.size) {
        if (entries.size > lastCount) expanded = false
        lastCount = entries.size
    }
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = entries.isNotEmpty()) { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(meal.emoji, fontSize = 20.sp, modifier = Modifier.decorativeEmoji())
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = meal.label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = when {
                            entries.isEmpty() -> "还没有记录"
                            entries.size == 1 -> entries.first().foodName
                            else -> "${entries.last().foodName} 等 ${entries.size} 项"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (entries.isNotEmpty()) {
                    Text(
                        text = "$total 千卡",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "收起" else "展开",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                }
                IconButton(
                    onClick = onAdd,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = "添加${meal.label}",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            if (expanded && entries.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onSaveCombo) {
                        Text("存为组合", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            if (expanded) {
                entries.forEach { entry ->
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEdit(entry) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(entry.emoji, fontSize = 20.sp, modifier = Modifier.decorativeEmoji())
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = entry.foodName,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${formatGrams(entry.grams)} · 蛋白质 ${formatDecimal(entry.protein)}g · 碳水 ${formatDecimal(entry.carbs)}g · 脂肪 ${formatDecimal(entry.fat)}g",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${entry.kcal}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = " 千卡",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        IconButton(
                            onClick = { onDelete(entry.id) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "删除",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DateSwitcher(
    selectedDate: String,
    isToday: Boolean,
    hasPreviousDayEntries: Boolean,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onSelectToday: () -> Unit,
    onOpenDatePicker: () -> Unit,
    onCopyPreviousDay: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPreviousDay) {
                    Icon(
                        Icons.Rounded.ChevronLeft,
                        contentDescription = "前一天",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenDatePicker)
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = CalorieCalculator.friendlyDate(selectedDate),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (isToday) "正在查看今天 · 点击切换日期" else "点击切换日期",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onNextDay, enabled = !isToday) {
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = "后一天",
                        tint = if (isToday) {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
            if (!isToday) {
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onSelectToday)
                        .padding(vertical = 9.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Today,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "回到今天",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (hasPreviousDayEntries) {
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onCopyPreviousDay)
                        .padding(vertical = 9.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "复制前一天记录",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

