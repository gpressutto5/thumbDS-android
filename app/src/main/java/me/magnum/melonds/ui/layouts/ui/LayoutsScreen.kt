package me.magnum.melonds.ui.layouts.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.ContentAlpha
import androidx.compose.material.Divider
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LocalContentAlpha
import androidx.compose.material.MaterialTheme
import androidx.compose.material.RadioButton
import androidx.compose.material.Scaffold
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.SnackbarResult
import androidx.compose.material.Text
import androidx.compose.material.TopAppBar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.rememberScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.FocusRequester.Companion.FocusRequesterFactory.component1
import androidx.compose.ui.focus.FocusRequester.Companion.FocusRequesterFactory.component2
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import me.magnum.melonds.R
import me.magnum.melonds.domain.model.layout.LayoutConfiguration
import me.magnum.melonds.impl.layout.LayoutSharingManager
import me.magnum.melonds.ui.common.MelonPreviewSet
import me.magnum.melonds.ui.common.component.dialog.TextInputDialog
import me.magnum.melonds.ui.common.component.dialog.TextInputDialogState
import me.magnum.melonds.ui.common.component.dialog.rememberTextInputDialogState
import me.magnum.melonds.ui.layouteditor.LayoutEditorActivity
import me.magnum.melonds.ui.layouts.model.LayoutsEvent
import me.magnum.melonds.ui.layouts.viewmodel.BaseLayoutsViewModel
import me.magnum.melonds.ui.theme.MelonTheme
import java.util.UUID

@Composable
fun LayoutsScreen(
    viewModel: BaseLayoutsViewModel,
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current

    val layouts by viewModel.layouts.collectAsStateWithLifecycle()
    val selectedLayout by viewModel.selectedLayoutId.collectAsStateWithLifecycle()
    val layoutEditorLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { }
    val showCopyLayoutDialogState = rememberTextInputDialogState()
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current

    var exportedLayoutId by rememberSaveable { mutableStateOf<String?>(null) }
    val exportLayoutLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        val layoutId = exportedLayoutId
        if (uri != null && layoutId != null) {
            viewModel.exportLayout(UUID.fromString(layoutId), uri)
        }
        exportedLayoutId = null
    }
    // File providers may not report the right type, so allow any file to be selected
    val importLayoutLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::importLayouts)
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is LayoutsEvent.ShareLayout -> shareLayoutFile(context, event.file)
                LayoutsEvent.LayoutExported -> launch { snackbarHostState.showSnackbar(resources.getString(R.string.layout_exported)) }
                LayoutsEvent.LayoutExportFailed -> launch { snackbarHostState.showSnackbar(resources.getString(R.string.layout_export_failed)) }
                is LayoutsEvent.LayoutsImported -> launch {
                    snackbarHostState.showSnackbar(resources.getQuantityString(R.plurals.layouts_imported, event.count, event.count))
                }
                LayoutsEvent.LayoutImportFailed -> launch { snackbarHostState.showSnackbar(resources.getString(R.string.layout_import_failed)) }
            }
        }
    }

    LayoutsScreenContent(
        snackbarHostState = snackbarHostState,
        layouts = layouts ?: emptyList(),
        selectedLayoutId = selectedLayout.layoutId,
        onLayoutSelected = viewModel::setSelectedLayoutId,
        onCreateLayout = {
            val intent = Intent(context, LayoutEditorActivity::class.java)
            layoutEditorLauncher.launch(intent)
        },
        onEditLayout = { layoutId ->
            val intent = Intent(context, LayoutEditorActivity::class.java)
            intent.putExtra(LayoutEditorActivity.KEY_LAYOUT_ID, layoutId.toString())
            layoutEditorLauncher.launch(intent)
        },
        onCopyLayout = { layout ->
            showCopyLayoutDialogState.show(
                initialText = resources.getString(R.string.duplicated_layout_name, layout.name.orEmpty()),
                onConfirm = { viewModel.copyLayout(layout, it) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                highlightInitialText = true,
            )
        },
        onShareLayout = viewModel::shareLayout,
        onExportLayout = { layout ->
            exportedLayoutId = layout.id?.toString()
            exportLayoutLauncher.launch(LayoutSharingManager.getFileName(layout))
        },
        onImportLayout = { importLayoutLauncher.launch(arrayOf("*/*")) },
        onDeleteLayout = viewModel::deleteLayout,
        onUndoDelete = viewModel::addLayout,
        onBackClick = onNavigateBack,
    )

    TextInputDialog(
        title = stringResource(R.string.layout_name),
        dialogState = showCopyLayoutDialogState,
    )
}

