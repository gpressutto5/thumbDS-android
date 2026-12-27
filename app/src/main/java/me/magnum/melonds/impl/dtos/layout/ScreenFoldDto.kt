package me.magnum.melonds.impl.dtos.layout

import com.google.gson.annotations.SerializedName
import me.magnum.melonds.domain.model.layout.ScreenFold
import me.magnum.melonds.utils.enumValueOfIgnoreCase

data class ScreenFoldDto(
    // These names were missing in melonDS, so in release builds the fields were saved with the names given to them by the code shrinker, which are also accepted here
    @SerializedName("orientation", alternate = ["a"])
    val orientation: String,
    @SerializedName("type", alternate = ["b"])
    val type: String,
    @SerializedName("foldBounds", alternate = ["c"])
    val foldBounds: RectDto,
) {

    fun toModel(): ScreenFold {
        return ScreenFold(
            enumValueOfIgnoreCase(orientation),
            enumValueOfIgnoreCase(type),
            foldBounds.toModel(),
        )
    }

    companion object {
        fun fromModel(fold: ScreenFold): ScreenFoldDto {
            return ScreenFoldDto(
                fold.orientation.name,
                fold.type.name,
                RectDto.fromModel(fold.foldBounds),
            )
        }
    }
}