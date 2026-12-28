package com.ljyh.mei.widget

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

class WidgetPinningTest {
    @Test
    fun everyAndroidWidgetHasAnEquivalentXiaomiProviderAndSettingsEntry() {
        val builder = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        val receivers = builder.parse(File("src/main/AndroidManifest.xml")).getElementsByTagName("receiver")
        val providers = buildMap {
            for (i in 0 until receivers.length) {
                val receiver = receivers.item(i) as Element
                val metadata = receiver.getElementsByTagName("meta-data")
                val values = (0 until metadata.length).associate {
                    val entry = metadata.item(it) as Element
                    entry.getAttribute("android:name") to
                        entry.getAttribute("android:resource").ifEmpty { entry.getAttribute("android:value") }
                }
                if ("android.appwidget.provider" in values) {
                    put(receiver.getAttribute("android:name").removePrefix(".widget."), values)
                }
            }
        }
        assertEquals(providers.keys, WidgetFamily.entries.flatMap {
            listOf(it.provider.simpleName, it.xiaomiProvider.simpleName)
        }.toSet())
        assertEquals(providers.size, WidgetFamily.entries.size * 2)
        for (family in WidgetFamily.entries) {
            val android = providers.getValue(family.provider.simpleName)
            val xiaomi = providers.getValue(family.xiaomiProvider.simpleName)
            val xml = android.getValue("android.appwidget.provider")
            assertEquals(xml, xiaomi["android.appwidget.provider"])
            assertEquals("true", xiaomi["miuiWidget"])
            assertTrue("miuiWidget" !in android)
            assertEquals(family.provider.superclass, family.xiaomiProvider.superclass)
            val info = builder.parse(File("src/main/res/${xml.removePrefix("@")}.xml")).documentElement
            val width = info.getAttribute("android:targetCellWidth")
            val height = info.getAttribute("android:targetCellHeight")
            assertEquals("$width × $height", family.cells)
        }
    }
}
