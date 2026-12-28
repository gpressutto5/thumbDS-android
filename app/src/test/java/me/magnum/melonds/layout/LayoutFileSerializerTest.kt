package me.magnum.melonds.layout

import com.google.gson.Gson
import me.magnum.melonds.domain.model.Point
import me.magnum.melonds.domain.model.Rect
import me.magnum.melonds.domain.model.layout.BackgroundMode
import me.magnum.melonds.domain.model.layout.DefaultLayoutStyle
import me.magnum.melonds.domain.model.layout.Insets
import me.magnum.melonds.domain.model.layout.LayoutComponent
import me.magnum.melonds.domain.model.layout.LayoutConfiguration
import me.magnum.melonds.domain.model.layout.LayoutDisplay
import me.magnum.melonds.domain.model.layout.LayoutDisplayPair
import me.magnum.melonds.domain.model.layout.PositionedLayoutComponent
import me.magnum.melonds.domain.model.layout.ScreenLayout
import me.magnum.melonds.domain.model.layout.UILayout
import me.magnum.melonds.domain.model.layout.UILayoutVariant
import me.magnum.melonds.domain.model.ui.Orientation
import me.magnum.melonds.impl.dtos.layout.ScreenFoldDto
import me.magnum.melonds.impl.layout.LayoutFileSerializer
import me.magnum.melonds.impl.layout.LayoutPackage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.UUID

class LayoutFileSerializerTest {
    private val serializer = LayoutFileSerializer(Gson())
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val backgroundId = UUID.randomUUID()
    private val background = LayoutFileSerializer.SharedBackground(backgroundId, "Sky", "backgrounds/sky")
    private val layout = LayoutConfiguration(
        id = UUID.randomUUID(),
        name = "My layout",
        type = LayoutConfiguration.LayoutType.CUSTOM,
        orientation = LayoutConfiguration.LayoutOrientation.PORTRAIT,
        useCustomOpacity = true,
        opacity = 70,
        layoutVariants = mapOf(
            UILayoutVariant(
                uiSize = Point(1000, 2000),
                uiInsets = Insets(0, 50, 0, 0),
                orientation = Orientation.PORTRAIT,
                folds = emptyList(),
                displays = LayoutDisplayPair(LayoutDisplay(0, LayoutDisplay.Type.BUILT_IN, 1000, 2000), null),
            ) to UILayout(
                mainScreenLayout = ScreenLayout(
                    backgroundId = backgroundId,
                    backgroundMode = BackgroundMode.FIT_CENTER,
                    components = listOf(
                        PositionedLayoutComponent(Rect(0, 0, 1000, 750), LayoutComponent.TOP_SCREEN),
                        PositionedLayoutComponent(Rect(0, 1250, 1000, 750), LayoutComponent.BOTTOM_SCREEN, alpha = 0.5f, onTop = true),
                        PositionedLayoutComponent(Rect(0, 800, 111, 111), LayoutComponent.BUTTON_L),
                        PositionedLayoutComponent(Rect(889, 800, 222, 222), LayoutComponent.BUTTON_R),
                    ),
                ),
                secondaryScreenLayout = ScreenLayout(),
            ),
        ),
    )
    private val file = serializer.serialize(listOf(layout), listOf(background))

    @Test
    fun exportedLayoutIsReadBack() {
        val result = serializer.deserialize(file)
        assertEquals(listOf(layout.copy(id = null)), result.layouts)
        assertEquals(listOf(background), result.backgrounds)
    }

    @Test
    fun replacesBackgroundsAndRemovesMissingOnes() {
        val newId = UUID.randomUUID()
        assertEquals(setOf(backgroundId), serializer.getBackgroundIds(layout))
        assertEquals(setOf(newId), serializer.getBackgroundIds(serializer.replaceBackgrounds(layout, mapOf(backgroundId to newId))))
        assertTrue(serializer.getBackgroundIds(serializer.replaceBackgrounds(layout, emptyMap())).isEmpty())
    }

