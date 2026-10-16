package io.github.supermonster003.autojs6.plugin.yolo.ncnn.tool

import android.content.Context
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import io.github.supermonster003.autojs6.plugin.yolo.ncnn.provider.NativeYoloEngine
import io.github.supermonster003.autojs6.plugin.yolo.ncnn.provider.NativeYoloRuntime
import io.github.supermonster003.autojs6.plugin.yolo.ncnn.provider.YoloDecoderRegistry
import io.github.supermonster003.autojs6.plugin.yolo.ncnn.provider.YoloModelManifest
import java.io.Closeable
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest

/** A loaded detector and what the result reports about it. */
internal class YoloToolModel(
    val identity: String,
    val engine: NativeYoloEngine,
    val manifest: YoloModelManifest,
    private val directory: File,
) : Closeable {

    override fun close() {
        engine.close()
        directory.deleteRecursively()
    }
}

/**
 * Keeps the last model a `yolo_detect` call loaded. The identity is the SHA-256 of the three files, read through the
 * descriptors AutoJs6 opened; the same files reuse the loaded detector, other files replace it. Loading copies the files
 * into private storage (NCNN reads paths), checks the manifest and creates the detector.
 */
internal class YoloToolModelCache(private val context: Context) : Closeable {

    @Volatile
    private var current: YoloToolModel? = null

    /** The loaded detector, for a cancel that arrives on a Binder thread during an inference. */
    val currentEngine: NativeYoloEngine?
        get() = current?.engine

    /** The detector for these files, whether it came from the cache, and the milliseconds checking or loading took. */
    fun obtain(manifest: ParcelFileDescriptor, param: ParcelFileDescriptor, bin: ParcelFileDescriptor): Triple<YoloToolModel, Boolean, Long> {
        val startedAt = SystemClock.elapsedRealtime()
        val manifestBytes = readAll(manifest, MAX_MANIFEST_BYTES)
        val identity = sha256Hex(listOf(sha256(manifestBytes), digest(param), digest(bin)).fold(ByteArray(0)) { all, part -> all + part })
        current?.takeIf { it.identity == identity }?.let { return Triple(it, true, SystemClock.elapsedRealtime() - startedAt) }
        current?.close()
        current = null
        val directory = File(File(context.noBackupFilesDir, MODEL_DIRECTORY), identity.take(16)).apply {
            deleteRecursively()
            check(mkdirs()) { "Cannot create the private YOLO tool model directory" }
        }
        try {
            val manifestFile = File(directory, YoloToolCatalog.MANIFEST_FILE).apply { writeBytes(manifestBytes) }
            val paramFile = copy(param, File(directory, YoloToolCatalog.PARAM_FILE))
            val binFile = copy(bin, File(directory, YoloToolCatalog.BIN_FILE))
            val parsed = YoloModelManifest.parse(manifestFile)
            YoloDecoderRegistry.require(parsed.decoderId)
            val engine = NativeYoloRuntime.createEngine(parsed, paramFile.absolutePath, binFile.absolutePath, CPU_THREADS)
            val model = YoloToolModel(identity, engine, parsed, directory)
            current = model
            return Triple(model, false, SystemClock.elapsedRealtime() - startedAt)
        } catch (error: Throwable) {
            directory.deleteRecursively()
            throw error
        }
    }

    override fun close() {
        current?.close()
        current = null
    }

    private fun digest(descriptor: ParcelFileDescriptor): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(descriptor.fileDescriptor).let { input ->
            input.channel.position(0)
            val buffer = ByteArray(BUFFER_BYTES)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest()
    }

    private fun copy(descriptor: ParcelFileDescriptor, target: File): File {
        val input = FileInputStream(descriptor.fileDescriptor)
        input.channel.position(0)
        FileOutputStream(target).use { output -> input.copyTo(output, BUFFER_BYTES) }
        return target
    }

    private fun readAll(descriptor: ParcelFileDescriptor, limit: Long): ByteArray {
        val input = FileInputStream(descriptor.fileDescriptor)
        input.channel.position(0)
        val bytes = input.readBytes()
        require(bytes.size <= limit) { "${YoloToolCatalog.MANIFEST_FILE} has more than $limit bytes" }
        return bytes
    }

    private fun sha256(bytes: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(bytes)

    private fun sha256Hex(bytes: ByteArray): String = sha256(bytes).joinToString("") { "%02x".format(it) }

    private companion object {
        const val MODEL_DIRECTORY = "yolo-tool-model"
        const val MAX_MANIFEST_BYTES = 256L * 1024L
        const val BUFFER_BYTES = 256 * 1024
        const val CPU_THREADS = 4
    }
}