private fun shareLayoutFile(context: Context, file: Uri) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/zip"
        putExtra(Intent.EXTRA_STREAM, file)
        clipData = ClipData.newRawUri(null, file)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_layout)))
}

@Composable
private fun LayoutsScreenContent(
    snackbarHostState: SnackbarHostState,
    layouts: List<LayoutConfiguration>,
    selectedLayoutId: UUID?,
    onLayoutSelected: (UUID?) -> Unit,
    onCreateLayout: () -> Unit,
    onEditLayout: (UUID) -> Unit,
    onCopyLayout: (LayoutConfiguration) -> Unit,
    onShareLayout: (LayoutConfiguration) -> Unit,
    onExportLayout: (LayoutConfiguration) -> Unit,
    onImportLayout: () -> Unit,
    onDeleteLayout: (LayoutConfiguration) -> Unit,
    onUndoDelete: (LayoutConfiguration) -> Unit,
    onBackClick: () -> Unit,
) {
    val scaffoldState = rememberScaffoldState(snackbarHostState = snackbarHostState)
    val initialFocusRequester = remember { FocusRequester() }
    val deleteLayoutEvent = remember {
        MutableSharedFlow<LayoutConfiguration>(extraBufferCapacity = 10, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    }

    LaunchedEffect(Unit) {
        initialFocusRequester.requestFocus()
    }

    Scaffold(
        scaffoldState = scaffoldState,
        topBar = {
            Box(Modifier.background(MaterialTheme.colors.primaryVariant).statusBarsPadding()) {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                painter = rememberVectorPainter(Icons.AutoMirrored.Filled.ArrowBack),
                                contentDescription = stringResource(R.string.navigate_back),
                            )
                        }
                    },
                    title = { Text(stringResource(R.string.layouts)) },
                    backgroundColor = MaterialTheme.colors.primary,
                    contentColor = MaterialTheme.colors.onPrimary,
                    windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
                    actions = {
                        CompositionLocalProvider(LocalContentAlpha provides ContentAlpha.high) {
                            IconButton(onClick = onImportLayout) {
                                Icon(
                                    painter = rememberVectorPainter(Icons.Default.FileOpen),
                                    contentDescription = stringResource(R.string.import_layout),
                                )
                            }
                            IconButton(onClick = onCreateLayout) {
                                Icon(
                                    painter = rememberVectorPainter(Icons.Default.Add),
                                    contentDescription = stringResource(R.string.action_layouts_new),
                                )
                            }
                        }
                    },
                )
            }
        },
        backgroundColor = MaterialTheme.colors.surface,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize()
                .focusRequester(initialFocusRequester)
                .consumeWindowInsets(padding),
            contentPadding = padding,
        ) {
            items(
                items = layouts,
                key = { it.id ?: UUID.randomUUID() },
            ) { layout ->
                LayoutItem(
                    layout = layout,
                    isSelected = layout.id == selectedLayoutId,
                    onLayoutSelected = { onLayoutSelected(layout.id) },
                    onEditLayout = { layout.id?.let(onEditLayout) },
                    onCopyLayout = { onCopyLayout(layout) },
                    onShareLayout = { onShareLayout(layout) },
                    onExportLayout = { onExportLayout(layout) },
                    onDeleteLayout = {
                        deleteLayoutEvent.tryEmit(layout)
                        onDeleteLayout(layout)
                    },
                )
                Divider()
            }
        }
    }

    val resources = LocalResources.current
    LaunchedEffect(deleteLayoutEvent) {
        deleteLayoutEvent.collect { layout ->
            val result = snackbarHostState.showSnackbar(
                message = resources.getString(R.string.named_layout_deleted, layout.name),
                actionLabel = resources.getString(R.string.undo),
            )
            if (result == SnackbarResult.ActionPerformed) {
                onUndoDelete(layout)
            }
        }
    }
}