    @Test
    fun packageKeepsLayoutsAndImages() {
        val image = temporaryFolder.newFile().apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val output = ByteArrayOutputStream()
        LayoutPackage.write(output, file, mapOf("backgrounds/sky" to image, "../../outside" to image))

        val directory = temporaryFolder.newFolder()
        val contents = LayoutPackage.read(output.toByteArray().inputStream(), directory)

        assertEquals(file, contents.json)
        assertEquals(listOf<Byte>(1, 2, 3), contents.images.getValue("backgrounds/sky").readBytes().toList())
        assertTrue(contents.images.values.all { it.parentFile == directory })
    }

    @Test
    fun packageAcceptsPlainJsonAndRejectsOtherZips() {
        assertEquals(file, LayoutPackage.read(file.byteInputStream(), temporaryFolder.root).json)

        val output = ByteArrayOutputStream()
        java.util.zip.ZipOutputStream(output).use {
            it.putNextEntry(java.util.zip.ZipEntry("photo.jpg"))
            it.write(1)
        }
        assertThrows(IOException::class.java) { LayoutPackage.read(output.toByteArray().inputStream(), temporaryFolder.root) }
    }

    @Test
    fun readsInternalMelonDsFile() {
        val layoutsArray = file.substring(file.indexOf("\"layouts\":") + 10, file.indexOf(",\"backgrounds\":["))
        assertEquals("My layout", serializer.deserialize(layoutsArray).layouts.single().name)
    }

    @Test
    fun ignoresUnknownOrInvalidComponents() {
        val content = file.replace("\"BUTTON_L\"", "\"FROM_ANOTHER_APP\"").replace("\"width\":222", "\"width\":0")
        val components = serializer.deserialize(content).layouts.single().layoutVariants.values.single().mainScreenLayout.components!!
        assertEquals(listOf(LayoutComponent.TOP_SCREEN, LayoutComponent.BOTTOM_SCREEN), components.map { it.component })
    }

    @Test
    fun invalidFilesHaveNoLayouts() {
        listOf("", "hello", "{}", "[]", "[1, null, {}]", "{\"layouts\": 3}", "{\"layouts\": [{\"layoutVariants\": []}]}", "[[[").forEach {
            assertTrue(it, serializer.deserialize(it).layouts.isEmpty())
        }
    }

    @Test
    fun keepsStyleOfCopiedBuiltInLayout() {
        val copy = layout.copy(id = null, layoutVariants = emptyMap(), defaultStyle = DefaultLayoutStyle.COMFORT)
        assertEquals(listOf(copy), serializer.deserialize(serializer.serialize(listOf(copy), emptyList())).layouts)
    }

    @Test
    fun layoutsWithoutStyleUseTheClassicOne() {
        val content = file.replace("\"defaultStyle\":\"STANDARD\"", "\"ignored\":1")
        assertEquals(DefaultLayoutStyle.CLASSIC, serializer.deserialize(content).layouts.single().defaultStyle)
    }

    @Test
    fun oneBadLayoutDoesNotAffectTheOthers() {
        val content = file.replaceFirst("\"layouts\":[", "\"layouts\":[{\"name\": \"broken\"}, ")
        assertEquals(1, serializer.deserialize(content).layouts.size)
    }

    @Test
    fun readsFoldsSavedWithObfuscatedNames() {
        val content = "{\"a\": \"PORTRAIT\", \"b\": \"SEAMLESS\", \"c\": {\"x\": 1, \"y\": 2, \"width\": 3, \"height\": 4}}"
        val fold = Gson().fromJson(content, ScreenFoldDto::class.java)
        assertEquals(Rect(1, 2, 3, 4), fold.toModel().foldBounds)
        assertTrue(Gson().toJson(fold).contains("\"foldBounds\""))
    }
}
