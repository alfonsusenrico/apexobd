package com.apexobd.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.apexobd.app.ui.components.formatTelemetryValue
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.LocationServices
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.isActive
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.apexobd.app.data.db.HudWidgetEntity
import com.apexobd.app.data.db.WidgetDisplayType
import com.apexobd.app.data.prefs.HudGridScale
import com.apexobd.app.ui.components.AnalogDialWidget
import com.apexobd.app.ui.components.BarGaugeWidget
import com.apexobd.app.ui.components.DataLoggerWidget
import com.apexobd.app.ui.components.DigitalReadoutWidget
import com.apexobd.app.ui.components.DtcCheckerWidget
import com.apexobd.app.ui.components.FuelControlWidget
import com.apexobd.app.ui.components.MetricAlertFrameOverlay
import com.apexobd.app.ui.components.MiniMapWidget
import com.apexobd.app.ui.components.PerfTimerWidget
import com.apexobd.app.ui.components.QuickRefuelWidget
import com.apexobd.app.ui.components.RpmTachChronoWidget
import com.apexobd.app.ui.components.RpmTachF1LedsWidget
import com.apexobd.app.ui.components.RpmTachGtWidget
import com.apexobd.app.ui.components.RpmTachHaloWidget
import com.apexobd.app.ui.components.SegmentedBarGaugeWidget
import com.apexobd.app.ui.components.SemiDigitalArcWidget
import com.apexobd.app.ui.components.SparklineChartWidget
import com.apexobd.app.ui.components.defaultAlertBelowForSensor
import com.apexobd.app.ui.components.isRpmSensorKey
import com.apexobd.app.ui.theme.LocalHudVisualStyle
import com.apexobd.app.ui.theme.TorqueEvoColors
import com.apexobd.app.ui.theme.hudCanvasBackdrop
import com.apexobd.app.ui.theme.resolveHudVisualPalette
import com.apexobd.core.model.FuelType
import com.apexobd.core.model.SensorQuantity
import com.apexobd.core.protocol.TripRunCalculator
import com.apexobd.core.scheduler.ConnectionState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Composable
fun ApexAppRoot(
    viewModel: HudViewModel,
    onHudModeChanged: (inHud: Boolean) -> Unit
) {
    var onHudPage by remember { mutableStateOf(false) }
    val pendingSaveTrip by viewModel.pendingSaveTrip.collectAsStateWithLifecycle()
    val pendingSaveSegments by viewModel.pendingSaveSegments.collectAsStateWithLifecycle()
    val showStartupVehiclePicker by viewModel.showStartupVehiclePicker.collectAsStateWithLifecycle()
    val vehicles by viewModel.vehicles.collectAsStateWithLifecycle()
    val shareCardDraft by viewModel.shareCardDraft.collectAsStateWithLifecycle()
    val shareCardPreparing by viewModel.shareCardPreparing.collectAsStateWithLifecycle()
    val shareCardExporting by viewModel.shareCardExporting.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activeVehicle by viewModel.activeVehicle.collectAsStateWithLifecycle()

    LaunchedEffect(onHudPage) {
        viewModel.setOnHudScreen(onHudPage)
        onHudModeChanged(onHudPage)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (!onHudPage) {
            HomeMenuScreen(
                viewModel = viewModel,
                onOpenHudCanvas = { onHudPage = true }
            )
        } else {
            HudCanvasScreen(
                viewModel = viewModel,
                onBackToHome = { onHudPage = false }
            )
        }

        if (showStartupVehiclePicker && vehicles.size >= 2) {
            StartupVehiclePickerDialog(
                vehicles = vehicles,
                activeVehicleId = activeVehicle?.id,
                unitPrefs = settings.toUnitPreferences(),
                onSelectVehicle = { vid -> viewModel.confirmStartupVehicle(vid) }
            )
        }

        pendingSaveTrip?.let { session ->
            val fuelType = activeVehicle?.let { runCatching { FuelType.valueOf(it.fuelType) }.getOrNull() } ?: FuelType.GASOLINE
            SaveTripSummaryDialog(
                session = session,
                segments = pendingSaveSegments,
                vehicleName = activeVehicle?.name ?: "Active Vehicle",
                unitPrefs = settings.toUnitPreferences(),
                fuelType = fuelType,
                onSave = { viewModel.savePendingTrip() },
                onSaveAndShareCard = {
                    viewModel.savePendingTrip()
                    viewModel.exportSessionShareCard(session)
                },
                onDiscard = { viewModel.discardPendingTrip() }
            )
        }

        shareCardDraft?.let { draft ->
            val fuelType = draft.vehicle?.let { runCatching { FuelType.valueOf(it.fuelType) }.getOrNull() }
                ?: activeVehicle?.let { runCatching { FuelType.valueOf(it.fuelType) }.getOrNull() }
                ?: FuelType.GASOLINE
            ShareCardComposerDialog(
                draft = draft,
                initialConfig = settings.tripCardConfig,
                unitPrefs = settings.toUnitPreferences(),
                fuelType = fuelType,
                isExporting = shareCardExporting,
                onConfigChanged = { cfg -> viewModel.updateSavedTripCardConfig(cfg) },
                onPickBackgroundPhoto = { uri, cb -> viewModel.copyPickedCardBackgroundPhoto(uri, cb) },
                onLoadSurroundingRoads = { samples, w, h, mainOnly -> viewModel.loadSurroundingRoadsForCard(samples, w, h, mainOnly) },
                onConfirmExport = { cfg, action, roadLayer ->
                    viewModel.confirmShareCardExport(cfg, action, roadLayer)
                },
                onDismiss = { viewModel.dismissShareCardComposer() }
            )
        }

        if (shareCardPreparing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x99000000))
                    .zIndex(50f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(TorqueEvoColors.ElevatedDark)
                        .border(1.dp, TorqueEvoColors.ElectricBlue.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 24.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        color = TorqueEvoColors.ElectricBlue,
                        modifier = Modifier.size(30.dp),
                        strokeWidth = 3.dp
                    )
                    Text(
                        "Generating route card...",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TorqueEvoColors.TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun HudCanvasScreen(
    viewModel: HudViewModel,
    onBackToHome: () -> Unit
) {
    val scope = rememberCoroutineScope()

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activeVehicle by viewModel.activeVehicle.collectAsStateWithLifecycle()
    val pages by viewModel.pagesWithWidgets.collectAsStateWithLifecycle()
    val isRecording by viewModel.isRecording.collectAsStateWithLifecycle()
    val isRecordingPaused by viewModel.isRecordingPaused.collectAsStateWithLifecycle()
    val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
    val isGpsEnabled by viewModel.locationTracker.isGpsEnabled.collectAsStateWithLifecycle()
    val detectedRefuelJump by viewModel.detectedRefuelJump.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Drive C1 SmoothDamp animation strictly on display VSync frames
    LaunchedEffect(Unit) {
        while (isActive) {
            withFrameNanos { frameNanos ->
                viewModel.stepVisualDisplayFrame(frameNanos / 1_000_000L)
            }
        }
    }

    fun hasLocPerm(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    var hasLocationPermission by remember { mutableStateOf(hasLocPerm()) }
    var dismissGpsPrompt by remember { mutableStateOf(false) }

    val locationSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) {
        hasLocationPermission = hasLocPerm()
        if (viewModel.locationTracker.refreshLocationEnabledState() && hasLocationPermission) {
            viewModel.locationTracker.restartUpdatesAndFetchCurrent()
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasLocationPermission = hasLocPerm()
        if (hasLocationPermission) {
            viewModel.locationTracker.restartUpdatesAndFetchCurrent()
        }
    }

    val enableGpsAction: () -> Unit = {
        if (!hasLocPerm()) {
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        } else {
            val req = viewModel.locationTracker.buildHighAccuracySettingsRequest()
            LocationServices.getSettingsClient(context)
                .checkLocationSettings(req)
                .addOnSuccessListener {
                    viewModel.locationTracker.restartUpdatesAndFetchCurrent()
                }
                .addOnFailureListener { ex ->
                    if (ex is ResolvableApiException) {
                        runCatching {
                            locationSettingsLauncher.launch(IntentSenderRequest.Builder(ex.resolution).build())
                        }.onFailure {
                            runCatching { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }
                        }
                    } else {
                        runCatching { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }
                    }
                }
        }
    }

    LaunchedEffect(Unit) {
        hasLocationPermission = hasLocPerm()
        if (viewModel.locationTracker.refreshLocationEnabledState() && hasLocationPermission) {
            viewModel.locationTracker.requestImmediateFix()
        }
    }

    LaunchedEffect(isGpsEnabled, hasLocationPermission) {
        if (isGpsEnabled && hasLocationPermission) {
            dismissGpsPrompt = false
        }
    }

    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasLocationPermission = hasLocPerm()
                if (viewModel.locationTracker.refreshLocationEnabledState() && hasLocationPermission) {
                    viewModel.locationTracker.restartUpdatesAndFetchCurrent()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    var showConnectedToast by remember { mutableStateOf(false) }
    var wasNotConnected by remember { mutableStateOf(true) }
    LaunchedEffect(connectionState) {
        if (connectionState is ConnectionState.Connected) {
            if (wasNotConnected) {
                wasNotConnected = false
                showConnectedToast = true
                delay(1800L)
                showConnectedToast = false
            }
        } else {
            wasNotConnected = true
            showConnectedToast = false
        }
    }

    var editMode by remember { mutableStateOf(false) }
    var isDraggingAny by remember { mutableStateOf(false) }
    var selectedWidgetId by remember { mutableStateOf<Long?>(null) }
    var editingWidgetId by remember { mutableStateOf<Long?>(null) }
    var pendingDeleteWidget by remember { mutableStateOf<HudWidgetEntity?>(null) }
    var showContextMenu by remember { mutableStateOf(false) }
    var showAppearanceDialog by remember { mutableStateOf(false) }
    var showComponentPicker by remember { mutableStateOf(false) }

    val hudPalette = remember(
        settings.hudTheme,
        settings.hudCanvasBackdrop,
        settings.hudCardStyle,
        settings.showWidgetBorders
    ) {
        resolveHudVisualPalette(
            preset = settings.hudTheme,
            backdrop = settings.hudCanvasBackdrop,
            cardStyle = settings.hudCardStyle,
            showBorders = settings.showWidgetBorders
        )
    }

    BackHandler {
        when {
            pendingDeleteWidget != null -> pendingDeleteWidget = null
            showAppearanceDialog -> showAppearanceDialog = false
            showComponentPicker -> showComponentPicker = false
            editingWidgetId != null -> editingWidgetId = null
            showContextMenu -> showContextMenu = false
            editMode -> editMode = false
            else -> onBackToHome()
        }
    }

    val pagerState = rememberPagerState(pageCount = { pages.size.coerceAtLeast(1) })
    LaunchedEffect(pagerState.currentPage, pages.size) {
        if (pages.isNotEmpty()) {
            viewModel.setVisiblePageIndex(pagerState.currentPage.coerceAtMost(pages.lastIndex))
        }
    }

    LaunchedEffect(editMode, pagerState.currentPage) {
        if (!editMode) isDraggingAny = false
        selectedWidgetId = if (editMode) {
            pages.getOrNull(pagerState.currentPage)?.widgets?.firstOrNull()?.id
        } else {
            null
        }
    }

    CompositionLocalProvider(LocalHudVisualStyle provides hudPalette) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .hudCanvasBackdrop(hudPalette)
            .graphicsLayer { scaleX = if (settings.hudMirror) -1f else 1f }
    ) {
        if (pages.isNotEmpty()) {
            VerticalPager(
                state = pagerState,
                userScrollEnabled = !editMode,
                modifier = Modifier.fillMaxSize()
            ) { pageIdx ->
                val pageBundle = pages[pageIdx]
                ProportionalHudPageCanvas(
                    widgets = pageBundle.widgets,
                    editMode = editMode,
                    selectedWidgetId = selectedWidgetId,
                    gridSnap = settings.gridSnapEnabled,
                    gridScale = settings.hudGridScale,
                    pageIndex = pageIdx,
                    viewModel = viewModel,
                    onLongPressCanvas = { showContextMenu = true },
                    onHoldWidget = { w ->
                        selectedWidgetId = w.id
                        editingWidgetId = w.id
                    },
                    onSelectWidget = { w ->
                        selectedWidgetId = w.id
                        viewModel.bringWidgetToFront(w)
                    },
                    onDraggingChanged = { dragging -> isDraggingAny = dragging },
                    onCommitGridPos = { w, col, row -> viewModel.updateWidgetGridPosition(w, col, row) },
                    onCommitGridBounds = { w, col, row, sc, sr ->
                        viewModel.updateWidgetGridBounds(w, col, row, sc, sr)
                    },
                    onToggleRecord = { viewModel.toggleRecording() },
                    onTogglePauseResume = { viewModel.togglePauseResumeRecording() },
                    onToggleFuelPause = { viewModel.togglePauseFuelCalculation() },
                    onScanDtc = { viewModel.scanDiagnostics() },
                    onReset0100 = { viewModel.reset0100Best() },
                    onUpdateFreeformPos = { w, xf, yf, mxf, myf ->
                        viewModel.updateWidgetFreeformPosition(w, xf, yf, mxf, myf)
                    },
                    mapProvider = settings.mapProvider,
                    fuelPaused = settings.pauseFuelCalculation,
                    isRecording = isRecording,
                    isRecordingPaused = isRecordingPaused,
                    onEnableGps = enableGpsAction
                )
            }
        }

        HudConnectionStatusBanner(
            connectionState = connectionState,
            showConnectedToast = showConnectedToast,
            endpoint = settings.adapterDetailedEndpoint(),
            mirrored = settings.hudMirror,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.displayCutout)
                .padding(top = 8.dp)
                .zIndex(20f)
        )

        detectedRefuelJump?.let { jump ->
            val unitPrefs = settings.toUnitPreferences()
            val fuelType = activeVehicle?.let { runCatching { FuelType.valueOf(it.fuelType) }.getOrNull() } ?: FuelType.GASOLINE
            val (dispAdded, vSym) = com.apexobd.core.model.UnitConverter.convertVolume(jump.addedLiters, unitPrefs, fuelType)
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.displayCutout)
                    .padding(top = 44.dp, start = 14.dp, end = 14.dp)
                    .zIndex(25f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xF5071710))
                    .border(1.2.dp, TorqueEvoColors.NominalGreen.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "⛽ Refuel detected (+%.1f %s)".format(dispAdded, vSym),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TorqueEvoColors.TextPrimary,
                    maxLines = 1
                )
                EditActionPill(
                    label = "Save Draft",
                    tint = Color.Black,
                    bg = TorqueEvoColors.NominalGreen
                ) {
                    viewModel.quickCaptureRefuelDraft(estimatedAddedOverrideL = jump.addedLiters, isFullTank = true)
                }
                EditActionPill(
                    label = "Dismiss",
                    tint = TorqueEvoColors.TextSecondary
                ) {
                    viewModel.dismissDetectedRefuelJump()
                }
            }
        }

        // Subtle low-opacity edge dots (zero chrome, glance-only page awareness)
        if (pages.size > 1) {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                pages.forEachIndexed { idx, _ ->
                    val active = idx == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(if (active) 14.dp else 5.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) hudPalette.accent.copy(alpha = 0.78f)
                                else Color(0x45FFFFFF)
                            )
                    )
                }
            }
        }

        if (editMode) {
            val currentPage = pages.getOrNull(pagerState.currentPage)
            val selectedWidget = currentPage?.widgets?.firstOrNull { it.id == selectedWidgetId }
                ?: currentPage?.widgets?.firstOrNull()
            val canStyle = selectedWidget != null && !isFixedLayoutSpecialWidget(selectedWidget.sensorKey)

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .alpha(if (isDraggingAny) 0.25f else 1f)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xF00D1016))
                    .border(1.dp, TorqueEvoColors.ElectricBlue.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedWidget?.let {
                        val meta = viewModel.catalogItemFor(it.sensorKey)
                        "${meta.shortLabel} (${it.spanCols}×${it.spanRows}) · Hold middle to move · Drag arrows"
                    } ?: "Hold middle to move · Drag arrows to resize",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TorqueEvoColors.ElectricBlue,
                    modifier = Modifier.padding(end = 4.dp)
                )
                EditActionPill(
                    label = "Grid: ${settings.hudGridScale.cols}×${settings.hudGridScale.rows}",
                    tint = TorqueEvoColors.ElectricBlue
                ) {
                    val scales = HudGridScale.entries
                    val nextIdx = (scales.indexOf(settings.hudGridScale) + 1) % scales.size
                    viewModel.setHudGridScale(scales[nextIdx])
                }
                EditActionPill(
                    label = if (settings.gridSnapEnabled) "Snap: Tile" else "Snap: Free",
                    tint = if (settings.gridSnapEnabled) TorqueEvoColors.SkyBlue else TorqueEvoColors.WarnAmber
                ) { viewModel.toggleGridSnap() }
                if (currentPage != null && currentPage.widgets.size > 1) {
                    EditActionPill("Layer ⇄", TorqueEvoColors.SkyBlue) {
                        val ordered = currentPage.widgets.sortedBy { it.sortOrder }
                        val curIdx = ordered.indexOfFirst { it.id == selectedWidget?.id }
                        val nextWidget = ordered[if (curIdx <= 0) ordered.lastIndex else curIdx - 1]
                        selectedWidgetId = nextWidget.id
                        viewModel.bringWidgetToFront(nextWidget)
                    }
                }
                if (selectedWidget != null && currentPage != null) {
                    EditActionPill("×", TorqueEvoColors.CriticalRed) {
                        pendingDeleteWidget = selectedWidget
                    }
                    if (canStyle) {
                        EditActionPill("◐ Style", TorqueEvoColors.SkyBlue) { viewModel.cycleWidgetDisplayType(selectedWidget) }
                    }
                    EditActionPill("⚙ Edit", TorqueEvoColors.SkyBlue) { editingWidgetId = selectedWidget.id }
                }
                EditActionPill("Done ✓", Color(0xFF020810), bg = TorqueEvoColors.ElectricBlue) {
                    editMode = false
                }
            }
        }

        // HOLD-COMPONENT EDIT MENU (Style, Dynamic Resize, Optional Shift/Warning Thresholds, Drag & Drop, Remove)
        val editingPage = pages.getOrNull(pagerState.currentPage)
        val editingWidget = editingWidgetId?.let { targetId ->
            editingPage?.widgets?.firstOrNull { it.id == targetId }
        }
        if (editingWidget != null && editingPage != null) {
            val editMeta = viewModel.catalogItemFor(editingWidget.sensorKey)
            val editUnitPrefs = settings.toUnitPreferences()
            val editFuelType = activeVehicle?.let { runCatching { FuelType.valueOf(it.fuelType) }.getOrNull() } ?: FuelType.GASOLINE
            val editUnitLabel = if (editMeta.quantity == SensorQuantity.RAW) {
                editMeta.unit
            } else {
                com.apexobd.core.model.UnitConverter.convert(0.0, editMeta.quantity, editUnitPrefs, editFuelType).second
            }
            val editWarnDisp = editingWidget.warnThreshold?.let {
                viewModel.convertValueOnly(it, editMeta.quantity, editUnitPrefs, editFuelType)
            }
            val editCritDisp = editingWidget.critThreshold?.let {
                viewModel.convertValueOnly(it, editMeta.quantity, editUnitPrefs, editFuelType)
            }
            ComponentEditDialog(
                widget = editingWidget,
                widgetLabel = editMeta.label,
                unitLabel = editUnitLabel,
                redlineRpm = activeVehicle?.redlineRpm ?: 7000,
                initialWarnDisplay = editWarnDisp,
                initialCritDisplay = editCritDisp,
                gridScale = settings.hudGridScale,
                onSelectDisplayType = { dt -> viewModel.updateWidgetDisplayType(editingWidget, dt) },
                onResize = { c, r -> viewModel.updateWidgetSize(editingWidget, c, r) },
                onUpdateThresholds = { warnDisp, critDisp, alertBelow ->
                    val warnMetric = warnDisp?.let {
                        viewModel.displayToInternalValue(it, editMeta.quantity, editUnitPrefs, editFuelType)
                    }
                    val critMetric = critDisp?.let {
                        viewModel.displayToInternalValue(it, editMeta.quantity, editUnitPrefs, editFuelType)
                    }
                    viewModel.updateWidgetThresholds(editingWidget, warnMetric, critMetric, alertBelow)
                },
                onEnterMoveMode = {
                    editingWidgetId = null
                    selectedWidgetId = editingWidget.id
                    editMode = true
                },
                onOpenCanvasMenu = {
                    editingWidgetId = null
                    showContextMenu = true
                },
                onRemove = {
                    pendingDeleteWidget = editingWidget
                    editingWidgetId = null
                },
                onDismiss = { editingWidgetId = null }
            )
        }

        val deleteTarget = pendingDeleteWidget
        if (deleteTarget != null) {
            val deleteLabel = viewModel.catalogItemFor(deleteTarget.sensorKey).label
            AlertDialog(
                onDismissRequest = { pendingDeleteWidget = null },
                containerColor = Color(0xFF0E1116),
                titleContentColor = TorqueEvoColors.TextPrimary,
                textContentColor = TorqueEvoColors.TextSecondary,
                title = { Text("Remove $deleteLabel?", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
                text = { Text("This removes the gauge from this HUD page. You can re-add it anytime from the Component Studio.", fontSize = 12.5.sp) },
                confirmButton = {
                    Button(
                        onClick = {
                            val pageWidgets = pages.getOrNull(pagerState.currentPage)?.widgets.orEmpty()
                            val remaining = pageWidgets.filter { it.id != deleteTarget.id }
                            viewModel.deleteWidget(deleteTarget.id)
                            if (selectedWidgetId == deleteTarget.id) {
                                selectedWidgetId = remaining.firstOrNull()?.id
                            }
                            pendingDeleteWidget = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TorqueEvoColors.CriticalRed)
                    ) {
                        Text("Remove", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDeleteWidget = null }) {
                        Text("Cancel", color = TorqueEvoColors.TextSecondary)
                    }
                }
            )
        }

        // FULLSCREEN LANDSCAPE COMPONENT STUDIO WITH LIVE PREVIEW
        if (showComponentPicker) {
            val currentPage = pages.getOrNull(pagerState.currentPage)
            if (currentPage != null) {
                FullscreenComponentPickerDialog(
                    viewModel = viewModel,
                    gridScale = settings.hudGridScale,
                    mapProvider = settings.mapProvider,
                    fuelPaused = settings.pauseFuelCalculation,
                    isRecording = isRecording,
                    onToggleRecord = { viewModel.toggleRecording() },
                    onToggleFuelPause = { viewModel.togglePauseFuelCalculation() },
                    onScanDtc = { viewModel.scanDiagnostics() },
                    onReset0100 = { viewModel.reset0100Best() },
                    onAddComponent = { key, type, cols, rows ->
                        viewModel.addWidget(currentPage.page.id, key, type, cols, rows)
                        showComponentPicker = false
                    },
                    onDismiss = { showComponentPicker = false }
                )
            }
        }
    }

    // HIDDEN HOLD-TAP CONTEXT MENU (Landscape-friendly scrollable sheet)
    if (showContextMenu) {
        val currentPage = pages.getOrNull(pagerState.currentPage)
        Dialog(onDismissRequest = { showContextMenu = false }) {
            Column(
                modifier = Modifier
                    .width(340.dp)
                    .heightIn(max = 360.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0E1116))
                    .border(1.dp, Color(0x2EFFFFFF), RoundedCornerShape(14.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    "HUD CANVAS MENU",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                    color = TorqueEvoColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
                ContextMenuButton("+ Add New Component") {
                    showContextMenu = false
                    showComponentPicker = true
                }
                ContextMenuButton("Move / Drag Components: ${if (editMode) "On" else "Off"}") {
                    editMode = !editMode
                    showContextMenu = false
                }
                ContextMenuButton(
                    "Component Borders: ${if (settings.showWidgetBorders) "Visible" else "Hidden"}",
                    color = if (settings.showWidgetBorders) TorqueEvoColors.TextPrimary else TorqueEvoColors.SkyBlue
                ) {
                    viewModel.toggleWidgetBorders()
                    showContextMenu = false
                }
                ContextMenuButton(
                    "Theme & Background (${settings.hudTheme.label}) ▸",
                    color = Color(settings.hudTheme.accentHex)
                ) {
                    showContextMenu = false
                    showAppearanceDialog = true
                }
                ContextMenuButton(
                    "Grid Snap (${settings.hudGridScale.cols}×${settings.hudGridScale.rows}): ${if (settings.gridSnapEnabled) "Snap to Tile" else "Freeform"}"
                ) {
                    viewModel.toggleGridSnap()
                    showContextMenu = false
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Grid Scale:", fontSize = 11.sp, color = TorqueEvoColors.TextSecondary)
                    HudGridScale.entries.forEach { scale ->
                        ApexFilterChip(
                            selected = settings.hudGridScale == scale,
                            onClick = { viewModel.setHudGridScale(scale) },
                            label = "${scale.cols}×${scale.rows}",
                            compact = true
                        )
                    }
                }
                ContextMenuButton("+ Add New Blank Page") {
                    viewModel.addBlankPage("Page ${pages.size + 1}") { newIdx ->
                        scope.launch { pagerState.animateScrollToPage(newIdx) }
                    }
                    showContextMenu = false
                }
                if (currentPage != null && currentPage.widgets.isNotEmpty()) {
                    ContextMenuButton("Clear Page Widgets", color = TorqueEvoColors.WarnAmber) {
                        viewModel.clearPageWidgets(currentPage.page.id)
                        selectedWidgetId = null
                        showContextMenu = false
                    }
                }
                if (pages.size > 1 && currentPage != null) {
                    ContextMenuButton("Delete Current Page (${currentPage.page.title})", color = TorqueEvoColors.CriticalRed) {
                        viewModel.deletePage(currentPage.page.id)
                        showContextMenu = false
                    }
                }
                ContextMenuButton(
                    "Pause Fuel Avg (Persisted): ${if (settings.pauseFuelCalculation) "On" else "Off"}",
                    color = if (settings.pauseFuelCalculation) TorqueEvoColors.WarnAmber else TorqueEvoColors.TextPrimary
                ) {
                    viewModel.togglePauseFuelCalculation()
                    showContextMenu = false
                }
                ContextMenuButton("← Back to Home Menu", color = TorqueEvoColors.ElectricBlue) {
                    showContextMenu = false
                    onBackToHome()
                }
            }
        }
    }

    if (showAppearanceDialog) {
        Dialog(onDismissRequest = { showAppearanceDialog = false }) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .heightIn(max = 365.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xF20E1116))
                    .border(1.dp, hudPalette.accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "HUD Theme & Canvas Appearance",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TorqueEvoColors.TextPrimary,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "Done",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TorqueEvoColors.ElectricBlue,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(TorqueEvoColors.CardSurface)
                            .border(1.dp, TorqueEvoColors.SubtleBorder, RoundedCornerShape(8.dp))
                            .clickable { showAppearanceDialog = false }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                HudAppearanceControlsColumn(
                    selectedTheme = settings.hudTheme,
                    selectedBackdrop = settings.hudCanvasBackdrop,
                    selectedCardStyle = settings.hudCardStyle,
                    showBorders = settings.showWidgetBorders,
                    onSelectTheme = { viewModel.setHudTheme(it) },
                    onSelectBackdrop = { viewModel.setHudCanvasBackdrop(it) },
                    onSelectCardStyle = { viewModel.setHudCardStyle(it) },
                    onToggleBorders = { viewModel.toggleWidgetBorders() },
                    selectedGridScale = settings.hudGridScale,
                    onSelectGridScale = { viewModel.setHudGridScale(it) },
                    selectedSmoothing = settings.gaugeSmoothingMode,
                    onSelectSmoothing = { viewModel.setGaugeSmoothingMode(it) },
                    liveMicroMotion = settings.liveMicroMotion,
                    onToggleLiveMicroMotion = { viewModel.setLiveMicroMotion(!settings.liveMicroMotion) },
                    hudMirror = settings.hudMirror,
                    onToggleHudMirror = { viewModel.toggleHudMirror() }
                )
            }
        }
    }

    if ((!isGpsEnabled || !hasLocationPermission) && !dismissGpsPrompt) {
        Dialog(onDismissRequest = { dismissGpsPrompt = true }) {
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xF50E1219))
                    .border(1.5.dp, TorqueEvoColors.WarnAmber, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (!hasLocationPermission) "Location Permission Required" else "GPS Location Is Turned Off",
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TorqueEvoColors.WarnAmber
                )
                Text(
                    text = if (!hasLocationPermission) {
                        "ApexOBD needs Location access to read GPS speed, show the live map, and record your driving route."
                    } else {
                        "Turn on GPS so speed, live navigation map, and route tracking update properly."
                    },
                    fontSize = 12.5.sp,
                    color = TorqueEvoColors.TextPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { dismissGpsPrompt = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Later", color = TorqueEvoColors.TextSecondary)
                    }
                    Button(
                        onClick = enableGpsAction,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TorqueEvoColors.WarnAmber,
                            contentColor = Color.Black
                        ),
                        modifier = Modifier.weight(1.4f)
                    ) {
                        Text(
                            if (!hasLocationPermission) "Allow Location" else "Enable GPS",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
    }
}

