package com.calorie.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.calorie.data.FoodDatabase
import com.calorie.util.CalorieCalculator
import com.calorie.ui.screens.AddFoodScreen
import com.calorie.ui.screens.PhotoScanScreen
import com.calorie.ui.screens.ProfileScreen
import com.calorie.ui.screens.RecentFoodItem
import com.calorie.ui.screens.StatsScreen
import com.calorie.ui.screens.TodayScreen
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private const val ROUTE_TODAY = "today"
private const val ROUTE_STATS = "stats"
private const val ROUTE_PROFILE = "profile"

@Composable
fun AppRoot(viewModel: AppViewModel = viewModel()) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val customFoods by viewModel.customFoods.collectAsStateWithLifecycle()
    val addFoodMeal by viewModel.addFoodMeal.collectAsStateWithLifecycle()
    val showPhotoScan by viewModel.showPhotoScan.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val waterByDate by viewModel.waterByDate.collectAsStateWithLifecycle()
    val weights by viewModel.weights.collectAsStateWithLifecycle()
    val exercises by viewModel.exercises.collectAsStateWithLifecycle()
    val customExercises by viewModel.customExercises.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val combos by viewModel.combos.collectAsStateWithLifecycle()
    val reminderSettings by viewModel.reminderSettings.collectAsStateWithLifecycle()
    val fasting by viewModel.fasting.collectAsStateWithLifecycle()
    val bodyRecords by viewModel.bodyRecords.collectAsStateWithLifecycle()
    val backupBusy by viewModel.backupBusy.collectAsStateWithLifecycle()
    val showProfileOnboarding by viewModel.showProfileOnboarding.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { event ->
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = event.actionLabel,
                // 带「撤销」的提示也用短时长，避免长时间占用屏幕与阻挡后续提示
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) event.onAction?.invoke()
        }
    }

    val recentFoods = remember(entries, customFoods) {
        val lookup = (customFoods + FoodDatabase.foods).associateBy { it.name }
        entries.sortedByDescending { it.timestamp }
            .distinctBy { it.foodName }
            .mapNotNull { entry ->
                lookup[entry.foodName]?.let { RecentFoodItem(it, entry.grams) }
            }
            .take(8)
    }

    val favoriteFoods = remember(favorites, customFoods) {
        val lookup = (customFoods + FoodDatabase.foods).associateBy { it.id }
        favorites.mapNotNull { lookup[it] }
    }

    val currentMeal = addFoodMeal
    if (currentMeal != null) {
        BackHandler { viewModel.closeAddFood() }
        AddFoodScreen(
            initialMeal = currentMeal,
            customFoods = customFoods,
            snackbarHostState = snackbarHostState,
            recentFoods = recentFoods,
            favoriteFoods = favoriteFoods,
            combos = combos,
            onBack = viewModel::closeAddFood,
            onAdd = viewModel::addFoodEntry,
            onToggleFavorite = viewModel::toggleFavorite,
            onAddCombo = viewModel::addComboEntries,
            onDeleteCombo = viewModel::deleteCombo,
            onCreateCustom = viewModel::addCustomFood,
            onDeleteCustom = viewModel::deleteCustomFood
        )
        return
    }

    if (showPhotoScan) {
        BackHandler { viewModel.closePhotoScan() }
        Box(modifier = Modifier.fillMaxSize()) {
            PhotoScanScreen(
                onBack = viewModel::closePhotoScan,
                onAdd = viewModel::addFoodEntry,
                customFoods = customFoods
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(16.dp)
            )
        }
        return
    }

    var route by rememberSaveable { mutableStateOf(ROUTE_TODAY) }
    val pages = remember { listOf(ROUTE_TODAY, ROUTE_STATS, ROUTE_PROFILE) }
    val pagerState = rememberPagerState(
        initialPage = pages.indexOf(route).coerceAtLeast(0),
        pageCount = { pages.size }
    )
    val scope = rememberCoroutineScope()
    val currentRoute = pages[pagerState.currentPage]
    // 记录当前页，进程重建时恢复到对应标签
    LaunchedEffect(pagerState.currentPage) { route = pages[pagerState.currentPage] }
    // 非「今日」页时按返回键先回到「今日」
    BackHandler(enabled = pagerState.currentPage != 0) {
        scope.launch { pagerState.animateScrollToPage(0) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp
            ) {
                val itemColors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                NavigationBarItem(
                    selected = currentRoute == ROUTE_TODAY,
                    onClick = { scope.launch { pagerState.animateScrollToPage(0) } },
                    icon = { Icon(Icons.Rounded.Restaurant, contentDescription = null) },
                    label = { Text("今日") },
                    colors = itemColors
                )
                NavigationBarItem(
                    selected = currentRoute == ROUTE_STATS,
                    onClick = { scope.launch { pagerState.animateScrollToPage(1) } },
                    icon = { Icon(Icons.Rounded.BarChart, contentDescription = null) },
                    label = { Text("统计") },
                    colors = itemColors
                )
                NavigationBarItem(
                    selected = currentRoute == ROUTE_PROFILE,
                    onClick = { scope.launch { pagerState.animateScrollToPage(2) } },
                    icon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                    label = { Text("我的") },
                    colors = itemColors
                )
            }
        }
    ) { innerPadding ->
        // 三页横向分页：支持底部导航切换，也支持左右滑动切换
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            key = { pages[it] }
        ) { page ->
            when (pages[page]) {
                ROUTE_STATS -> StatsScreen(
                    profile = profile,
                    entries = entries,
                    exercises = exercises,
                    weights = weights,
                    bodyRecords = bodyRecords,
                    onRecordWeight = viewModel::recordWeight,
                    onRecordBody = viewModel::recordBodyMetrics,
                    onDeleteWeight = viewModel::deleteWeightRecord,
                    onDeleteBody = viewModel::deleteBodyRecord,
                    onMessage = viewModel::showMessage,
                    onOpenDate = { date ->
                        viewModel.selectDate(date)
                        scope.launch { pagerState.animateScrollToPage(0) }
                    }
                )

                ROUTE_PROFILE -> ProfileScreen(
                    profile = profile,
                    entries = entries,
                    weights = weights,
                    reminderSettings = reminderSettings,
                    backupBusy = backupBusy,
                    customFoods = customFoods,
                    onUpdateProfile = viewModel::updateProfile,
                    onUpdateReminders = viewModel::updateReminderSettings,
                    onUpdateCustomFood = viewModel::updateCustomFood,
                    onDeleteCustomFood = viewModel::deleteCustomFood,
                    onExportBackup = viewModel::exportBackupTo,
                    onImportBackup = viewModel::importBackupFrom,
                    onMessage = viewModel::showMessage,
                    onClearToday = viewModel::clearTodayEntries,
                    onClearAll = viewModel::clearAllEntries
                )

                else -> TodayScreen(
                    profile = profile,
                    entries = entries,
                    selectedDate = selectedDate,
                    waterMl = waterByDate[selectedDate] ?: 0,
                    waterTarget = CalorieCalculator.waterTarget(profile),
                    hasPreviousDayEntries = entries.any {
                        it.date == CalorieCalculator.shiftDate(selectedDate, -1)
                    },
                    onPreviousDay = viewModel::previousDay,
                    onNextDay = viewModel::nextDay,
                    onSelectToday = viewModel::selectToday,
                    onPickDate = viewModel::selectDate,
                    onAddFood = viewModel::openAddFood,
                    onPhotoScan = viewModel::openPhotoScan,
                    onDeleteEntry = viewModel::deleteEntry,
                    onUpdateEntry = viewModel::updateEntry,
                    onCopyPreviousDay = viewModel::copyPreviousDay,
                    onAddWater = viewModel::addWater,
                    onResetWater = viewModel::resetWater,
                    onSaveMealAsCombo = viewModel::saveMealAsCombo,
                    fasting = fasting,
                    onStartFasting = viewModel::startFasting,
                    onEndFasting = viewModel::endFasting,
                    onUpdateFastingPlan = viewModel::updateFastingPlan,
                    onDeleteFastingRecord = viewModel::deleteFastingRecord,
                    onAddSuggestedMeal = viewModel::addSuggestedMeal,
                    exercises = exercises,
                    onAddExercise = viewModel::addExercise,
                    onDeleteExercise = viewModel::deleteExercise,
                    customExercises = customExercises,
                    onAddCustomExercise = viewModel::addCustomExercise,
                    onDeleteCustomExercise = viewModel::deleteCustomExercise,
                    showProfileOnboarding = showProfileOnboarding,
                    onOpenProfile = {
                        viewModel.dismissProfileOnboarding()
                        scope.launch { pagerState.animateScrollToPage(2) }
                    },
                    onDismissProfileOnboarding = viewModel::dismissProfileOnboarding,
                    weights = weights,
                    bodyRecords = bodyRecords,
                    onRecordWeight = viewModel::recordWeight,
                    onRecordBody = viewModel::recordBodyMetrics
                )
            }
        }
    }
}
