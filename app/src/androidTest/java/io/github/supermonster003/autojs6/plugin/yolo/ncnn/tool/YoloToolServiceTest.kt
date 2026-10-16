package io.github.supermonster003.autojs6.plugin.yolo.ncnn.tool

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.IBinder
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.autojs.plugin.tool.api.IPluginToolCallback
import org.autojs.plugin.tool.api.IPluginToolProvider
import org.autojs.plugin.tool.api.PluginToolAcceptKeys
import org.autojs.plugin.tool.api.PluginToolCapabilityKeys
import org.autojs.plugin.tool.api.PluginToolCatalogKeys
import org.autojs.plugin.tool.api.PluginToolContract
import org.autojs.plugin.tool.api.PluginToolErrorCodes
import org.autojs.plugin.tool.api.PluginToolErrorKeys
import org.autojs.plugin.tool.api.PluginToolInvokeKeys
import org.autojs.plugin.tool.api.PluginToolResultKeys
import org.autojs.plugin.tool.api.PluginToolValues
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/**
 * The plugin tool provider (MCP Server roadmap P12) over its own process boundary with the YOLO11n fixture and bus.jpg:
 * discovery, capability, catalog, a detection that matches the reference, the cached second call, the label filter, and
 * the refusals. Needs the local fixture model in the androidTest assets and an arm64 device.
 */
