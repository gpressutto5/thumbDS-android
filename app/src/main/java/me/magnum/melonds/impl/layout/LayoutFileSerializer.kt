package me.magnum.melonds.impl.layout

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParseException
import com.google.gson.JsonParser
import me.magnum.melonds.domain.model.layout.LayoutComponent
import me.magnum.melonds.domain.model.layout.LayoutConfiguration
import me.magnum.melonds.domain.model.layout.ScreenLayout
import me.magnum.melonds.domain.model.layout.UILayout
import me.magnum.melonds.impl.dtos.layout.LayoutConfigurationDto
import java.util.UUID

/**
 * Reads and writes the JSON of the files used to share layouts. Besides its own, it also reads the internal layouts file of melonDS and its forks.
 */
class LayoutFileSerializer(private val gson: Gson) {

    /**
     * @param file The name of the image in the shared file
     */
    data class SharedBackground(val id: UUID, val name: String, val file: String)

    data class LayoutFile(val layouts: List<LayoutConfiguration>, val backgrounds: List<SharedBackground>)

    companion object {
        private const val FORMAT = "thumbds-layout"
        private const val VERSION = 1
        private const val MAX_LAYOUTS = 100
        private const val MAX_NAME_LENGTH = 100
    }

    fun serialize(layouts: List<LayoutConfiguration>, backgrounds: List<SharedBackground>): String {
        val root = JsonObject().apply {
            addProperty("format", FORMAT)
            addProperty("version", VERSION)
            add("layouts", JsonArray().apply {
                layouts.forEach { add(gson.toJsonTree(LayoutConfigurationDto.fromModel(it.copy(id = null)))) }
            })
            add("backgrounds", JsonArray().apply {
                backgrounds.forEach { background ->
                    add(JsonObject().apply {
                        addProperty("id", background.id.toString())
                        addProperty("name", background.name)
                        addProperty("file", background.file)
                    })
                }
            })
        }
        return gson.toJson(root)
    }

    fun getBackgroundIds(layout: LayoutConfiguration): Set<UUID> {
        return layout.layoutVariants.values.flatMap {
            listOfNotNull(it.mainScreenLayout.backgroundId, it.secondaryScreenLayout.backgroundId)
        }.toSet()
    }

    /**
     * Replaces the layout's backgrounds with the ones in [newIds]. Backgrounds that aren't there are removed.
     */
    fun replaceBackgrounds(layout: LayoutConfiguration, newIds: Map<UUID, UUID>): LayoutConfiguration {
        fun ScreenLayout.replaceBackground() = copy(backgroundId = backgroundId?.let { newIds[it] })

        return layout.copy(
            layoutVariants = layout.layoutVariants.mapValues { (_, uiLayout) ->
                UILayout(uiLayout.mainScreenLayout.replaceBackground(), uiLayout.secondaryScreenLayout.replaceBackground())
            },
        )
    }

    /**
     * Returns the layouts in the given file, without an ID so that they are always added as new ones. Anything that can't be read is ignored. If nothing can be read, the
     * returned list is empty. The background IDs are the ones in the file and must be replaced before saving the layouts.
     */
    fun deserialize(content: String): LayoutFile {
        val root = try {
            JsonParser.parseString(content)
        } catch (_: JsonParseException) {
            return LayoutFile(emptyList(), emptyList())
        }

        val layouts: List<JsonElement> = when {
            root.isJsonArray -> root.asJsonArray.toList()
            root.isJsonObject -> {
                val layoutsElement = root.asJsonObject.get("layouts")
                if (layoutsElement != null && layoutsElement.isJsonArray) layoutsElement.asJsonArray.toList() else listOf(root)
            }
            else -> emptyList()
        }

        val backgrounds = root.takeIf { it.isJsonObject }?.asJsonObject?.get("backgrounds")?.takeIf { it.isJsonArray }?.asJsonArray?.toList().orEmpty()

        return LayoutFile(
            layouts = layouts.take(MAX_LAYOUTS).mapNotNull { layout ->
                runCatching { parseLayout(layout.asJsonObject) }.getOrNull()
            },
            backgrounds = backgrounds.mapNotNull { background ->
                runCatching { parseBackground(background.asJsonObject) }.getOrNull()
            },
        )
    }

    private fun parseBackground(background: JsonObject): SharedBackground {
        return SharedBackground(
            id = UUID.fromString(background.get("id").asString),
            name = background.get("name").asString.trim().take(MAX_NAME_LENGTH),
            file = background.get("file").asString,
        )
    }

    private fun parseLayout(layout: JsonObject): LayoutConfiguration? {
        layout.addProperty("type", LayoutConfiguration.LayoutType.CUSTOM.name)
        if (!layout.has("orientation")) {
            layout.addProperty("orientation", LayoutConfiguration.LayoutOrientation.FOLLOW_SYSTEM.name)
        }
        layout.getAsJsonArray("layoutVariants").forEach { variant ->
            val uiLayout = variant.asJsonObject.getAsJsonObject("layout")
            removeUnknownComponents(uiLayout.getAsJsonObject("mainScreenLayoutDto"))
            removeUnknownComponents(uiLayout.getAsJsonObject("secondaryScreenLayoutDto"))
        }

        val parsedLayout = gson.fromJson(layout, LayoutConfigurationDto::class.java).toModel()
        val validVariants = parsedLayout.layoutVariants.filterKeys { it.uiSize.x > 0 && it.uiSize.y > 0 }
        // A copy of a built-in layout that was never edited only has the style
        if (validVariants.isEmpty() && !layout.has("defaultStyle")) return null

        return parsedLayout.copy(
            id = null,
            name = parsedLayout.name?.trim()?.take(MAX_NAME_LENGTH),
            opacity = parsedLayout.opacity.coerceIn(0, 100),
            layoutVariants = validVariants,
        )
    }

    /**
     * Other apps may have components that don't exist here. The rest of the layout can still be used.
     */
    private fun removeUnknownComponents(screenLayout: JsonObject) {
        val components = screenLayout.get("components")?.takeIf { it.isJsonArray }?.asJsonArray ?: return
        val validComponents = components.filter { element ->
            val component = element.asJsonObject
            val rect = component.getAsJsonObject("rect")
            val isKnown = LayoutComponent.entries.any { it.name.equals(component.get("component").asString, ignoreCase = true) }
            isKnown && rect.get("width").asInt > 0 && rect.get("height").asInt > 0
        }
        screenLayout.add("components", JsonArray().apply { validComponents.forEach { add(it) } })
    }
}
