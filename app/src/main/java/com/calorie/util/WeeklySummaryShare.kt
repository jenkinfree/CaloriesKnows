package com.calorie.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

/** 本周摘要数据，用于生成分享图片 */
data class WeeklySummaryData(
    val dateRange: String,
    val netAvg: Int,
    val intakeAvg: Int,
    val exerciseTotal: Int,
    val exerciseCount: Int,
    val activeDays: Int,
    val target: Int,
    val compareText: String,
    val currentWeight: Float,
    val targetWeight: Float?,
    val goalLabel: String
)

/** 把本周摘要绘制成一张 PNG 卡片并调起系统分享 */
object WeeklySummaryShare {

    private const val WIDTH = 1080
    private const val HEIGHT = 1280
    private val GREEN_DARK = Color.parseColor("#1F5F43")
    private val GREEN = Color.parseColor("#2E7D5B")
    private val GREEN_SOFT = Color.parseColor("#EAF4EE")
    private val BG = Color.parseColor("#F4F7F3")
    private val CARD = Color.WHITE
    private val TEXT_MAIN = Color.parseColor("#24332B")
    private val TEXT_SUB = Color.parseColor("#7A8A80")
    private val DIVIDER = Color.parseColor("#E3EAE4")

    fun share(context: Context, data: WeeklySummaryData): Boolean = runCatching {
        val bitmap = render(data)
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        val file = File(dir, "weekly_summary.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, "分享本周摘要").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        true
    }.getOrDefault(false)

    private fun render(data: WeeklySummaryData): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(BG)

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        // 卡片底
        fill.color = CARD
        canvas.drawRoundRect(RectF(40f, 40f, 1040f, 1240f), 48f, 48f, fill)

        val left = 110f
        val right = 970f

        // 页眉
        text.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        text.color = GREEN_DARK
        text.textSize = 46f
        text.textAlign = Paint.Align.LEFT
        canvas.drawText("知重 · 本周摘要", left, 190f, text)

        text.typeface = Typeface.DEFAULT
        text.color = TEXT_SUB
        text.textSize = 34f
        text.textAlign = Paint.Align.RIGHT
        canvas.drawText(data.dateRange, right, 190f, text)

        stroke.color = DIVIDER
        canvas.drawLine(left, 236f, right, 236f, stroke)

        // 主指标：日均净摄入
        text.textAlign = Paint.Align.LEFT
        text.color = TEXT_SUB
        text.textSize = 36f
        canvas.drawText("本周日均净摄入", left, 316f, text)

        text.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        text.color = GREEN_DARK
        text.textSize = 148f
        val numberText = "${data.netAvg}"
        canvas.drawText(numberText, left, 472f, text)
        val numberWidth = text.measureText(numberText)
        text.textSize = 46f
        text.color = GREEN
        canvas.drawText("千卡", left + numberWidth + 18f, 472f, text)

        text.typeface = Typeface.DEFAULT
        text.color = TEXT_SUB
        text.textSize = 34f
        canvas.drawText("每日目标 ${data.target} 千卡", left, 534f, text)

        // 目标进度条
        val barTop = 566f
        val barBottom = 590f
        fill.color = DIVIDER
        canvas.drawRoundRect(RectF(left, barTop, right, barBottom), 12f, 12f, fill)
        val fraction = if (data.target > 0) {
            (data.netAvg.toFloat() / data.target).coerceIn(0f, 1f)
        } else {
            0f
        }
        if (fraction > 0f) {
            fill.color = GREEN
            val fillWidth = ((right - left) * fraction).coerceAtLeast(24f)
            canvas.drawRoundRect(RectF(left, barTop, (left + fillWidth).coerceAtMost(right), barBottom), 12f, 12f, fill)
        }

        // 三格数据
        val boxTop = 640f
        val boxBottom = 840f
        val gap = 25f
        val boxWidth = (right - left - gap * 2) / 3f
        val metrics = listOf(
            Triple("日均摄入", "${data.intakeAvg}", "千卡/天"),
            Triple("运动消耗", "${data.exerciseTotal}", "千卡 · ${data.exerciseCount} 次"),
            Triple("记录天数", "${data.activeDays}", "天")
        )
        metrics.forEachIndexed { index, (label, value, unit) ->
            val boxLeft = left + index * (boxWidth + gap)
            fill.color = BG
            canvas.drawRoundRect(RectF(boxLeft, boxTop, boxLeft + boxWidth, boxBottom), 28f, 28f, fill)
            text.textAlign = Paint.Align.LEFT
            text.typeface = Typeface.DEFAULT
            text.color = TEXT_SUB
            text.textSize = 30f
            canvas.drawText(label, boxLeft + 24f, boxTop + 60f, text)
            text.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            text.color = GREEN_DARK
            text.textSize = 54f
            canvas.drawText(value, boxLeft + 24f, boxTop + 132f, text)
            text.typeface = Typeface.DEFAULT
            text.color = TEXT_SUB
            text.textSize = 26f
            canvas.drawText(unit, boxLeft + 24f, boxTop + 174f, text)
        }

        // 对比上周
        fill.color = GREEN_SOFT
        canvas.drawRoundRect(RectF(left, 884f, right, 1004f), 28f, 28f, fill)
        text.textAlign = Paint.Align.LEFT
        text.typeface = Typeface.DEFAULT
        text.color = GREEN
        text.textSize = 30f
        canvas.drawText("与上周同期对比", left + 34f, 936f, text)
        text.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        text.color = GREEN_DARK
        text.textSize = 38f
        drawFittedText(canvas, data.compareText, left + 34f, 988f, right - left - 68f, text)

        // 体重信息
        val weightLine = if (data.targetWeight != null) {
            "当前体重 ${formatKg(data.currentWeight)}kg · 目标体重 ${formatKg(data.targetWeight)}kg（${data.goalLabel}）"
        } else {
            "当前体重 ${formatKg(data.currentWeight)}kg · 目标方向：${data.goalLabel}"
        }
        text.typeface = Typeface.DEFAULT
        text.color = TEXT_MAIN
        text.textSize = 34f
        drawFittedText(canvas, weightLine, left, 1090f, right - left, text)

        // 页脚
        stroke.color = DIVIDER
        canvas.drawLine(left, 1134f, right, 1134f, stroke)
        text.color = TEXT_SUB
        text.textSize = 30f
        canvas.drawText("记录每一天，看见变化", left, 1190f, text)
        text.textAlign = Paint.Align.RIGHT
        text.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        text.color = GREEN
        text.textSize = 32f
        canvas.drawText("知重", right, 1190f, text)

        return bitmap
    }

    private fun drawFittedText(canvas: Canvas, value: String, x: Float, baseline: Float, maxWidth: Float, paint: Paint) {
        var size = paint.textSize
        while (paint.measureText(value) > maxWidth && size > 22f) {
            size -= 2f
            paint.textSize = size
        }
        canvas.drawText(value, x, baseline, paint)
    }

    private fun formatKg(value: Float): String {
        val rounded = (value * 10f).roundToInt() / 10f
        return if (rounded == rounded.toInt().toFloat()) rounded.toInt().toString() else rounded.toString()
    }
}
