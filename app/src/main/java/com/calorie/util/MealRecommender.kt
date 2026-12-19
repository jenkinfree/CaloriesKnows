package com.calorie.util

import com.calorie.data.FoodDatabase
import com.calorie.data.FoodItem
import com.calorie.data.MealType
import kotlin.math.roundToInt

/** 推荐搭配中的一项食物及建议克数 */
data class SuggestedPortion(
    val food: FoodItem,
    val grams: Int
) {
    val kcal: Int get() = (food.kcalPer100g * grams / 100f).roundToInt()
    val protein: Float get() = food.proteinPer100g * grams / 100f
    val carbs: Float get() = food.carbsPer100g * grams / 100f
    val fat: Float get() = food.fatPer100g * grams / 100f
}

/** 一套按剩余热量与蛋白质缺口生成的搭配建议 */
data class MealSuggestion(
    val title: String,
    val items: List<SuggestedPortion>
) {
    val totalKcal: Int get() = items.sumOf { it.kcal }
    val totalProtein: Float get() = items.sumOf { it.protein.toDouble() }.toFloat()
    val totalCarbs: Float get() = items.sumOf { it.carbs.toDouble() }.toFloat()
    val totalFat: Float get() = items.sumOf { it.fat.toDouble() }.toFloat()
}

/**
 * 根据今日剩余热量与蛋白质缺口，从常见食物中组合出一套搭配建议，
 * 克数按剩余预算动态调整；variant 用于“换一个”切换不同组合。
 */
object MealRecommender {

    private data class MealTemplate(
        val proteinName: String,
        val minProteinGrams: Int,
        val maxProteinGrams: Int,
        val baseName: String,
        val minBaseGrams: Int,
        val maxBaseGrams: Int,
        val extraName: String? = null,
        val extraGrams: Int = 0
    )

    private val breakfastTemplates = listOf(
        MealTemplate("鸡蛋", 50, 100, "燕麦片（干）", 30, 80, "苹果", 100),
        MealTemplate("无糖酸奶", 100, 200, "全麦面包", 60, 120, "香蕉", 100),
        MealTemplate("牛奶", 150, 300, "燕麦片（干）", 30, 80, "香蕉", 100)
    )

    private val mainMealTemplates = listOf(
        MealTemplate("鸡胸肉", 70, 200, "米饭（熟）", 60, 300, "西兰花", 150),
        MealTemplate("虾", 70, 200, "红薯", 100, 300, "菠菜", 150),
        MealTemplate("瘦牛肉", 70, 150, "糙米饭（熟）", 60, 300, "番茄", 150),
        MealTemplate("豆腐", 100, 250, "玉米", 80, 220, "黄瓜", 150),
        MealTemplate("三文鱼", 70, 150, "糙米饭（熟）", 60, 300, "生菜", 120)
    )

    private val snackTemplates = listOf(
        MealTemplate("无糖酸奶", 100, 200, "苹果", 100, 200),
        MealTemplate("希腊酸奶", 100, 200, "蓝莓", 50, 150),
        MealTemplate("牛奶", 200, 300, "香蕉", 80, 150)
    )

    fun suggest(
        remainingKcal: Int,
        remainingProtein: Float,
        meal: MealType,
        variant: Int = 0
    ): MealSuggestion? {
        if (remainingKcal < 120) return null
        val templates = when (meal) {
            MealType.BREAKFAST -> breakfastTemplates
            MealType.SNACK -> snackTemplates
            else -> mainMealTemplates
        }
        val template = templates[((variant % templates.size) + templates.size) % templates.size]
        val proteinFood = findFood(template.proteinName) ?: return null
        val baseFood = findFood(template.baseName) ?: return null
        val budget = remainingKcal.coerceIn(120, if (meal == MealType.SNACK) 350 else 700)

        // 1. 蛋白来源：按剩余蛋白质缺口估算克数，并受预算上限约束
        val proteinNeed = remainingProtein.coerceAtLeast(if (meal == MealType.SNACK) 8f else 18f)
        var proteinGrams = roundTo10(
            proteinNeed / proteinFood.proteinPer100g.coerceAtLeast(0.1f) * 100f
        ).coerceIn(template.minProteinGrams, template.maxProteinGrams)
        if (proteinFood.kcalPer100g > 0) {
            val maxGramsForBudget = floorTo10(budget * 0.55f / proteinFood.kcalPer100g * 100f)
            if (maxGramsForBudget >= template.minProteinGrams) {
                proteinGrams = proteinGrams.coerceAtMost(maxGramsForBudget)
            }
        }

        val items = mutableListOf<SuggestedPortion>()
        items += SuggestedPortion(proteinFood, proteinGrams.coerceAtLeast(10))
        var usedKcal = kcalOf(proteinFood, proteinGrams)

        // 2. 蔬菜 / 水果配菜：预算充足时加入
        val extraFood = template.extraName?.let { findFood(it) }
        if (extraFood != null) {
            val extraKcal = kcalOf(extraFood, template.extraGrams)
            if (usedKcal + extraKcal <= budget) {
                items += SuggestedPortion(extraFood, template.extraGrams)
                usedKcal += extraKcal
            }
        }

        // 3. 主食 / 水果：填充剩余预算
        val remainingBudget = budget - usedKcal
        val minBaseKcal = kcalOf(baseFood, template.minBaseGrams)
        if (remainingBudget >= minBaseKcal) {
            var baseGrams = roundTo10(
                (remainingBudget - 5).coerceAtLeast(10) * 0.9f / baseFood.kcalPer100g.coerceAtLeast(1) * 100f
            ).coerceIn(template.minBaseGrams, template.maxBaseGrams)
            while (baseGrams > template.minBaseGrams &&
                kcalOf(baseFood, baseGrams) > remainingBudget
            ) {
                baseGrams -= 10
            }
            items += SuggestedPortion(baseFood, baseGrams)
        }

        val title = when (meal) {
            MealType.BREAKFAST -> "推荐早餐"
            MealType.LUNCH -> "推荐午餐"
            MealType.DINNER -> "推荐晚餐"
            MealType.SNACK -> "推荐加餐"
        }
        return MealSuggestion(title = title, items = items)
    }

    private fun findFood(name: String): FoodItem? =
        FoodDatabase.foods.firstOrNull { it.name == name }

    private fun kcalOf(food: FoodItem, grams: Int): Int =
        (food.kcalPer100g * grams / 100f).roundToInt()

    private fun roundTo10(value: Float): Int =
        ((value / 10f).roundToInt() * 10).coerceAtLeast(10)

    private fun floorTo10(value: Float): Int =
        ((value / 10f).toInt() * 10).coerceAtLeast(0)
}
