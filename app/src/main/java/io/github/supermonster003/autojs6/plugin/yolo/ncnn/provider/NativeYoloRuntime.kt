package io.github.supermonster003.autojs6.plugin.yolo.ncnn.provider

import io.github.supermonster003.autojs6.plugin.yolo.ncnn.BuildConfig
import org.autojs.plugin.yolo.api.YoloOpenSessionRequest
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import java.util.concurrent.locks.LockSupport

/**
 * The source boundary that will own JNI in the next R1 slice.
 * No native library is loaded while [BuildConfig.NCNN_RUNTIME_STAGED] is false.
 */
internal object NativeYoloRuntime {
    private val loadFailure = AtomicReference<Throwable?>(null)
    private val activeNativeHandles = AtomicInteger(0)

    init {
        if (BuildConfig.NCNN_RUNTIME_STAGED) {
            runCatching { System.loadLibrary("autojs_yolo") }
                .onSuccess { OpenMpAnchor.start() }
                .onFailure(loadFailure::set)
        }
    }

    val isReady: Boolean
        get() = BuildConfig.NCNN_RUNTIME_STAGED && loadFailure.get() == null

    val backendVersion: String
        get() = if (isReady) nativeBackendVersion() else "not-staged"

    val activeHandleCount: Int
        get() = activeNativeHandles.get()

    fun requireReady() {
        if (!isReady) {
            throw YoloProviderServiceErrors.nativeRuntimeNotReady()
        }
    }

    fun open(
        request: YoloOpenSessionRequest,
        model: MaterializedModel,
        deadline: YoloSessionOpenDeadline,
    ): YoloInferenceEngine {
        deadline.requireRemaining()
        requireReady()
        val decoder = YoloDecoderRegistry.require(request.decoderId)

        val byRole = model.artifacts.groupBy(MaterializedModelArtifact::role)
        require(byRole.keys == setOf("manifest", "ncnn-param", "ncnn-bin")) {
            "YOLO NCNN models require exactly manifest, ncnn-param, and ncnn-bin artifacts"
        }
        require(byRole.values.all { it.size == 1 }) { "YOLO model artifact roles must be unique" }

        val manifest = YoloModelManifest.parse(byRole.getValue("manifest").single().file)
        if (decoder.id != manifest.decoderId) {
            throw YoloModelRejectedException(
                "MANIFEST_DECODER_MISMATCH",
                "Session decoder ${decoder.id} does not match manifest decoder ${manifest.decoderId}",
            )
        }
        deadline.requireRemaining()

        val engine = createEngine(
            manifest = manifest,
            paramPath = byRole.getValue("ncnn-param").single().file.absolutePath,
            binPath = byRole.getValue("ncnn-bin").single().file.absolutePath,
            cpuThreads = request.cpuThreads,
        )
        return try {
            deadline.requireRemaining()
            engine
        } catch (error: Throwable) {
            engine.close()
            throw error
        }
    }

    /**
     * A detector for a validated [manifest] and its NCNN files, shared by the session provider and the plugin tool
     * service (MCP Server roadmap P12); NCNN graph problems become [YoloModelRejectedException].
     */
    internal fun createEngine(manifest: YoloModelManifest, paramPath: String, binPath: String, cpuThreads: Int): NativeYoloEngine {
        requireReady()
        val handle = try {
            registerNativeHandle(
                nativeCreate(
                    paramPath = paramPath,
                    binPath = binPath,
                    inputName = manifest.inputName,
                    outputName = manifest.outputName,
                    cpuThreads = cpuThreads,
                    classCount = manifest.labels.size,
                    outputRows = manifest.outputRows,
                ).also { check(it != 0L) { "NCNN returned an invalid detector handle" } },
            )
        } catch (error: IllegalArgumentException) {
            throw YoloModelRejectedException(
                "MODEL_GRAPH_REJECTED",
                error.message ?: "NCNN rejected the model graph",
                error,
            )
        } catch (error: IllegalStateException) {
            throw YoloModelRejectedException(
                "MODEL_GRAPH_REJECTED",
                error.message ?: "NCNN rejected the model graph",
                error,
            )
        }
        return NativeYoloEngine(handle, manifest.labels)
    }

    internal fun detect(
        handle: Long,
        sequence: Long,
        fd: Int,
        width: Int,
        height: Int,
        rowStride: Int,
        sizeBytes: Long,
        confidenceThreshold: Float,
        iouThreshold: Float,
        maxDetections: Int,
    ): FloatArray = nativeDetect(
        handle,
        sequence,
        fd,
        width,
        height,
        rowStride,
        sizeBytes,
        confidenceThreshold,
        iouThreshold,
        maxDetections,
    )

    internal fun cancel(handle: Long, sequence: Long) = nativeCancel(handle, sequence)

    internal fun destroy(handle: Long) = NativeHandleCountPolicy.destroy(
        counter = activeNativeHandles,
        handle = handle,
        nativeDestroy = ::nativeDestroy,
    )

    private fun registerNativeHandle(handle: Long): Long {
        try {
            NativeHandleCountPolicy.onCreated(activeNativeHandles)
            return handle
        } catch (error: Throwable) {
            runCatching { nativeDestroy(handle) }
            throw error
        }
    }

    private external fun nativeDetect(
        handle: Long,
        sequence: Long,
        fd: Int,
        width: Int,
        height: Int,
        rowStride: Int,
        sizeBytes: Long,
        confidenceThreshold: Float,
        iouThreshold: Float,
        maxDetections: Int,
    ): FloatArray

    private external fun nativeCancel(handle: Long, sequence: Long)

    private external fun nativeDestroy(handle: Long)

    private external fun nativeBackendVersion(): String

    private external fun nativeCreate(
        paramPath: String,
        binPath: String,
        inputName: String,
        outputName: String,
        cpuThreads: Int,
        classCount: Int,
        outputRows: Int,
    ): Long
}

/**
 * The OpenMP runtime linked into the native library shuts down for good when the last thread that used it exits, and
 * the next NCNN call on any thread then aborts the process (`__kmp_abort_process`). The services run NCNN on a worker
 * thread of their own, so a service that is destroyed and created again in the same provider process would abort on
 * its first model load. This daemon thread joins OpenMP when the library loads and stays parked for the life of the
 * process. A separate object, because the thread must not wait for [NativeYoloRuntime] to finish initializing.
 */
private object OpenMpAnchor {

    fun start() {
        val joined = CountDownLatch(1)
        Thread({
            runCatching { nativeJoin() }
            joined.countDown()
            while (true) LockSupport.park(this)
        }, "yolo-openmp-anchor").apply { isDaemon = true }.start()
        joined.await(JOIN_TIMEOUT_SECONDS, TimeUnit.SECONDS)
    }

    private external fun nativeJoin(): Int

    private const val JOIN_TIMEOUT_SECONDS = 5L
}
