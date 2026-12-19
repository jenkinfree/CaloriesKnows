package com.calorie.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.calorie.data.FoodDatabase
import com.calorie.data.FoodItem
import com.calorie.data.MealType
import com.calorie.ui.components.AmountDialog
import com.calorie.ui.components.decorativeEmoji
import com.calorie.ui.components.formatDecimal
import com.calorie.util.CalorieCalculator
import com.calorie.util.FoodGuess
import com.calorie.util.FoodImageAnalyzer
import com.calorie.util.PinyinMatcher
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoScanScreen(
    onBack: () -> Unit,
    onAdd: (FoodItem, Float, MealType) -> Unit,
    customFoods: List<FoodItem> = emptyList()
) {
    val context = LocalContext.current
    var meal by rememberSaveable { mutableStateOf(CalorieCalculator.defaultMealForNow()) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var analyzing by remember { mutableStateOf(false) }
    var hasAnalyzed by remember { mutableStateOf(false) }
    var guesses by remember { mutableStateOf<List<FoodGuess>>(emptyList()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var pendingGuess by remember { mutableStateOf<FoodGuess?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var addedCount by rememberSaveable { mutableStateOf(0) }
    var mealTouched by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            if (!mealTouched) meal = CalorieCalculator.defaultMealForNow()
        }
    }

    val allFoods = remember(customFoods) { customFoods + FoodDatabase.foods }
    val searchResults = remember(allFoods, query) {
        val q = query.trim()
        if (q.isEmpty()) {
            emptyList()
        } else {
            allFoods.mapNotNull { food ->
                val score = PinyinMatcher.score(food.name, q)
                if (score >= 0) food to score else null
            }.sortedBy { it.second }.map { it.first }.take(8)
        }
    }

    val photoUri = remember {
        val dir = File(context.cacheDir, "scan")
        dir.mkdirs()
        val file = File(dir, "scan_latest.jpg")
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    val analyze: (Uri) -> Unit = { uri ->
        previewBitmap = FoodImageAnalyzer.loadPreview(context, uri)
        query = ""
        analyzing = true
        hasAnalyzed = false
        errorMessage = null
        guesses = emptyList()
        FoodImageAnalyzer.analyze(
            context = context,
            uri = uri,
            onResult = { result ->
                analyzing = false
                hasAnalyzed = true
                guesses = result
            },
            onError = { message ->
                analyzing = false
                hasAnalyzed = true
                errorMessage = message
            }
        )
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) analyze(photoUri)
    }

    val pickImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) analyze(uri)
    }

    DisposableEffect(Unit) {
        onDispose { FoodImageAnalyzer.close() }
    }

    val preview = remember(previewBitmap) { previewBitmap?.asImageBitmap() }
    val previewRatio = remember(previewBitmap) {
        previewBitmap?.let { bmp ->
            if (bmp.height > 0) (bmp.width.toFloat() / bmp.height).coerceIn(0.9f, 2f) else 4f / 3f
        } ?: (4f / 3f)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (addedCount > 0) "拍照识别（已加 $addedCount 项）" else "拍照识别卡路里",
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
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "拍摄或选择一张食物照片，端侧模型自动识别常见菜肴并估算热量。识别结果仅供参考，不准确时可在下方搜索选择。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { takePictureLauncher.launch(photoUri) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(
                        Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("拍照", fontSize = 14.sp, maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                    onClick = {
                        pickImageLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(
                        Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("相册选择", fontSize = 14.sp, maxLines = 1, softWrap = false)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "记录到",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MealType.entries) { item ->
                        FilterChip(
                            selected = meal == item,
                            onClick = { meal = item; mealTouched = true },
                            label = { Text("${item.emoji} ${item.label}") }
                        )
                    }
                }
            }

            if (preview != null) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(previewRatio)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Image(
                            bitmap = preview,
                            contentDescription = "食物照片预览",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (analyzing) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.35f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(color = Color.White)
                                    Text(
                                        text = "正在识别食物...",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("📷", fontSize = 34.sp, modifier = Modifier.decorativeEmoji())
                        Text(
                            text = "还没有照片",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "小贴士：光线充足、让食物位于画面中央，识别更准确",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (preview == null && analyzing) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "正在识别食物...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            errorMessage?.let { message ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            if (hasAnalyzed && !analyzing && errorMessage == null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val hasRealMatch = guesses.any { it.confidence > 0f }
                    Text(
                        text = if (hasRealMatch) "识别结果" else "未识别到具体食物",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (hasRealMatch) {
                            "识别结果仅供参考，点击食物可调整份量并记录到「${meal.label}」"
                        } else {
                            "未匹配到明确的食物，请从下方候选或搜索中选择食物记录到「${meal.label}」"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (guesses.isEmpty()) {
                        Text(
                            text = "没有可推荐的候选，请使用下方搜索手动选择。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        guesses.forEach { guess ->
                            GuessCard(guess = guess, onClick = { pendingGuess = guess })
                        }
                    }

                    // 识别不准时手动搜索纠正
                    ManualSearchCard(
                        query = query,
                        onQueryChange = { query = it.take(20) },
                        searchResults = searchResults,
                        onPick = { pendingGuess = it }
                    )

                    TextButton(onClick = onBack) {
                        Text("都不对？返回今日页面手动记录")
                    }
                }
            }

            // 识别失败时也提供手动搜索入口，避免只能重新拍照
            if (hasAnalyzed && !analyzing && errorMessage != null) {
                ManualSearchCard(
                    query = query,
                    onQueryChange = { query = it.take(20) },
                    searchResults = searchResults,
                    onPick = { pendingGuess = it },
                    title = "识别失败？直接搜索并选择食物"
                )
            }
        }
    }

    pendingGuess?.let { guess ->
        AmountDialog(
            food = guess.food,
            meal = meal,
            initialGrams = guess.defaultGrams,
            onDismiss = { pendingGuess = null },
            onConfirm = { grams ->
                onAdd(guess.food, grams, meal)
                pendingGuess = null
                addedCount++
            }
        )
    }
}

@Composable
private fun ManualSearchCard(
    query: String,
    onQueryChange: (String) -> Unit,
    searchResults: List<FoodItem>,
    onPick: (FoodGuess) -> Unit,
    title: String = "识别不准？搜索并选择食物"
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium
            )
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("输入名称，如 米饭、鸡胸肉") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "清除")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
            if (query.isNotBlank()) {
                if (searchResults.isEmpty()) {
                    Text(
                        text = "没有找到相关食物，试试其他关键词",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    searchResults.forEach { food ->
                        val guess = FoodGuess(
                            food = food,
                            confidence = 0f,
                            defaultGrams = FoodImageAnalyzer.defaultGrams(food)
                        )
                        GuessCard(guess = guess, onClick = { onPick(guess) })
                    }
                }
            }
        }
    }
}

@Composable
private fun GuessCard(
    guess: FoodGuess,
    onClick: () -> Unit
) {
    val food = guess.food
    val estimateKcal = (food.kcalPer100g * guess.defaultGrams / 100f).roundToInt()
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
                    if (guess.confidence > 0f) {
                        Spacer(Modifier.width(6.dp))
                        val pct = (guess.confidence * 100).roundToInt()
                        Text(
                            text = if (guess.confidence >= 0.55f) "匹配度 $pct%" else "可能相关 $pct%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Text(
                    text = "建议 ${formatDecimal(guess.defaultGrams)}g · 每 100g ${food.kcalPer100g} 千卡",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "约 $estimateKcal",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "千卡",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
