package com.calorie.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Handler
import android.os.Looper
import com.calorie.data.FoodDatabase
import com.calorie.data.FoodItem
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

/** 拍照识别的候选食物：命中率与建议默认份量 */
data class FoodGuess(
    val food: FoodItem,
    val confidence: Float,
    val defaultGrams: Float
)

/**
 * 基于 Google AIY Food Classifier（端侧 LiteRT 模型，2024 类食物）的识别：
 * 照片先按 EXIF 方向摆正、中心裁剪并缩放到模型输入尺寸（当前模型为 224×224），
 * 推理得到各食物类别的置信度，再通过标签映射表汇总到内置食物库，给出候选食物与默认份量。
 * 识别结果仅供参考，界面提供手动搜索纠正的入口。
 */
object FoodImageAnalyzer {

    private const val MODEL_ASSET = "food_model.tflite"
    private const val MODEL_FILE = "food_model.tflite"
    private const val MAP_ASSET = "food_label_map.txt"
    private const val INPUT_SIZE = 224
    private const val MODEL_BYTES = 21_151_551L
    /** 低于该置信度的标签不进入候选 */
    private const val MIN_SCORE = 0.04f
    private const val MAX_RESULTS = 6

    private val fallbackFoodIds = listOf("fried_rice", "rice", "chicken_breast", "salad", "apple")

    private val mainHandler = Handler(Looper.getMainLooper())
    private val lock = Any()

    @Volatile
    private var interpreter: Interpreter? = null

    @Volatile
    private var labelMap: Map<Int, String>? = null

    /** 递增的请求序号，只有最新一次识别的结果才会回调，避免快速重选图片时旧结果覆盖新结果 */
    private val requestSeq = java.util.concurrent.atomic.AtomicInteger(0)

    /** 读取图片并执行端侧识别，结果通过回调返回（回调在主线程） */
    fun analyze(
        context: Context,
        uri: Uri,
        onResult: (List<FoodGuess>) -> Unit,
        onError: (String) -> Unit
    ) {
        val appContext = context.applicationContext
        val requestId = requestSeq.incrementAndGet()
        Thread({
            val result = runCatching { recognize(appContext, uri) }
            mainHandler.post {
                if (requestId != requestSeq.get()) return@post
                result.fold(
                    onSuccess = { onResult(it) },
                    onFailure = { error ->
                        if (error is IllegalArgumentException) {
                            onError("无法读取照片，请重新拍摄或换一张图片")
                        } else {
                            onError("识别失败，请重试")
                        }
                    }
                )
            }
        }, "food-image-analyze").start()
    }

    /** 解析照片为按最大边缩放的预览图，失败返回 null */
    fun loadPreview(context: Context, uri: Uri, maxSize: Int = 1080): Bitmap? = runCatching {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (sample * 2 <= 16 &&
            (bounds.outWidth / sample > maxSize || bounds.outHeight / sample > maxSize)
        ) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    }.getOrNull()

    /** 释放端侧识别器资源（下次识别时会自动重新加载） */
    fun close() {
        synchronized(lock) {
            runCatching { interpreter?.close() }
            interpreter = null
        }
    }

    /** 根据内置食物分类给出建议默认份量（克） */
    fun defaultGrams(food: FoodItem): Float = when (food.category) {
        "主食" -> 150f
        "肉蛋奶" -> 100f
        "蔬菜" -> 150f
        "水果" -> 150f
        "零食饮品" -> 250f
        "豆制品" -> 100f
        "坚果" -> 30f
        "家常菜" -> 200f
        "调味品" -> 10f
        else -> 200f
    }

    private fun recognize(context: Context, uri: Uri): List<FoodGuess> {
        val square = decodeSquare(context, uri) ?: throw IllegalArgumentException("decode")
        synchronized(lock) {
            val model = interpreter ?: openInterpreter(context).also { interpreter = it }
            val inputTensor = model.getInputTensor(0)
            val outputTensor = model.getOutputTensor(0)
            val inType = inputTensor.dataType()
            val inShape = inputTensor.shape()
            val targetW = inShape.getOrElse(2) { INPUT_SIZE }
            val targetH = inShape.getOrElse(1) { INPUT_SIZE }
            val inputBitmap = if (square.width == targetW && square.height == targetH) {
                square
            } else {
                Bitmap.createScaledBitmap(square, targetW, targetH, true)
            }
            val input = buildInput(inputBitmap, inType)
            if (inputBitmap !== square) inputBitmap.recycle()
            square.recycle()

            val output = buildOutput(outputTensor)
            model.run(input, output)
            val scores = readScores(output, outputTensor)
            val map = loadLabelMap(context)
            return mapScores(scores, map)
        }
    }

    /** 解码并按 EXIF 方向摆正，再中心裁剪为正方形，避免拉伸变形 */
    private fun decodeSquare(context: Context, uri: Uri): Bitmap? = runCatching {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
        while (sample * 2 <= 8 && maxSide / (sample * 2) >= INPUT_SIZE * 2) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: return null

        val rotation = readRotation(context, uri)
        val upright = if (rotation == 0) {
            decoded
        } else {
            val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
                .also { if (it !== decoded) decoded.recycle() }
        }

        val side = minOf(upright.width, upright.height)
        if (side <= 0) {
            upright.recycle()
            return null
        }
        if (side == upright.width && side == upright.height) {
            upright
        } else {
            val x = (upright.width - side) / 2
            val y = (upright.height - side) / 2
            Bitmap.createBitmap(upright, x, y, side, side).also { upright.recycle() }
        }
    }.getOrNull()

    /** 读取照片 EXIF 旋转角度（0/90/180/270），读取失败按 0 处理 */
    private fun readRotation(context: Context, uri: Uri): Int = runCatching {
        val orientation = context.contentResolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
    }.getOrDefault(0)

