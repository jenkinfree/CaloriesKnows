# 知重（CalorieDiary）

基于 Kotlin + Jetpack Compose + Material 3 的本地热量记录与计算 Android 应用（包名 `com.calorie`），帮助用户记录每日饮食与运动、估算每日热量目标、查看周期趋势与营养报告，并提供桌面小组件。所有数据仅保存在本机（SharedPreferences），无需联网、无需登录，仅申请通知与开机广播权限用于本地用餐 / 喝水提醒。

## 功能

- **今日**：环形进度卡展示已摄入 / 每日目标 / 剩余热量（记录运动后自动切换为净摄入并按「摄入 − 运动」抵扣），三大营养素（蛋白质、碳水、脂肪）进度条，并根据剩余热量与蛋白质缺口给出「推荐搭配」（可换一个组合、一键记入当前餐次）；按早餐、午餐、晚餐、加餐分组的饮食记录；标题行提供「拍照识别」入口；支持前后切换日期、点击日期弹出日期选择器（仅可选今天及以前）查看与补记历史记录、一键回到今天、一键复制前一天记录；点击记录可修改克数与餐次，并在编辑弹窗查看纤维 / 糖 / 钠 / GI 估算；删除饮食、运动与断食记录后可在底部提示条中撤销；每餐支持「存为组合」，把整餐记录保存为可复用的组合食物；内置饮水记录卡片，按体重估算每日饮水目标，支持 +200ml / +300ml / +500ml 快捷打卡与清零；轻断食卡片可选择 14:10 / 16:8 / 18:6 / 20:4 方案，实时计时展示已断食时长与目标进度，结束后保存历史记录（最多 30 条，可删除并撤销）；运动消耗卡片内置 60 种常见运动（按有氧 / 球类 / 力量 / 身心 / 日常 / 其他分类筛选，同项运动含强度分档如慢跑 / 跑步 / 快跑、休闲 / 快速骑行等），按项目 MET 强度 × 当前体重 × 时长估算消耗，支持添加自定义运动（名称、图标与 1–20 MET 强度，可删除），运动记录可随时删除。
- **添加食物**：内置 857 种常见食物（主食 / 肉蛋奶 / 蔬菜 / 水果 / 豆制品 / 坚果 / 零食饮品 / 家常菜 / 其他 / 调味品 10 个分类，数值为每 100g 热量与营养素；筛选项另含「全部」与「自定义」），支持按名称 / 全拼 / 首字母 / 拼音子序列搜索（如 `jirou`、`jir`、`xr` 均可匹配鸡胸肉），输入关键词时自动在全部食物中搜索并在计数行提示；分类筛选、星标收藏与「我的收藏」快捷区、「我的组合」一键记入整餐、最近常吃快捷入口；营养筛选与排序收敛为单个「筛选」按钮弹出的底部面板（可重置 / 完成）：营养筛选（低卡 ≤ 100 千卡、高蛋白 ≥ 10g、低脂 ≤ 3g，均为每 100g）与排序（默认、热量由低到高 / 由高到低、蛋白由高到低）；克数输入（1–5000g）与快捷份量（50g / 100g / 150g / 200g / 300g）、实时热量预览；份量弹窗内提供按食物关键词匹配的常见份量单位（如 1 碗米饭 150g、1 个鸡蛋 50g、1 片吐司 30g 等）与按类别估算的营养详情（膳食纤维、钠、糖、GI 及低 / 中 / 高 GI 标签，仅供参考）；支持创建与删除自定义食物，创建时校验热量为 0–900 整数、膳食纤维之外的三大营养素各自 ≤ 100g、三项合计不超过每 100g 上限且不得与现有食物重名。
- **拍照识别**：拍照或从相册选择食物照片，使用端侧 LiteRT 食物识别模型（Google AIY Food Classifier，2024 类食物标签，含大量中式菜肴）离线识别并映射到内置食物库，给出候选食物、匹配置信度与建议份量，点击候选可继续调整克数后记入所选餐次；识别失败或不准时可直接使用页面内手动搜索兜底，图片预览等比缩放不裁切；识别结果仅供参考，可随时返回手动记录。
- **统计**：分「数据概览」「饮食与身体」两个 Tab，支持近 7 天 / 近 30 天周期切换：
  - 数据概览：热量柱状图（按净热量展示，超出目标标红，叠加每日目标虚线）、周期平均摄入、达标天数、今日摄入、日均运动消耗与日均净摄入（摄入 − 运动）、周期对比（与上一个等长周期对比日均摄入 / 运动 / 净摄入 / 记录天数及变化幅度）、本周摘要卡片（自然周日均净摄入 / 运动消耗 / 记录天数、与上周同期对比，并可一键生成周报图片分享）、营养周报 / 月报（满分 100 分：记录规律 25 + 热量控制 25 + 蛋白质 20 + 宏量结构 15 + 食物多样性 15，展示各分项得分与改善建议）、周期日均营养素进度（目标随供能比设置联动）。
  - 饮食与身体：餐次能量占比（堆叠条 + 四餐占比明细）、营养素来源分布（蛋白 / 碳水 / 脂肪可切换，展示贡献前 5 的食物与占比）、体重趋势图（支持每天记录体重并展示较首次变化，可展开管理全部记录并逐条删除）、身体围度与体脂（记录体脂率、腰围、臀围、胸围，按指标切换折线图并展示较首次变化与腰臀比，可展开管理并删除）以及最近 8 条记录。
