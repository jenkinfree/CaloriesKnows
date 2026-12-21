package com.calorie.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.calorie.data.BodyRecord
import com.calorie.data.CalorieRepository
import com.calorie.data.ComboItem
import com.calorie.data.ExerciseEntry
import com.calorie.data.ExerciseItem
import com.calorie.data.FastingRecord
import com.calorie.data.FastingState
import com.calorie.data.FoodCombo
import com.calorie.data.FoodDatabase
import com.calorie.data.FoodEntry
import com.calorie.data.FoodItem
import com.calorie.data.MAX_ENTRIES
import com.calorie.data.MealType
import com.calorie.data.ReminderSettings
import com.calorie.data.UserProfile
import com.calorie.data.WeightRecord
import com.calorie.data.normalizeFastingPlanHours
import com.calorie.reminder.ReminderScheduler
import com.calorie.ui.components.formatDecimal
import com.calorie.util.CalorieCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

/** 一次性界面提示，由全局 SnackbarHost 展示，可带一个操作按钮（如「撤销」） */
data class UiEvent(
    val message: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null
)

private const val KEY_SELECTED_DATE = "selected_date"

/** 连续添加合并撤销的时间窗口（毫秒），略长于 Snackbar 短时展示时长 */
private const val ADD_BATCH_WINDOW_MS = 5_000L

/** 记录数达到上限、移除最早记录时的提示后缀 */
private const val TRUNCATED_HINT = " · 已达记录上限，最早的记录已移除"

