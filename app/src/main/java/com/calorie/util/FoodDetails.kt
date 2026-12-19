package com.calorie.util

import com.calorie.data.FoodItem

/** 每 100 克估算的膳食纤维、钠、糖与血糖生成指数（GI） */
data class FoodDetail(
    val fiberPer100g: Float,
    val sodiumMgPer100g: Int,
    val sugarPer100g: Float,
    /** 血糖生成指数（GI），0 表示几乎不含可消化碳水 */
    val gi: Int,
    val giLabel: String
)

/**
 * 食物营养详情估算：内置食物库仅保存热量与三大营养素，这里按分类与名称关键词
 * 推算膳食纤维、钠、糖与 GI 的参考值，界面上需注明“估算”。
 */
object FoodDetails {

    private val highSodiumKeywords = listOf(
        "腌", "腊", "咸", "酱", "火腿", "培根", "香肠", "榨菜", "酸菜", "腐乳", "皮蛋",
        "方便面", "泡面", "薯片", "辣条", "肉松", "鱼干", "虾皮", "午餐肉", "卤", "熏",
        "牛肉干", "猪肉脯", "鱿鱼丝", "虾条", "凤爪", "话梅", "海苔", "魔芋爽"
    )

    /** 酒类几乎不含钠与纤维，单独识别避免落入零食的默认估值 */
    private val alcoholKeywords = listOf(
        "白酒", "啤酒", "红酒", "黄酒", "米酒", "鸡尾酒", "洋酒", "威士忌", "白兰地",
        "伏特加", "清酒", "果酒"
    )

    fun of(food: FoodItem): FoodDetail {
        val name = food.name
        val cat = food.category
        val fiber = estimateFiber(food)
        val sodium = estimateSodium(food)
        val sugar = estimateSugar(food)
        val gi = estimateGi(food)
        val giLabel = when {
            gi <= 0 -> "低碳水"
            gi < 55 -> "低 GI"
            gi < 70 -> "中 GI"
            else -> "高 GI"
        }
        return FoodDetail(
            fiberPer100g = (fiber * 10f).toInt() / 10f,
            sodiumMgPer100g = sodium,
            sugarPer100g = (sugar * 10f).toInt() / 10f,
            gi = gi,
            giLabel = giLabel
        )
    }

    private fun estimateFiber(food: FoodItem): Float {
        val name = food.name
        val cat = food.category
        return when {
            cat == "零食饮品" && alcoholKeywords.any { name.contains(it) } -> 0f
            name.contains("粥") || name.contains("羹") -> 0.6f
            name.contains("全麦") || name.contains("燕麦") || name.contains("麦麸") -> 7.0f
            name.contains("黑芝麻") || name.contains("奇亚籽") -> 10.0f
            name.contains("木耳") || name.contains("海带") || name.contains("紫菜") -> 3.5f
            name.contains("蘑") || name.contains("菇") -> 2.6f
            food.category == "坚果" -> 6.5f
            name.contains("豆干") || name.contains("豆腐丝") || name.contains("腐竹") ||
                (name.contains("素") && cat == "豆制品") -> 1.5f
            name.contains("豆腐") || name.contains("豆浆") || name.contains("豆奶") -> 0.5f
            cat == "豆制品" && (name.contains("（干）") || name.contains("黑豆") ||
                name.contains("红豆") || name.contains("绿豆") || name.contains("鹰嘴豆")) ->
                if (name.contains("黄豆") || name.contains("黑豆") || name.contains("鹰嘴豆")) 11.0f else 7.5f
            name.contains("毛豆") -> 4.5f
            name.contains("豆") && (cat == "豆制品" || cat == "蔬菜") ->
                if (name.contains("豆芽")) 1.5f else 2.5f
            name.contains("糙米") || name.contains("藜麦") || name.contains("荞麦") ||
                name.contains("红薯") || name.contains("紫薯") || name.contains("玉米") -> 2.6f
            name.contains("米饭") || name.contains("米线") || name.contains("米粉") ||
                name.contains("河粉") || name.contains("凉皮") -> 0.5f
            name.contains("白粥") || name.contains("藕粉") || name.contains("果汁") ||
                name.contains("汽水") || name.contains("可乐") -> 0.2f
            else -> when (food.category) {
                "蔬菜" -> 2.0f
                "水果" -> 2.0f
                "主食" -> 1.4f
                "豆制品" -> 1.8f
                "肉蛋奶" -> 0f
                "零食饮品" -> 0.8f
                "家常菜" -> 1.4f
                "其他" -> 1.2f
                "调味品" -> 0.5f
                else -> 1.0f
            }
        }
    }

