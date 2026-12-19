package com.calorie.data

/**
 * 常见运动项目及代谢当量（MET），实际消耗 = MET × 3.5 × 体重(kg) / 200 × 时长(分钟)（千卡）。
 * 同一运动按强度分档（如慢走 / 快走、慢跑 / 跑步 / 快跑），MET 取对应强度的参考值，仅供参考。
 */
object ExerciseCatalog {

    val categories: List<String> = listOf("有氧", "球类", "力量", "身心", "日常", "其他")

    val items: List<ExerciseItem> = listOf(
        // ---------------- 有氧 ----------------
        ExerciseItem("walk", "快走", "🚶", 3.8f, category = "有氧"),
        ExerciseItem("jog", "慢跑", "🏃", 7.0f, category = "有氧"),
        ExerciseItem("run", "跑步", "🏃‍♂️", 9.8f, category = "有氧"),
        ExerciseItem("fast_run", "快跑", "🏃‍♂️", 11.5f, category = "有氧"),
        ExerciseItem("cycling", "骑行", "🚴", 7.5f, category = "有氧"),
        ExerciseItem("cycling_easy", "休闲骑行", "🚲", 5.5f, category = "有氧"),
        ExerciseItem("cycling_fast", "快速骑行", "🚴", 10.0f, category = "有氧"),
        ExerciseItem("swim", "游泳", "🏊", 8.3f, category = "有氧"),
        ExerciseItem("swim_easy", "休闲游泳", "🏊", 6.0f, category = "有氧"),
        ExerciseItem("swim_fast", "快速游泳", "🏊", 9.8f, category = "有氧"),
        ExerciseItem("rope", "跳绳", "🤸", 11.0f, category = "有氧"),
        ExerciseItem("rope_easy", "慢速跳绳", "🪢", 8.8f, category = "有氧"),
        ExerciseItem("rope_fast", "快速跳绳", "🪢", 12.3f, category = "有氧"),
        ExerciseItem("stair", "爬楼梯", "🧗", 7.0f, category = "有氧"),
        ExerciseItem("aerobics", "有氧操", "💃", 6.5f, category = "有氧"),
        ExerciseItem("elliptical", "椭圆机", "🏃", 5.0f, category = "有氧"),
        ExerciseItem("rowing", "划船机", "🚣", 7.0f, category = "有氧"),
        ExerciseItem("stair_machine", "登山机", "🪜", 8.0f, category = "有氧"),
        ExerciseItem("hiit", "HIIT", "🔥", 10.5f, category = "有氧"),
        ExerciseItem("jumping_jack", "开合跳", "🤸", 8.0f, category = "有氧"),
        ExerciseItem("burpee", "波比跳", "🔥", 9.0f, category = "有氧"),
        ExerciseItem("hike", "徒步", "🥾", 5.8f, category = "有氧"),
        ExerciseItem("skiing", "滑雪", "⛷️", 7.0f, category = "有氧"),
        ExerciseItem("skating", "滑冰", "⛸️", 7.0f, category = "有氧"),

        // ---------------- 球类 ----------------
        ExerciseItem("basketball", "篮球", "🏀", 7.5f, category = "球类"),
        ExerciseItem("football", "足球", "⚽", 8.0f, category = "球类"),
        ExerciseItem("badminton", "羽毛球", "🏸", 5.5f, category = "球类"),
        ExerciseItem("tabletennis", "乒乓球", "🏓", 4.5f, category = "球类"),
        ExerciseItem("tennis", "网球", "🎾", 7.3f, category = "球类"),
        ExerciseItem("volleyball", "排球", "🏐", 4.0f, category = "球类"),
        ExerciseItem("billiards", "台球", "🎱", 2.5f, category = "球类"),
        ExerciseItem("golf", "高尔夫", "⛳", 4.8f, category = "球类"),
        ExerciseItem("bowling", "保龄球", "🎳", 3.8f, category = "球类"),

        // ---------------- 力量 ----------------
        ExerciseItem("strength", "力量训练", "🏋️", 5.5f, category = "力量"),
        ExerciseItem("pushup", "俯卧撑", "💪", 8.0f, category = "力量"),
        ExerciseItem("situp", "仰卧起坐", "🤸", 4.5f, category = "力量"),
        ExerciseItem("squat", "深蹲", "🦵", 5.0f, category = "力量"),
        ExerciseItem("pullup", "引体向上", "🧗", 8.0f, category = "力量"),
        ExerciseItem("dumbbell", "哑铃训练", "🏋️", 5.0f, category = "力量"),
        ExerciseItem("kettlebell", "壶铃训练", "🔔", 8.0f, category = "力量"),

        // ---------------- 身心 ----------------
        ExerciseItem("yoga", "瑜伽", "🧘", 2.8f, category = "身心"),
        ExerciseItem("stretch", "拉伸", "🙆", 2.3f, category = "身心"),
        ExerciseItem("pilates", "普拉提", "🤸", 3.0f, category = "身心"),
        ExerciseItem("taichi", "太极", "☯️", 3.0f, category = "身心"),
        ExerciseItem("baduanjin", "八段锦", "🧘", 2.8f, category = "身心"),
        ExerciseItem("meditation", "冥想", "🧘‍♂️", 1.3f, category = "身心"),
        ExerciseItem("dance", "跳舞", "💃", 5.5f, category = "身心"),
        ExerciseItem("square_dance", "广场舞", "💃", 4.5f, category = "身心"),

        // ---------------- 日常 ----------------
        ExerciseItem("stroll", "散步", "🚶", 3.0f, category = "日常"),
        ExerciseItem("dog_walk", "遛狗", "🐕", 3.0f, category = "日常"),
        ExerciseItem("housework", "家务", "🧹", 3.3f, category = "日常"),
        ExerciseItem("mopping", "拖地", "🧽", 3.5f, category = "日常"),
        ExerciseItem("shopping", "买菜购物", "🛒", 2.3f, category = "日常"),
        ExerciseItem("gardening", "园艺", "🌱", 3.8f, category = "日常"),
        ExerciseItem("standing", "站立", "🧍", 1.8f, category = "日常"),

        // ---------------- 其他 ----------------
        ExerciseItem("rock_climbing", "攀岩", "🧗", 8.0f, category = "其他"),
        ExerciseItem("boxing", "拳击", "🥊", 7.8f, category = "其他"),
        ExerciseItem("martial_arts", "武术", "🥋", 10.3f, category = "其他"),
        ExerciseItem("skateboard", "滑板", "🛹", 5.0f, category = "其他"),
        ExerciseItem("horseback", "骑马", "🐎", 5.8f, category = "其他")
    )
}