class AppViewModel(
    application: Application,
    private val savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val repository = CalorieRepository(application)

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private val _backupBusy = MutableStateFlow(false)
    val backupBusy: StateFlow<Boolean> = _backupBusy.asStateFlow()

    private val _profile = MutableStateFlow(repository.loadProfile())
    val profile: StateFlow<UserProfile> = _profile.asStateFlow()

    /** 全部饮食记录，按时间倒序 */
    private val _entries = MutableStateFlow(repository.loadEntries())
    val entries: StateFlow<List<FoodEntry>> = _entries.asStateFlow()

    private val _customFoods = MutableStateFlow(repository.loadCustomFoods())
    val customFoods: StateFlow<List<FoodItem>> = _customFoods.asStateFlow()

    /** 非空表示正在展示“添加食物”页面，值为默认餐次 */
    private val _addFoodMeal = MutableStateFlow<MealType?>(null)
    val addFoodMeal: StateFlow<MealType?> = _addFoodMeal.asStateFlow()

    /** 是否正在展示拍照识别页面 */
    private val _showPhotoScan = MutableStateFlow(false)
    val showPhotoScan: StateFlow<Boolean> = _showPhotoScan.asStateFlow()

    /** 今日页当前查看的日期，格式 yyyy-MM-dd，可向前翻看历史记录 */
    private val _selectedDate = MutableStateFlow(
        savedStateHandle.get<String>(KEY_SELECTED_DATE) ?: CalorieCalculator.todayDate()
    )
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    /** 每日饮水量（毫升），key 为日期 yyyy-MM-dd */
    private val _waterByDate = MutableStateFlow(repository.loadWater())
    val waterByDate: StateFlow<Map<String, Int>> = _waterByDate.asStateFlow()

    /** 体重记录，按日期升序 */
    private val _weights = MutableStateFlow(repository.loadWeights())
    val weights: StateFlow<List<WeightRecord>> = _weights.asStateFlow()

    /** 运动记录，按时间倒序 */
    private val _exercises = MutableStateFlow(repository.loadExercises())
    val exercises: StateFlow<List<ExerciseEntry>> = _exercises.asStateFlow()

    /** 用户自定义运动项目 */
    private val _customExercises = MutableStateFlow(repository.loadCustomExercises())
    val customExercises: StateFlow<List<ExerciseItem>> = _customExercises.asStateFlow()

    /** 收藏的食物 id 列表（按收藏顺序） */
    private val _favorites = MutableStateFlow(repository.loadFavorites())
    val favorites: StateFlow<List<String>> = _favorites.asStateFlow()

    /** 组合食物 */
    private val _combos = MutableStateFlow(repository.loadCombos())
    val combos: StateFlow<List<FoodCombo>> = _combos.asStateFlow()

    /** 用餐与喝水提醒设置 */
    private val _reminderSettings = MutableStateFlow(repository.loadReminderSettings())
    val reminderSettings: StateFlow<ReminderSettings> = _reminderSettings.asStateFlow()

    /** 轻断食状态（方案、进行中的起始时间、历史记录） */
    private val _fasting = MutableStateFlow(repository.loadFasting())
    val fasting: StateFlow<FastingState> = _fasting.asStateFlow()

    /** 身体围度与体脂记录，按日期升序 */
    private val _bodyRecords = MutableStateFlow(repository.loadBodyRecords())
    val bodyRecords: StateFlow<List<BodyRecord>> = _bodyRecords.asStateFlow()

    /** 首次使用时在今日页提示完善资料，关闭或修改资料后不再提示 */
    private val _showProfileOnboarding = MutableStateFlow(repository.shouldShowProfileOnboarding())
    val showProfileOnboarding: StateFlow<Boolean> = _showProfileOnboarding.asStateFlow()

    init {
        // 应用启动时确认进行中的断食结束提醒仍在（如升级或系统清理闹钟后恢复）
        ReminderScheduler.applyFasting(
            getApplication(),
            _fasting.value.activeStartAt,
            _fasting.value.planHours
        )
    }

    fun dismissProfileOnboarding() {
        if (!_showProfileOnboarding.value) return
        _showProfileOnboarding.value = false
        repository.dismissProfileOnboarding()
    }

    // ---------------- 日期切换 ----------------

    private fun setSelectedDate(date: String) {
        _selectedDate.value = date
        savedStateHandle[KEY_SELECTED_DATE] = date
    }

    /** 直接选择某一天（来自日期选择器），不允许超过今天 */
    fun selectDate(date: String) {
        val today = CalorieCalculator.todayDate()
        setSelectedDate(if (date <= today) date else today)
    }

    fun previousDay() {
        setSelectedDate(CalorieCalculator.shiftDate(_selectedDate.value, -1))
    }

    fun nextDay() {
        val next = CalorieCalculator.shiftDate(_selectedDate.value, 1)
        val today = CalorieCalculator.todayDate()
        if (next <= today) setSelectedDate(next)
    }

    fun selectToday() {
        setSelectedDate(CalorieCalculator.todayDate())
    }

    // ---------------- 添加食物页面 ----------------

    fun openAddFood(meal: MealType?) {
        _showPhotoScan.value = false
        _addFoodMeal.value = meal ?: CalorieCalculator.defaultMealForNow()
    }

    fun closeAddFood() {
        _addFoodMeal.value = null
    }

    // ---------------- 拍照识别页面 ----------------

    fun openPhotoScan() {
        _addFoodMeal.value = null
        _showPhotoScan.value = true
    }

    fun closePhotoScan() {
        _showPhotoScan.value = false
    }

    // ---------------- 饮食记录 ----------------

    fun addFoodEntry(food: FoodItem, grams: Float, meal: MealType) {
        val g = grams.coerceIn(1f, 5000f)
        val factor = g / 100f
        val entry = FoodEntry(
            id = UUID.randomUUID().toString(),
            date = _selectedDate.value,
            meal = meal,
            foodName = food.name,
            emoji = food.emoji,
            grams = g,
            kcal = (food.kcalPer100g * factor).roundToInt(),
            protein = food.proteinPer100g * factor,
            carbs = food.carbsPer100g * factor,
            fat = food.fatPer100g * factor,
            timestamp = System.currentTimeMillis()
        )
        val combined = listOf(entry) + _entries.value
        val truncated = combined.size > MAX_ENTRIES
        val updated = if (truncated) combined.take(MAX_ENTRIES) else combined
        _entries.value = updated
        repository.saveEntries(updated)
        emitAddWithUndo(
            added = listOf(entry),
            singleMessage = "已添加 ${food.name} ${g.roundToInt()}g · ${entry.kcal} 千卡",
            truncated = truncated
        )
    }

    fun deleteEntry(id: String) {
        val target = _entries.value.firstOrNull { it.id == id } ?: return
        addUndoBatch = null
        val updated = _entries.value.filterNot { it.id == id }
        _entries.value = updated
        repository.saveEntries(updated)
        emitEvent("已删除 ${target.foodName}", "撤销") { restoreEntry(target) }
    }

    private fun restoreEntry(entry: FoodEntry) {
        val updated = (listOf(entry) + _entries.value)
            .sortedByDescending { it.timestamp }
            .take(MAX_ENTRIES)
        _entries.value = updated
        repository.saveEntries(updated)
    }

    private fun removeEntriesSilently(ids: Set<String>) {
        if (ids.isEmpty()) return
        val updated = _entries.value.filterNot { it.id in ids }
        _entries.value = updated
        repository.saveEntries(updated)
    }

    /** 连续添加时合并成同一条撤销提示：窗口内的多次添加共用一条「撤销全部」 */
    private fun emitAddWithUndo(
        added: List<FoodEntry>,
        singleMessage: String,
        truncated: Boolean = false
    ) {
        if (added.isEmpty()) return
        val now = System.currentTimeMillis()
        val existing = addUndoBatch?.takeIf { now - it.lastAt <= ADD_BATCH_WINDOW_MS }
        val batch = existing ?: AddUndoBatch().also { addUndoBatch = it }
        val merged = existing != null
        batch.ids += added.map { it.id }
        batch.kcal += added.sumOf { it.kcal }
        batch.count += added.size
        batch.lastAt = now
        batch.truncated = batch.truncated || truncated
        val batchIds = batch.ids.toSet()
        val count = batch.count
        val baseMessage = if (merged) "已连续添加 $count 项 · 共 ${batch.kcal} 千卡" else singleMessage
        val message = if (batch.truncated) baseMessage + TRUNCATED_HINT else baseMessage
        emitEvent(
            message = message,
            actionLabel = if (merged) "撤销全部" else "撤销",
            onAction = {
                removeEntriesSilently(batchIds)
                if (addUndoBatch === batch) addUndoBatch = null
            }
        )
    }

    private data class AddUndoBatch(
        val ids: MutableList<String> = mutableListOf(),
        var kcal: Int = 0,
        var count: Int = 0,
        var lastAt: Long = 0L,
        var truncated: Boolean = false
    )

    private var addUndoBatch: AddUndoBatch? = null

    /** 修改已记录条目的日期、克数与餐次，热量与营养素按克数比例重新换算 */
    fun updateEntry(id: String, grams: Float, meal: MealType, date: String = CalorieCalculator.todayDate()) {
        val g = grams.coerceIn(1f, 5000f)
        val today = CalorieCalculator.todayDate()
        val safeDate = date.takeIf { it.isNotBlank() && it <= today } ?: today
        val target = _entries.value.firstOrNull { it.id == id } ?: return
        val dateChanged = target.date != safeDate
        addUndoBatch = null
        val updated = _entries.value.map { entry ->
            if (entry.id != id) {
                entry
            } else {
                val factor = g / entry.grams.coerceAtLeast(0.1f)
                entry.copy(
                    date = safeDate,
                    meal = meal,
                    grams = g,
                    kcal = (entry.kcal * factor).roundToInt(),
                    protein = entry.protein * factor,
                    carbs = entry.carbs * factor,
                    fat = entry.fat * factor
                )
            }
        }
        _entries.value = updated
        repository.saveEntries(updated)
        showMessage(
            if (dateChanged) "已更新记录并移动到${CalorieCalculator.friendlyDate(safeDate)}" else "已更新记录"
        )
    }

    // ---------------- 复制前一天 ----------------

    fun copyPreviousDay() {
        val target = _selectedDate.value
        val source = CalorieCalculator.shiftDate(target, -1)
        val sourceEntries = _entries.value.filter { it.date == source }
        if (sourceEntries.isEmpty()) {
            showMessage("前一天没有可复制的记录")
            return
        }
        // 跳过目标日期中已存在的相同记录，避免多次点击产生重复条目
        val existing = _entries.value.filter { it.date == target }.toMutableList()
        val toCopy = sourceEntries.filter { src ->
            val match = existing.indexOfFirst {
                it.meal == src.meal && it.foodName == src.foodName && abs(it.grams - src.grams) < 0.5f
            }
            if (match >= 0) {
                existing.removeAt(match)
                false
            } else {
                true
            }
        }
        if (toCopy.isEmpty()) {
            showMessage("前一天的记录已全部复制过")
            return
        }
        val now = System.currentTimeMillis()
        val copies = toCopy.mapIndexed { index, entry ->
            entry.copy(
                id = UUID.randomUUID().toString(),
                date = target,
                timestamp = now - index
            )
        }
        val combined = copies + _entries.value
        val truncated = combined.size > MAX_ENTRIES
        val updated = if (truncated) combined.take(MAX_ENTRIES) else combined
        _entries.value = updated
        repository.saveEntries(updated)
        addUndoBatch = null
        emitEvent(
            "已复制前一天的 ${copies.size} 条记录" + if (truncated) TRUNCATED_HINT else "",
            "撤销"
        ) {
            removeEntriesSilently(copies.map { it.id }.toSet())
        }
    }

    fun clearTodayEntries() {
        val today = CalorieCalculator.todayDate()
        addUndoBatch = null
        val updated = _entries.value.filterNot { it.date == today }
        _entries.value = updated
        repository.saveEntries(updated)
        showMessage("今日记录已清空")
    }

    fun clearAllEntries() {
        addUndoBatch = null
        _entries.value = emptyList()
        repository.saveEntries(emptyList())
        showMessage("全部饮食记录已清空")
    }

    // ---------------- 用户资料 ----------------

    fun updateProfile(profile: UserProfile) {
        val weightChanged = profile.weightKg != _profile.value.weightKg
        _profile.value = profile
        repository.saveProfile(profile)
        dismissProfileOnboarding()
        if (weightChanged) upsertWeight(CalorieCalculator.todayDate(), profile.weightKg)
    }

    // ---------------- 饮水记录 ----------------

    fun addWater(ml: Int) {
        val date = _selectedDate.value
        val current = _waterByDate.value[date] ?: 0
        val updated = (current + ml).coerceAtLeast(0)
        val map = _waterByDate.value.toMutableMap()
        if (updated == 0) map.remove(date) else map[date] = updated
        _waterByDate.value = map
        repository.saveWater(map)
        if (ml > 0) showMessage("已记录饮水 +${ml}ml")
    }

    fun resetWater() {
        val date = _selectedDate.value
        if ((_waterByDate.value[date] ?: 0) == 0) return
        val map = _waterByDate.value.toMutableMap()
        map.remove(date)
        _waterByDate.value = map
        repository.saveWater(map)
        showMessage("已清零当日饮水")
    }

    // ---------------- 体重记录 ----------------

    /**
     * 记录指定日期（仅今天及以前）的体重，同一天重复保存会覆盖。
     * [replaceDate] 非空且与 [date] 不同时，会将原日期的记录移动到新日期（编辑历史记录改日期）。
     * 当该日期是最新一条记录时，同步更新“我的”资料中的体重。
     */
    fun recordWeight(
        weightKg: Float,
        date: String = CalorieCalculator.todayDate(),
        replaceDate: String? = null
    ) {
        val w = weightKg.coerceIn(25f, 300f)
        val today = CalorieCalculator.todayDate()
        val safeDate = date.takeIf { it.isNotBlank() && it <= today } ?: today
        val source = replaceDate?.takeIf { it.isNotBlank() && it != safeDate }
        if (source != null) {
            val remaining = _weights.value.filterNot { it.date == source }
            _weights.value = remaining
            repository.saveWeights(remaining)
        }
        val isLatest = _weights.value.none { it.date > safeDate }
        upsertWeight(safeDate, w)
        if (isLatest && _profile.value.weightKg != w) {
            val updatedProfile = _profile.value.copy(weightKg = w)
            _profile.value = updatedProfile
            repository.saveProfile(updatedProfile)
        }
        showMessage("已记录${CalorieCalculator.friendlyDate(safeDate)}体重 ${formatDecimal(w)} kg")
    }

    private fun upsertWeight(date: String, weightKg: Float) {
        val updated = (_weights.value.filterNot { it.date == date } + WeightRecord(date, weightKg))
            .sortedBy { it.date }
        _weights.value = updated
        repository.saveWeights(updated)
    }

    /** 删除某一天的体重记录，支持通过 Snackbar 撤销 */
    fun deleteWeightRecord(date: String) {
        val target = _weights.value.firstOrNull { it.date == date } ?: return
        val updated = _weights.value.filterNot { it.date == date }
        _weights.value = updated
        repository.saveWeights(updated)
        emitEvent("已删除 ${CalorieCalculator.friendlyDate(date)} 的体重记录", "撤销") {
            upsertWeight(target.date, target.weightKg)
        }
    }

    // ---------------- 轻断食 ----------------

    fun startFasting() {
        val current = _fasting.value
        if (current.activeStartAt != null) return
        val updated = current.copy(activeStartAt = System.currentTimeMillis())
        _fasting.value = updated
        repository.saveFasting(updated)
        ReminderScheduler.applyFasting(getApplication(), updated.activeStartAt, updated.planHours)
        showMessage("已开始 ${updated.planHours}:${24 - updated.planHours} 轻断食，达成目标后会提醒")
    }

    fun endFasting() {
        val current = _fasting.value
        val start = current.activeStartAt ?: return
        val now = System.currentTimeMillis()
        // 起止时间至少相差 1ms，避免刚点开始就结束时历史记录被解析过滤
        val endAt = if (now > start) now else start + 1
        val plan = current.planHours
        val updated = current.copy(
            activeStartAt = null,
            history = (listOf(FastingRecord(plan, start, endAt)) + current.history).take(30)
        )
        _fasting.value = updated
        repository.saveFasting(updated)
        ReminderScheduler.cancelFasting(getApplication())
        val minutes = ((endAt - start) / 60_000L).toInt().coerceAtLeast(0)
        val hours = minutes / 60
        val mins = minutes % 60
        val duration = if (hours > 0) "${hours} 小时 ${mins} 分钟" else "${mins} 分钟"
        val total = updated.history.size
        // 未满计划时长也计入累计次数，仅在提示中区分是否达成目标
        showMessage(
            if (minutes >= plan * 60) "断食完成 · 持续 $duration · 累计 $total 次"
            else "已结束断食 · 持续 $duration（不足 ${plan} 小时）· 累计 $total 次"
        )
    }

    /** 删除一条断食历史记录，支持通过 Snackbar 撤销 */
    fun deleteFastingRecord(startAt: Long) {
        val current = _fasting.value
        val target = current.history.firstOrNull { it.startAt == startAt } ?: return
        val updated = current.copy(history = current.history.filterNot { it.startAt == startAt })
        _fasting.value = updated
        repository.saveFasting(updated)
        emitEvent("已删除断食记录", "撤销") {
            val latest = _fasting.value
            val restored = (latest.history + target)
                .distinctBy { it.startAt }
                .sortedByDescending { it.startAt }
                .take(30)
            _fasting.value = latest.copy(history = restored)
            repository.saveFasting(_fasting.value)
        }
    }

    fun updateFastingPlan(hours: Int) {
        val h = normalizeFastingPlanHours(hours)
        val current = _fasting.value
        if (current.planHours == h) return
        val updated = current.copy(planHours = h)
        _fasting.value = updated
        repository.saveFasting(updated)
        ReminderScheduler.applyFasting(getApplication(), updated.activeStartAt, updated.planHours)
    }

    // ---------------- 身体围度与体脂 ----------------

    /** 记录指定日期（仅今天及以前）的身体围度与体脂，同一天重复保存会覆盖；[replaceDate] 用于编辑时移动原记录 */
    fun recordBodyMetrics(
        bodyFatPct: Float?,
        waistCm: Float?,
        hipCm: Float?,
        chestCm: Float?,
        date: String = CalorieCalculator.todayDate(),
        replaceDate: String? = null
    ) {
        val fat = bodyFatPct?.takeIf { it in 3f..70f }
        val waist = waistCm?.takeIf { it in 30f..200f }
        val hip = hipCm?.takeIf { it in 30f..200f }
        val chest = chestCm?.takeIf { it in 30f..200f }
        if (fat == null && waist == null && hip == null && chest == null) {
            showMessage("请至少填写一项有效数据")
            return
        }
        val today = CalorieCalculator.todayDate()
        val safeDate = date.takeIf { it.isNotBlank() && it <= today } ?: today
        val source = replaceDate?.takeIf { it.isNotBlank() && it != safeDate }
        val base = if (source != null) {
            _bodyRecords.value.filterNot { it.date == source }
        } else {
            _bodyRecords.value
        }
        val record = BodyRecord(
            date = safeDate,
            bodyFatPct = fat,
            waistCm = waist,
            hipCm = hip,
            chestCm = chest
        )
        val updated = (base.filterNot { it.date == safeDate } + record)
            .sortedBy { it.date }
        _bodyRecords.value = updated
        repository.saveBodyRecords(updated)
        showMessage("已记录${CalorieCalculator.friendlyDate(safeDate)}身体数据")
    }

    /** 删除某一天的身体围度/体脂记录，支持通过 Snackbar 撤销 */
    fun deleteBodyRecord(date: String) {
        val target = _bodyRecords.value.firstOrNull { it.date == date } ?: return
        val updated = _bodyRecords.value.filterNot { it.date == date }
        _bodyRecords.value = updated
        repository.saveBodyRecords(updated)
        emitEvent("已删除 ${CalorieCalculator.friendlyDate(date)} 的身体数据", "撤销") {
            val restored = (_bodyRecords.value.filterNot { it.date == target.date } + target)
                .sortedBy { it.date }
            _bodyRecords.value = restored
            repository.saveBodyRecords(restored)
        }
    }

    // ---------------- 推荐搭配 ----------------

    /** 把推荐搭配一键记入当前查看日期的指定餐次 */
    fun addSuggestedMeal(items: List<Pair<FoodItem, Int>>, meal: MealType) {
        if (items.isEmpty()) return
        addUndoBatch = null
        val now = System.currentTimeMillis()
        val date = _selectedDate.value
        val added = items.mapIndexed { index, (food, gramsInput) ->
            val grams = gramsInput.coerceIn(1, 5000).toFloat()
            val factor = grams / 100f
            FoodEntry(
                id = UUID.randomUUID().toString(),
                date = date,
                meal = meal,
                foodName = food.name,
                emoji = food.emoji,
                grams = grams,
                kcal = (food.kcalPer100g * factor).roundToInt(),
                protein = food.proteinPer100g * factor,
                carbs = food.carbsPer100g * factor,
                fat = food.fatPer100g * factor,
                timestamp = now - index
            )
        }
        val combined = added + _entries.value
        val truncated = combined.size > MAX_ENTRIES
        val updated = if (truncated) combined.take(MAX_ENTRIES) else combined
        _entries.value = updated
        repository.saveEntries(updated)
        emitEvent(
            message = "已记入${meal.label} ${added.size} 项 · ${added.sumOf { it.kcal }} 千卡" +
                if (truncated) TRUNCATED_HINT else "",
            actionLabel = "撤销",
            onAction = { removeEntriesSilently(added.map { it.id }.toSet()) }
        )
    }

    // ---------------- 运动记录 ----------------

    /** 为当前查看的日期记录一项运动，消耗按 MET × 当前体重 × 时长估算 */
    fun addExercise(item: ExerciseItem, minutes: Int) {
        val mins = minutes.coerceIn(1, 600)
        val kcal = CalorieCalculator.exerciseKcal(item.met, mins, _profile.value.weightKg)
        val entry = ExerciseEntry(
            id = UUID.randomUUID().toString(),
            date = _selectedDate.value,
            name = item.name,
            emoji = item.emoji,
            minutes = mins,
            kcal = kcal,
            timestamp = System.currentTimeMillis()
        )
        val combined = listOf(entry) + _exercises.value
        val truncated = combined.size > MAX_ENTRIES
        val updated = if (truncated) combined.take(MAX_ENTRIES) else combined
        _exercises.value = updated
        repository.saveExercises(updated)
        showMessage(
            "已记录 ${item.name} ${mins} 分钟 · 消耗 $kcal 千卡" +
                if (truncated) TRUNCATED_HINT else ""
        )
    }

    fun deleteExercise(id: String) {
        val target = _exercises.value.firstOrNull { it.id == id } ?: return
        val updated = _exercises.value.filterNot { it.id == id }
        _exercises.value = updated
        repository.saveExercises(updated)
        emitEvent("已删除运动 ${target.name} ${target.minutes} 分钟", "撤销") {
            val restored = (listOf(target) + _exercises.value)
                .sortedByDescending { it.timestamp }
                .take(MAX_ENTRIES)
            _exercises.value = restored
            repository.saveExercises(restored)
        }
    }

    /** 新建自定义运动项目，返回创建后的条目供界面立即选中 */
    fun addCustomExercise(name: String, emoji: String, met: Float): ExerciseItem {
        val item = ExerciseItem(
            id = "ex-custom-" + UUID.randomUUID().toString(),
            name = name.trim().ifBlank { "自定义运动" }.take(10),
            emoji = emoji.ifBlank { "💪" },
            met = met.coerceIn(1f, 20f),
            isCustom = true,
            category = "自定义"
        )
        val updated = _customExercises.value + item
        _customExercises.value = updated
        repository.saveCustomExercises(updated)
        showMessage("已添加自定义运动 ${item.name}")
        return item
    }

    fun deleteCustomExercise(id: String) {
        val target = _customExercises.value.firstOrNull { it.id == id } ?: return
        val updated = _customExercises.value.filterNot { it.id == id }
        _customExercises.value = updated
        repository.saveCustomExercises(updated)
        emitEvent("已删除自定义运动 ${target.name}", "撤销") {
            val restored = _customExercises.value + target
            _customExercises.value = restored
            repository.saveCustomExercises(restored)
        }
    }

    // ---------------- 自定义食物 ----------------

    fun addCustomFood(
        name: String,
        emoji: String,
        kcalPer100g: Int,
        proteinPer100g: Float,
        carbsPer100g: Float,
        fatPer100g: Float
    ): FoodItem {
        val item = FoodItem(
            id = "custom-" + UUID.randomUUID().toString(),
            name = name.trim(),
            category = FoodDatabase.CATEGORY_CUSTOM,
            emoji = emoji.ifBlank { "🍽️" },
            kcalPer100g = kcalPer100g.coerceAtLeast(0),
            proteinPer100g = proteinPer100g.coerceAtLeast(0f),
            carbsPer100g = carbsPer100g.coerceAtLeast(0f),
            fatPer100g = fatPer100g.coerceAtLeast(0f),
            isCustom = true
        )
        val updated = listOf(item) + _customFoods.value
        _customFoods.value = updated
        repository.saveCustomFoods(updated)
        showMessage("已保存自定义食物：${item.name}")
        return item
    }

    fun updateCustomFood(
        id: String,
        name: String,
        emoji: String,
        kcalPer100g: Int,
        proteinPer100g: Float,
        carbsPer100g: Float,
        fatPer100g: Float
    ) {
        val target = _customFoods.value.firstOrNull { it.id == id } ?: return
        val updatedItem = target.copy(
            name = name.trim().ifBlank { target.name },
            emoji = emoji.ifBlank { "🍽️" },
            kcalPer100g = kcalPer100g.coerceAtLeast(0),
            proteinPer100g = proteinPer100g.coerceAtLeast(0f),
            carbsPer100g = carbsPer100g.coerceAtLeast(0f),
            fatPer100g = fatPer100g.coerceAtLeast(0f)
        )
        val updated = _customFoods.value.map { if (it.id == id) updatedItem else it }
        _customFoods.value = updated
        repository.saveCustomFoods(updated)
        showMessage("已更新自定义食物：${updatedItem.name}")
    }

    fun deleteCustomFood(id: String) {
        val target = _customFoods.value.firstOrNull { it.id == id } ?: return
        val updated = _customFoods.value.filterNot { it.id == id }
        _customFoods.value = updated
        repository.saveCustomFoods(updated)
        emitEvent("已删除自定义食物 ${target.name}", "撤销") {
            val restored = listOf(target) + _customFoods.value
            _customFoods.value = restored
            repository.saveCustomFoods(restored)
        }
    }

    // ---------------- 收藏食物 ----------------

    fun toggleFavorite(foodId: String) {
        val current = _favorites.value
        val updated = if (foodId in current) current - foodId else current + foodId
        _favorites.value = updated
        repository.saveFavorites(updated)
    }

    // ---------------- 组合食物 ----------------

    /** 把当前查看日期某一餐的全部记录保存为组合 */
    fun saveMealAsCombo(meal: MealType, name: String, emoji: String) {
        val date = _selectedDate.value
        val mealEntries = _entries.value.filter { it.date == date && it.meal == meal }
        if (mealEntries.isEmpty()) {
            showMessage("${meal.label}还没有记录")
            return
        }
        val comboName = name.trim().ifBlank { "${meal.label}组合" }
        val items = mealEntries.map { entry ->
            val grams = entry.grams.coerceAtLeast(1f)
            val ratio = 100f / grams
            ComboItem(
                foodName = entry.foodName,
                emoji = entry.emoji,
                grams = grams,
                kcalPer100g = (entry.kcal * ratio).roundToInt(),
                proteinPer100g = entry.protein * ratio,
                carbsPer100g = entry.carbs * ratio,
                fatPer100g = entry.fat * ratio
            )
        }
        val combo = FoodCombo(
            id = "combo-" + UUID.randomUUID().toString(),
            name = comboName,
            emoji = emoji.ifBlank { "🍱" },
            items = items
        )
        val updated = listOf(combo) + _combos.value
        _combos.value = updated
        repository.saveCombos(updated)
        showMessage("已保存组合「$comboName」共 ${items.size} 项")
    }

    /** 把组合包含的全部食物一键记入指定餐次 */
    fun addComboEntries(combo: FoodCombo, meal: MealType) {
        if (combo.items.isEmpty()) return
        val now = System.currentTimeMillis()
        val date = _selectedDate.value
        val added = combo.items.mapIndexed { index, item ->
            val grams = item.grams.coerceIn(1f, 5000f)
            val factor = grams / 100f
            FoodEntry(
                id = UUID.randomUUID().toString(),
                date = date,
                meal = meal,
                foodName = item.foodName,
                emoji = item.emoji,
                grams = grams,
                kcal = (item.kcalPer100g * factor).roundToInt(),
                protein = item.proteinPer100g * factor,
                carbs = item.carbsPer100g * factor,
                fat = item.fatPer100g * factor,
                timestamp = now - index
            )
        }
        val combined = added + _entries.value
        val truncated = combined.size > MAX_ENTRIES
        val updated = if (truncated) combined.take(MAX_ENTRIES) else combined
        _entries.value = updated
        repository.saveEntries(updated)
        emitAddWithUndo(
            added = added,
            singleMessage = "已添加组合「${combo.name}」 ${added.size} 项 · ${added.sumOf { it.kcal }} 千卡",
            truncated = truncated
        )
    }

    fun deleteCombo(id: String) {
        val target = _combos.value.firstOrNull { it.id == id } ?: return
        val updated = _combos.value.filterNot { it.id == id }
        _combos.value = updated
        repository.saveCombos(updated)
        emitEvent("已删除组合「${target.name}」", "撤销") {
            val restored = listOf(target) + _combos.value
            _combos.value = restored
            repository.saveCombos(restored)
        }
    }

    // ---------------- 提醒设置 ----------------

    fun updateReminderSettings(settings: ReminderSettings) {
        _reminderSettings.value = settings
        repository.saveReminderSettings(settings)
        ReminderScheduler.apply(getApplication(), settings)
    }

    // ---------------- 备份与恢复 ----------------

    fun exportBackupTo(uri: Uri) {
        if (_backupBusy.value) return
        _backupBusy.value = true
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val json = repository.exportBackup()
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                        true
                    } ?: false
                }.getOrDefault(false)
            }
            _backupBusy.value = false
            emitEvent(if (ok) "备份已导出" else "导出失败，请重试")
        }
    }

    fun importBackupFrom(uri: Uri) {
        if (_backupBusy.value) return
        _backupBusy.value = true
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val text = getApplication<Application>().contentResolver.openInputStream(uri)
                        ?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                    text != null && repository.restoreBackup(text)
                }.getOrDefault(false)
            }
            if (ok) reloadAll()
            _backupBusy.value = false
            emitEvent(if (ok) "备份已恢复" else "恢复失败：文件格式不正确")
        }
    }

    /** 恢复备份后重新读取全部数据并同步提醒闹钟 */
    private fun reloadAll() {
        _profile.value = repository.loadProfile()
        _entries.value = repository.loadEntries()
        _customFoods.value = repository.loadCustomFoods()
        _waterByDate.value = repository.loadWater()
        _weights.value = repository.loadWeights()
        _exercises.value = repository.loadExercises()
        _customExercises.value = repository.loadCustomExercises()
        _favorites.value = repository.loadFavorites()
        _combos.value = repository.loadCombos()
        _reminderSettings.value = repository.loadReminderSettings()
        _fasting.value = repository.loadFasting()
        _bodyRecords.value = repository.loadBodyRecords()
        _showProfileOnboarding.value = repository.shouldShowProfileOnboarding()
        addUndoBatch = null
        ReminderScheduler.apply(getApplication(), _reminderSettings.value)
        ReminderScheduler.applyFasting(getApplication(), _fasting.value.activeStartAt, _fasting.value.planHours)
    }

    private fun emitEvent(message: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
        _events.tryEmit(UiEvent(message, actionLabel, onAction))
    }

    fun showMessage(message: String) {
        emitEvent(message)
    }
}
