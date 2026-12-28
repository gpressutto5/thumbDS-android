package me.magnum.melonds.ui.shortcutsetup

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.widget.Toast
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.applyCanvas
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.IconCompat
import me.magnum.melonds.R
import me.magnum.melonds.domain.model.RomIconFiltering
import me.magnum.melonds.domain.model.rom.Rom
import me.magnum.melonds.ui.emulator.EmulatorActivity
import me.magnum.melonds.ui.romlist.RomIcon

/**
 * Builds the home screen shortcuts that open a ROM directly.
 */
object RomShortcutFactory {

    fun createShortcut(context: Context, rom: Rom, romIcon: RomIcon): ShortcutInfoCompat {
        val intent = Intent("${context.packageName}.LAUNCH_ROM").apply {
            setClass(context, EmulatorActivity::class.java)
            putExtra(EmulatorActivity.KEY_URI, rom.uri.toString())
        }

        return ShortcutInfoCompat.Builder(context, rom.uri.toString())
            .setShortLabel(rom.config.customName ?: rom.name)
            .setIcon(IconCompat.createWithAdaptiveBitmap(buildShortcutBitmap(context, romIcon)))
            .setIntent(intent)
            .build()
    }

    /**
     * Asks the home screen app to add the shortcut. The user still has to confirm it.
     */
    fun addToHomeScreen(context: Context, rom: Rom, romIcon: RomIcon) {
        if (ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            ShortcutManagerCompat.requestPinShortcut(context, createShortcut(context, rom, romIcon), null)
        } else {
            Toast.makeText(context, R.string.shortcuts_not_supported, Toast.LENGTH_LONG).show()
        }
    }

    private fun buildShortcutBitmap(context: Context, romIcon: RomIcon): Bitmap {
        val iconBitmap = romIcon.bitmap ?: BitmapFactory.decodeResource(context.resources, R.drawable.logo_splash)
        val shortcutBitmap = createBitmap(256, 256)

        return shortcutBitmap.applyCanvas {
            drawRect(Rect(0, 0, width, height), Paint().apply { color = Color.WHITE })
            val iconRect = Rect(77, 77, shortcutBitmap.width - 77, shortcutBitmap.height - 77)
            drawBitmap(iconBitmap, null, iconRect, Paint().apply { isFilterBitmap = romIcon.filtering == RomIconFiltering.LINEAR })
        }
    }
}