- **我的**：顶部展示当前实际目标与 BMI；填写性别、年龄、身高、体重、活动水平与目标方向（减脂 / 保持 / 增肌），自动估算 BMR、TDEE、每日推荐摄入与 BMI（修改体重会自动记入当日体重趋势）；支持开启自定义每日热量目标（800–6000 千卡，步进 50，可恢复系统推荐值）；目标体重支持设置、±0.5kg 微调与清除，展示当前体重到目标体重的进度条与按热量差估算的预计达成日期；营养素供能比支持均衡（25/50/25）、高蛋白（35/40/25）、低碳水（30/30/40）预设与自定义比例（三项合计需为 100%，今日页与统计页目标同步更新）；提醒设置支持开启用餐提醒（早 / 午 / 晚餐时间可调）与喝水提醒（开始时间、每 1–3 小时一次，最晚 21:00），基于 AlarmManager 本地通知，首次开启会请求通知权限，重启后自动恢复；身体数据 / 提醒设置 / 热量计算 / 数据管理分组支持折叠并显示当前摘要；步进器支持长按连发与点击数值直接输入；数据管理支持导出 JSON 备份到文件与从备份恢复（恢复会覆盖本地全部数据，操作前二次确认，处理期间按钮禁用），以及清空今日 / 全部记录（二次确认）。
- **桌面小组件**：4×2 可缩放桌面小组件「今日热量」，展示当天日期、今日已摄入热量、每日目标、还可摄入（超出时显示「已超出 xxx 千卡」并暖色提示）与运动抵扣，配净摄入进度条；点击任意区域打开应用；饮食 / 运动 / 资料变化或恢复备份时实时刷新，每日 00:00 后自动切换到新一天数据，设备重启或每次打开应用时也会同步校准。

## 桌面小组件使用

1. 安装应用后，在桌面长按空白处，选择「小组件」「卡片」或「添加工具」（名称随桌面而异）。
2. 在列表中找到「知重」，选择「今日热量」并拖到桌面。
3. 长按卡片边缘可横向 / 纵向缩放；不想要时将其拖到「移除」即可。

## 热量计算规则

- 基础代谢 BMR：Mifflin-St Jeor 公式（男 `+5`，女 `-161`，最低 800 千卡）。
- 每日总消耗 TDEE = BMR × 活动系数（久坐 1.2 / 轻度 1.375 / 中度 1.55 / 高度 1.725）。
- 推荐摄入 = max(TDEE + 目标增减（减脂 -400 / 保持 0 / 增肌 +300）, 1200)。
- 实际目标 = 自定义目标（若开启）否则推荐摄入。
- 营养素目标按用户设置的供能比换算为克数（默认 25% 蛋白质、50% 碳水、25% 脂肪；蛋白 / 碳水按 4 千卡/g，脂肪按 9 千卡/g），今日页与统计页同步生效。
- 每日饮水目标 = 体重(kg) × 30ml，取整到 100ml，限制在 1500–4000ml。
- 运动消耗 = MET × 3.5 × 体重(kg) / 200（千卡/分钟）× 运动时长（分钟），随当前体重动态校准；自定义运动可填写 1–20 的 MET 强度。MET 为包含静息代谢的总消耗口径，若「活动水平」已按运动习惯选择较高系数，需注意避免与运动记录重复估算。
- 营养评分与推荐搭配：营养评分满分 100 分（记录规律 / 热量控制 / 蛋白质 / 宏量结构 / 食物多样性），推荐搭配按剩余热量（上限 700 千卡，加餐 350 千卡）与蛋白质缺口从常见食物中取整到 10g 组合；食物营养详情（纤维 / 钠 / 糖 / GI）与常见份量克数为按分类与名称关键词的估算值，仅供参考。
- 净摄入 = 摄入 − 运动消耗，每日还可摄入相应抵扣。
- 目标体重按每公斤体重约 7700 千卡热量差估算达成天数：减脂取 TDEE − 每日目标，增肌取每日目标 − TDEE，日热量差小于 50 千卡或预计超过 3650 天时不给出预计日期。
- BMI = 体重(kg) / 身高(m)²，按中国成人标准（<18.5 偏瘦、<24 正常、<28 超重、否则肥胖）标注。