@RunWith(AndroidJUnit4::class)
class YoloToolServiceTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context = instrumentation.targetContext
    private lateinit var directory: File

    @Before
    fun setUp() {
        directory = File(context.cacheDir, "yolo-tool-test-${UUID.randomUUID()}").apply { mkdirs() }
        listOf("model.json", "model.ncnn.param", "model.ncnn.bin", "bus.jpg").forEach { name ->
            instrumentation.context.assets.open(name).use { input -> File(directory, name).outputStream().use { input.copyTo(it) } }
        }
    }

    @After
    fun tearDown() {
        directory.deleteRecursively()
    }

    @Test
    fun discoveryCapabilityCatalogAndDetections() {
        withProvider { provider ->
            assertEquals(1, provider.info.capabilities?.getInt(PluginToolCapabilityKeys.CONTRACT_VERSION))
            val catalog = JSONObject(provider.getCatalog(Bundle()).getString(PluginToolCatalogKeys.CATALOG_JSON)!!)
            assertEquals("yolo", catalog.getString("shortName"))
            assertEquals("detect", catalog.getJSONArray("tools").getJSONObject(0).getString("name"))

            val first = detect(provider, JSONObject())
            assertEquals(810, first.getJSONObject("image").getInt("width"))
            assertEquals(1080, first.getJSONObject("image").getInt("height"))
            val expected = JSONObject(instrumentation.context.assets.open("expected-bus-detections.json").bufferedReader().use { it.readText() }).getJSONArray("detections")
            val detections = first.getJSONArray("detections")
            assertEquals(expected.length(), first.getInt("count"))
            for (index in 0 until expected.length()) {
                val reference = expected.getJSONObject(index)
                val actual = detections.getJSONObject(index)
                assertEquals(reference.getString("label"), actual.getString("label"))
                assertEquals(reference.getInt("classId"), actual.getInt("classId"))
                assertTrue("confidence[$index]", Math.abs(reference.getDouble("confidence") - actual.getDouble("confidence")) <= 0.02)
            }
            val model = first.getJSONObject("model")
            assertEquals(80, model.getInt("labels"))
            assertEquals(640, model.getInt("inputWidth"))
            assertFalse("the first call loads the model", model.getBoolean("cached"))

            val second = detect(provider, JSONObject().put("labels", JSONArray().put("bus")))
            assertTrue("the same files reuse the loaded model", second.getJSONObject("model").getBoolean("cached"))
            assertEquals(1, second.getInt("count"))
            assertEquals("bus", second.getJSONArray("detections").getJSONObject(0).getString("label"))
        }
    }

    @Test
    fun aRecreatedServiceDetectsInTheSameProcess() {
        withProvider { provider -> assertTrue(detect(provider, JSONObject()).getInt("count") > 0) }
        // Unbinding destroys the service while the provider process stays; the next binding creates a new one there.
        Thread.sleep(SERVICE_DESTROY_WAIT_MS)
        withProvider { provider ->
            val again = detect(provider, JSONObject())
            assertFalse("a new service loads the model again", again.getJSONObject("model").getBoolean("cached"))
            assertTrue(again.getInt("count") > 0)
        }
    }

    @Test
    fun badRequestsAreRefused() {
        withProvider { provider ->
            val withoutBin = invoke(provider, "detect", JSONObject(), files = listOf("model.json", "model.ncnn.param"))
            assertFalse(withoutBin.getBoolean(PluginToolAcceptKeys.ACCEPTED))
            assertEquals(PluginToolErrorCodes.INVALID_ARGUMENTS, withoutBin.getString(PluginToolAcceptKeys.ERROR_CODE))
            assertTrue(withoutBin.getString(PluginToolAcceptKeys.ERROR_MESSAGE)!!.contains("has no model.ncnn.bin"))
            val unknown = invoke(provider, "segment", JSONObject())
            assertEquals(PluginToolErrorCodes.UNKNOWN_TOOL, unknown.getString(PluginToolAcceptKeys.ERROR_CODE))
        }
    }

    private fun detect(provider: IPluginToolProvider, arguments: JSONObject): JSONObject {
        val done = CountDownLatch(1)
        val result = AtomicReference<Bundle?>()
        val failure = AtomicReference<Bundle?>()
        val callback = object : IPluginToolCallback.Stub() {
            override fun onProgress(progress: Bundle?) = Unit
            override fun onResult(bundle: Bundle?, outputs: Array<out ParcelFileDescriptor>?) {
                result.set(bundle)
                done.countDown()
            }

            override fun onError(error: Bundle?) {
                failure.set(error)
                done.countDown()
            }
        }
        val accepted = invoke(provider, "detect", arguments, callback = callback)
        assertTrue(accepted.getString(PluginToolAcceptKeys.ERROR_MESSAGE), accepted.getBoolean(PluginToolAcceptKeys.ACCEPTED))
        assertTrue("the detection did not answer", done.await(120, TimeUnit.SECONDS))
        failure.get()?.let { throw AssertionError("the detection failed: ${it.getString(PluginToolErrorKeys.CODE)} ${it.getString(PluginToolErrorKeys.MESSAGE)}") }
        val bundle = result.get()!!
        assertTrue(bundle.getString(PluginToolResultKeys.TEXT)!!.contains("detection"))
        return JSONObject(bundle.getString(PluginToolResultKeys.RESULT_JSON)!!)
    }

    private fun invoke(
        provider: IPluginToolProvider,
        tool: String,
        arguments: JSONObject,
        files: List<String> = listOf("model.json", "model.ncnn.param", "model.ncnn.bin"),
        callback: IPluginToolCallback = object : IPluginToolCallback.Stub() {
            override fun onProgress(progress: Bundle?) = Unit
            override fun onResult(bundle: Bundle?, outputs: Array<out ParcelFileDescriptor>?) = Unit
            override fun onError(error: Bundle?) = Unit
        },
    ): Bundle {
        val inputs = JSONArray().put(JSONObject().put("name", "image").put("source", PluginToolValues.INPUT_SOURCE_FILE).put("displayName", "bus.jpg"))
        val descriptors = mutableListOf(ParcelFileDescriptor.open(File(directory, "bus.jpg"), ParcelFileDescriptor.MODE_READ_ONLY))
        files.forEach { name ->
            inputs.put(JSONObject().put("name", "model").put("source", PluginToolValues.INPUT_SOURCE_DIRECTORY).put("displayName", name))
            descriptors += ParcelFileDescriptor.open(File(directory, name), ParcelFileDescriptor.MODE_READ_ONLY)
        }
        val request = Bundle().apply {
            putInt(PluginToolInvokeKeys.CONTRACT_VERSION, PluginToolContract.CONTRACT_VERSION)
            putString(PluginToolInvokeKeys.INVOCATION_ID, UUID.randomUUID().toString())
            putString(PluginToolInvokeKeys.TOOL, tool)
            putString(PluginToolInvokeKeys.ARGUMENTS_JSON, arguments.toString())
            putString(PluginToolInvokeKeys.INPUTS_JSON, inputs.toString())
            putString(PluginToolInvokeKeys.OUTPUTS_JSON, "[]")
            putLong(PluginToolInvokeKeys.TIMEOUT_MS, 120_000L)
            putString(PluginToolInvokeKeys.CONSUMER, PluginToolValues.CONSUMER_SCRIPT)
        }
        try {
            return provider.invoke(request, descriptors.toTypedArray(), callback)
        } finally {
            descriptors.forEach { runCatching { it.close() } }
        }
    }

    private fun withProvider(block: (IPluginToolProvider) -> Unit) {
        val intent = Intent(PluginToolContract.SERVICE_ACTION).setPackage(context.packageName)
        @Suppress("DEPRECATION")
        val matches = context.packageManager.queryIntentServices(intent, 0)
        assertEquals("the tool provider discovery must resolve exactly one service", 1, matches.size)
        val service = matches.single().serviceInfo
        assertEquals("${context.packageName}.tool.YoloToolService", service.name)
        assertEquals("org.autojs.permission.PLUGIN", service.permission)
        val latch = CountDownLatch(1)
        val binder = AtomicReference<IBinder?>()
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                binder.set(service)
                latch.countDown()
            }

            override fun onServiceDisconnected(name: ComponentName?) = Unit
        }
        assertTrue(context.bindService(Intent(intent).setComponent(ComponentName(service.packageName, service.name)), connection, Context.BIND_AUTO_CREATE))
        try {
            assertTrue("timed out binding the tool provider", latch.await(15, TimeUnit.SECONDS))
            block(IPluginToolProvider.Stub.asInterface(assertNotNullAndGet(binder.get())))
        } finally {
            context.unbindService(connection)
        }
    }

    private fun <T> assertNotNullAndGet(value: T?): T {
        assertNotNull(value)
        return value!!
    }

    private companion object {
        const val SERVICE_DESTROY_WAIT_MS = 3_000L
    }
}
