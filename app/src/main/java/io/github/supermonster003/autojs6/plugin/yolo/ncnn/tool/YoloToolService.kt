package io.github.supermonster003.autojs6.plugin.yolo.ncnn.tool

import android.app.Service
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Bundle
import android.os.IBinder
import android.os.ParcelFileDescriptor
import android.os.RemoteException
import android.os.SystemClock
import io.github.supermonster003.autojs6.plugin.yolo.ncnn.YoloPlugin
import io.github.supermonster003.autojs6.plugin.yolo.ncnn.provider.NativeYoloRuntime
import io.github.supermonster003.autojs6.plugin.yolo.ncnn.provider.YoloModelRejectedException
import org.autojs.plugin.common.api.PluginInfo
import org.autojs.plugin.tool.api.IPluginToolCallback
import org.autojs.plugin.tool.api.IPluginToolProvider
import org.autojs.plugin.tool.api.PluginToolAcceptKeys
import org.autojs.plugin.tool.api.PluginToolCancelKeys
import org.autojs.plugin.tool.api.PluginToolCatalogKeys
import org.autojs.plugin.tool.api.PluginToolContract
import org.autojs.plugin.tool.api.PluginToolErrorCodes
import org.autojs.plugin.tool.api.PluginToolErrorKeys
import org.autojs.plugin.tool.api.PluginToolInputJson
import org.autojs.plugin.tool.api.PluginToolInvokeKeys
import org.autojs.plugin.tool.api.PluginToolResultKeys
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Collections
import java.util.UUID
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.atomic.AtomicLong

/**
 * Provider of the AutoJs6 plugin tool contract v1 (action `org.autojs.plugin.TOOL_PROVIDER`, MCP Server roadmap P12):
 * `yolo_detect` finds objects with a model directory AutoJs6 hands over (roadmap D49) in an image or the screen. Calls
 * run one at a time on a worker thread in the provider process; the last model stays loaded for the next call
 * ([YoloToolModelCache]). A cancel drops a queued call and stops a running inference.
 */
class YoloToolService : Service() {