## 数据与隐私

- 所有数据保存在本机 `SharedPreferences`（`calorie_prefs`），包括个人资料、饮食记录（最多 1000 条）、自定义食物、饮水、体重、运动记录与自定义运动、收藏、组合、提醒设置、轻断食状态与历史（最多 30 条）、身体围度与体脂。
- 支持导出 / 恢复 JSON 备份，备份涵盖上述全部本地数据；恢复会覆盖当前全部数据。
- 仅申请 `POST_NOTIFICATIONS`（Android 13+ 通知）与 `RECEIVE_BOOT_COMPLETED`（重启后恢复提醒闹钟）权限；拍照使用系统相机 Intent 与照片选择器，不申请相机 / 存储权限，应用无网络权限。

## 技术栈

- Kotlin 2.0.21、Jetpack Compose（BOM 2024.12.01）、Material 3 1.3.1、Material Icons Extended
- AGP 8.7.3、Gradle 8.9（Kotlin DSL + Version Catalog）
- AndroidX Lifecycle ViewModel / `collectAsStateWithLifecycle`；`SavedStateHandle` 保存当前查看日期
- 数据持久化：`SharedPreferences` + `org.json`（支持整库导出 / 恢复 JSON 备份）
- 本地提醒：`AlarmManager.setAndAllowWhileIdle` 单次闹钟 + `BroadcastReceiver` 触发后重排 + `NotificationCompat` 通知，开机广播恢复闹钟
- 桌面小组件：`AppWidgetProvider` + `RemoteViews`（零额外依赖），单次闹钟每日零点自动刷新
- 拍照识别：LiteRT `com.google.ai.edge.litert:litert:1.0.1` 加载内置端侧食物模型（`assets/food_model.tflite`，约 21MB）与标签映射表（`assets/food_label_map.txt`），系统相机 Intent（`TakePicture` + `FileProvider`）、系统照片选择器（`PickVisualMedia`），图片仅在本机处理，不申请相机权限
- minSdk 26，compileSdk / targetSdk 35，Java / Kotlin 目标 JVM 17
- Release 构建开启 R8 代码压缩与资源精简，本地离线分发沿用 debug 签名

## 工程结构