private fun isFixedLayoutSpecialWidget(sensorKey: String): Boolean =
    sensorKey in setOf("minimap", "dtc_checker", "timer_0100", "data_logger", "fuel_ctrl", "quick_refuel")

/**
 * Flashing top OBD2 status indicator modeled after Torque Pro:
 * pulses while finding or disconnected from the adapter and disappears once live data connects.
 */
@Composable
private fun HudConnectionStatusBanner(
    connectionState: ConnectionState,
    showConnectedToast: Boolean,
    endpoint: String,
    mirrored: Boolean,
    modifier: Modifier = Modifier
) {
    val visible = connectionState !is ConnectionState.Connected || showConnectedToast
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(180)),
        exit = fadeOut(animationSpec = tween(350)),
        modifier = modifier.graphicsLayer { scaleX = if (mirrored) -1f else 1f }
    ) {
        val pulseTransition = rememberInfiniteTransition(label = "obdPulse")
        val pulseAlpha by pulseTransition.animateFloat(
            initialValue = 1.0f,
            targetValue = 0.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 600),
                repeatMode = RepeatMode.Reverse
            ),
            label = "obdDotAlpha"
        )
        val (dotCol, borderCol, bgCol, text) = when (connectionState) {
            is ConnectionState.Connected -> listOf(
                TorqueEvoColors.NominalGreen,
                TorqueEvoColors.NominalGreen.copy(alpha = 0.72f),
                Color(0xF5061B10),
                "OBD2 CONNECTED · ${connectionState.handshake.protocolName}"
            )
            is ConnectionState.Connecting -> listOf(
                TorqueEvoColors.ElectricBlue,
                TorqueEvoColors.ElectricBlue.copy(alpha = 0.72f),
                Color(0xF5071320),
                "FINDING OBD2 ADAPTER ($endpoint)..."
            )
            is ConnectionState.Reconnecting -> listOf(
                TorqueEvoColors.WarnAmber,
                TorqueEvoColors.WarnAmber.copy(alpha = 0.75f),
                Color(0xF51A1205),
                "OBD2 RECONNECTING (#${connectionState.attempt})..."
            )
            is ConnectionState.Disconnected -> listOf(
                TorqueEvoColors.CriticalRed,
                TorqueEvoColors.CriticalRed.copy(alpha = 0.72f),
                Color(0xF51C0709),
                "OBD2 NOT CONNECTED · $endpoint"
            )
        }
        val activeDotAlpha = if (connectionState is ConnectionState.Connected) 1f else pulseAlpha
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(99.dp))
                .background(bgCol as Color)
                .border(1.dp, borderCol as Color, RoundedCornerShape(99.dp))
                .padding(horizontal = 12.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .alpha(activeDotAlpha)
                    .clip(CircleShape)
                    .background(dotCol as Color)
            )
            Text(
                text = text as String,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = TorqueEvoColors.TextPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun rememberStationaryHoldModifier(
    key: Any?,
    enabled: Boolean,
    onHold: () -> Unit
): Modifier {
    val latestOnHold by rememberUpdatedState(onHold)
    if (!enabled) return Modifier
    return Modifier.pointerInput(key, enabled) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val touchSlop = viewConfiguration.touchSlop
            val timeoutMs = viewConfiguration.longPressTimeoutMillis
            var triggered = false
            while (true) {
                val elapsed = android.os.SystemClock.uptimeMillis() - down.uptimeMillis
                val remaining = timeoutMs - elapsed
                if (remaining <= 0L) {
                    latestOnHold()
                    triggered = true
                    break
                }
                val event = withTimeoutOrNull(remaining) {
                    awaitPointerEvent(PointerEventPass.Initial)
                }
                if (event == null) {
                    latestOnHold()
                    triggered = true
                    break
                }
                val pointer = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!pointer.pressed) break
                if ((pointer.position - down.position).getDistance() > touchSlop) break
            }
            if (triggered) {
                while (true) {
                    val ev = awaitPointerEvent(PointerEventPass.Initial)
                    ev.changes.forEach { it.consume() }
                    if (ev.changes.none { it.pressed }) break
                }
            }
        }
    }
}

