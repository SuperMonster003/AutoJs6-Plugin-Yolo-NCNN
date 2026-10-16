package io.github.supermonster003.autojs6.plugin.yolo.ncnn.tool

import org.autojs.plugin.tool.api.PluginToolLimits
import org.autojs.plugin.tool.api.PluginToolNames
import org.autojs.plugin.tool.api.PluginToolValues
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

class YoloToolCatalogTest {

    @Test
    fun catalogDeclaresTheDetectToolWithTheModelDirectory() {
        val json = YoloToolCatalog.JSON
        assertTrue(PluginToolNames.isValidShortName(YoloToolCatalog.SHORT_NAME))
        assertFalse(PluginToolNames.isReservedShortName(YoloToolCatalog.SHORT_NAME))
        assertEquals("yolo_detect", PluginToolNames.fullName(YoloToolCatalog.SHORT_NAME, YoloToolCatalog.TOOL_DETECT))
        assertTrue(json.toByteArray(Charsets.UTF_8).size < PluginToolLimits.MAX_CATALOG_BYTES)
        assertTrue(json.contains(""""x-autojs6-type": "${PluginToolValues.SPECIAL_TYPE_IMAGE}""""))
        assertTrue(json.contains(""""x-autojs6-type": "${PluginToolValues.SPECIAL_TYPE_DIRECTORY}", "x-autojs6-files": ["model.json", "model.ncnn.param", "model.ncnn.bin"]"""))
        assertTrue(json.contains(""""default": 0.25""") && json.contains(""""default": 0.45""") && json.contains(""""default": 100"""))
        assertTrue(json.contains(""""risk": "readonly""""))
        assertTrue(json.contains(""""timeoutMs": 120000"""))
        val description = Regex(""""description": "(Finds objects.*?)",\n""").find(json)!!.groupValues[1]
        assertTrue(description.length <= PluginToolLimits.MAX_DESCRIPTION_CHARS)
        assertTrue("descriptions stay ASCII", json.all { it.code in 0x0a..0x7e })
        assertEquals(json.count { it == '{' }, json.count { it == '}' })
        assertEquals(json.count { it == '[' }, json.count { it == ']' })
        assertEquals("every object of the schemas is closed", json.split("\"type\": \"object\"").size - 1, json.split("\"additionalProperties\": false").size - 1)
    }

    @Test
    fun summaryCountsAndListsAtMostTwentyDetections() {
        assertEquals("0 detections", YoloToolCatalog.summary(emptyList()))
        assertEquals("1 detection\nbus 0.94 [22, 231, 805, 756]", YoloToolCatalog.summary(listOf(Triple("bus", 0.9412, doubleArrayOf(22.4, 231.0, 804.6, 756.2)))))
        val many = (1..21).map { Triple("person", 0.5, doubleArrayOf(0.0, 0.0, 1.0, 1.0)) }
        val text = YoloToolCatalog.summary(many)
        assertTrue(text.startsWith("21 detections\n"))
        assertTrue(text.endsWith("\n..."))
        assertEquals(22, text.lines().size)
    }

    @Test
    fun thePluginToolAarMatchesItsLock() {
        val libs = File("../libs").takeIf { it.isDirectory } ?: File("libs")
        val lock = File(libs, "plugin-tool-api.lock.json").readText()
        val aar = File(libs, "plugin-tool-api.aar").readBytes()
        val sha256 = MessageDigest.getInstance("SHA-256").digest(aar).joinToString("") { "%02x".format(it) }
        assertTrue("the lock names the AAR SHA-256", lock.contains(""""sha256": "$sha256""""))
        assertTrue("the lock names the AAR length", lock.contains(""""length": ${aar.size}"""))
    }
}
