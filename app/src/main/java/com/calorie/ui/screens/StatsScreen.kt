package com.calorie.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.calorie.data.BodyRecord
import com.calorie.data.ExerciseEntry
import com.calorie.data.FoodEntry
import com.calorie.data.MealType
import com.calorie.data.UserProfile
import com.calorie.data.WeightRecord
import com.calorie.ui.components.DatePickerField
import com.calorie.ui.components.MacroBar
import com.calorie.ui.components.decorativeEmoji
import com.calorie.ui.components.formatDecimal
import com.calorie.ui.components.formatGrams
import com.calorie.ui.theme.LocalAppColors
import com.calorie.util.CalorieCalculator
import com.calorie.util.NutritionReport
import com.calorie.util.NutritionReportBuilder
import com.calorie.util.WeeklySummaryData
import com.calorie.util.WeeklySummaryShare
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun StatsScreen(
    profile: UserProfile,
    entries: List<FoodEntry>,
    exercises: List<ExerciseEntry>,
    weights: List<WeightRecord>,
    bodyRecords: List<BodyRecord>,
    onRecordWeight: (Float, String, String?) -> Unit,
    onRecordBody: (Float?, Float?, Float?, Float?, String, String?) -> Unit,
    onDeleteWeight: (String) -> Unit,
    onDeleteBody: (String) -> Unit,
    onMessage: (String) -> Unit,
    onOpenDate: (String) -> Unit
) {
    val target = CalorieCalculator.dailyTarget(profile)
    val context = LocalContext.current
    var periodDays by rememberSaveable { mutableStateOf(7) }
    val today = LocalDate.now()
    val days = remember(today, periodDays) {
        (periodDays - 1 downTo 0).map { today.minusDays(it.toLong()) }
    }
    val periodDates = days.map { it.toString() }.toSet()
    val kcalByDate = entries.groupBy { it.date }
        .mapValues { group -> group.value.sumOf { it.kcal } }
    val exerciseByDate = exercises.groupBy { it.date }
        .mapValues { group -> group.value.sumOf { it.kcal } }
    val daily = days.map { day -> day.toString() to (kcalByDate[day.toString()] ?: 0) }
    fun netKcalOn(date: String): Int =
        ((kcalByDate[date] ?: 0) - (exerciseByDate[date] ?: 0)).coerceAtLeast(0)
    val dailyNet = days.map { day -> day.toString() to netKcalOn(day.toString()) }
    val periodTotal = daily.sumOf { it.second }
    val periodNetTotal = dailyNet.sumOf { it.second }
    val periodAvg = (periodTotal / periodDays.toFloat()).roundToInt()
    val maxKcal = maxOf(dailyNet.maxOf { it.second }, target, 1)
    val onTargetDays = dailyNet.count { it.second in 1..target }
    val periodEntries = entries.filter { it.date in periodDates }
    val periodExercise = exercises.filter { it.date in periodDates }.sumOf { it.kcal }
    val periodExerciseAvg = (periodExercise / periodDays.toFloat()).roundToInt()
    val periodNetAvg = (periodNetTotal / periodDays.toFloat()).roundToInt()
    val curActiveDays = periodEntries.map { it.date }.distinct().size
    val prevDates = (periodDays * 2 - 1 downTo periodDays)
        .map { today.minusDays(it.toLong()).toString() }
        .toSet()
    val prevEntries = entries.filter { it.date in prevDates }
    val prevTotal = prevEntries.sumOf { it.kcal }
    val prevExercise = exercises.filter { it.date in prevDates }.sumOf { it.kcal }
    val prevAvg = (prevTotal / periodDays.toFloat()).roundToInt()
    val prevExerciseAvg = (prevExercise / periodDays.toFloat()).roundToInt()
    val prevNetAvg = (prevDates.sumOf { netKcalOn(it) } / periodDays.toFloat()).roundToInt()
    val prevActiveDays = prevEntries.map { it.date }.distinct().size
    val hasPrevData = prevEntries.isNotEmpty() || prevExercise > 0
    val avgProtein = periodEntries.sumOf { it.protein.toDouble() }.toFloat() / periodDays
    val avgCarbs = periodEntries.sumOf { it.carbs.toDouble() }.toFloat() / periodDays
    val avgFat = periodEntries.sumOf { it.fat.toDouble() }.toFloat() / periodDays
    val macroTargets = CalorieCalculator.macroTargets(target, profile)
    val todayNet = netKcalOn(CalorieCalculator.todayDate())

    // 本周摘要（自然周：周一至周日，日均按已过去的天数计算）
    val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val weekElapsedDates = (0 until 7).map { weekStart.plusDays(it.toLong()) }.filter { !it.isAfter(today) }
    val weekElapsed = weekElapsedDates.size.coerceAtLeast(1)
    val weekRangeDates = weekElapsedDates.map { it.toString() }.toSet()
    val prevWeekRangeDates = weekElapsedDates.map { it.minusWeeks(1).toString() }.toSet()
    val weekDateRange = "${CalorieCalculator.shortDate(weekStart.toString())} - " +
        CalorieCalculator.shortDate(weekStart.plusDays(6).toString())
    val weekEntries = entries.filter { it.date in weekRangeDates }
    val weekIntake = weekEntries.sumOf { it.kcal }
    val weekExerciseEntries = exercises.filter { it.date in weekRangeDates }
    val weekExercise = weekExerciseEntries.sumOf { it.kcal }
    val weekNetAvg = (weekRangeDates.sumOf { netKcalOn(it) } / weekElapsed.toFloat()).roundToInt()
    val weekIntakeAvg = (weekIntake / weekElapsed.toFloat()).roundToInt()
    val weekActiveDays = weekEntries.map { it.date }.distinct().size
    val prevWeekEntries = entries.filter { it.date in prevWeekRangeDates }
    val prevWeekExercise = exercises.filter { it.date in prevWeekRangeDates }.sumOf { it.kcal }
    val prevWeekNetAvg = (prevWeekRangeDates.sumOf { netKcalOn(it) } / weekElapsed.toFloat()).roundToInt()
    val prevWeekHasData = prevWeekEntries.isNotEmpty() || prevWeekExercise > 0
    val weekCompareText = if (!prevWeekHasData) {
        "上周同期暂无记录"
    } else {
        val delta = weekNetAvg - prevWeekNetAvg
        when {
            delta == 0 -> "较上周同期日均净摄入持平"
            prevWeekNetAvg <= 0 -> "较上周同期日均净摄入 ${if (delta > 0) "+" else ""}$delta 千卡"
            else -> {
                val pct = (delta * 100f / prevWeekNetAvg).roundToInt()
                "较上周同期日均净摄入 ${if (delta > 0) "+" else ""}$delta 千卡（${if (pct > 0) "+" else ""}$pct%）"
            }
        }
    }

    val recent = entries.sortedByDescending { it.timestamp }.take(8)
    var weightDialogDate by remember { mutableStateOf<String?>(null) }
    var weightDialogOriginalDate by remember { mutableStateOf<String?>(null) }
    var bodyDialogDate by remember { mutableStateOf<String?>(null) }
    var bodyDialogOriginalDate by remember { mutableStateOf<String?>(null) }
    var selectedChartDate by remember { mutableStateOf<String?>(null) }
    val report = remember(entries, exercises, profile, periodDays, today) {
        NutritionReportBuilder.build(periodDays, entries, exercises, profile, today)
    }
    val mealTotals = MealType.entries.map { meal ->
        meal to periodEntries.filter { it.meal == meal }.sumOf { it.kcal }
    }
    val mealTotalKcal = mealTotals.sumOf { it.second }
    val nutrientSources = periodEntries.groupBy { it.foodName }.map { (name, list) ->
        NutrientSource(
            foodName = name,
            emoji = list.first().emoji,
            protein = list.sumOf { it.protein.toDouble() }.toFloat(),
            carbs = list.sumOf { it.carbs.toDouble() }.toFloat(),
            fat = list.sumOf { it.fat.toDouble() }.toFloat()
        )
    }
    var nutrientTab by rememberSaveable { mutableStateOf(0) }
    var statsTab by rememberSaveable { mutableStateOf(0) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "数据统计",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "最近 $periodDays 天摄入概览 · 每日目标 $target 千卡",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item {
            TabRow(
                selectedTabIndex = statsTab,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Tab(
                    selected = statsTab == 0,
                    onClick = { statsTab = 0 },
                    text = { Text("数据概览") }
                )
                Tab(
                    selected = statsTab == 1,
                    onClick = { statsTab = 1 },
                    text = { Text("饮食与身体") }
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PeriodChip(
                    label = "近 7 天",
                    selected = periodDays == 7,
                    modifier = Modifier.weight(1f),
                    onClick = { periodDays = 7 }
                )
                PeriodChip(
                    label = "近 30 天",
                    selected = periodDays == 30,
                    modifier = Modifier.weight(1f),
                    onClick = { periodDays = 30 }
                )
            }
        }
        if (statsTab == 0) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "近 $periodDays 天热量趋势",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LegendDot(MaterialTheme.colorScheme.primary, "未超标")
                        LegendDot(MaterialTheme.colorScheme.error, "超出目标")
                    }
                    Text(
                        text = "虚线为每日目标 $target 千卡 · 点击柱子查看当天明细",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (periodExercise > 0) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "含运动抵扣，按 摄入 − 运动 的净热量展示",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    WeeklyChart(
                        weekly = dailyNet,
                        target = target,
                        maxKcal = maxKcal,
                        onBarClick = { selectedChartDate = it }
                    )
                }
            }
        }
        item {
            StatCardsRow(
                stats = listOf(
                    StatCardData("$periodDays 日平均", "$periodAvg", "千卡/天"),
                    StatCardData("达标天数", "$onTargetDays", "天 / $periodDays"),
                    StatCardData("今日净摄入", "$todayNet", "千卡")
                )
            )
        }
        item {
            StatCardsRow(
                stats = listOf(
                    StatCardData("日均运动消耗", "$periodExerciseAvg", "千卡/天"),
                    StatCardData("日均净摄入", "$periodNetAvg", "千卡/天（摄入 − 运动）")
                )
            )
        }
        item { SectionLabel("周期对比") }
        item {
            PeriodCompareCard(
                periodDays = periodDays,
                curIntakeAvg = periodAvg,
                prevIntakeAvg = prevAvg,
                curExerciseAvg = periodExerciseAvg,
                prevExerciseAvg = prevExerciseAvg,
                curNetAvg = periodNetAvg,
                prevNetAvg = prevNetAvg,
                curActiveDays = curActiveDays,
                prevActiveDays = prevActiveDays,
                hasPrevData = hasPrevData
            )
        }
        item { SectionLabel("本周与营养") }
        item {
            WeeklySummaryCard(
                dateRange = weekDateRange,
                weekNetAvg = weekNetAvg,
                target = target,
                weekIntakeAvg = weekIntakeAvg,
                weekExercise = weekExercise,
                weekExerciseCount = weekExerciseEntries.size,
                weekActiveDays = weekActiveDays,
                weekElapsed = weekElapsed,
                compareText = weekCompareText,
                onShare = {
                    val ok = WeeklySummaryShare.share(
                        context = context,
                        data = WeeklySummaryData(
                            dateRange = weekDateRange,
                            netAvg = weekNetAvg,
                            intakeAvg = weekIntakeAvg,
                            exerciseTotal = weekExercise,
                            exerciseCount = weekExerciseEntries.size,
                            activeDays = weekActiveDays,
                            target = target,
                            compareText = weekCompareText,
                            currentWeight = profile.weightKg,
                            targetWeight = profile.targetWeightKg,
                            goalLabel = profile.goal.label
                        )
                    )
                    if (!ok) onMessage("生成分享图片失败")
                }
            )
        }
        item {
            NutritionReportCard(report = report)
        }
        item {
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
                        text = "近 $periodDays 天日均营养素",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    MacroBar(
                        label = "蛋白质",
                        value = avgProtein,
                        target = macroTargets.proteinG,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    MacroBar(
                        label = "碳水化合物",
                        value = avgCarbs,
                        target = macroTargets.carbsG,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    MacroBar(
                        label = "脂肪",
                        value = avgFat,
                        target = macroTargets.fatG,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        } else {
        // 身体数据置顶，方便快速找到记录体重与围度的入口
        item { SectionLabel("身体数据") }
        item {
            WeightCard(
                weights = weights,
                currentWeightKg = profile.weightKg,
                onRecordClick = {
                    weightDialogOriginalDate = null
                    weightDialogDate = CalorieCalculator.todayDate()
                },
                onEditRecord = { date ->
                    weightDialogOriginalDate = date
                    weightDialogDate = date
                },
                onDeleteRecord = onDeleteWeight
            )
        }
        item {
            BodyCard(
                records = bodyRecords,
                onRecordClick = {
                    bodyDialogOriginalDate = null
                    bodyDialogDate = CalorieCalculator.todayDate()
                },
                onEditRecord = { date ->
                    bodyDialogOriginalDate = date
                    bodyDialogDate = date
                },
                onDeleteRecord = onDeleteBody
            )
        }
        item { SectionLabel("饮食构成") }
        item {
            MealShareCard(
                mealTotals = mealTotals,
                totalKcal = mealTotalKcal
            )
        }
        item {
            NutrientSourceCard(
                sources = nutrientSources,
                periodDays = periodDays,
                selectedTab = nutrientTab,
                onSelectTab = { nutrientTab = it }
            )
        }
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "最近记录",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (recent.isEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "还没有饮食记录，去“今日”页面添加吧",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        recent.forEachIndexed { index, entry ->
                            if (index > 0) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            } else {
                                Spacer(Modifier.height(8.dp))
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(entry.emoji, fontSize = 18.sp, modifier = Modifier.decorativeEmoji())
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = entry.foodName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "${CalorieCalculator.friendlyDate(entry.date)} · ${entry.meal.label} · ${formatGrams(entry.grams)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${entry.kcal} 千卡",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }

    weightDialogDate?.let { date ->
        WeightDialog(
            initialDate = date,
            originalDate = weightDialogOriginalDate,
            fallbackWeight = weights.lastOrNull()?.weightKg ?: profile.weightKg,
            records = weights,
            onDismiss = {
                weightDialogDate = null
                weightDialogOriginalDate = null
            },
            onConfirm = { weight, pickedDate ->
                onRecordWeight(weight, pickedDate, weightDialogOriginalDate)
                weightDialogDate = null
                weightDialogOriginalDate = null
            }
        )
    }

    bodyDialogDate?.let { date ->
        BodyDialog(
            initialDate = date,
            originalDate = bodyDialogOriginalDate,
            records = bodyRecords,
            onDismiss = {
                bodyDialogDate = null
                bodyDialogOriginalDate = null
            },
            onConfirm = { bodyFat, waist, hip, chest, pickedDate ->
                onRecordBody(bodyFat, waist, hip, chest, pickedDate, bodyDialogOriginalDate)
                bodyDialogDate = null
                bodyDialogOriginalDate = null
            }
        )
    }

    selectedChartDate?.let { date ->
        DayDetailDialog(
            date = date,
            entries = entries,
            exercises = exercises,
            target = target,
            onDismiss = { selectedChartDate = null },
            onOpenDay = {
                selectedChartDate = null
                onOpenDate(date)
            }
        )
    }
}

@Composable
private fun DayDetailDialog(
    date: String,
    entries: List<FoodEntry>,
    exercises: List<ExerciseEntry>,
    target: Int,
    onDismiss: () -> Unit,
    onOpenDay: () -> Unit
) {
    val dayEntries = entries.filter { it.date == date }
    val intake = dayEntries.sumOf { it.kcal }
    val exercise = exercises.filter { it.date == date }.sumOf { it.kcal }
    val net = (intake - exercise).coerceAtLeast(0)
    val protein = dayEntries.sumOf { it.protein.toDouble() }.toFloat()
    val carbs = dayEntries.sumOf { it.carbs.toDouble() }.toFloat()
    val fat = dayEntries.sumOf { it.fat.toDouble() }.toFloat()
    val status = when {
        dayEntries.isEmpty() && exercise == 0 -> "未记录"
        net > target -> "超出目标 ${net - target} 千卡"
        else -> "距目标 ${target - net} 千卡"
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
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = CalorieCalculator.friendlyDate(date),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = status,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (net > target && dayEntries.isNotEmpty()) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                DayDetailRow("净摄入", "$net 千卡")
                DayDetailRow("摄入", "$intake 千卡")
                if (exercise > 0) DayDetailRow("运动抵扣", "-$exercise 千卡")
                DayDetailRow("每日目标", "$target 千卡")
                DayDetailRow("记录条数", "${dayEntries.size} 条")
                if (dayEntries.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    DayDetailRow(
                        "蛋白质 / 碳水 / 脂肪",
                        "${formatDecimal(protein)}g / ${formatDecimal(carbs)}g / ${formatDecimal(fat)}g"
                    )
                    MealType.entries.forEach { meal ->
                        val kcal = dayEntries.filter { it.meal == meal }.sumOf { it.kcal }
                        if (kcal > 0) DayDetailRow(meal.label, "$kcal 千卡")
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("关闭") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = onOpenDay, shape = RoundedCornerShape(12.dp)) {
                        Text("查看当日记录")
                    }
                }
            }
        }
    }
}

@Composable
private fun DayDetailRow(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

private data class NutrientSource(
    val foodName: String,
    val emoji: String,
    val protein: Float,
    val carbs: Float,
    val fat: Float
)

private class NutrientTab(
    val label: String,
    val color: Color,
    val value: (NutrientSource) -> Float
)

@Composable
private fun mealColor(meal: MealType): Color = when (meal) {
    MealType.BREAKFAST -> LocalAppColors.current.mealBreakfast
    MealType.LUNCH -> LocalAppColors.current.mealLunch
    MealType.DINNER -> LocalAppColors.current.mealDinner
    MealType.SNACK -> LocalAppColors.current.mealSnack
}

@Composable
private fun MealShareCard(
    mealTotals: List<Pair<MealType, Int>>,
    totalKcal: Int
) {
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
                Text(
                    text = "餐次能量占比",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "共 $totalKcal 千卡",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (totalKcal <= 0) {
                Text(
                    text = "周期内还没有饮食记录，去“今日”页面添加吧",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp)),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    mealTotals.forEach { (meal, kcal) ->
                        if (kcal > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(kcal.toFloat())
                                    .fillMaxHeight()
                                    .background(mealColor(meal))
                            )
                        }
                    }
                }
                mealTotals.forEach { (meal, kcal) ->
                    val pct = kcal * 100f / totalKcal
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(mealColor(meal))
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${meal.label}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "$kcal 千卡",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${formatDecimal(pct)}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = mealColor(meal)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NutrientChip(
    label: String,
    selected: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) color else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun NutrientSourceCard(
    sources: List<NutrientSource>,
    periodDays: Int,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    val tabs = listOf(
        NutrientTab("蛋白质", MaterialTheme.colorScheme.tertiary) { it.protein },
        NutrientTab("碳水化合物", MaterialTheme.colorScheme.secondary) { it.carbs },
        NutrientTab("脂肪", MaterialTheme.colorScheme.primary) { it.fat }
    )
    val activeIndex = selectedTab.coerceIn(0, tabs.lastIndex)
    val tab = tabs[activeIndex]
    val sorted = sources
        .map { it to tab.value(it) }
        .filter { it.second > 0f }
        .sortedByDescending { it.second }
    val total = sorted.sumOf { it.second.toDouble() }.toFloat()
    val top = sorted.take(5)
    val restTotal = sorted.drop(5).sumOf { it.second.toDouble() }.toFloat()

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
                Text(
                    text = "营养素来源分布",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "近 $periodDays 天",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEachIndexed { index, item ->
                    NutrientChip(
                        label = item.label,
                        selected = index == activeIndex,
                        color = item.color,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        onClick = { onSelectTab(index) }
                    )
                }
            }
            if (sorted.isEmpty() || total <= 0f) {
                Text(
                    text = "周期内还没有饮食记录，去“今日”页面添加吧",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = formatDecimal(total),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = tab.color
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "g · 日均 ${formatDecimal(total / periodDays)}g",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
                top.forEach { (source, amount) ->
                    val pct = amount / total * 100f
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(source.emoji, fontSize = 14.sp, modifier = Modifier.decorativeEmoji())
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = source.foodName,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${formatDecimal(amount)}g",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${formatDecimal(pct)}%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = tab.color
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (amount / total).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = tab.color,
                            trackColor = tab.color.copy(alpha = 0.22f),
                            gapSize = 0.dp,
                            drawStopIndicator = {}
                        )
                    }
                }
                if (restTotal > 0f) {
                    val pct = restTotal / total * 100f
                    Text(
                        text = "其他 ${sorted.size - top.size} 种食物：${formatDecimal(restTotal)}g · ${formatDecimal(pct)}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PeriodCompareCard(
    periodDays: Int,
    curIntakeAvg: Int,
    prevIntakeAvg: Int,
    curExerciseAvg: Int,
    prevExerciseAvg: Int,
    curNetAvg: Int,
    prevNetAvg: Int,
    curActiveDays: Int,
    prevActiveDays: Int,
    hasPrevData: Boolean
) {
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
                Text(
                    text = "周期对比",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "近 $periodDays 天 vs 前 $periodDays 天",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "指标",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "本周期",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(76.dp)
                    )
                    Text(
                        text = "上周期",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(76.dp)
                    )
                }
                CompareRow("日均摄入", "$curIntakeAvg", "$prevIntakeAvg")
                CompareRow("日均运动", "$curExerciseAvg", "$prevExerciseAvg")
                CompareRow("日均净摄入", "$curNetAvg", "$prevNetAvg")
                CompareRow("记录天数", "$curActiveDays 天", "$prevActiveDays 天")
            }
            if (!hasPrevData) {
                Text(
                    text = "上一周期还没有记录，连续记录一段时间后就能看到对比。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val delta = curIntakeAvg - prevIntakeAvg
                val pctText = if (prevIntakeAvg > 0) {
                    val pct = delta * 100f / prevIntakeAvg
                    "（${if (delta >= 0) "+" else ""}${formatDecimal(pct)}%）"
                } else {
                    ""
                }
                val deltaText = when {
                    delta > 0 -> "日均摄入较上周期 +$delta 千卡$pctText"
                    delta < 0 -> "日均摄入较上周期 $delta 千卡$pctText"
                    else -> "日均摄入与上周期持平"
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = deltaText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompareRow(label: String, current: String, previous: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = current,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.End,
            modifier = Modifier.width(76.dp)
        )
        Text(
            text = previous,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.width(76.dp)
        )
    }
}

@Composable
private fun WeightCard(
    weights: List<WeightRecord>,
    currentWeightKg: Float,
    onRecordClick: () -> Unit,
    onEditRecord: (String) -> Unit,
    onDeleteRecord: (String) -> Unit
) {
    val latest = weights.lastOrNull()
    val first = weights.firstOrNull()
    var showHistory by rememberSaveable { mutableStateOf(false) }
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
                Text(
                    text = "体重趋势",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    onClick = onRecordClick,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("记录体重")
                }
            }
            if (latest == null) {
                Text(
                    text = "还没有体重记录，可记录当前体重或选择日期补记（资料中的体重为 ${formatDecimal(currentWeightKg)} kg）",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onRecordClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("记录体重")
                }
            } else {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = formatDecimal(latest.weightKg),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "kg",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    Spacer(Modifier.weight(1f))
                    val diff = latest.weightKg - (first?.weightKg ?: latest.weightKg)
                    val diffText = when {
                        weights.size <= 1 -> "首次记录"
                        diff > 0.05f -> "较首次 +${formatDecimal(diff)} kg"
                        diff < -0.05f -> "较首次 ${formatDecimal(diff)} kg"
                        else -> "较首次持平"
                    }
                    Text(
                        text = "$diffText · 共 ${weights.size} 次",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                WeightChart(weights = weights.takeLast(14))
                Text(
                    text = "最近记录：${CalorieCalculator.friendlyDate(latest.date)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = { showHistory = !showHistory }) {
                    Text(if (showHistory) "收起记录" else "管理全部记录（${weights.size}）")
                }
                if (showHistory) {
                    Text(
                        text = "点击记录可修改日期或数值",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    weights.sortedByDescending { it.date }.forEach { record ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onEditRecord(record.date) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${CalorieCalculator.friendlyDate(record.date)} · ${formatDecimal(record.weightKg)} kg",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onDeleteRecord(record.date) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "删除 ${record.date} 体重记录",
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
}

@Composable
internal fun WeightDialog(
    initialDate: String,
    originalDate: String?,
    fallbackWeight: Float,
    records: List<WeightRecord>,
    onDismiss: () -> Unit,
    onConfirm: (Float, String) -> Unit
) {
    var date by remember(initialDate) { mutableStateOf(initialDate) }
    val existing = records.firstOrNull { it.date == date }
    var weightText by remember(initialDate, date) {
        mutableStateOf(formatDecimal(existing?.weightKg ?: fallbackWeight))
    }
    val weight = weightText.toFloatOrNull()
    val valid = weight != null && weight in 25f..300f
    val today = CalorieCalculator.todayDate()
    val title = if (date == today) "记录今日体重" else "记录 ${CalorieCalculator.friendlyDate(date)} 体重"
    val desc = when {
        originalDate != null && originalDate != date ->
            "保存后会把原日期记录移动到 ${CalorieCalculator.friendlyDate(date)}"
        date == today -> "保存后会自动同步到“我的”资料，并更新 BMI 与热量推荐"
        originalDate != null -> "正在编辑已有记录，同一天重复保存会覆盖"
        else -> "补记往期体重；同一天重复记录会覆盖"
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
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = desc,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                DatePickerField(
                    date = date,
                    onDateChange = { date = it },
                    label = "记录日期"
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { input ->
                        val filtered = input.filter { it.isDigit() || it == '.' }
                        val dot = filtered.indexOf('.')
                        weightText = if (dot < 0) {
                            filtered.take(5)
                        } else {
                            filtered.substring(0, dot + 1) +
                                filtered.substring(dot + 1).filter(Char::isDigit).take(1)
                        }
                    },
                    label = { Text("体重") },
                    suffix = { Text("kg") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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
                        onClick = { onConfirm(weight ?: fallbackWeight, date) },
                        enabled = valid,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("保存")
                    }
                }
            }
        }
    }
}

@Composable
private fun NutritionReportCard(report: NutritionReport) {
    val appColors = LocalAppColors.current
    val gradeColor = when (report.grade) {
        "优秀" -> appColors.gradeExcellent
        "良好" -> appColors.gradeGood
        "及格" -> appColors.gradePass
        else -> MaterialTheme.colorScheme.error
    }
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
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (report.days == 7) "营养周报" else "营养月报",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "近 ${report.days} 天综合营养评分",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (report.recordedDays > 0) {
                    Column(horizontalAlignment = Alignment.End) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "${report.totalScore}",
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = gradeColor
                            )
                            Text(
                                text = " 分",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }
                        Text(
                            text = report.grade,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = gradeColor
                        )
                    }
                }
            }
            if (report.recordedDays == 0) {
                Text(
                    text = report.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = report.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                report.items.forEach { item ->
                    val fraction = if (item.maxScore <= 0) 0f else item.score.toFloat() / item.maxScore
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${item.score}/${item.maxScore}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = gradeColor
                            )
                        }
                        LinearProgressIndicator(
                            progress = { fraction.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = gradeColor,
                            trackColor = gradeColor.copy(alpha = 0.22f),
                            gapSize = 0.dp,
                            drawStopIndicator = {}
                        )
                        Text(
                            text = item.detail,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (report.suggestions.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    Text(
                        text = "改善建议",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    report.suggestions.forEach { suggestion ->
                        Row {
                            Text(
                                text = "· ",
                                style = MaterialTheme.typography.bodySmall,
                                color = gradeColor
                            )
                            Text(
                                text = suggestion,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class BodyMetricOption(
    val label: String,
    val unit: String,
    val value: (BodyRecord) -> Float?
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BodyCard(
    records: List<BodyRecord>,
    onRecordClick: () -> Unit,
    onEditRecord: (String) -> Unit,
    onDeleteRecord: (String) -> Unit
) {
    val metrics = remember {
        listOf(
            BodyMetricOption("体脂率", "%") { it.bodyFatPct },
            BodyMetricOption("腰围", "cm") { it.waistCm },
            BodyMetricOption("臀围", "cm") { it.hipCm },
            BodyMetricOption("胸围", "cm") { it.chestCm }
        )
    }
    var selectedMetric by rememberSaveable { mutableStateOf(0) }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    val metric = metrics[selectedMetric.coerceIn(0, metrics.lastIndex)]
    val points = records.mapNotNull { record ->
        metric.value(record)?.let { value -> record.date to value }
    }
    val latest = records.lastOrNull()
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
                Text(
                    text = "身体围度与体脂",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    onClick = onRecordClick,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("记录数据")
                }
            }
            if (records.isEmpty()) {
                Text(
                    text = "还没有围度或体脂记录，可记录腰围、臀围、胸围与体脂率，便于观察变化趋势",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onRecordClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("记录围度与体脂")
                }
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    metrics.forEachIndexed { index, option ->
                        FilterChip(
                            selected = selectedMetric == index,
                            onClick = { selectedMetric = index },
                            label = { Text(option.label) }
                        )
                    }
                }
                val latestValue = points.lastOrNull()?.second
                if (latestValue != null) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = formatDecimal(latestValue),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = metric.unit,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        Spacer(Modifier.weight(1f))
                        val firstValue = points.firstOrNull()?.second
                        val diffText = when {
                            points.size <= 1 || firstValue == null -> "首次记录"
                            abs(latestValue - firstValue) < 0.05f -> "较首次持平"
                            latestValue > firstValue -> "较首次 +${formatDecimal(latestValue - firstValue)} ${metric.unit}"
                            else -> "较首次 ${formatDecimal(latestValue - firstValue)} ${metric.unit}"
                        }
                        Text(
                            text = diffText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (points.size >= 2) {
                        BodyMetricChart(
                            points = points.takeLast(14),
                            description = "${metric.label}趋势图，共 ${points.size} 条记录，最近 ${formatDecimal(latestValue)} ${metric.unit}"
                        )
                    } else {
                        Text(
                            text = "至少记录 2 次后可查看趋势曲线",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Text(
                        text = "暂无${metric.label}记录，可点击上方按钮补充",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (latest != null) {
                    val summaryParts = buildList {
                        latest.bodyFatPct?.let { add("体脂率 ${formatDecimal(it)}%") }
                        latest.waistCm?.let { add("腰围 ${formatDecimal(it)}cm") }
                        latest.hipCm?.let { add("臀围 ${formatDecimal(it)}cm") }
                        latest.chestCm?.let { add("胸围 ${formatDecimal(it)}cm") }
                        val waist = latest.waistCm
                        val hip = latest.hipCm
                        if (waist != null && hip != null && hip > 0f) {
                            add("腰臀比 ${String.format(java.util.Locale.US, "%.2f", waist / hip)}")
                        }
                    }
                    if (summaryParts.isNotEmpty()) {
                        Text(
                            text = "最近记录（${CalorieCalculator.friendlyDate(latest.date)}）：${summaryParts.joinToString(" · ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(onClick = { showHistory = !showHistory }) {
                    Text(if (showHistory) "收起记录" else "管理全部记录（${records.size}）")
                }
                if (showHistory) {
                    Text(
                        text = "点击记录可修改日期或数值",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    records.sortedByDescending { it.date }.forEach { record ->
                        val parts = buildList {
                            record.bodyFatPct?.let { add("体脂 ${formatDecimal(it)}%") }
                            record.waistCm?.let { add("腰围 ${formatDecimal(it)}cm") }
                            record.hipCm?.let { add("臀围 ${formatDecimal(it)}cm") }
                            record.chestCm?.let { add("胸围 ${formatDecimal(it)}cm") }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onEditRecord(record.date) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${CalorieCalculator.friendlyDate(record.date)} · ${parts.joinToString(" ")}",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onDeleteRecord(record.date) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "删除 ${record.date} 身体数据记录",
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
}

@Composable
internal fun BodyDialog(
    initialDate: String,
    originalDate: String?,
    records: List<BodyRecord>,
    onDismiss: () -> Unit,
    onConfirm: (Float?, Float?, Float?, Float?, String) -> Unit
) {
    var date by remember(initialDate) { mutableStateOf(initialDate) }
    val existing = records.firstOrNull { it.date == date }
    var fatText by remember(initialDate, date) {
        mutableStateOf(existing?.bodyFatPct?.let { formatDecimal(it) } ?: "")
    }
    var waistText by remember(initialDate, date) {
        mutableStateOf(existing?.waistCm?.let { formatDecimal(it) } ?: "")
    }
    var hipText by remember(initialDate, date) {
        mutableStateOf(existing?.hipCm?.let { formatDecimal(it) } ?: "")
    }
    var chestText by remember(initialDate, date) {
        mutableStateOf(existing?.chestCm?.let { formatDecimal(it) } ?: "")
    }
    val fatValue = fatText.toFloatOrNull()
    val waistValue = waistText.toFloatOrNull()
    val hipValue = hipText.toFloatOrNull()
    val chestValue = chestText.toFloatOrNull()
    val fatInvalid = fatText.isNotEmpty() && (fatValue == null || fatValue !in 3f..70f)
    val waistInvalid = waistText.isNotEmpty() && (waistValue == null || waistValue !in 30f..200f)
    val hipInvalid = hipText.isNotEmpty() && (hipValue == null || hipValue !in 30f..200f)
    val chestInvalid = chestText.isNotEmpty() && (chestValue == null || chestValue !in 30f..200f)
    val hasInput = fatText.isNotBlank() || waistText.isNotBlank() ||
        hipText.isNotBlank() || chestText.isNotBlank()
    val canSave = hasInput && !fatInvalid && !waistInvalid && !hipInvalid && !chestInvalid
    val today = CalorieCalculator.todayDate()
    val title = if (date == today) "记录今日身体数据" else "记录 ${CalorieCalculator.friendlyDate(date)} 身体数据"
    val desc = when {
        originalDate != null && originalDate != date ->
            "保存后会把原日期记录移动到 ${CalorieCalculator.friendlyDate(date)}"
        originalDate != null -> "正在编辑已有记录，同一天重复保存会覆盖"
        else -> "各项可留空，只填写该日测得的指标；同一天重复记录会覆盖"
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = desc,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                DatePickerField(
                    date = date,
                    onDateChange = { date = it },
                    label = "记录日期"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = fatText,
                        onValueChange = { fatText = sanitizeDecimalInput(it) },
                        label = { Text("体脂率") },
                        suffix = { Text("%") },
                        singleLine = true,
                        isError = fatInvalid,
                        supportingText = if (fatInvalid) {
                            { Text("3–70") }
                        } else {
                            null
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = waistText,
                        onValueChange = { waistText = sanitizeDecimalInput(it) },
                        label = { Text("腰围") },
                        suffix = { Text("cm") },
                        singleLine = true,
                        isError = waistInvalid,
                        supportingText = if (waistInvalid) {
                            { Text("30–200") }
                        } else {
                            null
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = hipText,
                        onValueChange = { hipText = sanitizeDecimalInput(it) },
                        label = { Text("臀围") },
                        suffix = { Text("cm") },
                        singleLine = true,
                        isError = hipInvalid,
                        supportingText = if (hipInvalid) {
                            { Text("30–200") }
                        } else {
                            null
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = chestText,
                        onValueChange = { chestText = sanitizeDecimalInput(it) },
                        label = { Text("胸围") },
                        suffix = { Text("cm") },
                        singleLine = true,
                        isError = chestInvalid,
                        supportingText = if (chestInvalid) {
                            { Text("30–200") }
                        } else {
                            null
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onConfirm(
                                fatValue?.takeIf { it in 3f..70f },
                                waistValue?.takeIf { it in 30f..200f },
                                hipValue?.takeIf { it in 30f..200f },
                                chestValue?.takeIf { it in 30f..200f },
                                date
                            )
                        },
                        enabled = canSave,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("保存")
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklySummaryCard(
    dateRange: String,
    weekNetAvg: Int,
    target: Int,
    weekIntakeAvg: Int,
    weekExercise: Int,
    weekExerciseCount: Int,
    weekActiveDays: Int,
    weekElapsed: Int,
    compareText: String,
    onShare: () -> Unit
) {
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "本周摘要",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "$dateRange · 已过 $weekElapsed 天",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onShare,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("分享图片")
                }
            }
            StatCardsRow(
                stats = listOf(
                    StatCardData("日均净摄入", "$weekNetAvg", "千卡", "目标 $target"),
                    StatCardData("运动消耗", "$weekExercise", "千卡", "$weekExerciseCount 次"),
                    StatCardData("记录天数", "$weekActiveDays", "天")
                )
            )
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = compareText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "日均摄入 $weekIntakeAvg 千卡 · 净摄入 = 摄入 − 运动",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}
