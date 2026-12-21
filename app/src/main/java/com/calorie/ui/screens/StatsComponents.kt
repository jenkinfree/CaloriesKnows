package com.calorie.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calorie.data.WeightRecord
import com.calorie.ui.components.formatDecimal
import com.calorie.util.CalorieCalculator

/** 清洗小数输入：仅保留数字和一个小数点，整数部分最多 [intDigits] 位，小数最多 1 位 */
internal fun sanitizeDecimalInput(input: String, intDigits: Int = 3): String {
    val filtered = input.filter { it.isDigit() || it == '.' }
    val dot = filtered.indexOf('.')
    return if (dot < 0) {
        filtered.take(intDigits)
    } else {
        filtered.substring(0, dot).take(intDigits) + "." +
            filtered.substring(dot + 1).filter(Char::isDigit).take(1)
    }
}

@Composable
internal fun WeightChart(weights: List<WeightRecord>) {
    val lineColor = MaterialTheme.colorScheme.primary
    val description = if (weights.isEmpty()) {
        "体重趋势图，暂无记录"
    } else {
        "体重趋势图，共 ${weights.size} 条记录，最近 ${formatDecimal(weights.last().weightKg)} kg" +
            "，范围 ${formatDecimal(weights.minOf { it.weightKg })} 到 ${formatDecimal(weights.maxOf { it.weightKg })} kg"
    }
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .semantics { contentDescription = description }
    ) {
        if (weights.isEmpty()) return@Canvas
        val minW = weights.minOf { it.weightKg }
        val maxW = weights.maxOf { it.weightKg }
        val span = (maxW - minW).coerceAtLeast(0.5f)
        val pad = 12.dp.toPx()
        val chartW = size.width - pad * 2
        val chartH = size.height - pad * 2
        fun xOf(i: Int): Float =
            if (weights.size == 1) size.width / 2f else pad + chartW * i / (weights.size - 1)
        fun yOf(w: Float): Float = pad + chartH * (1f - (w - minW) / span)
        drawLine(
            color = lineColor.copy(alpha = 0.3f),
            start = Offset(pad, size.height - pad),
            end = Offset(size.width - pad, size.height - pad),
            strokeWidth = 2.dp.toPx()
        )
        if (weights.size > 1) {
            val path = Path()
            weights.forEachIndexed { index, record ->
                val x = xOf(index)
                val y = yOf(record.weightKg)
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(
                    width = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
        weights.forEachIndexed { index, record ->
            drawCircle(
                color = lineColor,
                radius = 4.dp.toPx(),
                center = Offset(xOf(index), yOf(record.weightKg))
            )
        }
    }
}

@Composable
internal fun BodyMetricChart(points: List<Pair<String, Float>>, description: String) {
    val lineColor = MaterialTheme.colorScheme.primary
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .semantics { contentDescription = description }
    ) {
        if (points.isEmpty()) return@Canvas
        val values = points.map { it.second }
        val minV = values.min()
        val maxV = values.max()
        val span = (maxV - minV).coerceAtLeast(1f)
        val pad = 12.dp.toPx()
        val chartW = size.width - pad * 2
        val chartH = size.height - pad * 2
        fun xOf(i: Int): Float =
            if (points.size == 1) size.width / 2f else pad + chartW * i / (points.size - 1)
        fun yOf(v: Float): Float = pad + chartH * (1f - (v - minV) / span)
        drawLine(
            color = lineColor.copy(alpha = 0.3f),
            start = Offset(pad, size.height - pad),
            end = Offset(size.width - pad, size.height - pad),
            strokeWidth = 2.dp.toPx()
        )
        if (points.size > 1) {
            val path = Path()
            points.forEachIndexed { index, point ->
                val x = xOf(index)
                val y = yOf(point.second)
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(
                    width = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
        points.forEachIndexed { index, point ->
            drawCircle(
                color = lineColor,
                radius = 4.dp.toPx(),
                center = Offset(xOf(index), yOf(point.second))
            )
        }
    }
}

@Composable
internal fun PeriodChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surface
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    ) {
        Box(
            modifier = Modifier.padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            )
        }
    }
}

@Composable
internal fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun WeeklyChart(
    weekly: List<Pair<String, Int>>,
    target: Int,
    maxKcal: Int,
    onBarClick: (String) -> Unit
) {
    val barColor = MaterialTheme.colorScheme.primary
    val overColor = MaterialTheme.colorScheme.error
    val emptyColor = MaterialTheme.colorScheme.surfaceVariant
    val guideColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
    val dense = weekly.size > 7
    // 固定高度图表内的小字用物理尺寸，避免系统大字体时挤压柱体
    val labelSize = with(LocalDensity.current) { 9.dp.toSp() }
    // 柱体最高 110dp；柱底与容器底部留 2dp，目标虚线按同一基线换算，避免数值标签越过虚线
    val maxBarHeight = 110f
    val bottomInset = 2f
    val maxRecorded = weekly.maxOfOrNull { it.second } ?: 0
    val recordedDays = weekly.count { it.second > 0 }
    val chartDescription = "近 ${weekly.size} 天热量柱状图，每日目标 $target 千卡，" +
        "最高 $maxRecorded 千卡，记录了 $recordedDays 天，点击柱子查看当天明细"
    Column(
        modifier = Modifier.semantics { contentDescription = chartDescription }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
        ) {
            // 每日目标参考线（虚线）画在底层，柱体会遮住穿过自身的那一段
            Canvas(modifier = Modifier.fillMaxSize()) {
                val ratio = (target.toFloat() / maxKcal).coerceIn(0f, 1f)
                val y = size.height - bottomInset.dp.toPx() - (maxBarHeight * ratio).dp.toPx()
                drawLine(
                    color = guideColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
            }
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                weekly.forEachIndexed { _, (date, kcal) ->
                    val ratio = (kcal.toFloat() / maxKcal).coerceIn(0f, 1f)
                    val barHeight = if (kcal <= 0) 4.dp else (maxBarHeight * ratio).coerceAtLeast(6f).dp
                    val overTarget = kcal > target
                    // 柱体够高时把数值放进柱内顶部，避免数字跑到目标虚线上方
                    val labelInside = !dense && kcal > 0 && barHeight >= 24.dp
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onBarClick(date) }
                            .semantics {
                                contentDescription = if (kcal > 0) {
                                    "${CalorieCalculator.shortDate(date)}，净摄入 $kcal 千卡，点击查看明细"
                                } else {
                                    "${CalorieCalculator.shortDate(date)}，未记录，点击查看明细"
                                }
                            }
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        if (!labelInside) {
                            Text(
                                text = if (!dense && kcal > 0) "$kcal" else "",
                                fontSize = labelSize,
                                maxLines = 1,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(2.dp))
                        }
                        Box(
                            modifier = Modifier
                                .width(if (dense) 6.dp else 26.dp)
                                .height(barHeight)
                                .clip(
                                    RoundedCornerShape(
                                        topStart = 7.dp,
                                        topEnd = 7.dp,
                                        bottomStart = 3.dp,
                                        bottomEnd = 3.dp
                                    )
                                )
                                .background(
                                    when {
                                        overTarget -> overColor
                                        kcal > 0 -> barColor
                                        else -> emptyColor
                                    }
                                ),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            if (labelInside) {
                                Text(
                                    text = "$kcal",
                                    fontSize = labelSize,
                                    maxLines = 1,
                                    softWrap = false,
                                    color = if (overTarget) {
                                        MaterialTheme.colorScheme.onError
                                    } else {
                                        MaterialTheme.colorScheme.onPrimary
                                    },
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        if (dense) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf(0, weekly.lastIndex / 3, weekly.lastIndex * 2 / 3, weekly.lastIndex)
                    .distinct()
                    .forEach { i ->
                        Text(
                            text = CalorieCalculator.shortDate(weekly[i].first),
                            fontSize = labelSize,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                weekly.forEachIndexed { index, (date, _) ->
                    val isToday = index == weekly.lastIndex
                    Text(
                        text = CalorieCalculator.shortDate(date),
                        fontSize = labelSize,
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.Center,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                        color = if (isToday) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
internal fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 2.dp)
    )
}

internal data class StatCardData(
    val title: String,
    val value: String,
    val unit: String,
    val note: String? = null
)

/** 一行多张指标卡；系统字号放大或单卡可用宽度不足时改为紧凑的纵向列表，避免标题/数值被截断 */
@Composable
internal fun StatCardsRow(
    stats: List<StatCardData>,
    modifier: Modifier = Modifier
) {
    val hasNote = stats.any { !it.note.isNullOrBlank() }
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val scale = LocalDensity.current.fontScale
        val spacing = 10.dp
        val cardWidth = (maxWidth - spacing * (stats.size - 1).coerceAtLeast(0)) / stats.size
        // 卡片内边距 10dp×2，5 个 11sp 汉字约 58dp，按字号缩放换算所需最小文本宽度
        val minTextWidth = 58.dp * scale
        val stacked = scale >= 1.3f || cardWidth - 20.dp < minTextWidth
        if (stacked) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp)
                ) {
                    stats.forEachIndexed { index, stat ->
                        if (index > 0) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stat.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Column(horizontalAlignment = Alignment.End) {
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = stat.value,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = stat.unit,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(bottom = 2.dp)
                                    )
                                }
                                if (!stat.note.isNullOrBlank()) {
                                    Text(
                                        text = stat.note,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing)
            ) {
                stats.forEach { stat ->
                    StatCard(
                        title = stat.title,
                        value = stat.value,
                        unit = stat.unit,
                        note = stat.note,
                        reserveNote = hasNote,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
internal fun StatCard(
    title: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
    note: String? = null,
    reserveNote: Boolean = false
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            // 附加说明单独占一行（宽度不足时省略），避免与单位挤在同一行被截断
            if (reserveNote || !note.isNullOrBlank()) {
                Text(
                    text = note.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
