package me.magnum.melonds.ui.layouts.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import me.magnum.melonds.domain.model.layout.LayoutConfiguration
import me.magnum.melonds.domain.repositories.LayoutsRepository
import me.magnum.melonds.impl.layout.LayoutSharingManager
import me.magnum.melonds.ui.layouts.model.LayoutsEvent
import me.magnum.melonds.ui.layouts.model.SelectedLayout
import java.util.UUID

abstract class BaseLayoutsViewModel(
    protected val layoutsRepository: LayoutsRepository,
    private val layoutSharingManager: LayoutSharingManager,
) : ViewModel() {

    protected val _layouts = MutableStateFlow<List<LayoutConfiguration>?>(null)
    val layouts = _layouts.asStateFlow()

    private val _events = Channel<LayoutsEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    abstract val selectedLayoutId: StateFlow<SelectedLayout>

    fun addLayout(layout: LayoutConfiguration) {
        viewModelScope.launch {
            layoutsRepository.saveLayout(layout)
        }
    }

    fun copyLayout(layout: LayoutConfiguration, copyName: String) {
        val newLayout = layout.copy(
            id = null,
            name = copyName,
            type = LayoutConfiguration.LayoutType.CUSTOM,
        )

        viewModelScope.launch {
            layoutsRepository.saveLayout(newLayout)
        }
    }

    fun shareLayout(layout: LayoutConfiguration) {
        viewModelScope.launch {
            val event = try {
                LayoutsEvent.ShareLayout(layoutSharingManager.createShareableFile(layout))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                LayoutsEvent.LayoutExportFailed
            }
            _events.send(event)
        }
    }

    fun exportLayout(layoutId: UUID, destination: Uri) {
        viewModelScope.launch {
            val event = try {
                val layout = requireNotNull(layoutsRepository.getLayout(layoutId))
                layoutSharingManager.exportLayout(layout, destination)
                LayoutsEvent.LayoutExported
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                LayoutsEvent.LayoutExportFailed
            }
            _events.send(event)
        }
    }

    fun importLayouts(source: Uri) {
        viewModelScope.launch {
            val importedLayouts = try {
                layoutSharingManager.importLayouts(source)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                0
            }
            _events.send(if (importedLayouts > 0) LayoutsEvent.LayoutsImported(importedLayouts) else LayoutsEvent.LayoutImportFailed)
        }
    }

    fun deleteLayout(layout: LayoutConfiguration) {
        viewModelScope.launch {
            if (layout.id == selectedLayoutId.value) {
                applyFallbackLayout()
            }
            layoutsRepository.deleteLayout(layout)
        }
    }

    abstract fun setSelectedLayoutId(id: UUID?)

    protected abstract fun applyFallbackLayout()
}