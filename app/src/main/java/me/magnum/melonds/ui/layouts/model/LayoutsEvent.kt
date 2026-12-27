package me.magnum.melonds.ui.layouts.model

import android.net.Uri

sealed class LayoutsEvent {
    data class ShareLayout(val file: Uri) : LayoutsEvent()
    data object LayoutExported : LayoutsEvent()
    data object LayoutExportFailed : LayoutsEvent()
    data class LayoutsImported(val count: Int) : LayoutsEvent()
    data object LayoutImportFailed : LayoutsEvent()
}