private data class SnapDragPreview(
    val widgetId: Long,
    val col: Int,
    val row: Int,
    val spanCols: Int,
    val spanRows: Int
)

@Composable
private fun ProportionalHudPageCanvas(
    widgets: List<HudWidgetEntity>,
    editMode: Boolean,
    selectedWidgetId: Long?,
    gridSnap: Boolean,
    gridScale: HudGridScale,
    pageIndex: Int,
    viewModel: HudViewModel,
    onLongPressCanvas: () -> Unit,
    onHoldWidget: (HudWidgetEntity) -> Unit,
    onSelectWidget: (HudWidgetEntity) -> Unit,
    onDraggingChanged: (Boolean) -> Unit,
    onCommitGridPos: (HudWidgetEntity, Int, Int) -> Unit,
    onCommitGridBounds: (HudWidgetEntity, Int, Int, Int, Int) -> Unit,
    onToggleRecord: () -> Unit,
    onTogglePauseResume: () -> Unit,
    onToggleFuelPause: () -> Unit,
    onScanDtc: () -> Unit,
    onReset0100: () -> Unit,
    onUpdateFreeformPos: (HudWidgetEntity, Float, Float, Float, Float) -> Unit,
    mapProvider: com.apexobd.app.data.prefs.MapProvider,
    fuelPaused: Boolean,
    isRecording: Boolean,
    isRecordingPaused: Boolean = false,
    onEnableGps: (() -> Unit)? = null
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    var snapPreview by remember { mutableStateOf<SnapDragPreview?>(null) }

    LaunchedEffect(editMode) {
        if (!editMode) {
            snapPreview = null
            onDraggingChanged(false)
        }
    }

    val cols = gridScale.cols
    val rows = gridScale.rows
    val outerPadH = when {
        cols >= 32 -> 2.dp
        cols >= 16 -> 4.dp
        cols >= 12 -> 6.dp
        else -> 10.dp
    }
    val outerPadEnd = when {
        cols >= 32 -> 4.dp
        cols >= 16 -> 6.dp
        cols >= 12 -> 10.dp
        else -> 16.dp
    }
    val outerPadV = when {
        cols >= 32 -> 2.dp
        cols >= 16 -> 4.dp
        cols >= 12 -> 6.dp
        else -> 10.dp
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.displayCutout)
            .padding(start = outerPadH, end = outerPadEnd, top = outerPadV, bottom = outerPadV)
    ) {
        // Background long-press target strictly behind placed widgets so widget holds open Component Menu
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(onLongPress = { onLongPressCanvas() })
                }
        )

        val gap = when {
            cols >= 32 -> 0.dp
            cols >= 24 -> 1.5.dp
            cols >= 16 -> 2.5.dp
            cols >= 12 -> 4.dp
            else -> 7.dp
        }

        val availW = maxWidth
        val availH = maxHeight
        val cellW = (availW - gap * (cols - 1)) / cols
        val cellH = (availH - gap * (rows - 1)) / rows
        val availWPx = with(density) { availW.toPx() }
        val availHPx = with(density) { availH.toPx() }
        val cellWPx = with(density) { cellW.toPx() }
        val cellHPx = with(density) { cellH.toPx() }
        val gapPx = with(density) { gap.toPx() }

        // Visual grid lines visible throughout Edit Mode (both tile-snap and free modes)
        if (editMode) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (cols >= 32) {
                    // Crisp Torque-style graph-paper micro-grid with major guide lines
                    val majorStepC = (cols / 8).coerceAtLeast(4)
                    val majorStepR = (rows / 4).coerceAtLeast(4)
                    val minorColor = TorqueEvoColors.ElectricBlue.copy(alpha = 0.13f)
                    val majorColor = TorqueEvoColors.ElectricBlue.copy(alpha = 0.30f)
                    val minorStroke = 0.55.dp.toPx()
                    val majorStroke = 1.dp.toPx()
                    for (c in 0..cols) {
                        val x = (c * cellWPx).coerceAtMost(size.width)
                        val isMajor = c % majorStepC == 0
                        drawLine(
                            color = if (isMajor) majorColor else minorColor,
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = if (isMajor) majorStroke else minorStroke
                        )
                    }
                    for (r in 0..rows) {
                        val y = (r * cellHPx).coerceAtMost(size.height)
                        val isMajor = r % majorStepR == 0
                        drawLine(
                            color = if (isMajor) majorColor else minorColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = if (isMajor) majorStroke else minorStroke
                        )
                    }
                } else {
                    val dashLen = if (cols >= 16) 5f else 8f
                    val dash = PathEffect.dashPathEffect(floatArrayOf(dashLen, dashLen))
                    val gridCorner = if (cols >= 16) 4.dp.toPx() else 8.dp.toPx()
                    val gridStroke = if (cols >= 16) 0.75.dp.toPx() else 1.dp.toPx()
                    val gridAlpha = if (cols >= 24) 0.14f else 0.19f
                    for (r in 0 until rows) {
                        for (c in 0 until cols) {
                            val x = c * (cellWPx + gapPx)
                            val y = r * (cellHPx + gapPx)
                            drawRoundRect(
                                color = TorqueEvoColors.ElectricBlue.copy(alpha = gridAlpha),
                                topLeft = Offset(x, y),
                                size = Size(cellWPx, cellHPx),
                                cornerRadius = CornerRadius(gridCorner),
                                style = Stroke(width = gridStroke, pathEffect = dash)
                            )
                        }
                    }
                }
                snapPreview?.let { sp ->
                    val targetX = sp.col * (cellWPx + gapPx)
                    val targetY = sp.row * (cellHPx + gapPx)
                    val targetW = cellWPx * sp.spanCols + gapPx * (sp.spanCols - 1)
                    val targetH = cellHPx * sp.spanRows + gapPx * (sp.spanRows - 1)
                    drawRoundRect(
                        color = TorqueEvoColors.ElectricBlue.copy(alpha = 0.18f),
                        topLeft = Offset(targetX, targetY),
                        size = Size(targetW, targetH),
                        cornerRadius = CornerRadius(10.dp.toPx())
                    )
                    drawRoundRect(
                        color = TorqueEvoColors.ElectricBlue,
                        topLeft = Offset(targetX, targetY),
                        size = Size(targetW, targetH),
                        cornerRadius = CornerRadius(10.dp.toPx()),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
        }

        if (widgets.isEmpty()) {
            Column(
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "Blank HUD Dashboard · Page ${pageIndex + 1}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0x73FFFFFF)
                )
                Text(
                    "Hold empty canvas for menu, or hold any component to edit / resize / move / remove",
                    fontSize = 12.sp,
                    color = Color(0x40FFFFFF),
                    textAlign = TextAlign.Center
                )
            }
        }

        val orderedWidgets = remember(widgets) { widgets.sortedBy { it.sortOrder } }
        val placementMap = remember(orderedWidgets, cols, rows, gridSnap) {
            if (gridSnap) resolveGridPlacements(orderedWidgets, cols, rows).associateBy { it.widget.id } else emptyMap()
        }

        orderedWidgets.forEach { w ->
            key(w.id) {
                val slot = placementMap[w.id]
                val baseSw = (slot?.spanCols ?: w.spanCols).coerceIn(1, cols)
                val baseSh = (slot?.spanRows ?: w.spanRows).coerceIn(1, rows)

                var resizePreview by remember(w.id, cols, rows, w.gridCol, w.gridRow, w.spanCols, w.spanRows) {
                    mutableStateOf<GridBounds?>(null)
                }
                val isResizingThis = resizePreview != null
                val sw = resizePreview?.spanCols ?: baseSw
                val sh = resizePreview?.spanRows ?: baseSh

                val boxW = cellW * sw + gap * (sw - 1)
                val boxH = cellH * sh + gap * (sh - 1)
                val boxWPx = with(density) { boxW.toPx() }
                val boxHPx = with(density) { boxH.toPx() }
                val maxXPx = (availWPx - boxWPx).coerceAtLeast(0f)
                val maxYPx = (availHPx - boxHPx).coerceAtLeast(0f)
                val stepX = (cellWPx + gapPx).coerceAtLeast(1f)
                val stepY = (cellHPx + gapPx).coerceAtLeast(1f)

                val baseXPx = when {
                    resizePreview != null -> (stepX * resizePreview!!.col).coerceIn(0f, maxXPx)
                    gridSnap && slot != null -> (stepX * slot.col).coerceIn(0f, maxXPx)
                    else -> (w.freeformXFraction * availWPx).coerceIn(0f, maxXPx)
                }
                val baseYPx = when {
                    resizePreview != null -> (stepY * resizePreview!!.row).coerceIn(0f, maxYPx)
                    gridSnap && slot != null -> (stepY * slot.row).coerceIn(0f, maxYPx)
                    else -> (w.freeformYFraction * availHPx).coerceIn(0f, maxYPx)
                }

                val currentStartCol = (slot?.col ?: (baseXPx / stepX).roundToInt()).coerceIn(0, (cols - baseSw).coerceAtLeast(0))
                val currentStartRow = (slot?.row ?: (baseYPx / stepY).roundToInt()).coerceIn(0, (rows - baseSh).coerceAtLeast(0))

                var dragDelta by remember(w.id) { mutableStateOf(Offset.Zero) }
                var isDraggingThis by remember(w.id) { mutableStateOf(false) }
                var droppedOverride by remember(
                    w.id,
                    gridSnap,
                    cols,
                    rows,
                    w.gridCol,
                    w.gridRow,
                    w.spanCols,
                    w.spanRows,
                    w.freeformXFraction,
                    w.freeformYFraction,
                    availWPx,
                    availHPx
                ) { mutableStateOf<Offset?>(null) }

                val latestWidget by rememberUpdatedState(w)
                val latestBaseX by rememberUpdatedState(droppedOverride?.x ?: baseXPx)
                val latestBaseY by rememberUpdatedState(droppedOverride?.y ?: baseYPx)
                val latestStartCol by rememberUpdatedState(currentStartCol)
                val latestStartRow by rememberUpdatedState(currentStartRow)
                val latestBaseSw by rememberUpdatedState(baseSw)
                val latestBaseSh by rememberUpdatedState(baseSh)
                val latestOnSelect by rememberUpdatedState(onSelectWidget)
                val latestOnDragging by rememberUpdatedState(onDraggingChanged)
                val latestOnCommitGrid by rememberUpdatedState(onCommitGridPos)
                val latestOnCommitBounds by rememberUpdatedState(onCommitGridBounds)
                val latestOnUpdateFreeform by rememberUpdatedState(onUpdateFreeformPos)

                val anchorX = if (isResizingThis) baseXPx else (droppedOverride?.x ?: baseXPx)
                val anchorY = if (isResizingThis) baseYPx else (droppedOverride?.y ?: baseYPx)
                val renderX = (anchorX + dragDelta.x).coerceIn(0f, maxXPx)
                val renderY = (anchorY + dragDelta.y).coerceIn(0f, maxYPx)
                val isSelected = w.id == selectedWidgetId
                val widgetZIndex = when {
                    isDraggingThis || isResizingThis -> 30f
                    isSelected -> 20f
                    else -> (w.sortOrder.coerceAtLeast(0) * 0.001f)
                }

                Box(
                    modifier = Modifier
                        .zIndex(widgetZIndex)
                        .offset { IntOffset(renderX.roundToInt(), renderY.roundToInt()) }
                        .size(width = boxW, height = boxH)
                ) {
                    HudWidgetSlotWrapper(
                        widgetId = w.id,
                        editMode = editMode,
                        isSelected = isSelected,
                        isDragging = isDraggingThis || isResizingThis,
                        onHold = { onHoldWidget(latestWidget) },
                        dragOverlayModifier = if (editMode) {
                            Modifier
                                .pointerInput(w.id) {
                                    detectTapGestures(onTap = { latestOnSelect(latestWidget) })
                                }
                                .pointerInput(w.id, gridSnap, cols, rows, sw, sh, maxXPx, maxYPx, cellWPx, cellHPx, gapPx) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            latestOnSelect(latestWidget)
                                            isDraggingThis = true
                                            latestOnDragging(true)
                                            if (gridSnap) {
                                                val initCol = (latestBaseX / stepX).roundToInt().coerceIn(0, (cols - sw).coerceAtLeast(0))
                                                val initRow = (latestBaseY / stepY).roundToInt().coerceIn(0, (rows - sh).coerceAtLeast(0))
                                                snapPreview = SnapDragPreview(w.id, initCol, initRow, sw, sh)
                                            }
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            val candidateX = (latestBaseX + dragDelta.x + dragAmount.x).coerceIn(0f, maxXPx)
                                            val candidateY = (latestBaseY + dragDelta.y + dragAmount.y).coerceIn(0f, maxYPx)
                                            dragDelta = Offset(candidateX - latestBaseX, candidateY - latestBaseY)
                                            if (gridSnap) {
                                                val targetCol = (candidateX / stepX).roundToInt().coerceIn(0, (cols - sw).coerceAtLeast(0))
                                                val targetRow = (candidateY / stepY).roundToInt().coerceIn(0, (rows - sh).coerceAtLeast(0))
                                                snapPreview = SnapDragPreview(w.id, targetCol, targetRow, sw, sh)
                                            }
                                        },
                                        onDragEnd = {
                                            val finalX = (latestBaseX + dragDelta.x).coerceIn(0f, maxXPx)
                                            val finalY = (latestBaseY + dragDelta.y).coerceIn(0f, maxYPx)
                                            if (gridSnap) {
                                                val targetCol = (finalX / stepX).roundToInt().coerceIn(0, (cols - sw).coerceAtLeast(0))
                                                val targetRow = (finalY / stepY).roundToInt().coerceIn(0, (rows - sh).coerceAtLeast(0))
                                                val snappedX = (stepX * targetCol).coerceIn(0f, maxXPx)
                                                val snappedY = (stepY * targetRow).coerceIn(0f, maxYPx)
                                                droppedOverride = Offset(snappedX, snappedY)
                                                latestOnCommitGrid(latestWidget, targetCol, targetRow)
                                            } else if (availWPx > 1f && availHPx > 1f) {
                                                droppedOverride = Offset(finalX, finalY)
                                                latestOnUpdateFreeform(
                                                    latestWidget,
                                                    finalX / availWPx,
                                                    finalY / availHPx,
                                                    maxXPx / availWPx,
                                                    maxYPx / availHPx
                                                )
                                            }
                                            dragDelta = Offset.Zero
                                            isDraggingThis = false
                                            snapPreview = null
                                            latestOnDragging(false)
                                        },
                                        onDragCancel = {
                                            dragDelta = Offset.Zero
                                            isDraggingThis = false
                                            snapPreview = null
                                            latestOnDragging(false)
                                        }
                                    )
                                }
                        } else Modifier
                    ) {
                        RenderWidgetContent(
                            widget = w,
                            viewModel = viewModel,
                            mapProvider = mapProvider,
                            fuelPaused = fuelPaused,
                            isRecording = isRecording,
                            isRecordingPaused = isRecordingPaused,
                            onToggleRecord = onToggleRecord,
                            onTogglePauseResume = onTogglePauseResume,
                            onToggleFuelPause = onToggleFuelPause,
                            onScanDtc = onScanDtc,
                            onReset0100 = onReset0100,
                            onEnableGps = onEnableGps
                        )
                    }
                }

                // Direct 4-side edge resize arrows rendered OUTSIDE the selected widget so small tiles stay 100% movable
                if (editMode && isSelected && !isDraggingThis) {
                    val onEdgePreview: (WidgetResizeEdge, Float) -> Unit = { edge, cumulativePx ->
                        val step = if (edge == WidgetResizeEdge.LEFT || edge == WidgetResizeEdge.RIGHT) stepX else stepY
                        val deltaCells = (cumulativePx / step).roundToInt()
                        val next = computeResizedGridBounds(
                            startCol = latestStartCol,
                            startRow = latestStartRow,
                            startSpanCols = latestBaseSw,
                            startSpanRows = latestBaseSh,
                            edge = edge,
                            deltaCells = deltaCells,
                            totalCols = cols,
                            totalRows = rows,
                            minSpanCols = gridScale.minWidgetCols,
                            minSpanRows = gridScale.minWidgetRows
                        )
                        resizePreview = next
                        snapPreview = SnapDragPreview(w.id, next.col, next.row, next.spanCols, next.spanRows)
                    }
                    val onEdgeFinish: (Boolean) -> Unit = { commit ->
                        val finalBounds = resizePreview
                        if (commit && finalBounds != null) {
                            droppedOverride = Offset(stepX * finalBounds.col, stepY * finalBounds.row)
                            latestOnCommitBounds(
                                latestWidget,
                                finalBounds.col,
                                finalBounds.row,
                                finalBounds.spanCols,
                                finalBounds.spanRows
                            )
                        }
                        resizePreview = null
                        snapPreview = null
                        latestOnDragging(false)
                    }
                    val handleGapPx = with(density) { 4.dp.toPx() }
                    val horizHandleWPx = with(density) { 22.dp.toPx() }
                    val horizHandleHPx = with(density) { 28.dp.toPx() }
                    val vertHandleWPx = with(density) { 28.dp.toPx() }
                    val vertHandleHPx = with(density) { 22.dp.toPx() }

                    val leftX = (renderX - horizHandleWPx - handleGapPx).coerceAtLeast(0f)
                    val rightX = (renderX + boxWPx + handleGapPx).coerceAtMost((availWPx - horizHandleWPx).coerceAtLeast(0f))
                    val centerY = (renderY + (boxHPx - horizHandleHPx) * 0.5f).coerceIn(0f, (availHPx - horizHandleHPx).coerceAtLeast(0f))

                    val centerX = (renderX + (boxWPx - vertHandleWPx) * 0.5f).coerceIn(0f, (availWPx - vertHandleWPx).coerceAtLeast(0f))
                    val topY = (renderY - vertHandleHPx - handleGapPx).coerceAtLeast(0f)
                    val bottomY = (renderY + boxHPx + handleGapPx).coerceAtMost((availHPx - vertHandleHPx).coerceAtLeast(0f))

                    WidgetEdgeResizeHandle(
                        edge = WidgetResizeEdge.LEFT,
                        glyph = "◄",
                        modifier = Modifier
                            .zIndex(35f)
                            .offset { IntOffset(leftX.roundToInt(), centerY.roundToInt()) },
                        onStart = { latestOnDragging(true) },
                        onDeltaPx = { px -> onEdgePreview(WidgetResizeEdge.LEFT, px) },
                        onFinish = onEdgeFinish
                    )
                    WidgetEdgeResizeHandle(
                        edge = WidgetResizeEdge.RIGHT,
                        glyph = "►",
                        modifier = Modifier
                            .zIndex(35f)
                            .offset { IntOffset(rightX.roundToInt(), centerY.roundToInt()) },
                        onStart = { latestOnDragging(true) },
                        onDeltaPx = { px -> onEdgePreview(WidgetResizeEdge.RIGHT, px) },
                        onFinish = onEdgeFinish
                    )
                    WidgetEdgeResizeHandle(
                        edge = WidgetResizeEdge.TOP,
                        glyph = "▲",
                        modifier = Modifier
                            .zIndex(35f)
                            .offset { IntOffset(centerX.roundToInt(), topY.roundToInt()) },
                        onStart = { latestOnDragging(true) },
                        onDeltaPx = { px -> onEdgePreview(WidgetResizeEdge.TOP, px) },
                        onFinish = onEdgeFinish
                    )
                    WidgetEdgeResizeHandle(
                        edge = WidgetResizeEdge.BOTTOM,
                        glyph = "▼",
                        modifier = Modifier
                            .zIndex(35f)
                            .offset { IntOffset(centerX.roundToInt(), bottomY.roundToInt()) },
                        onStart = { latestOnDragging(true) },
                        onDeltaPx = { px -> onEdgePreview(WidgetResizeEdge.BOTTOM, px) },
                        onFinish = onEdgeFinish
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetEdgeResizeHandle(
    edge: WidgetResizeEdge,
    glyph: String,
    modifier: Modifier = Modifier,
    onStart: () -> Unit,
    onDeltaPx: (Float) -> Unit,
    onFinish: (Boolean) -> Unit
) {
    val latestOnStart by rememberUpdatedState(onStart)
    val latestOnDelta by rememberUpdatedState(onDeltaPx)
    val latestOnFinish by rememberUpdatedState(onFinish)
    val horizontal = edge == WidgetResizeEdge.LEFT || edge == WidgetResizeEdge.RIGHT

    Box(
        modifier = modifier
            .size(width = if (horizontal) 22.dp else 28.dp, height = if (horizontal) 28.dp else 22.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(Color(0xE6051526))
            .border(1.2.dp, TorqueEvoColors.ElectricBlue, RoundedCornerShape(7.dp))
            .pointerInput(edge) {
                var accum = 0f
                detectDragGestures(
                    onDragStart = {
                        accum = 0f
                        latestOnStart()
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        accum += if (horizontal) dragAmount.x else dragAmount.y
                        latestOnDelta(accum)
                    },
                    onDragEnd = {
                        latestOnFinish(true)
                    },
                    onDragCancel = {
                        latestOnFinish(false)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = glyph,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TorqueEvoColors.ElectricBlue
        )
    }
}

@Composable
private fun HudWidgetSlotWrapper(
    widgetId: Long,
    editMode: Boolean,
    isSelected: Boolean,
    isDragging: Boolean,
    dragOverlayModifier: Modifier,
    onHold: () -> Unit,
    content: @Composable () -> Unit
) {
    val borderColor = when {
        isDragging -> TorqueEvoColors.ElectricBlue
        isSelected -> TorqueEvoColors.ElectricBlue
        else -> TorqueEvoColors.ElectricBlue.copy(alpha = 0.35f)
    }
    val holdModifier = rememberStationaryHoldModifier(widgetId, enabled = !editMode, onHold = onHold)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (editMode) {
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected || isDragging) Color(0x2200A8FF) else Color(0x0800A8FF))
                        .border(if (isSelected || isDragging) 2.dp else 1.dp, borderColor, RoundedCornerShape(12.dp))
                } else holdModifier
            )
    ) {
        content()
        if (editMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(dragOverlayModifier)
            )
        }
    }
}

