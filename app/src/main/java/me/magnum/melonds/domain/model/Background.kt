package me.magnum.melonds.domain.model

import android.net.Uri
import com.google.gson.annotations.SerializedName
import java.util.UUID

// The names must be fixed because backgrounds are saved to a file. They were missing in melonDS, so the names given by the code shrinker are also accepted
data class Background(
    @SerializedName("id", alternate = ["a"])
    val id: UUID?,
    @SerializedName("name", alternate = ["b"])
    val name: String,
    @SerializedName("uri", alternate = ["c"])
    val uri: Uri,
)