    private fun estimateSodium(food: FoodItem): Int {
        val name = food.name
        val cat = food.category
        return when {
            cat == "零食饮品" && alcoholKeywords.any { name.contains(it) } -> when {
                // 蒸馏酒几乎不含钠
                name.contains("白酒") || name.contains("威士忌") || name.contains("白兰地") ||
                    name.contains("伏特加") -> 0
                name.contains("啤酒") -> 8
                name.contains("黄酒") -> 25
                name.contains("红酒") -> 4
                else -> 2
            }
            cat == "调味品" -> when {
                name.contains("盐") -> 39000
                name.contains("酱油") || name.contains("豉油") || name.contains("抽") ||
                    name.contains("鱼露") -> 7000
                name.contains("蚝油") -> 4500
                name.contains("味精") -> 12000
                name.contains("鸡精") -> 20000
                name.contains("油醋汁") -> 600
                name.contains("醋") -> 300
                name.contains("番茄酱") -> 1100
                name.contains("豆瓣酱") || name.contains("辣酱") || name.contains("甜面酱") ||
                    name.contains("咖喱块") || name.contains("火锅底料") -> 3000
                name.contains("沙拉酱") || name.contains("蛋黄酱") || name.contains("千岛酱") -> 700
                name.contains("花生酱") -> 400
                name.contains("芝麻酱") -> 50
                name.contains("淀粉") || name.contains("柠檬汁") -> 5
                name.contains("黄油") -> 600
                name.contains("炼乳") -> 130
                name.contains("粉") || name.contains("孜然") || name.contains("花椒") ||
                    name.contains("八角") || name.contains("桂皮") || name.contains("十三香") -> 60
                name.contains("糖") || name.contains("蜂蜜") || name.contains("果酱") -> 10
                name.contains("油") -> 5
                else -> 1500
            }
            cat == "豆制品" && name.contains("酱") -> 4000
            name.contains("虾皮") -> 5000
            name.contains("榨菜") -> 2500
            highSodiumKeywords.any { name.contains(it) } ->
                if (cat == "家常菜" || cat == "其他") 750 else 900
            cat == "肉蛋奶" -> when {
                name.contains("奶酪") -> 600
                name.contains("奶") -> 50
                else -> 70
            }
            cat == "蔬菜" -> 30
            cat == "水果" -> 5
            cat == "坚果" -> if (name.contains("原味") || name.contains("无盐")) 20 else 250
            cat == "主食" -> when {
                name.contains("米饭") || name.contains("粥") || name.contains("米粉") ||
                    name.contains("米线") || name.contains("河粉") || name.contains("凉皮") ||
                    name.contains("燕麦") || name.contains("红薯") || name.contains("紫薯") ||
                    name.contains("玉米") || name.contains("藜麦") || name.contains("糙米") -> 20
                name.contains("油条") || name.contains("烧饼") || name.contains("煎饼") -> 450
                name.contains("面包") || name.contains("吐司") -> 400
                name.contains("馒头") || name.contains("花卷") || name.contains("包子") -> 180
                else -> 150
            }
            cat == "豆制品" -> if (name.contains("豆干") || name.contains("素")) 500 else 15
            cat == "零食饮品" -> when {
                name.contains("水") || name.contains("茶") || name.contains("咖啡") ||
                    name.contains("可乐") || name.contains("果汁") -> 20
                name.contains("奶茶") -> 80
                name.contains("巧克力") -> 25
                name.contains("蜂蜜") -> 5
                else -> 180
            }
            cat == "家常菜" -> 450
            cat == "其他" -> 500
            else -> 300
        }
    }

    private fun estimateSugar(food: FoodItem): Float {
        val name = food.name
        val cat = food.category
        val carbs = food.carbsPer100g
        return when {
            cat == "零食饮品" && alcoholKeywords.any { name.contains(it) } -> when {
                name.contains("白酒") -> 0f
                name.contains("啤酒") -> 0.1f
                name.contains("红酒") -> carbs * 0.3f
                else -> carbs * 0.5f
            }
            name.contains("蜂蜜") -> carbs * 0.95f
            cat == "调味品" -> when {
                name.contains("糖") || name.contains("蜂蜜") -> carbs * 0.95f
                name.contains("果酱") || name.contains("甜面酱") || name.contains("番茄酱") ||
                    name.contains("蚝油") || name.contains("甜辣酱") || name.contains("烧烤酱") ||
                    name.contains("照烧酱") -> carbs * 0.8f
                name.contains("淀粉") || name.contains("油") || name.contains("粉") ||
                    name.contains("盐") || name.contains("味精") || name.contains("鸡精") ||
                    name.contains("醋") || name.contains("料酒") -> 0f
                name.contains("沙拉酱") || name.contains("蛋黄酱") || name.contains("千岛酱") -> carbs * 0.5f
                else -> carbs * 0.2f
            }
            cat == "水果" -> {
                val ratio = when {
                    name.contains("莓") || name.contains("樱桃") || name.contains("车厘子") ||
                        name.contains("柠檬") || name.contains("青柠") || name.contains("牛油果") -> 0.45f
                    name.contains("香蕉") || name.contains("葡萄") || name.contains("荔枝") ||
                        name.contains("龙眼") -> 0.85f
                    name.contains("干") -> 0.6f
                    else -> 0.7f
                }
                carbs * ratio
            }
            cat == "零食饮品" -> when {
                name.contains("薯片") || name.contains("锅巴") || name.contains("辣条") -> carbs * 0.05f
                name.contains("糖") || name.contains("山楂片") || name.contains("话梅") -> carbs * 0.85f
                name.contains("葡萄干") || name.contains("芒果干") -> carbs * 0.85f
                name.contains("蛋糕") || name.contains("饼干") || name.contains("面包") ||
                    name.contains("巧克力") || name.contains("派") || name.contains("奶酪棒") -> carbs * 0.55f
                name.contains("可乐") || name.contains("汽水") || name.contains("果汁") ||
                    name.contains("奶茶") || name.contains("饮料") || name.contains("酸奶") -> carbs * 0.9f
                name.contains("咖啡") || name.contains("茶") -> carbs * 0.85f
                else -> carbs * 0.3f
            }
            name.contains("糖醋") || name.contains("甜") || name.contains("蜜汁") ||
                name.contains("拔丝") -> carbs * 0.35f
            (cat == "主食" || cat == "其他") && (name.contains("米饭") || name.contains("粥") ||
                name.contains("米线") || name.contains("米粉") || name.contains("河粉")) -> carbs * 0.02f
            cat == "主食" || cat == "其他" -> carbs * 0.08f
            cat == "肉蛋奶" -> when {
                name.contains("奶酪") -> carbs * 0.15f
                name.contains("奶") -> carbs * 0.9f
                else -> 0f
            }
            cat == "坚果" || cat == "豆制品" -> 0f
            cat == "蔬菜" -> carbs * 0.4f
            else -> carbs * 0.15f
        }
    }

