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

/**
 * Reads and writes the files used to share layouts. Besides its own files, it also reads the internal layouts file of melonDS and its forks.
 */
class LayoutFileSerializer(private val gson: Gson) {

    companion object {
        private const val FORMAT = "thumbds-layout"
        private const val VERSION = 1
        private const val MAX_LAYOUTS = 100
        private const val MAX_NAME_LENGTH = 100
    }

    fun serialize(layouts: List<LayoutConfiguration>): String {
        val root = JsonObject().apply {
            addProperty("format", FORMAT)
            addProperty("version", VERSION)
            add("layouts", JsonArray().apply {
                layouts.forEach { add(gson.toJsonTree(LayoutConfigurationDto.fromModel(it.toPortableLayout()))) }
            })
        }
        return gson.toJson(root)
    }

    /**
     * Returns the layouts in the given file, without an ID so that they are always added as new ones. Anything that can't be read is ignored. If nothing can be read, the
     * returned list is empty.
     */
    fun deserialize(content: String): List<LayoutConfiguration> {
        val root = try {
            JsonParser.parseString(content)
        } catch (_: JsonParseException) {
            return emptyList()
        }

        val layouts: List<JsonElement> = when {
            root.isJsonArray -> root.asJsonArray.toList()
            root.isJsonObject -> {
                val layoutsElement = root.asJsonObject.get("layouts")
                if (layoutsElement != null && layoutsElement.isJsonArray) layoutsElement.asJsonArray.toList() else listOf(root)
            }
            else -> emptyList()
        }

        return layouts.take(MAX_LAYOUTS).mapNotNull { layout ->
            runCatching { parseLayout(layout.asJsonObject) }.getOrNull()
        }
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

        val parsedLayout = gson.fromJson(layout, LayoutConfigurationDto::class.java).toModel().toPortableLayout()
        val validVariants = parsedLayout.layoutVariants.filterKeys { it.uiSize.x > 0 && it.uiSize.y > 0 }
        if (validVariants.isEmpty()) return null

        return parsedLayout.copy(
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

    /**
     * Removes everything that only makes sense in the device where the layout was created.
     */
    private fun LayoutConfiguration.toPortableLayout(): LayoutConfiguration {
        return copy(
            id = null,
            layoutVariants = layoutVariants.mapValues { (_, layout) ->
                UILayout(layout.mainScreenLayout.withoutBackground(), layout.secondaryScreenLayout.withoutBackground())
            },
        )
    }

    private fun ScreenLayout.withoutBackground() = copy(backgroundId = null)
}
