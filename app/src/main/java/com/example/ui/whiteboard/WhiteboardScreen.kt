package com.example.ui.whiteboard

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ads.RewardedAdManager
import com.example.canvas.CanvasExportHelper
import com.example.model.GeometryToolType
import com.example.model.GridPattern
import com.example.model.ToolType
import com.example.ui.boards.BoardsGalleryScreen
import com.example.ui.panels.BoardBackgroundPanel
import com.example.ui.panels.ClassroomWidgetsPickerPanel
import com.example.ui.panels.EraserSettingsPanel
import com.example.ui.panels.FormulaComposerPanel
import com.example.ui.panels.GeometryBoxPickerPanel
import com.example.ui.panels.ImageSearchPanel
import com.example.ui.panels.LayersPanel
import com.example.ui.panels.LiveClassPanel
import com.example.ui.panels.OcrScannerPanel
import com.example.ui.panels.PageManagerPanel
import com.example.ui.panels.PdfToolsPanel
import com.example.ui.panels.PenSettingsPanel
import com.example.ui.panels.RewardsAdPanel
import com.example.ui.panels.ScreenRecorderPanel
import com.example.ui.panels.ShapesFloatingPanel
import com.example.ui.panels.TableCreatorPanel
import com.example.ui.panels.TextComposerPanel
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CobaltLight
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CoralRecord
import com.example.ui.theme.SlateDark
import com.example.ui.tools.ActiveRecordingPill
import com.example.ui.tools.ClassroomWidgetsOverlay
import com.example.ui.tools.GeometryBoxOverlay
import com.example.ui.tools.LiveFaceCamBubble
import com.example.ui.tools.LivePresenterTopBar
import com.example.ui.tools.PdfQuickHighlighterDock

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun SmartBoardApp(
    viewModel: WhiteboardViewModel,
    rewardedAdManager: RewardedAdManager
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val savedBoards by viewModel.savedBoards.collectAsStateWithLifecycle()
    val ocrHistory by viewModel.ocrHistory.collectAsStateWithLifecycle()
    val adStatus by rewardedAdManager.status.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.loadSavedRewards(context)
    }

    fun launchRewardedAd() {
        val activity = context.findActivity()
        if (activity == null) {
            viewModel.showBanner("Unable to launch ad from this screen")
            return
        }
        rewardedAdManager.showRewardedAd(
            activity = activity,
            onRewardEarned = { reward ->
                viewModel.grantAdReward(context, reward.amount, reward.type)
            },
            onUnavailable = { message ->
                viewModel.showBanner(message)
            }
        )
    }

    var showSaveDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    // Zero-permission Photo Picker for inserting images onto whiteboard
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.addImageToBoard(uri.toString(), "Gallery Photo")
        }
    }

    // Zero-permission Photo Picker for OCR scanning from Gallery
    val ocrGalleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bmp = runCatching {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
            viewModel.runOcrScan(bmp, "Gallery Photo")
        }
    }

    // Camera capture preview for OCR scanning
    val ocrCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            viewModel.runOcrScan(bitmap, "Camera Photo")
        }
    }

    // Zero-permission Photo Picker for local video widget
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.toggleVideoWidget(uri.toString())
        }
    }

    // Zero-permission Storage Access Framework PDF importer
    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importPdfFromUri(context, uri)
        }
    }

    // Runtime permission launchers for Face Cam & Voice Recording
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setFaceCamEnabled(true)
        } else {
            viewModel.showBanner("Camera permission denied — showing placeholder avatar")
            viewModel.setFaceCamEnabled(true)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.setRecordVoice(granted)
        if (!granted) viewModel.showBanner("Microphone permission denied — recording canvas only")
    }

    // Handle Android Back navigation cleanly
    BackHandler(enabled = state.showBoardsGallery || state.activePanel != ActivePanel.NONE) {
        if (state.activePanel != ActivePanel.NONE) {
            viewModel.closePanel()
        } else if (state.showBoardsGallery) {
            viewModel.openGallery(false)
        }
    }

    if (state.showBoardsGallery) {
        BoardsGalleryScreen(
            boards = savedBoards,
            rewardCredits = state.rewardCredits,
            adStatus = adStatus,
            onWatchRewardedAd = { launchRewardedAd() },
            onBackToCanvas = { viewModel.openGallery(false) },
            onCreateNewBoard = { viewModel.createNewBoard() },
            onOpenBoard = { id -> viewModel.openSavedBoard(id, context) },
            onDeleteBoard = { id -> viewModel.deleteSavedBoard(id) },
            onQuickPdf = {
                viewModel.openGallery(false)
                viewModel.togglePanel(ActivePanel.PDF_TOOLS)
            },
            onQuickOcr = {
                viewModel.openGallery(false)
                viewModel.togglePanel(ActivePanel.AI_OCR)
            },
            onQuickGeometry = {
                viewModel.openGallery(false)
                viewModel.toggleGeometryTool(GeometryToolType.RULER)
                viewModel.toggleGeometryTool(GeometryToolType.PROTRACTOR)
            }
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Full-Bleed Interactive Whiteboard Canvas
        val transformCallbacks = remember(viewModel) {
            CanvasTransformCallbacks(
                onSelectObject = { viewModel.selectObject(it) },
                onSnapshotUndo = { viewModel.snapshotForTransformUndo() },
                onMoveShape = { id, dx, dy -> viewModel.moveShape(id, dx, dy) },
                onResizeShape = { id, dl, dt, dr, db -> viewModel.resizeShape(id, dl, dt, dr, db) },
                onScaleShapeUniform = { id, z -> viewModel.scaleShapeUniform(id, z) },
                onRotateShape = { id, deg -> viewModel.rotateShape(id, deg) },
                onMoveText = { id, dx, dy -> viewModel.moveText(id, dx, dy) },
                onResizeText = { id, dsp, dx, dy -> viewModel.resizeText(id, dsp, dx, dy) },
                onRotateText = { id, deg -> viewModel.rotateText(id, deg) },
                onMoveFormula = { id, dx, dy -> viewModel.moveFormula(id, dx, dy) },
                onScaleFormula = { id, ds, dx, dy -> viewModel.scaleFormula(id, ds, dx, dy) },
                onRotateFormula = { id, deg -> viewModel.rotateFormula(id, deg) },
                onMoveTable = { id, dx, dy -> viewModel.moveTable(id, dx, dy) },
                onResizeTable = { id, dw, dh, dx, dy -> viewModel.resizeTable(id, dw, dh, dx, dy) },
                onRotateTable = { id, deg -> viewModel.rotateTable(id, deg) },
                onMoveImage = { id, dx, dy -> viewModel.moveImage(id, dx, dy) },
                onResizeImage = { id, dw, dh, dx, dy -> viewModel.resizeImage(id, dw, dh, dx, dy) },
                onRotateImage = { id, deg -> viewModel.rotateImage(id, deg) },
                onDuplicateObject = { viewModel.duplicateObject(it) },
                onDeleteObject = { viewModel.deleteObject(it) }
            )
        }
        WhiteboardCanvas(
            state = state,
            onCommitStroke = { viewModel.commitStroke(it) },
            onCommitShape = { sx, sy, ex, ey -> viewModel.commitShape(sx, sy, ex, ey) },
            onEraseAt = { x, y -> viewModel.eraseAt(x, y) },
            callbacks = transformCallbacks
        )

        // 2. Interactive Geometry Box Overlay (Ruler, Protractor, Compass, Set Square)
        if (state.activeGeometryTools.isNotEmpty()) {
            GeometryBoxOverlay(
                activeTools = state.activeGeometryTools,
                onCloseTool = { viewModel.closeGeometryTool(it) },
                onStampShape = { kind, sx, sy, ex, ey ->
                    viewModel.commitShape(sx, sy, ex, ey, overrideKind = kind)
                },
                onStampLabel = { text, x, y ->
                    viewModel.addTextToBoard(text = text, fontSizeSp = 18f, bold = true, x = x, y = y)
                }
            )
        }

        // 3. Floating Classroom Widgets Overlay (Calculator, Timer, Video)
        if (state.showCalculatorWidget || state.showTimerWidget || state.showVideoWidget) {
            ClassroomWidgetsOverlay(
                showCalculator = state.showCalculatorWidget,
                showTimer = state.showTimerWidget,
                showVideo = state.showVideoWidget,
                videoUriString = state.videoUriString,
                onCloseCalculator = { viewModel.toggleCalculatorWidget() },
                onPasteCalculationToBoard = { eq ->
                    viewModel.addTextToBoard(text = eq, fontSizeSp = 24f, bold = true, x = 140f, y = 200f)
                    viewModel.showBanner("Calculation pasted onto board")
                },
                onCloseTimer = { viewModel.toggleTimerWidget() },
                onCloseVideo = { viewModel.toggleVideoWidget() },
                onPickVideo = {
                    videoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                }
            )
        }

        // 4. Draggable Live Face Cam Bubble
        if (state.faceCamEnabled) {
            LiveFaceCamBubble(
                round = state.faceCamRound,
                onClose = { viewModel.setFaceCamEnabled(false) }
            )
        }

        // 5. Top Floating Chrome (Back/Gallery, Page Pill 1/1, Live Presenter Bar, Quick Pen, Quick Select, + Page)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            // Left stack: Back button + Page counter pill matching Image 1
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.align(Alignment.TopStart)
            ) {
                Surface(
                    onClick = { viewModel.openGallery(true) },
                    shape = CircleShape,
                    color = Color(0xFFE2E8F0).copy(alpha = 0.88f),
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(44.dp).testTag("open_boards_gallery_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back_to_boards),
                            tint = Color(0xFF1E293B)
                        )
                    }
                }
                Surface(
                    onClick = { viewModel.togglePanel(ActivePanel.PAGE_MANAGER) },
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF94A3B8).copy(alpha = 0.72f),
                    modifier = Modifier.testTag("page_counter_pill")
                ) {
                    Text(
                        text = "${state.currentPageIndex + 1}/${state.pages.size}",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
                Surface(
                    onClick = { viewModel.togglePanel(ActivePanel.REWARDS) },
                    shape = RoundedCornerShape(12.dp),
                    color = SlateDark.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.65f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier.testTag("reward_credits_pill")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = "Bonus credits and rewarded ads",
                            tint = AmberAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${state.rewardCredits}",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // Center: Live Presenter Bar or Active Recording Pill or Status Toast
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                if (state.showLivePresenterBar) {
                    LivePresenterTopBar(
                        roomCode = state.liveRoomCode,
                        micMuted = state.liveMicMuted,
                        camOn = state.liveCameraOn,
                        studentPreview = state.liveStudentPreview,
                        onToggleMic = { viewModel.toggleLiveMic() },
                        onToggleCam = {
                            if (!state.liveCameraOn) {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                            viewModel.toggleLiveCamera()
                        },
                        onToggleStudentPreview = { viewModel.toggleLiveStudentPreview() },
                        onClose = { viewModel.toggleLivePresenterBar(false) }
                    )
                }
                if (state.isRecording) {
                    ActiveRecordingPill(
                        seconds = state.recordingSeconds,
                        paused = state.isRecordingPaused,
                        onTogglePause = { viewModel.togglePauseRecording() },
                        onStop = { viewModel.stopRecording() }
                    )
                }
                AnimatedVisibility(visible = state.statusBanner != null, enter = fadeIn(), exit = fadeOut()) {
                    state.statusBanner?.let { msg ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = SlateDark.copy(alpha = 0.92f),
                            shadowElevation = 6.dp
                        ) {
                            Text(
                                text = msg,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            // Right stack: Quick Pen, Quick Select/Transform, and Add Page
            if (!state.liveStudentPreview) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Surface(
                        onClick = { viewModel.selectTool(ToolType.PEN) },
                        shape = CircleShape,
                        color = if (state.activeTool == ToolType.PEN) CobaltPrimary else Color(0xFFE2E8F0).copy(alpha = 0.9f),
                        shadowElevation = 2.dp,
                        modifier = Modifier.size(44.dp).testTag("quick_pen_fab")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Draw,
                                contentDescription = stringResource(R.string.action_quick_pen),
                                tint = if (state.activeTool == ToolType.PEN) Color.White else Color(0xFF1E293B)
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            viewModel.selectTool(ToolType.SELECT)
                            viewModel.showBanner("Move/Transform mode — tap any item to drag, resize, or rotate")
                        },
                        shape = CircleShape,
                        color = if (state.activeTool == ToolType.SELECT) CobaltPrimary else Color(0xFFE2E8F0).copy(alpha = 0.9f),
                        shadowElevation = 2.dp,
                        modifier = Modifier.size(44.dp).testTag("quick_select_fab")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.OpenWith,
                                contentDescription = "Select, move, resize, and rotate items",
                                tint = if (state.activeTool == ToolType.SELECT) Color.White else Color(0xFF1E293B)
                            )
                        }
                    }
                    Surface(
                        onClick = { viewModel.addNewPage(context) },
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFE2E8F0).copy(alpha = 0.9f),
                        shadowElevation = 2.dp,
                        modifier = Modifier.size(44.dp).testTag("quick_add_page_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = stringResource(R.string.action_add_page),
                                tint = Color(0xFF1E293B)
                            )
                        }
                    }
                }
            }
        }

        // 6. Bottom Dock Area: Active Floating Panel + PDF Highlighter Dock + Main Collapsible Toolbar
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            // Active Tool Panel
            AnimatedVisibility(
                visible = state.activePanel != ActivePanel.NONE,
                enter = slideInVertically { it / 2 } + fadeIn(),
                exit = slideOutVertically { it / 2 } + fadeOut(),
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 12.dp)
            ) {
                when (state.activePanel) {
                    ActivePanel.PEN_SETTINGS -> PenSettingsPanel(
                        selectedColorArgb = state.penColorArgb,
                        strokeWidth = state.penStrokeWidth,
                        alpha = state.penAlpha,
                        penStyle = state.penStyle,
                        onSelectColor = { viewModel.setPenColor(it) },
                        onStrokeWidthChange = { viewModel.setPenStrokeWidth(it) },
                        onAlphaChange = { viewModel.setPenAlpha(it) },
                        onSelectStyle = { viewModel.setPenStyle(it) },
                        onClose = { viewModel.closePanel() }
                    )
                    ActivePanel.SHAPES -> ShapesFloatingPanel(
                        activeKind = state.activeShapeKind,
                        filled = state.shapeFilled,
                        onSelectKind = { viewModel.selectShapeKind(it) },
                        onToggleFilled = { viewModel.setShapeFilled(it) },
                        onClose = { viewModel.closePanel() }
                    )
                    ActivePanel.ERASER_SETTINGS -> EraserSettingsPanel(
                        eraserRadius = state.eraserRadius,
                        onRadiusChange = { viewModel.setEraserRadius(it) },
                        onClearPage = { viewModel.clearCurrentPage() },
                        onClose = { viewModel.closePanel() }
                    )
                    ActivePanel.BOARD_BACKGROUND -> BoardBackgroundPanel(
                        currentBgArgb = state.currentPage.backgroundColorArgb,
                        currentGrid = state.currentPage.gridPattern,
                        onSelectBg = { viewModel.setBoardBackground(it) },
                        onSelectGrid = { viewModel.setGridPattern(it) },
                        onClose = { viewModel.closePanel() }
                    )
                    ActivePanel.TEXT_EDITOR -> TextComposerPanel(
                        onAddText = { txt, sp, bold, sticky, bg ->
                            viewModel.addTextToBoard(txt, sp, bold, sticky, bg)
                        },
                        onClose = { viewModel.closePanel() }
                    )
                    ActivePanel.FORMULA_EDITOR -> FormulaComposerPanel(
                        onAddFormula = { disp, pref, num, den ->
                            viewModel.addFormulaToBoard(disp, pref, num, den)
                        },
                        onClose = { viewModel.closePanel() }
                    )
                    ActivePanel.TABLE_CREATOR -> TableCreatorPanel(
                        onAddTable = { r, c, cells -> viewModel.addTableToBoard(r, c, cells) },
                        onClose = { viewModel.closePanel() }
                    )
                    ActivePanel.LAYERS -> LayersPanel(
                        layers = state.currentPage.layers,
                        activeLayerId = state.activeLayerId,
                        onSelectLayer = { viewModel.selectLayer(it) },
                        onToggleVisibility = { viewModel.toggleLayerVisibility(it) },
                        onToggleLock = { viewModel.toggleLayerLock(it) },
                        onAddLayer = { viewModel.addLayer() },
                        onDeleteLayer = { viewModel.deleteLayer(it) },
                        onClose = { viewModel.closePanel() }
                    )
                    ActivePanel.IMAGE_SEARCH -> ImageSearchPanel(
                        searchState = state.imageSearchState,
                        onSearch = { viewModel.searchImages(it) },
                        onAddImageUrl = { url, title -> viewModel.addImageToBoard(url, title) },
                        onPickLocalPhoto = {
                            imagePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onClose = { viewModel.closePanel() }
                    )
                    ActivePanel.GEOMETRY_BOX -> GeometryBoxPickerPanel(
                        activeTools = state.activeGeometryTools,
                        onToggleTool = { viewModel.toggleGeometryTool(it) },
                        onClose = { viewModel.closePanel() }
                    )
                    ActivePanel.CLASSROOM_WIDGETS -> ClassroomWidgetsPickerPanel(
                        showCalculator = state.showCalculatorWidget,
                        showTimer = state.showTimerWidget,
                        showVideo = state.showVideoWidget,
                        onToggleCalculator = { viewModel.toggleCalculatorWidget() },
                        onToggleTimer = { viewModel.toggleTimerWidget() },
                        onToggleVideo = { viewModel.toggleVideoWidget() },
                        onClose = { viewModel.closePanel() }
                    )
                    ActivePanel.PDF_TOOLS -> PdfToolsPanel(
                        showQuickDock = state.showPdfQuickDock,
                        onImportPdf = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                        onLoadSamplePdf = { viewModel.loadSampleBiologyPdf() },
                        onToggleQuickDock = { viewModel.togglePdfQuickDock() },
                        onClose = { viewModel.closePanel() }
                    )
                    ActivePanel.AI_OCR -> OcrScannerPanel(
                        ocrState = state.ocrState,
                        history = ocrHistory,
                        rewardCredits = state.rewardCredits,
                        onWatchRewardedAd = { launchRewardedAd() },
                        onScanCanvas = {
                            val bmp = CanvasExportHelper.renderPageToBitmap(
                                page = state.currentPage,
                                widthPx = 720,
                                heightPx = 1280,
                                pdfBitmap = state.currentPdfBitmap
                            )
                            viewModel.runOcrScan(bmp, "Whiteboard Canvas")
                        },
                        onTakePhoto = { ocrCameraLauncher.launch(null) },
                        onPickGallery = {
                            ocrGalleryPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onInsertTextToBoard = { text ->
                            viewModel.addTextToBoard(text = text, fontSizeSp = 18f, bold = false, x = 80f, y = 180f)
                            viewModel.showBanner("OCR text placed on whiteboard")
                        },
                        onDeleteHistory = { viewModel.deleteOcrHistoryItem(it) },
                        onReset = { viewModel.resetOcrState() },
                        onClose = { viewModel.closePanel() }
                    )
                    ActivePanel.SCREEN_RECORDER -> ScreenRecorderPanel(
                        recordVoice = state.recordVoiceEnabled,
                        faceCamEnabled = state.faceCamEnabled,
                        faceCamRound = state.faceCamRound,
                        quality = state.recordingQuality,
                        isRecording = state.isRecording,
                        onToggleVoice = { want ->
                            if (want) micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            else viewModel.setRecordVoice(false)
                        },
                        onToggleFaceCam = { want ->
                            if (want) cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            else viewModel.setFaceCamEnabled(false)
                        },
                        onSetFaceCamRound = { viewModel.setFaceCamRound(it) },
                        onSetQuality = { viewModel.setRecordingQuality(it) },
                        onStartRecording = { viewModel.startRecording() },
                        onStopRecording = { viewModel.stopRecording() },
                        onClose = { viewModel.closePanel() }
                    )
                    ActivePanel.LIVE_CLASS -> LiveClassPanel(
                        roomCode = state.liveRoomCode,
                        presenterActive = state.showLivePresenterBar,
                        onStartPresenter = { viewModel.toggleLivePresenterBar(true) },
                        onStopPresenter = { viewModel.toggleLivePresenterBar(false) },
                        onClose = { viewModel.closePanel() }
                    )
                    ActivePanel.PAGE_MANAGER -> PageManagerPanel(
                        pages = state.pages,
                        currentIndex = state.currentPageIndex,
                        onSelectPage = { idx -> viewModel.switchToPage(idx, context) },
                        onAddPage = { viewModel.addNewPage(context) },
                        onDeleteCurrentPage = { viewModel.deleteCurrentPage(context) },
                        onClose = { viewModel.closePanel() }
                    )
                    ActivePanel.REWARDS -> RewardsAdPanel(
                        rewardCredits = state.rewardCredits,
                        hdExportUnlocked = state.hdExportUnlocked,
                        adStatus = adStatus,
                        onWatchRewardedAd = { launchRewardedAd() },
                        onReloadAd = { rewardedAdManager.loadAd() },
                        onClose = { viewModel.closePanel() }
                    )
                    ActivePanel.NONE -> Unit
                }
            }

            // Optional Floating Highlighter Dock when annotating PDFs
            if (state.showPdfQuickDock && state.activePanel == ActivePanel.NONE) {
                PdfQuickHighlighterDock(
                    selectedColorArgb = state.penColorArgb,
                    strokeWidth = state.penStrokeWidth,
                    onSelectHighlighterColor = { argb ->
                        viewModel.selectTool(ToolType.HIGHLIGHTER)
                        viewModel.setPenColor(argb)
                    },
                    onSelectStrokeSize = { viewModel.setPenStrokeWidth(it) },
                    onHide = { viewModel.togglePdfQuickDock() }
                )
            }

            // Main Scrollable Bottom Toolbar matching Image 1
            if (!state.liveStudentPreview) {
                BottomWhiteboardToolbar(
                    state = state,
                    onSave = { showSaveDialog = true },
                    onShare = {
                        val exportW = if (state.hdExportUnlocked) 1440 else 1080
                        val exportH = if (state.hdExportUnlocked) 2560 else 1920
                        val bmp = CanvasExportHelper.renderPageToBitmap(
                            page = state.currentPage,
                            widthPx = exportW,
                            heightPx = exportH,
                            pdfBitmap = state.currentPdfBitmap
                        )
                        val shared = CanvasExportHelper.sharePageBitmap(context, bmp, state.boardTitle)
                        if (!shared) viewModel.showBanner("Unable to open share sheet")
                    },
                    onUndo = { viewModel.undo() },
                    onRedo = { viewModel.redo() },
                    onClear = { showClearConfirm = true },
                    onPenTap = {
                        if (state.activeTool == ToolType.PEN || state.activeTool == ToolType.HIGHLIGHTER) {
                            viewModel.togglePanel(ActivePanel.PEN_SETTINGS)
                        } else {
                            viewModel.selectTool(ToolType.PEN)
                        }
                    },
                    onSmartTap = {
                        viewModel.selectTool(ToolType.SMART_PEN)
                        viewModel.showBanner("Smart Pen: draw lines, circles, rects, or triangles")
                    },
                    onShapesTap = { viewModel.togglePanel(ActivePanel.SHAPES) },
                    onEraserTap = {
                        if (state.activeTool == ToolType.ERASER) {
                            viewModel.togglePanel(ActivePanel.ERASER_SETTINGS)
                        } else {
                            viewModel.selectTool(ToolType.ERASER)
                        }
                    },
                    onBoardTap = { viewModel.togglePanel(ActivePanel.BOARD_BACKGROUND) },
                    onSelectTap = { viewModel.selectTool(ToolType.SELECT) },
                    onTextTap = { viewModel.togglePanel(ActivePanel.TEXT_EDITOR) },
                    onFormulaTap = { viewModel.togglePanel(ActivePanel.FORMULA_EDITOR) },
                    onTableTap = { viewModel.togglePanel(ActivePanel.TABLE_CREATOR) },
                    onLayersTap = { viewModel.togglePanel(ActivePanel.LAYERS) },
                    onImageTap = { viewModel.togglePanel(ActivePanel.IMAGE_SEARCH) },
                    onVideoTap = { viewModel.toggleVideoWidget() },
                    onGeometryTap = { viewModel.togglePanel(ActivePanel.GEOMETRY_BOX) },
                    onWidgetsTap = { viewModel.togglePanel(ActivePanel.CLASSROOM_WIDGETS) },
                    onPdfTap = { viewModel.togglePanel(ActivePanel.PDF_TOOLS) },
                    onOcrTap = { viewModel.togglePanel(ActivePanel.AI_OCR) },
                    onRecordTap = { viewModel.togglePanel(ActivePanel.SCREEN_RECORDER) },
                    onLiveTap = { viewModel.togglePanel(ActivePanel.LIVE_CLASS) },
                    onRewardsTap = { viewModel.togglePanel(ActivePanel.REWARDS) },
                    onToggleCollapse = { viewModel.toggleToolbarCollapsed() }
                )
            }
        }
    }

    // Save Board Title Dialog
    if (showSaveDialog) {
        var titleDraft by remember(state.boardTitle) { mutableStateOf(state.boardTitle) }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Whiteboard") },
            text = {
                OutlinedTextField(
                    value = titleDraft,
                    onValueChange = { titleDraft = it },
                    label = { Text("Board name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("save_board_title_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveCurrentBoard(titleDraft)
                        showSaveDialog = false
                    },
                    modifier = Modifier.testTag("confirm_save_board_btn")
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Clear Confirmation Dialog
    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear Current Page?") },
            text = { Text("This removes all strokes, shapes, text, formulas, tables, and images on page ${state.currentPageIndex + 1}. You can still tap Undo.") },
            confirmButton = {
                Button(onClick = {
                    viewModel.clearCurrentPage()
                    showClearConfirm = false
                }) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun BottomWhiteboardToolbar(
    state: WhiteboardUiState,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClear: () -> Unit,
    onPenTap: () -> Unit,
    onSmartTap: () -> Unit,
    onShapesTap: () -> Unit,
    onEraserTap: () -> Unit,
    onBoardTap: () -> Unit,
    onSelectTap: () -> Unit,
    onTextTap: () -> Unit,
    onFormulaTap: () -> Unit,
    onTableTap: () -> Unit,
    onLayersTap: () -> Unit,
    onImageTap: () -> Unit,
    onVideoTap: () -> Unit,
    onGeometryTap: () -> Unit,
    onWidgetsTap: () -> Unit,
    onPdfTap: () -> Unit,
    onOcrTap: () -> Unit,
    onRecordTap: () -> Unit,
    onLiveTap: () -> Unit,
    onRewardsTap: () -> Unit,
    onToggleCollapse: () -> Unit
) {
    if (state.toolbarCollapsed) {
        Box(modifier = Modifier.fillMaxWidth().padding(end = 12.dp, bottom = 10.dp)) {
            Surface(
                onClick = onToggleCollapse,
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.align(Alignment.CenterEnd).testTag("expand_toolbar_btn")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Expand toolbar")
                    Text("Tools", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        return
    }

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)),
        modifier = Modifier.fillMaxWidth().testTag("bottom_whiteboard_toolbar")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp)
            ) {
                ToolbarItem("Save", Icons.Default.Save, onClick = onSave, tag = "tool_save")
                ToolbarItem("Share", Icons.Default.Share, onClick = onShare, tag = "tool_share")
                ToolbarItem("Undo", Icons.AutoMirrored.Filled.Undo, enabled = state.canUndo, onClick = onUndo, tag = "tool_undo")
                ToolbarItem("Redo", Icons.AutoMirrored.Filled.Redo, enabled = state.canRedo, onClick = onRedo, tag = "tool_redo")
                ToolbarItem("Clear", Icons.Default.DeleteOutline, onClick = onClear, tag = "tool_clear")
                ToolbarItem(
                    label = "Pen",
                    icon = Icons.Default.Edit,
                    selected = state.activeTool == ToolType.PEN || state.activeTool == ToolType.HIGHLIGHTER,
                    accentDotColor = Color(state.penColorArgb),
                    onClick = onPenTap,
                    tag = "tool_pen"
                )
                ToolbarItem(
                    label = "Smart",
                    icon = Icons.Default.AutoFixHigh,
                    selected = state.activeTool == ToolType.SMART_PEN,
                    onClick = onSmartTap,
                    tag = "tool_smart"
                )
                ToolbarItem(
                    label = "Shapes",
                    icon = Icons.Default.Category,
                    selected = state.activeTool == ToolType.SHAPE || state.activePanel == ActivePanel.SHAPES,
                    onClick = onShapesTap,
                    tag = "tool_shapes"
                )
                ToolbarItem(
                    label = "Eraser",
                    icon = Icons.Default.CleaningServices,
                    selected = state.activeTool == ToolType.ERASER,
                    onClick = onEraserTap,
                    tag = "tool_eraser"
                )
                ToolbarItem(
                    label = "Board",
                    icon = Icons.Default.FormatColorFill,
                    selected = state.activePanel == ActivePanel.BOARD_BACKGROUND,
                    onClick = onBoardTap,
                    tag = "tool_board"
                )
                ToolbarItem(
                    label = "Select",
                    icon = Icons.Default.OpenWith,
                    selected = state.activeTool == ToolType.SELECT,
                    onClick = onSelectTap,
                    tag = "tool_select"
                )
                ToolbarItem(
                    label = "Text",
                    icon = Icons.Default.TextFields,
                    selected = state.activePanel == ActivePanel.TEXT_EDITOR,
                    onClick = onTextTap,
                    tag = "tool_text"
                )
                ToolbarItem(
                    label = "Formula",
                    icon = Icons.Default.Functions,
                    selected = state.activePanel == ActivePanel.FORMULA_EDITOR,
                    onClick = onFormulaTap,
                    tag = "tool_formula"
                )
                ToolbarItem(
                    label = "Table",
                    icon = Icons.Default.TableChart,
                    selected = state.activePanel == ActivePanel.TABLE_CREATOR,
                    onClick = onTableTap,
                    tag = "tool_table"
                )
                ToolbarItem(
                    label = "Layers",
                    icon = Icons.Default.Layers,
                    selected = state.activePanel == ActivePanel.LAYERS,
                    onClick = onLayersTap,
                    tag = "tool_layers"
                )
                ToolbarItem(
                    label = "Image",
                    icon = Icons.Default.Image,
                    selected = state.activePanel == ActivePanel.IMAGE_SEARCH,
                    onClick = onImageTap,
                    tag = "tool_image"
                )
                ToolbarItem(
                    label = "Video",
                    icon = Icons.Default.VideoLibrary,
                    selected = state.showVideoWidget,
                    onClick = onVideoTap,
                    tag = "tool_video"
                )
                ToolbarItem(
                    label = "Geometry",
                    icon = Icons.Default.Straighten,
                    selected = state.activeGeometryTools.isNotEmpty() || state.activePanel == ActivePanel.GEOMETRY_BOX,
                    onClick = onGeometryTap,
                    tag = "tool_geometry"
                )
                ToolbarItem(
                    label = "Widgets",
                    icon = Icons.Default.Widgets,
                    selected = state.showCalculatorWidget || state.showTimerWidget || state.activePanel == ActivePanel.CLASSROOM_WIDGETS,
                    onClick = onWidgetsTap,
                    tag = "tool_widgets"
                )
                ToolbarItem(
                    label = "PDF",
                    icon = Icons.Default.PictureAsPdf,
                    selected = state.activePanel == ActivePanel.PDF_TOOLS || state.showPdfQuickDock,
                    onClick = onPdfTap,
                    tag = "tool_pdf"
                )
                ToolbarItem(
                    label = "AI OCR",
                    icon = Icons.Default.DocumentScanner,
                    selected = state.activePanel == ActivePanel.AI_OCR,
                    onClick = onOcrTap,
                    tag = "tool_ocr"
                )
                ToolbarItem(
                    label = "Record",
                    icon = Icons.Default.FiberManualRecord,
                    selected = state.isRecording || state.activePanel == ActivePanel.SCREEN_RECORDER,
                    iconTintOverride = if (state.isRecording) CoralRecord else null,
                    onClick = onRecordTap,
                    tag = "tool_record"
                )
                ToolbarItem(
                    label = "Live",
                    icon = Icons.Default.Sensors,
                    selected = state.showLivePresenterBar || state.activePanel == ActivePanel.LIVE_CLASS,
                    onClick = onLiveTap,
                    tag = "tool_live"
                )
                ToolbarItem(
                    label = "Rewards",
                    icon = Icons.Default.CardGiftcard,
                    selected = state.activePanel == ActivePanel.REWARDS,
                    accentDotColor = AmberAccent,
                    onClick = onRewardsTap,
                    tag = "tool_rewards"
                )
            }

            // Pinned Collapse button on right edge matching Image 1
            Surface(
                onClick = onToggleCollapse,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.padding(end = 6.dp).testTag("collapse_toolbar_btn")
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Collapse toolbar", modifier = Modifier.size(20.dp))
                    Text("Collapse", fontSize = 10.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun ToolbarItem(
    label: String,
    icon: ImageVector,
    selected: Boolean = false,
    enabled: Boolean = true,
    accentDotColor: Color? = null,
    iconTintOverride: Color? = null,
    onClick: () -> Unit,
    tag: String
) {
    val contentColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.30f)
        iconTintOverride != null -> iconTintOverride
        selected -> CobaltPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) CobaltLight else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp)
            .widthIn(min = 48.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box {
                Icon(icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(22.dp))
                if (accentDotColor != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(accentDotColor)
                            .border(1.dp, Color.White, CircleShape)
                    )
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                color = contentColor,
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}
