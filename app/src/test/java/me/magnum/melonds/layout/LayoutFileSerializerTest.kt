package me.magnum.melonds.layout

import com.google.gson.Gson
import me.magnum.melonds.domain.model.Rect
import me.magnum.melonds.domain.model.layout.LayoutComponent
import me.magnum.melonds.domain.model.layout.LayoutConfiguration
import me.magnum.melonds.domain.model.ui.Orientation
import me.magnum.melonds.impl.dtos.layout.ScreenFoldDto
import me.magnum.melonds.impl.layout.LayoutFileSerializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class LayoutFileSerializerTest {
    private val serializer = LayoutFileSerializer(Gson())
    private val file = javaClass.getResource("/one_hand_layout.json")!!.readText()

    @Test
    fun readsSharedLayout() {
        val layout = serializer.deserialize(file).single()

        assertNull(layout.id)
        assertEquals(LayoutConfiguration.LayoutType.CUSTOM, layout.type)
        val (variant, uiLayout) = layout.layoutVariants.entries.single()
        assertEquals(Orientation.PORTRAIT, variant.orientation)
        val components = uiLayout.mainScreenLayout.components!!
        assertEquals(9, components.size)
        assertEquals(Rect(0, 1710, 1080, 810), components.single { it.component == LayoutComponent.BOTTOM_SCREEN }.rect)
    }

    @Test
    fun exportedLayoutIsReadBackWithoutDeviceSpecificData() {
        val layout = serializer.deserialize(file).single()
        val (variant, uiLayout) = layout.layoutVariants.entries.single()
        val original = layout.copy(
            id = UUID.randomUUID(),
            layoutVariants = mapOf(variant to uiLayout.copy(mainScreenLayout = uiLayout.mainScreenLayout.copy(backgroundId = UUID.randomUUID()))),
        )

        val content = serializer.serialize(listOf(original))

        assertEquals(listOf(layout), serializer.deserialize(content))
    }

    @Test
    fun readsInternalMelonDsFile() {
        val layoutsArray = file.substring(file.indexOf("\"layouts\":") + 10, file.lastIndexOf('}'))
        val withId = layoutsArray.replaceFirst("\"name\"", "\"id\": \"0b0c2f5e-6f0a-4a53-9a83-2f3c1c6f9a11\", \"name\"")
        val layout = serializer.deserialize(withId).single()
        assertNull(layout.id)
    }

    @Test
    fun ignoresUnknownOrInvalidComponents() {
        val content = file.replace("\"BUTTON_L\"", "\"FROM_ANOTHER_APP\"").replace("\"width\": 131", "\"width\": 0")
        val components = serializer.deserialize(content).single().layoutVariants.values.single().mainScreenLayout.components!!
        assertTrue(components.none { it.component == LayoutComponent.BUTTON_L || it.component == LayoutComponent.BUTTON_R })
        assertEquals(7, components.size)
    }

    @Test
    fun invalidFilesHaveNoLayouts() {
        listOf("", "hello", "{}", "[]", "[1, null, {}]", "{\"layouts\": 3}", "{\"layouts\": [{\"layoutVariants\": []}]}", "[[[").forEach {
            assertTrue(it, serializer.deserialize(it).isEmpty())
        }
    }

    @Test
    fun oneBadLayoutDoesNotAffectTheOthers() {
        val content = file.replaceFirst("\"layouts\": [", "\"layouts\": [{\"name\": \"broken\"}, ")
        assertEquals(1, serializer.deserialize(content).size)
    }

    @Test
    fun readsFoldsSavedWithObfuscatedNames() {
        val content = "{\"a\": \"PORTRAIT\", \"b\": \"SEAMLESS\", \"c\": {\"x\": 1, \"y\": 2, \"width\": 3, \"height\": 4}}"
        val fold = Gson().fromJson(content, ScreenFoldDto::class.java)
        assertEquals(Rect(1, 2, 3, 4), fold.toModel().foldBounds)
        assertTrue(Gson().toJson(fold).contains("\"foldBounds\""))
    }
}