```
app/src/main/
├── AndroidManifest.xml
├── assets/
│   ├── food_model.tflite        # 端侧食物识别模型（Google AIY Food Classifier）
│   └── food_label_map.txt       # 模型标签 → 内置食物 ID 映射表
├── java/com/calorie/
│   ├── MainActivity.kt          # 入口：enableEdgeToEdge + 刷新小组件 + CalorieTheme + AppRoot
│   ├── data/
│   │   ├── Models.kt            # MealType / Gender / ActivityLevel / Goal / MacroPreset / UserProfile / FoodItem / FoodEntry / WeightRecord / ExerciseItem / ExerciseEntry / FoodCombo / ReminderSettings / BodyRecord / FastingState 等
│   │   ├── ExerciseCatalog.kt   # 60 种常见运动项目（6 个分类）与 MET 强度分档
│   │   ├── FoodDatabase.kt      # 857 种内置食物与分类
│   │   ├── PortionUnits.kt      # 常见份量单位（碗 / 个 / 片 / 杯 / 勺等）关键词映射
│   │   └── CalorieRepository.kt # SharedPreferences + JSON 本地存储、整库备份导出 / 恢复与小组件刷新联动
│   ├── reminder/
│   │   ├── ReminderScheduler.kt # 用餐 / 喝水提醒的本地闹钟调度
│   │   └── ReminderReceiver.kt  # 提醒通知接收器 ReminderReceiver 与开机恢复广播 BootReceiver
│   ├── widget/
│   │   └── CalorieWidgetProvider.kt # 桌面「今日热量」小组件（RemoteViews 渲染、数据变化刷新、零点自动刷新）
│   ├── util/
│   │   ├── CalorieCalculator.kt # BMR / TDEE / 目标 / 营养素供能比 / 饮水目标 / BMI / 运动消耗（MET）/ 目标体重预计日期 / 日期工具
│   │   ├── FoodDetails.kt       # 膳食纤维 / 钠 / 糖 / GI 按类别估算
│   │   ├── NutritionReport.kt   # 营养周报 / 月报评分与改善建议
│   │   ├── MealRecommender.kt   # 按剩余热量与蛋白质缺口的搭配推荐
│   │   ├── PinyinData.kt        # 内置食物常用汉字无声调拼音表
│   │   ├── PinyinMatcher.kt     # 拼音 / 首字母 / 拼音子序列匹配与排序打分
│   │   ├── WeeklySummaryShare.kt # 本周摘要卡片 Canvas 绘制与图片分享（FileProvider）
│   │   └── FoodImageAnalyzer.kt # LiteRT 端侧食物模型推理（EXIF 摆正 / 裁剪 / 请求竞态保护）与标签→食物映射 / 图片预览缩放
│   └── ui/
│       ├── AppViewModel.kt      # 状态与业务编排（StateFlow + 全局 Snackbar 事件流）
│       ├── AppRoot.kt           # 底部导航（今日 / 统计 / 我的，支持左右滑动）与全屏添加食物 / 拍照识别页路由
│       ├── components/
│       │   ├── AmountDialog.kt  # 份量输入弹窗（克数输入、快捷份量、常见份量单位、营养详情与热量预览）
│       │   └── Common.kt        # MacroBar 进度条、PresetButtonRow 预设按钮与数字格式化工具
│       ├── screens/
│       │   ├── TodayScreen.kt       # 今日 / 历史记录页（摘要、营养素、餐次、推荐、饮水、断食、运动）
│       │   ├── TodayDialogs.kt      # 编辑记录 / 存为组合 / 运动选择与自定义运动弹窗
│       │   ├── AddFoodScreen.kt     # 添加食物页（搜索、分类、筛选面板、收藏 / 组合 / 最近、自定义食物）
│       │   ├── PhotoScanScreen.kt   # 拍照识别页（拍照 / 相册、候选结果、手动搜索兜底）
│       │   ├── StatsScreen.kt       # 统计页（数据概览 / 饮食与身体双 Tab）
│       │   ├── StatsComponents.kt   # 统计页图表、统计卡、分组标题等公共组件
│       │   ├── ProfileScreen.kt     # 我的页（资料、目标、供能比、提醒、备份与清空）
│       │   └── ProfileComponents.kt # 我的页分组卡片、步进器、目标体重 / 供能比卡片与弹窗
│       └── theme/Theme.kt       # 浅色 / 深色 Material 3 配色与 AppColors 语义色
└── res/
    ├── layout/widget_calorie.xml      # 桌面小组件布局
    ├── xml/calorie_widget_info.xml    # 桌面小组件配置
    ├── drawable/widget_background.xml # 小组件圆角渐变背景
    ├── drawable/widget_progress.xml   # 小组件进度条样式
    └── ...                            # 图标、主题与字符串资源
```

## 构建与安装

```powershell
# 构建 Debug APK（需 JDK 17 与 Android SDK，sdk.dir 配置在 local.properties）
.\gradlew.bat assembleDebug

# 构建 Release APK（R8 压缩 + 资源精简，沿用 debug 签名可直接安装）
.\gradlew.bat assembleRelease

# 产物位于
app\build\outputs\apk\debug\app-debug.apk
app\build\outputs\apk\release\app-release.apk

# 通过 adb 安装到已开启 USB 调试的设备
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

也可以直接拷贝 APK 到手机手动安装。本机已配置 `local.properties`（`sdk.dir=D\:\\Program Files\\Android\\Sdk`）；无网络环境可在命令后追加 `--offline` 复用 Gradle 缓存（release 构建已关闭 lint 检查）。
