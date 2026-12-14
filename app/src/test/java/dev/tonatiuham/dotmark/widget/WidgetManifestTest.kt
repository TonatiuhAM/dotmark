package dev.tonatiuham.dotmark.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Document
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * The widget's declarations (spec 12 §2, ADR-061, ADR-062, ADR-258; research Pattern 6): the receiver in the manifest,
 * not exported (T-06-01), with the update filter and the provider metadata; the metadata at 2x2, resizable both ways and
 * never below 2x2, with no periodic update; and the picker copy the user approved. Read as XML from the sources; the
 * Gradle unit-test working directory is the `app` module directory.
 */
class WidgetManifestTest {
    private val android = "http://schemas.android.com/apk/res/android"

    private fun parse(path: String): Document {
        val file = File(path)
        assertTrue("$path is missing", file.isFile)
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        return factory.newDocumentBuilder().parse(file)
    }

    private fun Element.children(tag: String): List<Element> {
        val nodes = getElementsByTagName(tag)
        return (0 until nodes.length).map { nodes.item(it) as Element }
    }

    private fun Element.attr(name: String): String = getAttributeNS(android, name)

    private fun receiver(): Element {
        val receivers = parse("src/main/AndroidManifest.xml").documentElement.children("receiver")
            .filter { it.attr("name") == ".widget.TasksWidgetReceiver" }
        assertEquals("one .widget.TasksWidgetReceiver in the manifest", 1, receivers.size)
        return receivers.single()
    }

    @Test
    fun theReceiverIsDeclaredNotExportedWithItsLabel() {
        val receiver = receiver()

        assertEquals("false", receiver.attr("exported"))
        assertEquals("@string/widget_label", receiver.attr("label"))
    }

    @Test
    fun theReceiverTakesTheWidgetUpdateAndPointsAtTheProviderMetadata() {
        val receiver = receiver()

        val actions = receiver.children("intent-filter").flatMap { it.children("action") }.map { it.attr("name") }
        assertEquals(listOf("android.appwidget.action.APPWIDGET_UPDATE"), actions)
        val meta = receiver.children("meta-data").filter { it.attr("name") == "android.appwidget.provider" }
        assertEquals(1, meta.size)
        assertEquals("@xml/tasks_widget_info", meta.single().attr("resource"))
    }

    @Test
    fun theProviderIsTwoByTwoResizableBothWaysWithNoPeriodicUpdate() {
        val provider = parse("src/main/res/xml/tasks_widget_info.xml").documentElement

        assertEquals("appwidget-provider", provider.tagName)
        val expected = mapOf(
            "minWidth" to "110dp",
            "minHeight" to "110dp",
            "minResizeWidth" to "110dp",
            "minResizeHeight" to "110dp",
            "targetCellWidth" to "2",
            "targetCellHeight" to "2",
            "resizeMode" to "horizontal|vertical",
            "updatePeriodMillis" to "0",
            "widgetCategory" to "home_screen",
            "initialLayout" to "@layout/glance_default_loading_layout",
            "description" to "@string/widget_description",
        )
        for ((name, value) in expected) assertEquals(name, value, provider.attr(name))
    }

    @Test
    fun thePickerCopyIsTheApprovedOne() {
        val strings = parse("src/main/res/values/strings.xml").documentElement.children("string")
            .associate { it.getAttribute("name") to it.textContent }

        assertEquals("Pendientes", strings["widget_label"])
        assertEquals("Marca tus pendientes y crea tareas desde la pantalla de inicio.", strings["widget_description"])
    }
}