@Composable
private fun LayoutItem(
    layout: LayoutConfiguration,
    isSelected: Boolean,
    onLayoutSelected: () -> Unit,
    onEditLayout: () -> Unit,
    onCopyLayout: () -> Unit,
    onShareLayout: () -> Unit,
    onExportLayout: () -> Unit,
    onDeleteLayout: () -> Unit,
) {
    var showMenu by remember { mutableStateOf(false) }
    val (mainFocusRequester, optionsFocusRequester) = remember { FocusRequester.createRefs() }
    val isCustomLayout = layout.type == LayoutConfiguration.LayoutType.CUSTOM
    // The option to use the global layout is not an actual layout, so it has no ID and nothing can be done with it
    val hasOptions = layout.id != null

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(mainFocusRequester)
            .focusProperties {
                end = if (hasOptions) optionsFocusRequester else FocusRequester.Default
            }
            .clickable(onClick = onLayoutSelected)
            .onKeyEvent {
                if (it.type == KeyEventType.KeyDown && it.key == Key.Menu) {
                    showMenu = true
                    true
                } else {
                    false
                }
            }
            .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = isSelected,
            onClick = null,
        )

        Text(
            modifier = Modifier
                .weight(1f)
                .padding(start = 32.dp),
            text = layout.name.orEmpty(),
            style = MaterialTheme.typography.body1,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        if (hasOptions) {
            Box {
                IconButton(
                    modifier = Modifier
                        .focusRequester(optionsFocusRequester)
                        .focusProperties {
                            start = mainFocusRequester
                        },
                    onClick = { showMenu = true },
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.options),
                    )
                }

                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                ) {
                    if (isCustomLayout) {
                        DropdownMenuItem(
                            onClick = {
                                showMenu = false
                                onEditLayout()
                            },
                        ) {
                            Text(stringResource(R.string.edit))
                        }
                    }

                    DropdownMenuItem(
                        onClick = {
                            showMenu = false
                            onCopyLayout()
                        },
                    ) {
                        Text(stringResource(R.string.duplicate))
                    }

                    if (isCustomLayout) {
                        DropdownMenuItem(
                            onClick = {
                                showMenu = false
                                onShareLayout()
                            },
                        ) {
                            Text(stringResource(R.string.share))
                        }

                        DropdownMenuItem(
                            onClick = {
                                showMenu = false
                                onExportLayout()
                            },
                        ) {
                            Text(stringResource(R.string.save_to_file))
                        }

                        DropdownMenuItem(
                            onClick = {
                                showMenu = false
                                onDeleteLayout()
                            },
                        ) {
                            Text(stringResource(R.string.delete))
                        }
                    }
                }
            }
        } else {
            // Placeholder box to ensure the UI has the same height for all items, even if they don't display the options dropdown. This height is equal to the minimum
            // interactive component size as defined by the minimumInteractiveComponentSize() modifier
            Box(Modifier.height(48.dp))
        }
    }
}

@MelonPreviewSet
@Composable
private fun PreviewLayoutsScreen() {
    MelonTheme {
        LayoutsScreenContent(
            snackbarHostState = remember { SnackbarHostState() },
            layouts = listOf(
                LayoutConfiguration(
                    id = LayoutConfiguration.DEFAULT_ID,
                    name = "Default",
                    type = LayoutConfiguration.LayoutType.DEFAULT,
                    orientation = LayoutConfiguration.LayoutOrientation.FOLLOW_SYSTEM,
                    useCustomOpacity = false,
                    opacity = 50,
                    layoutVariants = emptyMap(),
                ),
                LayoutConfiguration(
                    id = UUID.randomUUID(),
                    name = "Custom Layout",
                    type = LayoutConfiguration.LayoutType.CUSTOM,
                    orientation = LayoutConfiguration.LayoutOrientation.FOLLOW_SYSTEM,
                    useCustomOpacity = false,
                    opacity = 50,
                    layoutVariants = emptyMap(),
                ),
            ),
            selectedLayoutId = LayoutConfiguration.DEFAULT_ID,
            onLayoutSelected = { },
            onCreateLayout = { },
            onEditLayout = { },
            onCopyLayout = { },
            onShareLayout = { },
            onExportLayout = { },
            onImportLayout = { },
            onDeleteLayout = { },
            onUndoDelete = { },
            onBackClick = { }
        )
    }
}