    private fun openInterpreter(context: Context): Interpreter {
        val options = Interpreter.Options().setNumThreads(2)
        // 模型以不压缩方式打包，优先直接内存映射加载，免去复制等待
        val mapped = runCatching {
            context.assets.openFd(MODEL_ASSET).use { afd ->
                FileInputStream(afd.fileDescriptor).channel.use { channel ->
                    channel.map(FileChannel.MapMode.READ_ONLY, afd.startOffset, afd.declaredLength)
                }
            }
        }.getOrNull()
        return if (mapped != null) {
            Interpreter(mapped, options)
        } else {
            Interpreter(copyModelToFiles(context), options)
        }
    }

    /** 无法内存映射时，将模型复制到应用私有目录再加载 */
    private fun copyModelToFiles(context: Context): File {
        val target = File(context.filesDir, MODEL_FILE)
        if (target.exists() && target.length() == MODEL_BYTES) return target
        val tmp = File(context.filesDir, "$MODEL_FILE.tmp")
        context.assets.open(MODEL_ASSET).use { input ->
            FileOutputStream(tmp).use { output ->
                input.copyTo(output, 64 * 1024)
            }
        }
        if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
        }
        return target
    }

    /** 将 RGB 像素按模型输入张量类型写入直接缓冲区（兼容 uint8 / float32 输入） */
    private fun buildInput(bitmap: Bitmap, type: DataType): ByteBuffer {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val bytesPerPixel = if (type == DataType.FLOAT32) 12 else 3
        val buffer = ByteBuffer.allocateDirect(width * height * bytesPerPixel)
            .order(ByteOrder.nativeOrder())
        when (type) {
            DataType.UINT8, DataType.INT8 -> {
                for (pixel in pixels) {
                    buffer.put(((pixel shr 16) and 0xFF).toByte())
                    buffer.put(((pixel shr 8) and 0xFF).toByte())
                    buffer.put((pixel and 0xFF).toByte())
                }
            }
            DataType.FLOAT32 -> {
                for (pixel in pixels) {
                    buffer.putFloat(((pixel shr 16) and 0xFF) / 255f)
                    buffer.putFloat(((pixel shr 8) and 0xFF) / 255f)
                    buffer.putFloat((pixel and 0xFF) / 255f)
                }
            }
            else -> throw IllegalStateException("unsupported input type: $type")
        }
        buffer.rewind()
        return buffer
    }

    private fun buildOutput(tensor: org.tensorflow.lite.Tensor): ByteBuffer {
        val bytesPerElement = if (tensor.dataType() == DataType.FLOAT32) 4 else 1
        return ByteBuffer.allocateDirect(tensor.numElements() * bytesPerElement)
            .order(ByteOrder.nativeOrder())
    }

    private fun readScores(buffer: ByteBuffer, tensor: org.tensorflow.lite.Tensor): FloatArray {
        val count = tensor.numElements()
        buffer.rewind()
        val scores = FloatArray(count)
        when (tensor.dataType()) {
            DataType.UINT8 -> {
                // 量化 softmax 输出：概率 = (q - zero_point) * scale
                val params = tensor.quantizationParams()
                val scale = params.scale.takeIf { it > 0f } ?: (1f / 255f)
                val zeroPoint = params.zeroPoint
                for (i in 0 until count) {
                    val q = (buffer.get(i).toInt() and 0xFF) - zeroPoint
                    scores[i] = (q * scale).coerceAtLeast(0f)
                }
            }
            DataType.FLOAT32 -> {
                val floats = buffer.asFloatBuffer()
                floats.rewind()
                floats.get(scores)
            }
            else -> throw IllegalStateException("unsupported output type: ${tensor.dataType()}")
        }
        return scores
    }

    /** 读取标签映射（模型输出下标 -> 食物 ID），优先使用内置资产 */
    private fun loadLabelMap(context: Context): Map<Int, String> {
        labelMap?.let { return it }
        val result = HashMap<Int, String>()
        runCatching {
            context.assets.open(MAP_ASSET).bufferedReader().useLines { lines ->
                lines.forEach { line ->
                    if (line.isBlank()) return@forEach
                    val parts = line.split('\t')
                    val index = parts.getOrNull(0)?.toIntOrNull() ?: return@forEach
                    val foodId = parts.getOrNull(1)?.takeIf { it.isNotBlank() } ?: return@forEach
                    result[index] = foodId
                }
            }
        }
        labelMap = result
        return result
    }

    /** 汇总各输出类别得分，映射为候选食物列表（最多 6 个） */
    private fun mapScores(scores: FloatArray, map: Map<Int, String>): List<FoodGuess> {
        val foodsById = FoodDatabase.foods.associateBy { it.id }
        val totals = LinkedHashMap<String, Float>()
        scores.forEachIndexed { index, score ->
            if (index == 0 || score < MIN_SCORE) return@forEachIndexed
            val foodId = map[index] ?: return@forEachIndexed
            if (!foodsById.containsKey(foodId)) return@forEachIndexed
            totals[foodId] = (totals[foodId] ?: 0f) + score
        }

        if (totals.isEmpty()) {
            return fallbackFoodIds.mapNotNull { foodId ->
                foodsById[foodId]?.let { FoodGuess(it, 0f, defaultGrams(it)) }
            }
        }

        return totals.entries
            .sortedByDescending { it.value }
            .take(MAX_RESULTS)
            .mapNotNull { (foodId, total) ->
                foodsById[foodId]?.let { food ->
                    FoodGuess(food, total.coerceIn(0f, 1f), defaultGrams(food))
                }
            }
    }
}