    private fun estimateGi(food: FoodItem): Int {
        val name = food.name
        val cat = food.category
        return when (cat) {
            "肉蛋奶" -> if (name.contains("奶") || name.contains("奶酪")) 30 else 0
            "豆制品" -> 30
            "坚果" -> 20
            "蔬菜" -> when {
                name.contains("土豆") || name.contains("红薯") || name.contains("山药") ||
                    name.contains("芋头") || name.contains("南瓜") || name.contains("胡萝卜") ||
                    name.contains("玉米") || name.contains("莲藕") -> 65
                else -> 25
            }
            "水果" -> when {
                name.contains("西瓜") -> 72
                name.contains("香蕉") || name.contains("荔枝") || name.contains("龙眼") ||
                    name.contains("菠萝") || name.contains("芒果") || name.contains("猕猴桃") -> 52
                name.contains("葡萄") -> 43
                name.contains("番茄") -> 15
                name.contains("苹果") || name.contains("梨") || name.contains("桃") ||
                    name.contains("橙") || name.contains("橘") || name.contains("柚") ||
                    name.contains("莓") || name.contains("樱桃") || name.contains("车厘子") -> 40
                else -> 45
            }
            "主食" -> when {
                name.contains("白粥") || name.contains("大米粥") || name.contains("米粥") -> 78
                name.contains("糯米") || name.contains("粽子") || name.contains("年糕") -> 85
                name.contains("米饭") && !name.contains("糙米") && !name.contains("藜麦") &&
                    !name.contains("焖饭") -> 83
                name.contains("馒头") || name.contains("花卷") -> 85
                name.contains("面条") || name.contains("挂面") || name.contains("拉面") -> 81
                name.contains("米线") || name.contains("米粉") || name.contains("河粉") ||
                    name.contains("凉皮") -> 70
                name.contains("吐司") || name.contains("面包") -> if (name.contains("全麦")) 50 else 75
                name.contains("全麦") -> 50
                name.contains("燕麦") -> 55
                name.contains("糙米") -> 55
                name.contains("藜麦") -> 53
                name.contains("荞麦") -> 54
                name.contains("玉米") -> 55
                name.contains("红薯") -> 54
                name.contains("紫薯") -> 60
                name.contains("土豆") -> 66
                name.contains("油条") || name.contains("烧饼") -> 75
                name.contains("饺子") || name.contains("包子") || name.contains("馄饨") -> 65
                else -> 65
            }
            "零食饮品" -> when {
                alcoholKeywords.any { name.contains(it) } -> when {
                    name.contains("白酒") -> 0
                    name.contains("红酒") -> 20
                    name.contains("啤酒") -> 75
                    else -> 65
                }
                name.contains("可乐") || name.contains("汽水") || name.contains("果汁") ||
                    name.contains("饼干") || name.contains("蛋糕") -> 65
                name.contains("奶茶") -> 60
                name.contains("巧克力") -> 50
                name.contains("牛奶") -> 27
                name.contains("酸奶") -> 36
                name.contains("蛋白粉") -> 40
                else -> 55
            }
            "其他" -> if (name.contains("沙拉")) 25 else 60
            "家常菜" -> when {
                name.contains("土豆") || name.contains("糖醋") || name.contains("拔丝") -> 65
                else -> 55
            }
            "调味品" -> if (name.contains("酱") || name.contains("糖") || name.contains("蜂蜜")) 65 else 30
            else -> 55
        }
    }
}
