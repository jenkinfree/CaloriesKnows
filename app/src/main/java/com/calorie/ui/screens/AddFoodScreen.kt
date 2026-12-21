package com.calorie.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.calorie.data.FoodCombo
import com.calorie.data.FoodDatabase
import com.calorie.data.FoodItem
import com.calorie.data.MealType
import com.calorie.ui.components.AmountDialog
import com.calorie.ui.components.decorativeEmoji
import com.calorie.ui.components.formatDecimal
import com.calorie.ui.components.formatGrams
import com.calorie.ui.theme.LocalAppColors
import com.calorie.util.PinyinMatcher
import kotlin.math.roundToInt

/** 最近常吃条目：携带上次记录的克数，便于点按直接按原份量记入 */
data class RecentFoodItem(val food: FoodItem, val grams: Float)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddFoodScreen(
    initialMeal: MealType,
    customFoods: List<FoodItem>,
    snackbarHostState: SnackbarHostState,
    recentFoods: List<RecentFoodItem> = emptyList(),
    favoriteFoods: List<FoodItem> = emptyList(),
    combos: List<FoodCombo> = emptyList(),
    onBack: () -> Unit,
    onAdd: (FoodItem, Float, MealType) -> Unit,
    onToggleFavorite: (String) -> Unit = {},
    onAddCombo: (FoodCombo, MealType) -> Unit = { _, _ -> },
    onDeleteCombo: (String) -> Unit = {},
    onCreateCustom: (String, String, Int, Float, Float, Float) -> FoodItem,
    onDeleteCustom: (String) -> Unit
) {
    var meal by rememberSaveable { mutableStateOf(initialMeal) }
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(FoodDatabase.CATEGORY_ALL) }
    var nutrientFilter by rememberSaveable { mutableStateOf(FoodFilter.ALL) }
    var sortMode by rememberSaveable { mutableStateOf(FoodSort.DEFAULT) }
    var addedCount by rememberSaveable { mutableStateOf(0) }
    var lastAddedId by rememberSaveable { mutableStateOf("") }
    var lastAddedGrams by rememberSaveable { mutableStateOf(0f) }
    var pendingFood by remember { mutableStateOf<FoodItem?>(null) }
    var pendingCombo by remember { mutableStateOf<FoodCombo?>(null) }
    var showCustomDialog by remember { mutableStateOf(false) }
    var customNamePreset by remember { mutableStateOf("") }
    var showFilterSheet by remember { mutableStateOf(false) }
    val favoriteIds = remember(favoriteFoods) { favoriteFoods.map { it.id }.toSet() }

    val allFoods = remember(customFoods) { customFoods + FoodDatabase.foods }
    val lastAddedFood = remember(lastAddedId, allFoods) { allFoods.firstOrNull { it.id == lastAddedId } }
    val trimmedQuery = query.trim()
    val filterActive = nutrientFilter != FoodFilter.ALL || sortMode != FoodSort.DEFAULT
    val filterSummary = buildList {
        if (nutrientFilter != FoodFilter.ALL) add(nutrientFilter.label)
        if (sortMode != FoodSort.DEFAULT) add(sortMode.label)
    }.joinToString(" · ").ifEmpty { "筛选" }
    val filtered = remember(allFoods, category, query, nutrientFilter, sortMode) {
        val q = query.trim()
        val matched = allFoods.filter { food ->
            // 输入关键词时在全部食物中搜索，避免被当前分类限制而搜不到
            val matchCategory = if (q.isNotEmpty()) {
                true
            } else when (category) {
                FoodDatabase.CATEGORY_ALL -> true
                FoodDatabase.CATEGORY_CUSTOM -> food.isCustom
                else -> !food.isCustom && food.category == category
            }
            val matchFilter = when (nutrientFilter) {
                FoodFilter.ALL -> true
                FoodFilter.LOW_CAL -> food.kcalPer100g <= LOW_CAL_MAX
                FoodFilter.HIGH_PROTEIN -> food.proteinPer100g >= HIGH_PROTEIN_MIN
                FoodFilter.LOW_FAT -> food.fatPer100g <= LOW_FAT_MAX
            }
            matchCategory && matchFilter
        }.mapNotNull { food ->
            val score = PinyinMatcher.score(food.name, q)
            if (score >= 0) food to score else null
        }
        val byScore = if (q.isEmpty()) matched else matched.sortedBy { it.second }
        when (sortMode) {
            FoodSort.DEFAULT -> byScore.map { it.first }
            FoodSort.KCAL_ASC -> byScore
                .sortedWith(compareBy<Pair<FoodItem, Int>> { it.second }.thenBy { it.first.kcalPer100g })
                .map { it.first }
            FoodSort.KCAL_DESC -> byScore
                .sortedWith(compareBy<Pair<FoodItem, Int>> { it.second }.thenByDescending { it.first.kcalPer100g })
                .map { it.first }
            FoodSort.PROTEIN_DESC -> byScore
                .sortedWith(compareBy<Pair<FoodItem, Int>> { it.second }.thenByDescending { it.first.proteinPer100g })
                .map { it.first }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (addedCount > 0) "添加食物（已加 $addedCount 项）" else "添加食物",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    if (addedCount > 0) {
                        TextButton(onClick = onBack) {
                            Text("完成", fontWeight = FontWeight.SemiBold)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                icon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                text = { Text("自定义食物") },
                onClick = {
                    customNamePreset = ""
                    showCustomDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // 餐次选择
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(MealType.entries) { item ->
                    FilterChip(
                        selected = meal == item,
                        onClick = { meal = item },
                        label = { Text("${item.emoji} ${item.label}") }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            // 搜索框
            OutlinedTextField(
                value = query,
                onValueChange = { query = it.take(20) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                placeholder = { Text("搜索名称 / 拼音 / 首字母") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "清除")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )
            Spacer(Modifier.height(10.dp))
            // 分类选择
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(FoodDatabase.categories) { item ->
                    FilterChip(
                        selected = category == item,
                        onClick = { category = item },
                        label = { Text(item) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            // 计数 + 筛选/排序入口（点击弹出底部面板）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (trimmedQuery.isNotEmpty() && category != FoodDatabase.CATEGORY_ALL) {
                        "在全部食物中搜索，共 ${filtered.size} 种"
                    } else {
                        "共 ${filtered.size} 种食物 · 数值为每 100 克含量"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                FilterChip(
                    selected = filterActive,
                    onClick = { showFilterSheet = true },
                    label = { Text(if (filterActive) "已筛选" else "筛选") },
                    trailingIcon = {
                        Icon(
                            Icons.Rounded.ArrowDropDown,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
            }
            if (filterActive) {
                Text(
                    text = "当前条件：$filterSummary",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 2.dp)
                )
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (query.isBlank() &&
                    category == FoodDatabase.CATEGORY_ALL &&
                    nutrientFilter == FoodFilter.ALL &&
                    sortMode == FoodSort.DEFAULT
                ) {
                    if (lastAddedFood != null && lastAddedGrams > 0f) {
                        item {
                            Surface(
                                onClick = {
                                    onAdd(lastAddedFood, lastAddedGrams, meal)
                                    addedCount++
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = "再来一份 ${lastAddedFood.emoji} ${lastAddedFood.name} · ${formatGrams(lastAddedGrams)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                    if (favoriteFoods.isNotEmpty()) {
                        item {
                            QuickFoodSection(
                                title = "我的收藏",
                                foods = favoriteFoods,
                                onPick = { pendingFood = it }
                            )
                        }
                    }
                    if (combos.isNotEmpty()) {
                        item {
                            ComboQuickSection(
                                combos = combos,
                                onPick = { pendingCombo = it }
                            )
                        }
                    }
                    if (recentFoods.isNotEmpty()) {
                        item {
                            RecentFoodQuickSection(
                                items = recentFoods,
                                onPick = { item ->
                                    onAdd(item.food, item.grams, meal)
                                    lastAddedId = item.food.id
                                    lastAddedGrams = item.grams
                                    addedCount++
                                }
                            )
                        }
                    }
                }
                if (filtered.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("🔍", fontSize = 32.sp, modifier = Modifier.decorativeEmoji())
                            Text(
                                text = if (trimmedQuery.isNotEmpty()) "没有找到「$trimmedQuery」" else "没有找到相关食物",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "换个关键词或调整筛选条件，也可以直接创建自定义食物",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (trimmedQuery.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Button(
                                    onClick = {
                                        customNamePreset = trimmedQuery.take(20)
                                        showCustomDialog = true
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("创建「${trimmedQuery.take(20)}」")
                                }
                                TextButton(onClick = { showCustomDialog = true; customNamePreset = "" }) {
                                    Text("手动填写")
                                }
                            } else {
                                TextButton(onClick = { customNamePreset = ""; showCustomDialog = true }) {
                                    Text("添加自定义食物")
                                }
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { food ->
                        FoodRow(
                            food = food,
                            isFavorite = food.id in favoriteIds,
                            onClick = { pendingFood = food },
                            onToggleFavorite = { onToggleFavorite(food.id) },
                            onDeleteCustom = if (food.isCustom) {
                                { onDeleteCustom(food.id) }
                            } else null
                        )
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(onDismissRequest = { showFilterSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "营养筛选",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FoodFilter.entries.forEach { item ->
                        FilterChip(
                            selected = nutrientFilter == item,
                            onClick = { nutrientFilter = item },
                            label = { Text(item.label) }
                        )
                    }
                }
                Text(
                    text = "低卡 ≤ $LOW_CAL_MAX 千卡 · 高蛋白 ≥ ${HIGH_PROTEIN_MIN.toInt()}g · 低脂 ≤ ${LOW_FAT_MAX.toInt()}g（均为每 100 克）",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "排序方式",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FoodSort.entries.forEach { mode ->
                        FilterChip(
                            selected = sortMode == mode,
                            onClick = { sortMode = mode },
                            label = { Text(mode.label) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            nutrientFilter = FoodFilter.ALL
                            sortMode = FoodSort.DEFAULT
                        }
                    ) {
                        Text("重置")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { showFilterSheet = false },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("完成")
                    }
                }
            }
        }
    }

    pendingFood?.let { food ->
        AmountDialog(
            food = food,
            meal = meal,
            initialGrams = if (food.id == lastAddedId && lastAddedGrams > 0f) lastAddedGrams else 100f,
            onDismiss = { pendingFood = null },
            onConfirm = { grams ->
                onAdd(food, grams, meal)
                pendingFood = null
                lastAddedId = food.id
                lastAddedGrams = grams
                addedCount++
            }
        )
    }

    if (showCustomDialog) {
        CustomFoodDialog(
            existingNames = allFoods.map { it.name.trim() }.toSet(),
            initialName = customNamePreset,
            onDismiss = { showCustomDialog = false },
            onSave = { name, emoji, kcal, protein, carbs, fat ->
                onCreateCustom(name, emoji, kcal, protein, carbs, fat)
                showCustomDialog = false
                query = ""
                category = FoodDatabase.CATEGORY_CUSTOM
            }
        )
    }

    pendingCombo?.let { combo ->
        ComboDialog(
            combo = combo,
            meal = meal,
            onDismiss = { pendingCombo = null },
            onDelete = {
                onDeleteCombo(combo.id)
                pendingCombo = null
            },
            onConfirm = {
                onAddCombo(combo, meal)
                pendingCombo = null
                lastAddedId = ""
                lastAddedGrams = 0f
                addedCount += combo.items.size
            }
        )
    }
}

@Composable
private fun QuickFoodSection(
    title: String,
    foods: List<FoodItem>,
    onPick: (FoodItem) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(foods, key = { it.id }) { food ->
                Surface(
                    onClick = { onPick(food) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(food.emoji, fontSize = 20.sp, modifier = Modifier.decorativeEmoji())
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = food.name,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(min = 80.dp, max = 120.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentFoodQuickSection(
    items: List<RecentFoodItem>,
    onPick: (RecentFoodItem) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "最近常吃 · 点按按上次份量记入",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items, key = { it.food.id }) { item ->
                Surface(
                    onClick = { onPick(item) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(item.food.emoji, fontSize = 20.sp, modifier = Modifier.decorativeEmoji())
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = item.food.name,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(min = 80.dp, max = 120.dp)
                        )
                        Text(
                            text = formatGrams(item.grams),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ComboQuickSection(
    combos: List<FoodCombo>,
    onPick: (FoodCombo) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "我的组合",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(combos, key = { it.id }) { combo ->
                val kcal = combo.items.sumOf { (it.kcalPer100g * it.grams / 100f).roundToInt() }
                Surface(
                    onClick = { onPick(combo) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(combo.emoji, fontSize = 20.sp, modifier = Modifier.decorativeEmoji())
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = combo.name,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(min = 80.dp, max = 120.dp)
                        )
                        Text(
                            text = "共 $kcal 千卡",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ComboDialog(
    combo: FoodCombo,
    meal: MealType,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onConfirm: () -> Unit
) {
    val totalKcal = combo.items.sumOf { (it.kcalPer100g * it.grams / 100f).roundToInt() }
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
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(combo.emoji, fontSize = 22.sp, modifier = Modifier.decorativeEmoji())
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = combo.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${combo.items.size} 项 · 共 $totalKcal 千卡",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = "将记入 ${meal.emoji} ${meal.label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                combo.items.forEach { item ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(item.emoji, fontSize = 16.sp, modifier = Modifier.decorativeEmoji())
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = item.foodName,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${formatDecimal(item.grams)}g",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${(item.kcalPer100g * item.grams / 100f).roundToInt()} 千卡",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDelete) {
                        Text("删除组合", color = MaterialTheme.colorScheme.error)
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("取消") }
                    Spacer(Modifier.width(6.dp))
                    Button(onClick = onConfirm, shape = RoundedCornerShape(12.dp)) {
                        Text("一键添加")
                    }
                }
            }
        }
    }
}

@Composable
private fun FoodRow(
    food: FoodItem,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDeleteCustom: (() -> Unit)?
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(food.emoji, fontSize = 22.sp, modifier = Modifier.decorativeEmoji())
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = food.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (food.isCustom) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "自定义",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Text(
                    text = "${food.kcalPer100g} 千卡/100g · 蛋白质 ${formatDecimal(food.proteinPer100g)}g · 碳水 ${formatDecimal(food.carbsPer100g)}g · 脂肪 ${formatDecimal(food.fatPer100g)}g",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = if (isFavorite) "取消收藏" else "收藏",
                    tint = if (isFavorite) LocalAppColors.current.favorite else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (onDeleteCustom != null) {
                IconButton(
                    onClick = onDeleteCustom,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "删除自定义食物",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                Icon(
                    Icons.Rounded.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
internal fun CustomFoodDialog(
    existingNames: Set<String>,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, Float, Float, Float) -> Unit,
    initialName: String = "",
    editingFood: FoodItem? = null
) {
    var name by remember { mutableStateOf(editingFood?.name ?: initialName) }
    var emoji by remember { mutableStateOf(editingFood?.emoji ?: "🍽️") }
    var kcalText by remember { mutableStateOf(editingFood?.kcalPer100g?.toString() ?: "") }
    var proteinText by remember {
        mutableStateOf(editingFood?.proteinPer100g?.let { formatDecimal(it) } ?: "")
    }
    var carbsText by remember {
        mutableStateOf(editingFood?.carbsPer100g?.let { formatDecimal(it) } ?: "")
    }
    var fatText by remember {
        mutableStateOf(editingFood?.fatPer100g?.let { formatDecimal(it) } ?: "")
    }

    val kcal = kcalText.toIntOrNull()
    val kcalInvalid = kcalText.isNotEmpty() && (kcal == null || kcal !in 0..900)
    val protein = proteinText.toFloatOrNull() ?: 0f
    val carbs = carbsText.toFloatOrNull() ?: 0f
    val fat = fatText.toFloatOrNull() ?: 0f
    val proteinInvalid = protein > 100f
    val carbsInvalid = carbs > 100f
    val fatInvalid = fat > 100f
    val macroSum = protein + carbs + fat
    val macroError = when {
        proteinInvalid || carbsInvalid || fatInvalid -> "每 100g 中蛋白质、碳水、脂肪各不能超过 100g"
        macroSum > 100.5f -> "蛋白质 + 碳水 + 脂肪合计 ${formatDecimal(macroSum)}g，超过每 100g 上限"
        else -> null
    }
    val nameDuplicate = name.trim().isNotEmpty() &&
        name.trim() in (existingNames - (editingFood?.name ?: ""))
    val valid = name.isNotBlank() && !nameDuplicate && kcal != null && kcal in 0..900 && macroError == null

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
                    text = if (editingFood != null) "编辑自定义食物" else "添加自定义食物",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (editingFood != null) {
                        "以下数值均为每 100 克含量；修改后仅影响之后添加的记录，已记录的历史条目保持不变"
                    } else {
                        "以下数值均为每 100 克含量"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = emoji,
                        onValueChange = { emoji = it.take(2) },
                        label = { Text("图标") },
                        singleLine = true,
                        modifier = Modifier.width(88.dp),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(20) },
                        label = { Text("食物名称") },
                        singleLine = true,
                        isError = nameDuplicate,
                        supportingText = if (nameDuplicate) {
                            { Text("已存在同名食物") }
                        } else {
                            null
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                OutlinedTextField(
                    value = kcalText,
                    onValueChange = { kcalText = it.filter(Char::isDigit).take(3) },
                    label = { Text("热量（千卡 / 100g）") },
                    singleLine = true,
                    isError = kcalInvalid,
                    supportingText = if (kcalInvalid) {
                        { Text("请输入 0–900 的整数") }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MacroInputField(
                        label = "蛋白质 g",
                        value = proteinText,
                        onValueChange = { proteinText = filterDecimal(it) },
                        isError = proteinInvalid,
                        modifier = Modifier.weight(1f)
                    )
                    MacroInputField(
                        label = "碳水 g",
                        value = carbsText,
                        onValueChange = { carbsText = filterDecimal(it) },
                        isError = carbsInvalid,
                        modifier = Modifier.weight(1f)
                    )
                    MacroInputField(
                        label = "脂肪 g",
                        value = fatText,
                        onValueChange = { fatText = filterDecimal(it) },
                        isError = fatInvalid,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (macroError != null) {
                    Text(
                        text = macroError,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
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
                            onSave(
                                name.trim(),
                                emoji.trim().ifBlank { "🍽️" },
                                kcal ?: 0,
                                proteinText.toFloatOrNull() ?: 0f,
                                carbsText.toFloatOrNull() ?: 0f,
                                fatText.toFloatOrNull() ?: 0f
                            )
                        },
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
private fun MacroInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = true,
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
        shape = RoundedCornerShape(12.dp)
    )
}

private fun filterDecimal(input: String): String {
    val filtered = input.filter { it.isDigit() || it == '.' }
    val firstDot = filtered.indexOf('.')
    return if (firstDot < 0) {
        filtered.take(5)
    } else {
        filtered.substring(0, firstDot + 1) +
            filtered.substring(firstDot + 1).filter(Char::isDigit).take(2)
    }
}

/** 筛选阈值（每 100 克含量） */
private const val LOW_CAL_MAX = 100
private const val HIGH_PROTEIN_MIN = 10f
private const val LOW_FAT_MAX = 3f

private enum class FoodFilter(val label: String) {
    ALL("不限"),
    LOW_CAL("低卡"),
    HIGH_PROTEIN("高蛋白"),
    LOW_FAT("低脂")
}

private enum class FoodSort(val label: String) {
    DEFAULT("默认排序"),
    KCAL_ASC("热量由低到高"),
    KCAL_DESC("热量由高到低"),
    PROTEIN_DESC("蛋白质由高到低")
}