@Composable
private fun RenderWidgetContent(
    widget: HudWidgetEntity,
    viewModel: HudViewModel,
    mapProvider: com.apexobd.app.data.prefs.MapProvider,
    fuelPaused: Boolean,
    isRecording: Boolean,
    isRecordingPaused: Boolean = false,
    onToggleRecord: () -> Unit,
    onTogglePauseResume: (() -> Unit)? = null,
    onToggleFuelPause: () -> Unit,
    onScanDtc: () -> Unit,
    onReset0100: () -> Unit,
    onEnableGps: (() -> Unit)? = null
) {
    val type = runCatching { WidgetDisplayType.valueOf(widget.displayType) }.getOrDefault(WidgetDisplayType.DIGITAL)

    when (widget.sensorKey) {
        "minimap" -> {
            val activeSettings by viewModel.settings.collectAsStateWithLifecycle()
            val gps by viewModel.locationTracker.gps.collectAsStateWithLifecycle()
            val tripState by viewModel.tripRunMetrics.collectAsStateWithLifecycle()
            val isGpsEnabled by viewModel.locationTracker.isGpsEnabled.collectAsStateWithLifecycle()
            val connState by viewModel.connectionState.collectAsStateWithLifecycle()
            val obdConnected = connState is ConnectionState.Connected
            val recLabel = if (isRecording) {
                val clock = TripRunCalculator.formatDurationClock(tripState.elapsedSec)
                val (dVal, dUnit) = viewModel.convertForDisplay(
                    tripState.distanceKm,
                    SensorQuantity.DISTANCE_KM,
                    "km"
                )
                val distTxt = dVal?.let { "%.1f %s".format(it, dUnit) } ?: "0.0 $dUnit"
                val legSuffix = if (tripState.segmentCount > 1) " · Leg ${tripState.currentSegmentIndex}" else ""
                val badge = when {
                    isRecordingPaused && !obdConnected -> "PAUSED (NO OBD)"
                    isRecordingPaused -> "PAUSED"
                    else -> "REC"
                }
                "$badge$legSuffix · $clock · $distTxt"
            } else null
            MiniMapWidget(
                gps = gps,
                mapProvider = mapProvider,
                activePmtilesPath = activeSettings.activePmtilesPath,
                mapStylePreset = activeSettings.mapStylePreset,
                mapCameraMode = activeSettings.mapCameraMode,
                mapCursorStyle = activeSettings.mapCursorStyle,
                highContrastRoads = activeSettings.highContrastMapRoads,
                isRecording = isRecording,
                isPaused = isRecordingPaused,
                canRecord = obdConnected,
                recordingStatusLabel = recLabel,
                onToggleRecord = onToggleRecord,
                onTogglePauseResume = onTogglePauseResume,
                isGpsEnabled = isGpsEnabled,
                onEnableGps = onEnableGps
            )
        }
        "fuel_ctrl" -> {
            val activeSettings by viewModel.settings.collectAsStateWithLifecycle()
            val activeVehicle by viewModel.activeVehicle.collectAsStateWithLifecycle()
            val unitPrefs = remember(activeSettings) { activeSettings.toUnitPreferences() }
            val fuelType = remember(activeVehicle?.fuelType) {
                activeVehicle?.let { runCatching { FuelType.valueOf(it.fuelType) }.getOrNull() } ?: FuelType.GASOLINE
            }
            val (_, kplSym) = remember(unitPrefs, fuelType) {
                com.apexobd.core.model.UnitConverter.convert(0.0, SensorQuantity.FUEL_ECONOMY_KPL, unitPrefs, fuelType)
            }
            val kplState = viewModel.hudLiveValues.valueStateFor("kpl_road_avg")
            val kplProvider: () -> Double? = remember(kplState, unitPrefs, fuelType) {
                { viewModel.convertValueOnly(kplState.value, SensorQuantity.FUEL_ECONOMY_KPL, unitPrefs, fuelType) }
            }
            FuelControlWidget(
                kplProvider = kplProvider,
                kplUnit = kplSym,
                paused = fuelPaused,
                onTogglePause = onToggleFuelPause
            )
        }
        "dtc_checker" -> {
            val diagReport by viewModel.diagnosticReport.collectAsStateWithLifecycle()
            DtcCheckerWidget(report = diagReport, onScan = onScanDtc)
        }
        "timer_0100" -> {
            val timer0100 by viewModel.timer0100.collectAsStateWithLifecycle()
            PerfTimerWidget(timer = timer0100, onReset = onReset0100)
        }
        "data_logger" -> {
            val sessions by viewModel.tripSessions.collectAsStateWithLifecycle()
            val tripState by viewModel.tripRunMetrics.collectAsStateWithLifecycle()
            val activeSegments by viewModel.activeRunSegments.collectAsStateWithLifecycle()
            val connState by viewModel.connectionState.collectAsStateWithLifecycle()
            val activeSamples = activeSegments.sumOf { it.sampleCount }
            DataLoggerWidget(
                isRecording = isRecording,
                isPaused = isRecordingPaused,
                canRecord = connState is ConnectionState.Connected,
                segmentCount = tripState.currentSegmentIndex,
                latestSampleCount = if (isRecording) activeSamples else (sessions.firstOrNull()?.sampleCount ?: 0),
                onToggleRecord = onToggleRecord,
                onTogglePauseResume = onTogglePauseResume
            )
        }
        "quick_refuel" -> {
            val refuels by viewModel.refuelLogs.collectAsStateWithLifecycle()
            val feedback by viewModel.quickRefuelFeedback.collectAsStateWithLifecycle()
            QuickRefuelWidget(
                draftCount = refuels.count { it.isDraft },
                feedbackText = feedback,
                onQuickRefuel = { viewModel.quickCaptureRefuelDraft() }
            )
        }
        else -> {
            val activeSettings by viewModel.settings.collectAsStateWithLifecycle()
            val activeVehicle by viewModel.activeVehicle.collectAsStateWithLifecycle()
            val supportedPids by viewModel.supportedPids.collectAsStateWithLifecycle()
            val customPids by viewModel.customPids.collectAsStateWithLifecycle()

            val meta = remember(widget.sensorKey, supportedPids, customPids) {
                viewModel.catalogItemFor(widget.sensorKey)
            }
            val unitPrefs = remember(activeSettings) { activeSettings.toUnitPreferences() }
            val fuelType = remember(activeVehicle?.fuelType) {
                activeVehicle?.let { runCatching { FuelType.valueOf(it.fuelType) }.getOrNull() } ?: FuelType.GASOLINE
            }
            val dispUnit = remember(meta.quantity, meta.unit, unitPrefs, fuelType) {
                if (meta.quantity == SensorQuantity.RAW) meta.unit
                else com.apexobd.core.model.UnitConverter.convert(0.0, meta.quantity, unitPrefs, fuelType).second
            }
            val (cMin, cMax) = remember(meta.minValue, meta.maxValue, meta.quantity, unitPrefs, fuelType) {
                viewModel.convertBounds(meta.minValue, meta.maxValue, meta.quantity)
            }
            val warnConv = remember(widget.warnThreshold, meta.quantity, unitPrefs, fuelType) {
                widget.warnThreshold?.let { viewModel.convertValueOnly(it, meta.quantity, unitPrefs, fuelType) }
            }
            val critConv = remember(widget.critThreshold, meta.quantity, unitPrefs, fuelType) {
                widget.critThreshold?.let { viewModel.convertValueOnly(it, meta.quantity, unitPrefs, fuelType) }
            }
            val rawState = viewModel.hudLiveValues.valueStateFor(widget.sensorKey)
            val valueProvider: () -> Double? = remember(rawState, meta.quantity, unitPrefs, fuelType) {
                { viewModel.convertValueOnly(rawState.value, meta.quantity, unitPrefs, fuelType) }
            }
            val redlineRpm = activeVehicle?.redlineRpm ?: 7000

            when (type) {
                WidgetDisplayType.RPM_TACH_GT -> RpmTachGtWidget(
                    valueProvider = valueProvider,
                    redlineRpm = redlineRpm,
                    shiftRpm = widget.critThreshold
                )
                WidgetDisplayType.RPM_TACH_F1_LEDS -> RpmTachF1LedsWidget(
                    valueProvider = valueProvider,
                    redlineRpm = redlineRpm,
                    shiftRpm = widget.critThreshold
                )
                WidgetDisplayType.RPM_TACH_CHRONO -> RpmTachChronoWidget(
                    valueProvider = valueProvider,
                    redlineRpm = redlineRpm,
                    shiftRpm = widget.critThreshold
                )
                WidgetDisplayType.RPM_TACH_HALO -> RpmTachHaloWidget(
                    valueProvider = valueProvider,
                    redlineRpm = redlineRpm,
                    shiftRpm = widget.critThreshold
                )
                else -> {
                    val overlayRadius = when (type) {
                        WidgetDisplayType.ANALOG_DIAL, WidgetDisplayType.SEMI_DIGITAL -> 12.dp
                        WidgetDisplayType.BAR, WidgetDisplayType.SEGMENTED_BAR -> 8.dp
                        else -> 10.dp
                    }
                    MetricAlertFrameOverlay(
                        valueProvider = valueProvider,
                        warnThreshold = warnConv,
                        critThreshold = critConv,
                        alertBelow = widget.alertBelow,
                        cornerRadiusDp = overlayRadius
                    ) {
                        when (type) {
                            WidgetDisplayType.ANALOG_DIAL -> AnalogDialWidget(
                                meta.shortLabel, valueProvider, dispUnit, cMin, cMax, warnConv, critConv,
                                sensorKey = widget.sensorKey, alertBelow = widget.alertBelow
                            )
                            WidgetDisplayType.SEMI_DIGITAL -> SemiDigitalArcWidget(
                                meta.shortLabel, valueProvider, dispUnit, cMin, cMax, warnConv, critConv,
                                sensorKey = widget.sensorKey, alertBelow = widget.alertBelow
                            )
                            WidgetDisplayType.BAR -> BarGaugeWidget(
                                meta.shortLabel, valueProvider, dispUnit, cMin, cMax, warnConv, critConv,
                                sensorKey = widget.sensorKey, alertBelow = widget.alertBelow
                            )
                            WidgetDisplayType.SEGMENTED_BAR -> SegmentedBarGaugeWidget(
                                meta.shortLabel, valueProvider, dispUnit, cMin, cMax, warnConv, critConv,
                                sensorKey = widget.sensorKey, alertBelow = widget.alertBelow
                            )
                            WidgetDisplayType.CHART -> {
                                val histState = viewModel.hudLiveValues.historyStateFor(widget.sensorKey)
                                val convertedHist = remember(histState, meta.quantity, unitPrefs, fuelType) {
                                    androidx.compose.runtime.derivedStateOf {
                                        val list = histState.value
                                        if (meta.quantity == SensorQuantity.RAW) list
                                        else list.map { viewModel.convertValueOnly(it, meta.quantity, unitPrefs, fuelType) ?: it }
                                    }
                                }
                                val historyProvider: () -> List<Double> = remember(convertedHist) { { convertedHist.value } }
                                SparklineChartWidget(
                                    meta.shortLabel, valueProvider, dispUnit, cMin, cMax, historyProvider,
                                    sensorKey = widget.sensorKey,
                                    warnThreshold = warnConv,
                                    critThreshold = critConv,
                                    alertBelow = widget.alertBelow
                                )
                            }
                            else -> DigitalReadoutWidget(
                                meta.shortLabel, valueProvider, dispUnit, cMin, cMax, warnConv, critConv,
                                sensorKey = widget.sensorKey, alertBelow = widget.alertBelow
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditActionPill(
    label: String,
    tint: Color,
    bg: Color = Color(0xFF151922),
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(bg)
            .border(1.dp, if (bg == TorqueEvoColors.ElectricBlue) TorqueEvoColors.ElectricBlue else Color(0x3DFFFFFF), RoundedCornerShape(7.dp))
            .clickable { onClick() }
            .padding(horizontal = 9.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = tint, maxLines = 1)
    }
}

@Composable
private fun ContextMenuButton(
    label: String,
    color: Color = TorqueEvoColors.TextPrimary,
    onClick: () -> Unit
) {
    Text(
        text = label,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = color,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 9.dp)
    )
}

private val RPM_DISPLAY_STYLE_OPTIONS = listOf(
    WidgetDisplayType.RPM_TACH_GT to "GT Tach",
    WidgetDisplayType.RPM_TACH_F1_LEDS to "F1 LEDs",
    WidgetDisplayType.RPM_TACH_CHRONO to "Track Chrono",
    WidgetDisplayType.RPM_TACH_HALO to "OLED Halo"
)

private val RPM_DEDICATED_TYPES = setOf(
    WidgetDisplayType.RPM_TACH_GT,
    WidgetDisplayType.RPM_TACH_F1_LEDS,
    WidgetDisplayType.RPM_TACH_CHRONO,
    WidgetDisplayType.RPM_TACH_HALO
)

private val DISPLAY_STYLE_OPTIONS = listOf(
    WidgetDisplayType.ANALOG_DIAL to "Radial",
    WidgetDisplayType.SEMI_DIGITAL to "Semi-Arc",
    WidgetDisplayType.DIGITAL to "Digital",
    WidgetDisplayType.BAR to "Line Bar",
    WidgetDisplayType.SEGMENTED_BAR to "Boxed Bar",
    WidgetDisplayType.CHART to "Chart"
)

@Composable
private fun VisualStyleChipsRow(
    sensorKey: String,
    selectedType: WidgetDisplayType,
    onSelect: (WidgetDisplayType) -> Unit
) {
    val options = remember(sensorKey) {
        if (isRpmSensorKey(sensorKey)) RPM_DISPLAY_STYLE_OPTIONS + DISPLAY_STYLE_OPTIONS
        else DISPLAY_STYLE_OPTIONS
    }
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        options.forEach { (dt, lbl) ->
            ApexFilterChip(
                selected = selectedType == dt,
                onClick = { onSelect(dt) },
                label = lbl,
                compact = true
            )
        }
    }
}

@Composable
private fun DynamicTileSizeSelector(
    cols: Int,
    rows: Int,
    maxCols: Int,
    maxRows: Int,
    minCols: Int = 1,
    minRows: Int = 1,
    onSizeChange: (Int, Int) -> Unit
) {
    val safeMinCols = minCols.coerceIn(1, maxCols)
    val safeMinRows = minRows.coerceIn(1, maxRows)
    val safeCols = cols.coerceIn(safeMinCols, maxCols)
    val safeRows = rows.coerceIn(safeMinRows, maxRows)
    val latestOnChange by rememberUpdatedState(onSizeChange)
    var matrixSize by remember { mutableStateOf(IntSize.Zero) }

    fun updateFromPoint(offset: Offset) {
        if (matrixSize.width <= 0 || matrixSize.height <= 0) return
        val nextC = (((offset.x / matrixSize.width) * maxCols).toInt() + 1).coerceIn(safeMinCols, maxCols)
        val nextR = (((offset.y / matrixSize.height) * maxRows).toInt() + 1).coerceIn(safeMinRows, maxRows)
        latestOnChange(nextC, nextR)
    }

    val halfCols = (maxCols / 2).coerceAtLeast(safeMinCols)
    val wideRows = (maxRows / 2).coerceAtLeast(safeMinRows)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(TorqueEvoColors.PureBlack)
            .border(1.dp, TorqueEvoColors.SubtleBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TileAxisStepper(
                    label = "W",
                    value = safeCols,
                    min = safeMinCols,
                    max = maxCols,
                    onChange = { next -> latestOnChange(next, safeRows) }
                )
                TileAxisStepper(
                    label = "H",
                    value = safeRows,
                    min = safeMinRows,
                    max = maxRows,
                    onChange = { next -> latestOnChange(safeCols, next) }
                )
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                ApexFilterChip(
                    selected = safeCols == safeMinCols && safeRows == safeMinRows,
                    onClick = { latestOnChange(safeMinCols, safeMinRows) },
                    label = if (safeMinCols == 1 && safeMinRows == 1) "1×1" else "Min ($safeMinCols×$safeMinRows)",
                    compact = true
                )
                ApexFilterChip(
                    selected = safeCols == halfCols && safeRows == maxRows,
                    onClick = { latestOnChange(halfCols, maxRows) },
                    label = "Half ($halfCols×$maxRows)",
                    compact = true
                )
                ApexFilterChip(
                    selected = safeCols == maxCols && safeRows == wideRows,
                    onClick = { latestOnChange(maxCols, wideRows) },
                    label = "Wide ($maxCols×$wideRows)",
                    compact = true
                )
                ApexFilterChip(
                    selected = safeCols == maxCols && safeRows == maxRows,
                    onClick = { latestOnChange(maxCols, maxRows) },
                    label = "Full",
                    compact = true
                )
            }
        }

        // Interactive tap/drag grid matrix up to full maxCols × maxRows
        Canvas(
            modifier = Modifier
                .width(116.dp)
                .height(60.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0A0D13))
                .border(1.dp, TorqueEvoColors.SubtleBorder, RoundedCornerShape(6.dp))
                .onSizeChanged { matrixSize = it }
                .pointerInput(maxCols, maxRows, safeMinCols, safeMinRows) {
                    detectTapGestures { offset -> updateFromPoint(offset) }
                }
                .pointerInput(maxCols, maxRows, safeMinCols, safeMinRows) {
                    detectDragGestures(
                        onDragStart = { offset -> updateFromPoint(offset) },
                        onDrag = { change, _ ->
                            change.consume()
                            updateFromPoint(change.position)
                        }
                    )
                }
                .padding(3.dp)
        ) {
            if (maxCols > 16) {
                val selW = (size.width * (safeCols.toFloat() / maxCols.toFloat())).coerceAtLeast(4f)
                val selH = (size.height * (safeRows.toFloat() / maxRows.toFloat())).coerceAtLeast(4f)
                drawRoundRect(
                    color = TorqueEvoColors.ElectricBlue.copy(alpha = 0.80f),
                    topLeft = Offset.Zero,
                    size = Size(selW, selH),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )
                val guideColor = Color(0x30FFFFFF)
                for (i in 1 until 8) {
                    val x = size.width * (i / 8f)
                    drawLine(guideColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 0.7f)
                }
                for (j in 1 until 4) {
                    val y = size.height * (j / 4f)
                    drawLine(guideColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.7f)
                }
            } else {
                val gapPx = 2.dp.toPx()
                val cw = (size.width - gapPx * (maxCols - 1)) / maxCols
                val ch = (size.height - gapPx * (maxRows - 1)) / maxRows
                val radius = CornerRadius(2.dp.toPx())
                for (r in 0 until maxRows) {
                    for (c in 0 until maxCols) {
                        val active = c < safeCols && r < safeRows
                        drawRoundRect(
                            color = if (active) TorqueEvoColors.ElectricBlue.copy(alpha = 0.85f) else Color(0xFF1A2230),
                            topLeft = Offset(c * (cw + gapPx), r * (ch + gapPx)),
                            size = Size(cw.coerceAtLeast(1f), ch.coerceAtLeast(1f)),
                            cornerRadius = radius
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TileAxisStepper(
    label: String,
    value: Int,
    min: Int = 1,
    max: Int,
    onChange: (Int) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TorqueEvoColors.TextSecondary)
        StepperBadge("−", enabled = value > min) { onChange((value - 1).coerceAtLeast(min)) }
        Text(
            text = "$value",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = TorqueEvoColors.ElectricBlue,
            modifier = Modifier.widthIn(min = 24.dp),
            textAlign = TextAlign.Center
        )
        StepperBadge("+", enabled = value < max) { onChange((value + 1).coerceAtMost(max)) }
    }
}

@Composable
private fun StepperBadge(symbol: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .alpha(if (enabled) 1f else 0.35f)
            .clip(RoundedCornerShape(6.dp))
            .background(TorqueEvoColors.CardSurface)
            .border(1.dp, TorqueEvoColors.SubtleBorder, RoundedCornerShape(6.dp))
            .then(if (enabled) Modifier.clickable { onClick() } else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(symbol, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TorqueEvoColors.TextPrimary)
    }
}

private fun formatThresholdInput(value: Double?): String {
    if (value == null || !value.isFinite()) return ""
    val rounded = value.roundToInt().toDouble()
    return if (kotlin.math.abs(value - rounded) < 0.005) {
        value.roundToInt().toString()
    } else {
        "%.2f".format(value).trimEnd('0').trimEnd('.')
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ComponentEditDialog(
    widget: HudWidgetEntity,
    widgetLabel: String,
    unitLabel: String,
    redlineRpm: Int,
    initialWarnDisplay: Double?,
    initialCritDisplay: Double?,
    gridScale: HudGridScale,
    onSelectDisplayType: (WidgetDisplayType) -> Unit,
    onResize: (Int, Int) -> Unit,
    onUpdateThresholds: (warnDisplay: Double?, critDisplay: Double?, alertBelow: Boolean) -> Unit,
    onEnterMoveMode: () -> Unit,
    onOpenCanvasMenu: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    val currentType = runCatching { WidgetDisplayType.valueOf(widget.displayType) }.getOrDefault(WidgetDisplayType.DIGITAL)
    val canStyle = !isFixedLayoutSpecialWidget(widget.sensorKey)
    val isRpm = isRpmSensorKey(widget.sensorKey)
    val safeCols = widget.spanCols.coerceIn(1, gridScale.cols)
    val safeRows = widget.spanRows.coerceIn(1, gridScale.rows)

    val defaultBelow = remember(widget.sensorKey) { defaultAlertBelowForSensor(widget.sensorKey) }
    val effectiveInitialBelow = if (initialWarnDisplay == null && initialCritDisplay == null) {
        defaultBelow
    } else {
        widget.alertBelow
    }

    var alertBelowState by remember(widget.id, widget.alertBelow, initialWarnDisplay, initialCritDisplay) {
        mutableStateOf(effectiveInitialBelow)
    }
    var warnText by remember(widget.id, initialWarnDisplay) {
        mutableStateOf(formatThresholdInput(initialWarnDisplay))
    }
    var critText by remember(widget.id, initialCritDisplay) {
        mutableStateOf(formatThresholdInput(initialCritDisplay))
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = TorqueEvoColors.ElectricBlue,
        unfocusedBorderColor = TorqueEvoColors.SubtleBorder,
        focusedTextColor = TorqueEvoColors.TextPrimary,
        unfocusedTextColor = TorqueEvoColors.TextPrimary,
        focusedLabelColor = TorqueEvoColors.ElectricBlue,
        unfocusedLabelColor = TorqueEvoColors.TextSecondary,
        cursorColor = TorqueEvoColors.ElectricBlue
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xA6000000))
            .pointerInput(Unit) { detectTapGestures(onTap = { onDismiss() }) }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxWidth()
                .heightIn(max = 390.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0E1116))
                .border(1.dp, TorqueEvoColors.ElectricBlue.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .pointerInput(Unit) { detectTapGestures { /* absorb card taps */ } }
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = widgetLabel,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TorqueEvoColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = "${safeCols}×${safeRows}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TorqueEvoColors.ElectricBlue,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(TorqueEvoColors.DimBlue)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Text(
                    "Done",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TorqueEvoColors.ElectricBlue,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(TorqueEvoColors.CardSurface)
                        .border(1.dp, TorqueEvoColors.SubtleBorder, RoundedCornerShape(8.dp))
                        .clickable { onDismiss() }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            if (canStyle) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Display Type", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TorqueEvoColors.TextSecondary)
                    VisualStyleChipsRow(
                        sensorKey = widget.sensorKey,
                        selectedType = currentType,
                        onSelect = onSelectDisplayType
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Dynamic Tile Size (${gridScale.cols}×${gridScale.rows} Grid)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TorqueEvoColors.TextSecondary
                )
                DynamicTileSizeSelector(
                    cols = safeCols,
                    rows = safeRows,
                    maxCols = gridScale.cols,
                    maxRows = gridScale.rows,
                    minCols = gridScale.minWidgetCols,
                    minRows = gridScale.minWidgetRows,
                    onSizeChange = onResize
                )
            }

            if (canStyle) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(TorqueEvoColors.PureBlack)
                        .border(1.dp, TorqueEvoColors.SubtleBorder, RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    if (isRpm) {
                        val activeShift = initialCritDisplay?.roundToInt()
                        val redlineMinus500 = (redlineRpm - 500).coerceAtLeast(2500)
                        val presets = remember(redlineMinus500) {
                            listOf(4500, 5500, 6000, redlineMinus500).distinct().sorted()
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Shift Light Threshold (Optional)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TorqueEvoColors.TextSecondary
                            )
                            Text(
                                text = if (activeShift != null) "$activeShift RPM · Active" else "Off",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (activeShift != null) TorqueEvoColors.ElectricBlue else TorqueEvoColors.TextSecondary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ApexFilterChip(
                                selected = activeShift == null,
                                onClick = {
                                    critText = ""
                                    onUpdateThresholds(null, null, false)
                                },
                                label = "Off",
                                compact = true
                            )
                            presets.forEach { preset ->
                                val tag = if (preset == redlineMinus500) "$preset (Redline-500)" else "$preset"
                                ApexFilterChip(
                                    selected = activeShift == preset,
                                    onClick = {
                                        critText = preset.toString()
                                        onUpdateThresholds(null, preset.toDouble(), false)
                                    },
                                    label = tag,
                                    compact = true
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = critText,
                                onValueChange = { next ->
                                    if (next.length <= 6 && next.all { it.isDigit() }) critText = next
                                },
                                label = { Text("Custom Shift RPM", fontSize = 10.5.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = fieldColors,
                                modifier = Modifier.weight(1f)
                            )
                            EditActionPill(
                                label = "Apply",
                                tint = Color(0xFF020810),
                                bg = TorqueEvoColors.ElectricBlue
                            ) {
                                val parsed = critText.trim().toDoubleOrNull()?.takeIf { it > 0.0 }
                                onUpdateThresholds(null, parsed, false)
                            }
                        }
                        Text(
                            text = "Shift lamp scales Green (60%) → Yellow (80%) → Red Flash (100%) · Redline $redlineRpm RPM",
                            fontSize = 10.sp,
                            color = TorqueEvoColors.TextSecondary
                        )
                    } else {
                        val hasAlert = initialWarnDisplay != null || initialCritDisplay != null
                        val unitSuffix = if (unitLabel.isNotBlank()) " ($unitLabel)" else ""
                        val summaryText = if (!hasAlert) {
                            "Off"
                        } else {
                            val dir = if (widget.alertBelow) "≤" else "≥"
                            val parts = buildList {
                                initialWarnDisplay?.let { add("W ${formatThresholdInput(it)}") }
                                initialCritDisplay?.let { add("C ${formatThresholdInput(it)}") }
                            }.joinToString(" · ")
                            "$dir $parts${if (unitLabel.isNotBlank()) " $unitLabel" else ""}"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Warning Threshold (Optional)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TorqueEvoColors.TextSecondary
                            )
                            Text(
                                text = summaryText,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (hasAlert) TorqueEvoColors.WarnAmber else TorqueEvoColors.TextSecondary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Trigger:", fontSize = 10.5.sp, color = TorqueEvoColors.TextSecondary)
                            ApexFilterChip(
                                selected = !alertBelowState,
                                onClick = { alertBelowState = false },
                                label = "Above (≥)",
                                compact = true
                            )
                            ApexFilterChip(
                                selected = alertBelowState,
                                onClick = { alertBelowState = true },
                                label = "Below (≤)",
                                compact = true
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = warnText,
                                onValueChange = { next ->
                                    if (next.length <= 8 && next.all { it.isDigit() || it == '.' || it == '-' }) {
                                        warnText = next
                                    }
                                },
                                label = { Text("Warn$unitSuffix", fontSize = 10.5.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                colors = fieldColors,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = critText,
                                onValueChange = { next ->
                                    if (next.length <= 8 && next.all { it.isDigit() || it == '.' || it == '-' }) {
                                        critText = next
                                    }
                                },
                                label = { Text("Critical$unitSuffix", fontSize = 10.5.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                colors = fieldColors,
                                modifier = Modifier.weight(1f)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                EditActionPill(
                                    label = "Apply",
                                    tint = Color(0xFF020810),
                                    bg = TorqueEvoColors.ElectricBlue
                                ) {
                                    val wVal = warnText.trim().toDoubleOrNull()
                                    val cVal = critText.trim().toDoubleOrNull()
                                    onUpdateThresholds(wVal, cVal, alertBelowState)
                                }
                                EditActionPill(
                                    label = "Clear",
                                    tint = TorqueEvoColors.TextSecondary
                                ) {
                                    warnText = ""
                                    critText = ""
                                    onUpdateThresholds(null, null, defaultBelow)
                                }
                            }
                        }
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EditActionPill("Drag & Drop", TorqueEvoColors.SkyBlue) { onEnterMoveMode() }
                EditActionPill("Canvas Menu", TorqueEvoColors.TextSecondary) { onOpenCanvasMenu() }
                EditActionPill("Remove Component", TorqueEvoColors.CriticalRed) { onRemove() }
            }
        }
    }
}

@Composable
private fun FullscreenComponentPickerDialog(
    viewModel: HudViewModel,
    gridScale: HudGridScale,
    mapProvider: com.apexobd.app.data.prefs.MapProvider,
    fuelPaused: Boolean,
    isRecording: Boolean,
    onToggleRecord: () -> Unit,
    onToggleFuelPause: () -> Unit,
    onScanDtc: () -> Unit,
    onReset0100: () -> Unit,
    onAddComponent: (sensorKey: String, displayType: WidgetDisplayType, spanCols: Int, spanRows: Int) -> Unit,
    onDismiss: () -> Unit
) {
    DisposableEffect(Unit) {
        viewModel.setPickerLivePreview(true)
        onDispose { viewModel.setPickerLivePreview(false) }
    }

    val supportedPidsState by viewModel.supportedPids.collectAsStateWithLifecycle()
    val activeVehicleState by viewModel.activeVehicle.collectAsStateWithLifecycle()
    val sensorOptions = remember(supportedPidsState, activeVehicleState?.supportedPidsCsv) {
        viewModel.pickerSensorsAlphabetical()
    }
    val initialItem = remember(sensorOptions) {
        sensorOptions.firstOrNull { it.available }?.item ?: sensorOptions.first().item
    }
    var selectedItem by remember { mutableStateOf(initialItem) }
    var selectedType by remember { mutableStateOf(WidgetDisplayType.DIGITAL) }
    var selectedCols by remember(gridScale) { mutableIntStateOf(gridScale.defaultWidgetCols.coerceIn(gridScale.minWidgetCols, gridScale.cols)) }
    var selectedRows by remember(gridScale) { mutableIntStateOf(gridScale.defaultWidgetRows.coerceIn(gridScale.minWidgetRows, gridScale.rows)) }

    val resolvedPreviewType = when (selectedItem.key) {
        "minimap" -> WidgetDisplayType.MINI_MAP
        "dtc_checker" -> WidgetDisplayType.DTC_CHECKER
        "timer_0100" -> WidgetDisplayType.PERF_TIMER
        "data_logger" -> WidgetDisplayType.DATA_LOGGER
        else -> selectedType
    }

    val previewWidget = remember(selectedItem.key, resolvedPreviewType, selectedCols, selectedRows) {
        HudWidgetEntity(
            id = -1L,
            pageId = -1L,
            sensorKey = selectedItem.key,
            displayType = resolvedPreviewType.name,
            spanCols = selectedCols,
            spanRows = selectedRows,
            sortOrder = 0
        )
    }

    val areaPct = ((selectedCols * selectedRows * 100f) / (gridScale.cols * gridScale.rows).toFloat()).roundToInt()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TorqueEvoColors.PureBlack)
            .pointerInput(Unit) { detectTapGestures { /* block background touch/hold */ } }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(14.dp))
                .background(TorqueEvoColors.ElevatedDark)
                .border(1.dp, TorqueEvoColors.SubtleBorder, RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Add Component", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TorqueEvoColors.TextPrimary)
                    Text(
                        "Grid ${gridScale.cols}×${gridScale.rows}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TorqueEvoColors.ElectricBlue,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(TorqueEvoColors.DimBlue)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    "Close ×",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TorqueEvoColors.TextSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(TorqueEvoColors.CardSurface)
                        .border(1.dp, TorqueEvoColors.SubtleBorder, RoundedCornerShape(8.dp))
                        .clickable { onDismiss() }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            HorizontalDivider(color = TorqueEvoColors.SubtleBorder)

            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // LEFT PANE (~56%): 1) Alphabetical Sensors, 2) Visual Style, 3) Dynamic Tile Size
                Column(
                    modifier = Modifier.weight(0.56f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "1. Sensor (A–Z · Realtime Value)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TorqueEvoColors.TextSecondary
                    )
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 96.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(TorqueEvoColors.PureBlack)
                            .border(1.dp, TorqueEvoColors.SubtleBorder, RoundedCornerShape(10.dp))
                            .padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(sensorOptions, key = { it.item.key }) { opt ->
                            val item = opt.item
                            val isSelected = item.key == selectedItem.key
                            val enabled = opt.available
                            val rawLive = viewModel.hudLiveValues.valueStateFor(item.key).value
                            val (dispVal, dispUnit) = viewModel.convertForDisplay(rawLive, item.quantity, item.unit)

                            val valueStr = when {
                                !enabled -> "Unavailable"
                                item.isSpecialWidget -> "Widget"
                                item.quantity == SensorQuantity.DURATION_SEC ->
                                    TripRunCalculator.formatDurationClock((dispVal ?: 0.0).roundToLong())
                                dispVal != null -> {
                                    val numTxt = formatTelemetryValue(dispVal, item.minValue, item.maxValue, unit = dispUnit, sensorKey = item.key)
                                    if (dispUnit.isNotBlank()) "$numTxt $dispUnit" else numTxt
                                }
                                dispUnit.isNotBlank() -> "— $dispUnit"
                                else -> "Ready"
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .alpha(if (enabled) 1f else 0.36f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) Color(0x2600A8FF) else TorqueEvoColors.CardSurface)
                                    .border(
                                        1.dp,
                                        if (isSelected) TorqueEvoColors.ElectricBlue else TorqueEvoColors.SubtleBorder,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .then(
                                        if (enabled) {
                                            Modifier.clickable {
                                                selectedItem = item
                                                if (item.isSpecialWidget) {
                                                    when (item.key) {
                                                        "minimap" -> {
                                                            selectedCols = 2.coerceIn(1, gridScale.cols)
                                                            selectedRows = 2.coerceIn(1, gridScale.rows)
                                                        }
                                                        "dtc_checker" -> {
                                                            selectedCols = 4.coerceIn(1, gridScale.cols)
                                                            selectedRows = 1
                                                        }
                                                        else -> {
                                                            selectedCols = 2.coerceIn(1, gridScale.cols)
                                                            selectedRows = 1
                                                        }
                                                    }
                                                } else if (isRpmSensorKey(item.key)) {
                                                    if (selectedType !in RPM_DEDICATED_TYPES) {
                                                        selectedType = WidgetDisplayType.RPM_TACH_GT
                                                    }
                                                    if (selectedRows < 2 && gridScale.rows >= 2) {
                                                        selectedCols = 2.coerceIn(1, gridScale.cols)
                                                        selectedRows = 2.coerceIn(1, gridScale.rows)
                                                    }
                                                } else if (selectedType in RPM_DEDICATED_TYPES) {
                                                    selectedType = WidgetDisplayType.DIGITAL
                                                }
                                            }
                                        } else Modifier
                                    )
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = TorqueEvoColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                Text(
                                    text = valueStr,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (enabled) TorqueEvoColors.ElectricBlue else TorqueEvoColors.TextSecondary,
                                    style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (!selectedItem.isSpecialWidget) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("2. Component Visual", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TorqueEvoColors.TextSecondary)
                            VisualStyleChipsRow(
                                sensorKey = selectedItem.key,
                                selectedType = selectedType,
                                onSelect = { selectedType = it }
                            )
                        }
                    } else {
                        Text(
                            "2. Visual Style: Built-in Special Widget Layout",
                            fontSize = 11.sp,
                            color = TorqueEvoColors.TextSecondary
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "3. Dynamic Size (${gridScale.cols}×${gridScale.rows} Grid)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TorqueEvoColors.TextSecondary
                        )
                        DynamicTileSizeSelector(
                            cols = selectedCols,
                            rows = selectedRows,
                            maxCols = gridScale.cols,
                            maxRows = gridScale.rows,
                            minCols = gridScale.minWidgetCols,
                            minRows = gridScale.minWidgetRows,
                            onSizeChange = { c, r ->
                                selectedCols = c
                                selectedRows = r
                            }
                        )
                    }
                }

                // RIGHT PANE (~44%): Live Interactive Scaled Preview + Confirm Add
                Column(
                    modifier = Modifier.weight(0.44f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Live Preview", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TorqueEvoColors.TextSecondary)
                        Text(
                            "${selectedCols}×${selectedRows} · $areaPct% canvas",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TorqueEvoColors.ElectricBlue
                        )
                    }

                    val previewPalette = LocalHudVisualStyle.current
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .hudCanvasBackdrop(previewPalette)
                            .border(1.dp, previewPalette.accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val gridCellRatio = (16f / gridScale.cols.toFloat()) / (9f / gridScale.rows.toFloat())
                        val targetAspect = ((selectedCols.toFloat() / selectedRows.toFloat()) * gridCellRatio).coerceIn(0.32f, 4.5f)
                        val availW = maxWidth
                        val availH = maxHeight
                        val (boxW, boxH) = if (availW / availH > targetAspect) {
                            (availH * targetAspect) to availH
                        } else {
                            availW to (availW / targetAspect)
                        }
                        Box(modifier = Modifier.size(width = boxW, height = boxH)) {
                            RenderWidgetContent(
                                widget = previewWidget,
                                viewModel = viewModel,
                                mapProvider = mapProvider,
                                fuelPaused = fuelPaused,
                                isRecording = isRecording,
                                onToggleRecord = onToggleRecord,
                                onToggleFuelPause = onToggleFuelPause,
                                onScanDtc = onScanDtc,
                                onReset0100 = onReset0100
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onAddComponent(selectedItem.key, resolvedPreviewType, selectedCols, selectedRows)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TorqueEvoColors.ElectricBlue, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth().height(44.dp)
                    ) {
                        Text("+ Add to Canvas", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}