    private val worker: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "yolo-tool").apply { isDaemon = true }
    }

    private val models by lazy(LazyThreadSafetyMode.SYNCHRONIZED) { YoloToolModelCache(applicationContext) }

    private val sequences = AtomicLong()

    /** Invocation ids cancelled before or during their call; bounded because cancels may arrive after a call ended. */
    private val cancelled: MutableSet<String> = Collections.synchronizedSet(
        Collections.newSetFromMap(object : LinkedHashMap<String, Boolean>() {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Boolean>?) = size > MAX_REMEMBERED_CANCELS
        }),
    )

    /** The call that is inferring now and its native sequence, so that a cancel can stop it. */
    @Volatile
    private var running: Pair<String, Long>? = null

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onDestroy() {
        // The worker releases the model after the calls already queued, never under a running inference.
        try {
            worker.execute { runCatching { models.close() } }
        } catch (_: RejectedExecutionException) {
        }
        worker.shutdown()
        super.onDestroy()
    }

    private val binder = object : IPluginToolProvider.Stub() {

        override fun getInfo(): PluginInfo = YoloPlugin.pluginInfo(this@YoloToolService)

        override fun getCatalog(request: Bundle?): Bundle = Bundle().apply {
            putInt(PluginToolCatalogKeys.CONTRACT_VERSION, PluginToolContract.CONTRACT_VERSION)
            putString(PluginToolCatalogKeys.CATALOG_JSON, YoloToolCatalog.JSON)
        }

        override fun invoke(request: Bundle?, inputs: Array<out ParcelFileDescriptor>?, callback: IPluginToolCallback?): Bundle {
            val descriptors = inputs?.toList().orEmpty()
            fun refuse(code: String, message: String): Bundle {
                descriptors.forEach { runCatching { it.close() } }
                return Bundle().apply {
                    putBoolean(PluginToolAcceptKeys.ACCEPTED, false)
                    putString(PluginToolAcceptKeys.ERROR_CODE, code)
                    putString(PluginToolAcceptKeys.ERROR_MESSAGE, message)
                }
            }
            val invocationId = request?.getString(PluginToolInvokeKeys.INVOCATION_ID)
            if (request == null || callback == null || invocationId == null) return refuse(PluginToolErrorCodes.FAILED, "the request is incomplete")
            val version = request.getInt(PluginToolInvokeKeys.CONTRACT_VERSION)
            if (!PluginToolContract.supportsContractVersion(version)) {
                return refuse(PluginToolErrorCodes.UNSUPPORTED_CONTRACT_VERSION, "plugin tool contract version $version is not supported")
            }
            val tool = request.getString(PluginToolInvokeKeys.TOOL)
            if (tool != YoloToolCatalog.TOOL_DETECT) return refuse(PluginToolErrorCodes.UNKNOWN_TOOL, "no tool \"$tool\"")
            if (!NativeYoloRuntime.isReady) return refuse(PluginToolErrorCodes.NOT_READY, "the YOLO native runtime is not ready on this device")
            val call = try {
                DetectCall.of(
                    JSONObject(request.getString(PluginToolInvokeKeys.ARGUMENTS_JSON) ?: "{}"),
                    JSONArray(request.getString(PluginToolInvokeKeys.INPUTS_JSON) ?: "[]"),
                    descriptors,
                )
            } catch (e: Exception) {
                return refuse(PluginToolErrorCodes.INVALID_ARGUMENTS, e.message ?: e.toString())
            }
            try {
                worker.execute { run(invocationId, call, callback) }
            } catch (_: RejectedExecutionException) {
                return refuse(PluginToolErrorCodes.NOT_READY, "the YOLO tool service is shutting down")
            }
            return Bundle().apply { putBoolean(PluginToolAcceptKeys.ACCEPTED, true) }
        }

        override fun cancel(request: Bundle?) {
            val invocationId = request?.getString(PluginToolCancelKeys.INVOCATION_ID) ?: return
            cancelled.add(invocationId)
            running?.takeIf { it.first == invocationId }?.let { (_, sequence) ->
                runCatching { models.currentEngine?.cancel(sequence) }
            }
        }
    }

    private fun run(invocationId: String, call: DetectCall, callback: IPluginToolCallback) {
        var rawFile: File? = null
        try {
            if (cancelled.remove(invocationId)) {
                deliver { callback.onError(error(invocationId, PluginToolErrorCodes.CANCELLED, "cancelled before the detection started")) }
                return
            }
            val (model, cached, loadMs) = try {
                models.obtain(call.manifest, call.param, call.bin)
            } catch (e: YoloModelRejectedException) {
                deliver { callback.onError(error(invocationId, PluginToolErrorCodes.INVALID_ARGUMENTS, "the model was rejected: ${e.message}")) }
                return
            } catch (e: IllegalArgumentException) {
                deliver { callback.onError(error(invocationId, PluginToolErrorCodes.INVALID_ARGUMENTS, "the model was rejected: ${e.message}")) }
                return
            }
            val bitmap = BitmapFactory.decodeFileDescriptor(call.image.fileDescriptor)
            if (bitmap == null) {
                deliver { callback.onError(error(invocationId, PluginToolErrorCodes.INPUT_UNREADABLE, "the image could not be decoded")) }
                return
            }
            val width = bitmap.width
            val height = bitmap.height
            rawFile = File(File(cacheDir, RAW_DIRECTORY).apply { mkdirs() }, "${UUID.randomUUID()}.rgba")
            writeRgba(bitmap, rawFile)
            bitmap.recycle()
            if (cancelled.remove(invocationId)) {
                deliver { callback.onError(error(invocationId, PluginToolErrorCodes.CANCELLED, "cancelled before the detection started")) }
                return
            }
            val sequence = sequences.incrementAndGet()
            running = invocationId to sequence
            val startedAt = SystemClock.elapsedRealtime()
            val detections = try {
                ParcelFileDescriptor.open(rawFile, ParcelFileDescriptor.MODE_READ_ONLY).use { frame ->
                    model.engine.detectRgba(sequence, frame, width, height, width * 4, rawFile.length(), call.confidence, call.iouThreshold, call.maxDetections)
                }
            } finally {
                running = null
            }
            val inferenceMs = SystemClock.elapsedRealtime() - startedAt
            if (cancelled.remove(invocationId)) {
                deliver { callback.onError(error(invocationId, PluginToolErrorCodes.CANCELLED, "cancelled during the detection")) }
                return
            }
            val kept = call.labels?.let { wanted -> detections.filter { it.label in wanted } } ?: detections
            val result = JSONObject()
                .put("image", JSONObject().put("width", width).put("height", height))
                .put("count", kept.size)
                .put("detections", JSONArray().apply {
                    kept.forEach { detection ->
                        put(JSONObject()
                            .put("label", detection.label)
                            .put("classId", detection.classId)
                            .put("confidence", round(detection.confidence, 4))
                            .put("bounds", JSONObject()
                                .put("left", round(detection.bounds.left, 1))
                                .put("top", round(detection.bounds.top, 1))
                                .put("right", round(detection.bounds.right, 1))
                                .put("bottom", round(detection.bounds.bottom, 1))))
                    }
                })
                .put("model", JSONObject()
                    .put("labels", model.manifest.labels.size)
                    .put("inputWidth", model.manifest.inputWidth)
                    .put("inputHeight", model.manifest.inputHeight)
                    .put("cached", cached)
                    .put("loadMs", loadMs))
                .put("inferenceMs", inferenceMs)
            val text = YoloToolCatalog.summary(kept.map { Triple(it.label, it.confidence, doubleArrayOf(it.bounds.left, it.bounds.top, it.bounds.right, it.bounds.bottom)) })
            deliver {
                callback.onResult(Bundle().apply {
                    putString(PluginToolResultKeys.INVOCATION_ID, invocationId)
                    putString(PluginToolResultKeys.RESULT_JSON, result.toString())
                    putString(PluginToolResultKeys.TEXT, text)
                    putString(PluginToolResultKeys.OUTPUTS_JSON, "[]")
                }, emptyArray())
            }
        } catch (t: Throwable) {
            val code = if (cancelled.remove(invocationId)) PluginToolErrorCodes.CANCELLED else PluginToolErrorCodes.FAILED
            deliver { callback.onError(error(invocationId, code, "YOLO detection failed: ${t.message ?: t}")) }
        } finally {
            rawFile?.delete()
            call.close()
        }
    }

    /** Unpremultiplied RGBA_8888 rows, as the native detector reads them. */
    private fun writeRgba(bitmap: Bitmap, target: File) {
        val width = bitmap.width
        val pixels = IntArray(width)
        val row = ByteArray(width * 4)
        FileOutputStream(target).buffered(row.size * 8).use { output ->
            for (y in 0 until bitmap.height) {
                bitmap.getPixels(pixels, 0, width, 0, y, width, 1)
                pixels.forEachIndexed { x, color ->
                    val offset = x * 4
                    row[offset] = Color.red(color).toByte()
                    row[offset + 1] = Color.green(color).toByte()
                    row[offset + 2] = Color.blue(color).toByte()
                    row[offset + 3] = Color.alpha(color).toByte()
                }
                output.write(row)
            }
        }
    }

    private fun round(value: Double, digits: Int): Double {
        val scale = Math.pow(10.0, digits.toDouble())
        return Math.round(value * scale) / scale
    }

    /** The host may be gone by the time a result is ready; there is nobody left to tell. */
    private inline fun deliver(block: () -> Unit) {
        try {
            block()
        } catch (_: RemoteException) {
        }
    }

    private fun error(invocationId: String, code: String, message: String) = Bundle().apply {
        putString(PluginToolErrorKeys.INVOCATION_ID, invocationId)
        putString(PluginToolErrorKeys.CODE, code)
        putString(PluginToolErrorKeys.MESSAGE, message)
    }

    /** One accepted call: its arguments and the descriptors it owns until it ends. */
    private class DetectCall(
        val image: ParcelFileDescriptor,
        val manifest: ParcelFileDescriptor,
        val param: ParcelFileDescriptor,
        val bin: ParcelFileDescriptor,
        val confidence: Double,
        val iouThreshold: Double,
        val maxDetections: Int,
        val labels: Set<String>?,
        private val descriptors: List<ParcelFileDescriptor>,
    ) {
        fun close() = descriptors.forEach { runCatching { it.close() } }

        companion object {
            fun of(arguments: JSONObject, inputs: JSONArray, descriptors: List<ParcelFileDescriptor>): DetectCall {
                require(inputs.length() == descriptors.size) { "inputsJson describes ${inputs.length()} descriptors, ${descriptors.size} arrived" }
                var image: ParcelFileDescriptor? = null
                val modelFiles = HashMap<String, ParcelFileDescriptor>()
                for (index in 0 until inputs.length()) {
                    val entry = inputs.getJSONObject(index)
                    when (entry.optString(PluginToolInputJson.NAME)) {
                        "image" -> image = descriptors[index]
                        "model" -> modelFiles[entry.optString(PluginToolInputJson.DISPLAY_NAME)] = descriptors[index]
                    }
                }
                fun file(name: String) = modelFiles[name] ?: throw IllegalArgumentException("the model directory has no $name")
                val confidence = arguments.optDouble("confidence", YoloToolCatalog.DEFAULT_CONFIDENCE)
                val iou = arguments.optDouble("iouThreshold", YoloToolCatalog.DEFAULT_IOU_THRESHOLD)
                val max = arguments.optInt("maxDetections", YoloToolCatalog.DEFAULT_MAX_DETECTIONS)
                require(confidence in 0.0..1.0 && iou in 0.0..1.0) { "confidence and iouThreshold must lie between 0 and 1" }
                require(max in 1..YoloToolCatalog.MAX_DETECTIONS) { "maxDetections must lie between 1 and ${YoloToolCatalog.MAX_DETECTIONS}" }
                val labels = arguments.optJSONArray("labels")?.let { array -> (0 until array.length()).map { array.getString(it) }.toSet() }
                return DetectCall(
                    image = image ?: throw IllegalArgumentException("the image did not arrive"),
                    manifest = file(YoloToolCatalog.MANIFEST_FILE),
                    param = file(YoloToolCatalog.PARAM_FILE),
                    bin = file(YoloToolCatalog.BIN_FILE),
                    confidence = confidence,
                    iouThreshold = iou,
                    maxDetections = max,
                    labels = labels,
                    descriptors = descriptors,
                )
            }
        }
    }

    private companion object {
        const val MAX_REMEMBERED_CANCELS = 64
        const val RAW_DIRECTORY = "yolo-tool-frames"
    }
}
