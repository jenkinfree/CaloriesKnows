package com.calorie.data

/** 常见份量单位，例如“1 碗 150g” */
data class PortionUnit(val label: String, val grams: Int)

/**
 * 按食物名称关键词匹配生活中常用的份量单位，方便快速选择克数。
 * 数值为常见可食部分的估算值，用户仍可在输入框中微调。
 */
object PortionUnits {

    fun forFood(food: FoodItem): List<PortionUnit> {
        val name = food.name
        val cat = food.category
        return when {
            name.contains("蛋白粉") || name.contains("豆浆粉") || name.contains("奶粉") ||
                name.contains("代餐") -> listOf(PortionUnit("1 勺", 30), PortionUnit("1 包", 30))
            name.contains("藕粉") || name.contains("地瓜粉") || name.contains("红薯粉") ||
                name.contains("面粉") ->
                listOf(PortionUnit("1 汤匙", 15), PortionUnit("1 小碗", 100))
            name.contains("米饭") || name.contains("焖饭") || name.contains("拌饭") ||
                name.contains("炒饭") || name.contains("藜麦饭") || name.contains("八宝饭") ||
                name.contains("煲仔饭") || name.contains("盖饭") ->
                listOf(PortionUnit("1 小碗", 100), PortionUnit("1 碗", 150), PortionUnit("1 大碗", 200))
            name.contains("饭团") -> listOf(PortionUnit("1 个", 100), PortionUnit("2 个", 200))
            name.contains("粥") || name.contains("羹") || name.endsWith("汤") ->
                listOf(PortionUnit("1 小碗", 150), PortionUnit("1 碗", 250))
            name.contains("（干）") && (name.contains("面") || name.contains("粉")) ->
                listOf(PortionUnit("1 把", 80), PortionUnit("1 份", 100))
            name.contains("面条") || name.contains("米线") || name.contains("米粉") ||
                name.contains("意大利面") || name.contains("荞麦面") || name.contains("乌冬") ||
                name.contains("粉丝") || name.contains("河粉") || name.contains("拉面") ||
                name.contains("炒面") || name.contains("凉皮") || name.contains("土豆粉") ||
                name.contains("酸辣粉") || name.contains("螺蛳粉") ->
                listOf(PortionUnit("1 小碗", 150), PortionUnit("1 碗", 250))
            name.contains("吐司") || name.contains("面包") ->
                if (name.contains("全麦") || name.contains("吐司")) {
                    listOf(PortionUnit("1 片", 30), PortionUnit("2 片", 60))
                } else {
                    listOf(PortionUnit("1 个", 80), PortionUnit("1 片", 30))
                }
            name.contains("小笼包") || name.contains("汤包") ->
                listOf(PortionUnit("1 个", 25), PortionUnit("1 笼 8 个", 200))
            name.contains("饺") || name.contains("馄饨") || name.contains("云吞") ->
                listOf(PortionUnit("1 个", 20), PortionUnit("10 个", 200))
            name.contains("包子") || name.contains("馒头") || name.contains("花卷") ||
                name.contains("烧饼") || name.contains("窝头") ->
                listOf(PortionUnit("1 个", 80), PortionUnit("2 个", 160))
            name.contains("油条") -> listOf(PortionUnit("1 根", 60))
            name.contains("煎饼") || name.contains("手抓饼") || name.contains("鸡蛋灌饼") ->
                listOf(PortionUnit("1 个", 200), PortionUnit("半个", 100))
            name.contains("饼") && cat == "主食" ->
                listOf(PortionUnit("1 张", 100), PortionUnit("半张", 50))
            name.contains("蛋黄") && cat == "肉蛋奶" ->
                listOf(PortionUnit("1 个蛋黄", 17), PortionUnit("2 个蛋黄", 34))
            name.contains("荷包蛋") && cat == "肉蛋奶" ->
                listOf(PortionUnit("1 个", 50), PortionUnit("2 个", 100))
            name.contains("鸡蛋") && cat == "肉蛋奶" ->
                listOf(PortionUnit("1 个", 50), PortionUnit("2 个", 100))
            name.contains("鹌鹑蛋") -> listOf(PortionUnit("1 个", 10), PortionUnit("5 个", 50))
            cat == "肉蛋奶" && name.endsWith("蛋") ->
                listOf(PortionUnit("1 个", 55), PortionUnit("2 个", 110))
            name.contains("牛奶") || name.contains("豆浆") || name.contains("奶昔") ->
                listOf(PortionUnit("1 杯", 250), PortionUnit("1 盒", 250))
            name.contains("酸奶") ->
                listOf(PortionUnit("1 杯", 150), PortionUnit("1 盒", 100))
            (cat == "零食饮品") && (name.contains("咖啡") || name.contains("茶") ||
                name.contains("可乐") || name.contains("汽水") || name.contains("果汁") ||
                name.contains("饮料") || name.contains("水")) ->
                listOf(PortionUnit("1 杯", 250), PortionUnit("1 瓶", 500))
            cat == "水果" && (name.contains("葡萄") || name.contains("樱桃") ||
                name.contains("车厘子") || name.contains("草莓") || name.contains("蓝莓") ||
                name.contains("圣女果") || name.contains("枣")) ->
                listOf(PortionUnit("1 小把", 100), PortionUnit("1 颗", 8))
            name.contains("西瓜") || name.contains("哈密瓜") || name.contains("甜瓜") ||
                name.contains("香瓜") ->
                listOf(PortionUnit("1 块", 200), PortionUnit("1 小碗", 150))
            name.contains("香蕉") || name.contains("芭蕉") -> listOf(PortionUnit("1 根", 120))
            name.contains("猕猴桃") -> listOf(PortionUnit("1 个", 100), PortionUnit("2 个", 200))
            name.contains("柚子") -> listOf(PortionUnit("1 瓣", 50), PortionUnit("半个", 300))
            name.contains("蛇果") || name.contains("苹果") || name.contains("梨") ||
                name.contains("火龙果") || name.contains("芒果") || name.contains("桃") ->
                listOf(PortionUnit("1 个", 200), PortionUnit("半个", 100))
            name.contains("沙果") || name.contains("海棠果") ->
                listOf(PortionUnit("1 个", 20), PortionUnit("5 个", 100))
            name.contains("山楂干") ->
                listOf(PortionUnit("1 片", 3), PortionUnit("1 小把", 20))
            name.contains("橙") || name.contains("橘") || name.contains("柑") || name.contains("柚") ->
                listOf(PortionUnit("1 个", 150), PortionUnit("1 瓣", 30))
            name.contains("牛油果") -> listOf(PortionUnit("1 个", 150))
            cat != "调味品" && (cat == "坚果" || name.contains("坚果") ||
                name.contains("核桃") || name.contains("花生") || name.contains("瓜子") ||
                name.contains("巴旦木") || name.contains("开心果") || name.contains("腰果")) ->
                listOf(PortionUnit("1 小把", 25), PortionUnit("1 把", 50))
            name.contains("油") && (cat == "调味品" || cat == "坚果") ->
                listOf(PortionUnit("1 茶匙", 5), PortionUnit("1 汤匙", 10))
            cat == "调味品" -> listOf(PortionUnit("1 茶匙", 5), PortionUnit("1 汤匙", 15))
            name.contains("奶片") -> listOf(PortionUnit("1 片", 5), PortionUnit("2 片", 10))
            name.contains("鱼片干") || name.contains("鱼干") ->
                listOf(PortionUnit("1 小包", 30), PortionUnit("1 片", 10))
            name.contains("排骨") || name.contains("大排") || name.contains("小排") ->
                listOf(PortionUnit("1 块", 60), PortionUnit("3 块", 180))
            name.contains("虾米") || name.contains("虾皮") ->
                listOf(PortionUnit("1 汤匙", 10), PortionUnit("1 小把", 20))
            name.contains("虾滑") -> listOf(PortionUnit("1 小勺", 15), PortionUnit("1 份", 100))
            name.contains("蟹棒") -> listOf(PortionUnit("1 根", 15), PortionUnit("3 根", 45))
            name.contains("小龙虾") || name.contains("皮皮虾") ->
                listOf(PortionUnit("1 只", 10), PortionUnit("10 只", 100))
            cat == "肉蛋奶" && name.endsWith("虾") ->
                listOf(PortionUnit("1 只", 12), PortionUnit("10 只", 120))
            cat == "肉蛋奶" && name.contains("蟹") ->
                listOf(PortionUnit("1 只", 120), PortionUnit("2 只", 240))
            name.contains("鸡胸肉") && cat == "肉蛋奶" -> listOf(PortionUnit("1 块", 150))
            name.contains("鸡腿") && cat == "肉蛋奶" -> listOf(PortionUnit("1 个", 100))
            name.contains("豆腐") && cat == "豆制品" ->
                listOf(PortionUnit("1 块", 100), PortionUnit("1 盒", 300))
            cat == "家常菜" || cat == "其他" ->
                listOf(PortionUnit("1 小份", 150), PortionUnit("1 份", 250))
            cat == "蔬菜" -> listOf(PortionUnit("1 份", 100), PortionUnit("1 盘", 200))
            cat == "肉蛋奶" || cat == "豆制品" -> listOf(PortionUnit("1 份", 100))
            else -> listOf(PortionUnit("1 小份", 100), PortionUnit("1 份", 200))
        }
    }
}
