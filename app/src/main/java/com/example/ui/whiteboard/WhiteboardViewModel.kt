package com.example.ui.whiteboard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.canvas.SmartShapeRecognizer
import com.example.data.ai.AiRepository
import com.example.data.ai.OcrResult
import com.example.data.local.BoardEntity
import com.example.data.local.BoardRepository
import com.example.data.local.OcrScanEntity
import com.example.data.network.ImageSearchItem
import com.example.data.network.ImageSearchRepository
import com.example.model.BoardFormula
import com.example.model.BoardImageItem
import com.example.model.BoardLayer
import com.example.model.BoardPage
import com.example.model.BoardShape
import com.example.model.BoardTable
import com.example.model.BoardText
import com.example.model.DrawStroke
import com.example.model.GeometryToolType
import com.example.model.GridPattern
import com.example.model.PenStyle
import com.example.model.ShapeKind
import com.example.model.StrokePoint
import com.example.model.ToolType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

enum class ActivePanel {
    NONE,
    PEN_SETTINGS,
    SHAPES,
    ERASER_SETTINGS,
    BOARD_BACKGROUND,
    TEXT_EDITOR,
    FORMULA_EDITOR,
    TABLE_CREATOR,
    LAYERS,
    IMAGE_SEARCH,
    GEOMETRY_BOX,
    CLASSROOM_WIDGETS,
    PDF_TOOLS,
    AI_OCR,
    SCREEN_RECORDER,
    LIVE_CLASS,
    PAGE_MANAGER,
    REWARDS
}

sealed interface ImageSearchUiState {
    data object Idle : ImageSearchUiState
    data object Loading : ImageSearchUiState
    data class Success(val query: String, val items: List<ImageSearchItem>) : ImageSearchUiState
    data class Error(val message: String) : ImageSearchUiState
}

sealed interface OcrUiState {
    data object Idle : OcrUiState
    data object Scanning : OcrUiState
    data class Ready(val result: OcrResult) : OcrUiState
    data class Error(val message: String) : OcrUiState
}

data class WhiteboardUiState(
    val boardId: String = UUID.randomUUID().toString(),
    val boardTitle: String = "Untitled Board",
    val pages: List<BoardPage> = listOf(BoardPage()),
    val currentPageIndex: Int = 0,
    val activeLayerId: String = "layer_default",
    val activeTool: ToolType = ToolType.PEN,
    val penStyle: PenStyle = PenStyle.BALLPOINT,
    val penColorArgb: Long = 0xFF111827,
    val penStrokeWidth: Float = 8f,
    val penAlpha: Float = 1f,
    val eraserRadius: Float = 32f,
    val activeShapeKind: ShapeKind = ShapeKind.CUBE,
    val shapeFilled: Boolean = false,
    val activePanel: ActivePanel = ActivePanel.NONE,
    val toolbarCollapsed: Boolean = false,
    val selectedObjectId: String? = null,
    val activeGeometryTools: Set<GeometryToolType> = emptySet(),
    val showCalculatorWidget: Boolean = false,
    val showTimerWidget: Boolean = false,
    val showVideoWidget: Boolean = false,
    val videoUriString: String? = null,
    val showPdfQuickDock: Boolean = false,
    val showLivePresenterBar: Boolean = false,
    val liveStudentPreview: Boolean = false,
    val liveMicMuted: Boolean = false,
    val liveCameraOn: Boolean = false,
    val liveRoomCode: String = "522 042",
    val isRecording: Boolean = false,
    val isRecordingPaused: Boolean = false,
    val recordingSeconds: Int = 0,
    val recordVoiceEnabled: Boolean = true,
    val faceCamEnabled: Boolean = false,
    val faceCamRound: Boolean = true,
    val recordingQuality: String = "1080p",
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val showBoardsGallery: Boolean = false,
    val statusBanner: String? = null,
    val currentPdfBitmap: Bitmap? = null,
    val imageSearchState: ImageSearchUiState = ImageSearchUiState.Idle,
    val ocrState: OcrUiState = OcrUiState.Idle,
    val rewardCredits: Int = 5,
    val hdExportUnlocked: Boolean = false
) {
    val currentPage: BoardPage
        get() = pages.getOrElse(currentPageIndex) { pages.first() }
}

class WhiteboardViewModel(
    private val boardRepository: BoardRepository,
    private val aiRepository: AiRepository,
    private val imageSearchRepository: ImageSearchRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(WhiteboardUiState())
    val uiState: StateFlow<WhiteboardUiState> = _uiState.asStateFlow()

    val savedBoards: StateFlow<List<BoardEntity>> = boardRepository.boards
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ocrHistory: StateFlow<List<OcrScanEntity>> = boardRepository.ocrHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val undoStacks = mutableMapOf<String, ArrayDeque<BoardPage>>()
    private val redoStacks = mutableMapOf<String, ArrayDeque<BoardPage>>()

    private var recordTimerJob: Job? = null
    private var bannerJob: Job? = null

    fun showBanner(message: String) {
        bannerJob?.cancel()
        _uiState.update { it.copy(statusBanner = message) }
        bannerJob = viewModelScope.launch {
            delay(2600L)
            _uiState.update { it.copy(statusBanner = null) }
        }
    }

    fun loadSavedRewards(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences("smartboard_rewards", Context.MODE_PRIVATE)
        val savedCredits = prefs.getInt("reward_credits", 5)
        val savedHd = prefs.getBoolean("hd_export_unlocked", false)
        _uiState.update {
            it.copy(rewardCredits = savedCredits, hdExportUnlocked = savedHd)
        }
    }

    fun grantAdReward(context: Context, amount: Int, type: String) {
        val bonus = amount.coerceAtLeast(10)
        val updatedCredits = _uiState.value.rewardCredits + bonus
        val prefs = context.applicationContext.getSharedPreferences("smartboard_rewards", Context.MODE_PRIVATE)
        prefs.edit()
            .putInt("reward_credits", updatedCredits)
            .putBoolean("hd_export_unlocked", true)
            .apply()
        _uiState.update {
            it.copy(
                rewardCredits = updatedCredits,
                hdExportUnlocked = true
            )
        }
        showBanner("Reward earned! +$bonus Bonus Credits & HD Export unlocked")
    }

    fun openGallery(open: Boolean) {
        _uiState.update { it.copy(showBoardsGallery = open, activePanel = ActivePanel.NONE) }
    }

    fun setBoardTitle(title: String) {
        _uiState.update { it.copy(boardTitle = title) }
    }

    fun togglePanel(panel: ActivePanel) {
        _uiState.update { state ->
            val next = if (state.activePanel == panel) ActivePanel.NONE else panel
            state.copy(activePanel = next)
        }
    }

    fun closePanel() {
        _uiState.update { it.copy(activePanel = ActivePanel.NONE) }
    }

    fun toggleToolbarCollapsed() {
        _uiState.update { it.copy(toolbarCollapsed = !it.toolbarCollapsed, activePanel = ActivePanel.NONE) }
    }

    fun selectTool(tool: ToolType) {
        _uiState.update { state ->
            val updatedStyle = when (tool) {
                ToolType.HIGHLIGHTER -> PenStyle.HIGHLIGHTER
                ToolType.LASER -> PenStyle.LASER
                ToolType.PEN -> if (state.penStyle == PenStyle.HIGHLIGHTER || state.penStyle == PenStyle.LASER) {
                    PenStyle.BALLPOINT
                } else state.penStyle
                else -> state.penStyle
            }
            val updatedAlpha = if (tool == ToolType.HIGHLIGHTER) 0.38f else 1f
            val updatedWidth = if (tool == ToolType.HIGHLIGHTER && state.penStrokeWidth < 18f) 24f
            else if (tool == ToolType.PEN && state.penStyle == PenStyle.HIGHLIGHTER) 8f
            else state.penStrokeWidth
            state.copy(
                activeTool = tool,
                penStyle = updatedStyle,
                penAlpha = updatedAlpha,
                penStrokeWidth = updatedWidth,
                selectedObjectId = if (tool == ToolType.SELECT) state.selectedObjectId else null
            )
        }
    }

    fun setPenColor(argb: Long) {
        _uiState.update { it.copy(penColorArgb = argb) }
    }

    fun setPenStrokeWidth(width: Float) {
        _uiState.update { it.copy(penStrokeWidth = width.coerceIn(2f, 44f)) }
    }

    fun setPenAlpha(alpha: Float) {
        _uiState.update { it.copy(penAlpha = alpha.coerceIn(0.15f, 1f)) }
    }

    fun setPenStyle(style: PenStyle) {
        val tool = when (style) {
            PenStyle.HIGHLIGHTER -> ToolType.HIGHLIGHTER
            PenStyle.LASER -> ToolType.LASER
            else -> ToolType.PEN
        }
        _uiState.update {
            it.copy(
                penStyle = style,
                activeTool = tool,
                penAlpha = if (style == PenStyle.HIGHLIGHTER) 0.38f else 1f,
                penStrokeWidth = if (style == PenStyle.HIGHLIGHTER) 24f else it.penStrokeWidth.coerceAtMost(24f)
            )
        }
    }

    fun setEraserRadius(radius: Float) {
        _uiState.update { it.copy(eraserRadius = radius.coerceIn(14f, 72f)) }
    }

    fun selectShapeKind(kind: ShapeKind) {
        _uiState.update {
            it.copy(
                activeShapeKind = kind,
                activeTool = ToolType.SHAPE,
                activePanel = ActivePanel.NONE
            )
        }
        showBanner("${kind.label} selected — drag on board to draw")
    }

    fun setShapeFilled(filled: Boolean) {
        _uiState.update { it.copy(shapeFilled = filled) }
    }

    fun setBoardBackground(colorArgb: Long) {
        mutateCurrentPage { page ->
            val updatedPenColor = if (colorArgb == 0xFF0E8A5F || colorArgb == 0xFF1B2028) {
                if (_uiState.value.penColorArgb == 0xFF111827) 0xFFFFFFFF else _uiState.value.penColorArgb
            } else {
                if (_uiState.value.penColorArgb == 0xFFFFFFFF) 0xFF111827 else _uiState.value.penColorArgb
            }
            _uiState.update { it.copy(penColorArgb = updatedPenColor) }
            page.copy(backgroundColorArgb = colorArgb)
        }
    }

    fun setGridPattern(pattern: GridPattern) {
        mutateCurrentPage { page -> page.copy(gridPattern = pattern) }
    }

    private fun pushUndoSnapshot(page: BoardPage) {
        val stack = undoStacks.getOrPut(page.id) { ArrayDeque() }
        stack.addLast(page)
        if (stack.size > 40) stack.removeFirst()
        redoStacks[page.id]?.clear()
    }

    private fun refreshUndoRedoFlags(pageId: String) {
        _uiState.update {
            it.copy(
                canUndo = undoStacks[pageId]?.isNotEmpty() == true,
                canRedo = redoStacks[pageId]?.isNotEmpty() == true
            )
        }
    }

    private fun mutateCurrentPage(recordUndo: Boolean = true, transform: (BoardPage) -> BoardPage) {
        val state = _uiState.value
        val idx = state.currentPageIndex
        val current = state.pages.getOrNull(idx) ?: return
        if (recordUndo) {
            pushUndoSnapshot(current)
        }
        val updated = transform(current)
        val newPages = state.pages.toMutableList().apply { this[idx] = updated }
        _uiState.update { it.copy(pages = newPages) }
        refreshUndoRedoFlags(updated.id)
    }

    fun commitStroke(points: List<StrokePoint>) {
        if (points.size < 2) return
        val state = _uiState.value
        val activeLayer = state.currentPage.layers.find { it.id == state.activeLayerId }
        if (activeLayer?.locked == true) {
            showBanner("${activeLayer.name} is locked")
            return
        }
        if (state.activeTool == ToolType.SMART_PEN) {
            val recognized = SmartShapeRecognizer.recognize(
                points = points,
                layerId = state.activeLayerId,
                colorArgb = state.penColorArgb,
                strokeWidth = state.penStrokeWidth
            )
            if (recognized != null) {
                mutateCurrentPage { page ->
                    page.copy(shapes = page.shapes + recognized)
                }
                showBanner("Smart snapped to ${recognized.kind.label}")
                return
            }
        }
        val stroke = DrawStroke(
            layerId = state.activeLayerId,
            points = points,
            colorArgb = state.penColorArgb,
            strokeWidth = state.penStrokeWidth,
            alpha = state.penAlpha,
            penStyle = state.penStyle
        )
        mutateCurrentPage { page ->
            page.copy(strokes = page.strokes + stroke)
        }
    }

    fun commitShape(startX: Float, startY: Float, endX: Float, endY: Float, overrideKind: ShapeKind? = null) {
        val state = _uiState.value
        val activeLayer = state.currentPage.layers.find { it.id == state.activeLayerId }
        if (activeLayer?.locked == true) {
            showBanner("${activeLayer.name} is locked")
            return
        }
        val shape = BoardShape(
            layerId = state.activeLayerId,
            kind = overrideKind ?: state.activeShapeKind,
            startX = startX,
            startY = startY,
            endX = endX,
            endY = endY,
            colorArgb = state.penColorArgb,
            strokeWidth = state.penStrokeWidth.coerceIn(4f, 14f),
            filled = state.shapeFilled
        )
        mutateCurrentPage { page -> page.copy(shapes = page.shapes + shape) }
        _uiState.update { it.copy(selectedObjectId = shape.id) }
    }

    fun eraseAt(x: Float, y: Float) {
        val state = _uiState.value
        val radius = state.eraserRadius
        val current = state.currentPage
        val unlockedVisibleLayers = current.layers.filter { it.visible && !it.locked }.map { it.id }.toSet()

        val remainingStrokes = current.strokes.filterNot { stroke ->
            stroke.layerId in unlockedVisibleLayers &&
                stroke.points.any { hypot(it.x - x, it.y - y) <= radius + stroke.strokeWidth * 0.5f }
        }
        val remainingShapes = current.shapes.filterNot { shape ->
            shape.layerId in unlockedVisibleLayers && isPointNearShape(x, y, shape, radius)
        }
        if (remainingStrokes.size != current.strokes.size || remainingShapes.size != current.shapes.size) {
            mutateCurrentPage { page ->
                page.copy(strokes = remainingStrokes, shapes = remainingShapes)
            }
        }
    }

    private fun isPointNearShape(x: Float, y: Float, shape: BoardShape, pad: Float): Boolean {
        val l = min(shape.startX, shape.endX) - pad
        val r = max(shape.startX, shape.endX) + pad
        val t = min(shape.startY, shape.endY) - pad
        val b = max(shape.startY, shape.endY) + pad
        return x in l..r && y in t..b
    }

    fun undo() {
        val state = _uiState.value
        val current = state.currentPage
        val undo = undoStacks[current.id] ?: return
        if (undo.isEmpty()) return
        val previous = undo.removeLast()
        redoStacks.getOrPut(current.id) { ArrayDeque() }.addLast(current)
        val newPages = state.pages.toMutableList().apply { this[state.currentPageIndex] = previous }
        _uiState.update { it.copy(pages = newPages) }
        refreshUndoRedoFlags(current.id)
    }

    fun redo() {
        val state = _uiState.value
        val current = state.currentPage
        val redo = redoStacks[current.id] ?: return
        if (redo.isEmpty()) return
        val restored = redo.removeLast()
        undoStacks.getOrPut(current.id) { ArrayDeque() }.addLast(current)
        val newPages = state.pages.toMutableList().apply { this[state.currentPageIndex] = restored }
        _uiState.update { it.copy(pages = newPages) }
        refreshUndoRedoFlags(current.id)
    }

    fun clearCurrentPage() {
        mutateCurrentPage { page ->
            page.copy(
                strokes = emptyList(),
                shapes = emptyList(),
                texts = emptyList(),
                formulas = emptyList(),
                tables = emptyList(),
                images = emptyList()
            )
        }
        _uiState.update { it.copy(selectedObjectId = null) }
        showBanner("Page cleared")
    }

    // ==================== TEXT, FORMULAS, TABLES, IMAGES ====================

    fun addTextToBoard(
        text: String,
        fontSizeSp: Float = 22f,
        bold: Boolean = false,
        isStickyNote: Boolean = false,
        stickyBgArgb: Long = 0xFFFEF08A,
        x: Float = 160f,
        y: Float = 260f
    ) {
        if (text.isBlank()) return
        val item = BoardText(
            layerId = _uiState.value.activeLayerId,
            x = x,
            y = y,
            text = text.trim(),
            colorArgb = if (isStickyNote) 0xFF1E293B else _uiState.value.penColorArgb,
            fontSizeSp = fontSizeSp,
            bold = bold,
            isStickyNote = isStickyNote,
            stickyBgArgb = stickyBgArgb
        )
        mutateCurrentPage { page -> page.copy(texts = page.texts + item) }
        _uiState.update { it.copy(activePanel = ActivePanel.NONE, selectedObjectId = item.id) }
    }

    fun addFormulaToBoard(
        displayLatex: String,
        prefix: String = "",
        numerator: String? = null,
        denominator: String? = null,
        x: Float = 150f,
        y: Float = 240f
    ) {
        if (displayLatex.isBlank() && numerator.isNullOrBlank()) return
        val formula = BoardFormula(
            layerId = _uiState.value.activeLayerId,
            x = x,
            y = y,
            displayLatex = displayLatex,
            prefix = prefix,
            numerator = numerator,
            denominator = denominator,
            colorArgb = _uiState.value.penColorArgb
        )
        mutateCurrentPage { page -> page.copy(formulas = page.formulas + formula) }
        _uiState.update { it.copy(activePanel = ActivePanel.NONE, selectedObjectId = formula.id) }
        showBanner("Formula added — drag, resize, or rotate freely")
    }

    fun addTableToBoard(rows: Int, cols: Int, cells: List<String>) {
        val safeRows = rows.coerceIn(2, 6)
        val safeCols = cols.coerceIn(2, 6)
        val padded = List(safeRows * safeCols) { idx -> cells.getOrElse(idx) { "" } }
        val table = BoardTable(
            layerId = _uiState.value.activeLayerId,
            x = 110f,
            y = 260f,
            width = (safeCols * 145f).coerceIn(280f, 760f),
            height = (safeRows * 74f).coerceIn(160f, 520f),
            rows = safeRows,
            cols = safeCols,
            cells = padded
        )
        mutateCurrentPage { page -> page.copy(tables = page.tables + table) }
        _uiState.update { it.copy(activePanel = ActivePanel.NONE, selectedObjectId = table.id) }
        showBanner("${safeRows}×${safeCols} table inserted")
    }

    fun addImageToBoard(uriOrUrl: String, caption: String = "") {
        val img = BoardImageItem(
            layerId = _uiState.value.activeLayerId,
            x = 140f,
            y = 300f,
            width = 400f,
            height = 280f,
            uriOrUrl = uriOrUrl,
            caption = caption
        )
        mutateCurrentPage { page -> page.copy(images = page.images + img) }
        _uiState.update { it.copy(activePanel = ActivePanel.NONE, selectedObjectId = img.id) }
        showBanner("Image added — drag, resize, or rotate freely")
    }

    // ==================== FULL DRAG, RESIZE, ROTATE, DUPLICATE ====================

    fun snapshotForTransformUndo() {
        val current = _uiState.value.currentPage
        pushUndoSnapshot(current)
        refreshUndoRedoFlags(current.id)
    }

    fun selectObject(id: String?) {
        _uiState.update { it.copy(selectedObjectId = id) }
    }

    fun moveText(id: String, dx: Float, dy: Float) {
        mutateCurrentPage(recordUndo = false) { page ->
            page.copy(texts = page.texts.map { if (it.id == id) it.copy(x = it.x + dx, y = it.y + dy) else it })
        }
    }

    fun rotateText(id: String, newDeg: Float) {
        mutateCurrentPage(recordUndo = false) { page ->
            page.copy(texts = page.texts.map { if (it.id == id) it.copy(rotationDeg = newDeg) else it })
        }
    }

    fun resizeText(id: String, deltaFontSp: Float, dx: Float = 0f, dy: Float = 0f) {
        mutateCurrentPage(recordUndo = false) { page ->
            page.copy(
                texts = page.texts.map {
                    if (it.id == id) it.copy(
                        fontSizeSp = (it.fontSizeSp + deltaFontSp).coerceIn(12f, 72f),
                        x = it.x + dx,
                        y = it.y + dy
                    ) else it
                }
            )
        }
    }

    fun moveFormula(id: String, dx: Float, dy: Float) {
        mutateCurrentPage(recordUndo = false) { page ->
            page.copy(formulas = page.formulas.map { if (it.id == id) it.copy(x = it.x + dx, y = it.y + dy) else it })
        }
    }

    fun rotateFormula(id: String, newDeg: Float) {
        mutateCurrentPage(recordUndo = false) { page ->
            page.copy(formulas = page.formulas.map { if (it.id == id) it.copy(rotationDeg = newDeg) else it })
        }
    }

    fun scaleFormula(id: String, deltaScale: Float, dx: Float = 0f, dy: Float = 0f) {
        mutateCurrentPage(recordUndo = false) { page ->
            page.copy(
                formulas = page.formulas.map {
                    if (it.id == id) it.copy(
                        scale = (it.scale + deltaScale).coerceIn(0.55f, 2.8f),
                        x = it.x + dx,
                        y = it.y + dy
                    ) else it
                }
            )
        }
    }

    fun moveTable(id: String, dx: Float, dy: Float) {
        mutateCurrentPage(recordUndo = false) { page ->
            page.copy(tables = page.tables.map { if (it.id == id) it.copy(x = it.x + dx, y = it.y + dy) else it })
        }
    }

    fun rotateTable(id: String, newDeg: Float) {
        mutateCurrentPage(recordUndo = false) { page ->
            page.copy(tables = page.tables.map { if (it.id == id) it.copy(rotationDeg = newDeg) else it })
        }
    }

    fun resizeTable(id: String, dw: Float, dh: Float, dx: Float = 0f, dy: Float = 0f) {
        mutateCurrentPage(recordUndo = false) { page ->
            page.copy(
                tables = page.tables.map {
                    if (it.id == id) it.copy(
                        width = (it.width + dw).coerceIn(200f, 960f),
                        height = (it.height + dh).coerceIn(110f, 800f),
                        x = it.x + dx,
                        y = it.y + dy
                    ) else it
                }
            )
        }
    }

    fun moveImage(id: String, dx: Float, dy: Float) {
        mutateCurrentPage(recordUndo = false) { page ->
            page.copy(images = page.images.map { if (it.id == id) it.copy(x = it.x + dx, y = it.y + dy) else it })
        }
    }

    fun rotateImage(id: String, newDeg: Float) {
        mutateCurrentPage(recordUndo = false) { page ->
            page.copy(images = page.images.map { if (it.id == id) it.copy(rotationDeg = newDeg) else it })
        }
    }

    fun resizeImage(id: String, dw: Float, dh: Float, dx: Float = 0f, dy: Float = 0f) {
        mutateCurrentPage(recordUndo = false) { page ->
            page.copy(
                images = page.images.map {
                    if (it.id == id) it.copy(
                        width = (it.width + dw).coerceIn(110f, 1080f),
                        height = (it.height + dh).coerceIn(90f, 1080f),
                        x = it.x + dx,
                        y = it.y + dy
                    ) else it
                }
            )
        }
    }

    fun moveShape(id: String, dx: Float, dy: Float) {
        mutateCurrentPage(recordUndo = false) { page ->
            page.copy(
                shapes = page.shapes.map {
                    if (it.id == id) it.copy(
                        startX = it.startX + dx,
                        startY = it.startY + dy,
                        endX = it.endX + dx,
                        endY = it.endY + dy
                    ) else it
                }
            )
        }
    }

    fun rotateShape(id: String, newDeg: Float) {
        mutateCurrentPage(recordUndo = false) { page ->
            page.copy(shapes = page.shapes.map { if (it.id == id) it.copy(rotationDeg = newDeg) else it })
        }
    }

    fun resizeShape(id: String, dLeft: Float, dTop: Float, dRight: Float, dBottom: Float) {
        mutateCurrentPage(recordUndo = false) { page ->
            page.copy(
                shapes = page.shapes.map { sh ->
                    if (sh.id != id) sh else {
                        val minX = min(sh.startX, sh.endX)
                        val maxX = max(sh.startX, sh.endX)
                        val minY = min(sh.startY, sh.endY)
                        val maxY = max(sh.startY, sh.endY)

                        var newMinX = minX + dLeft
                        var newMaxX = maxX + dRight
                        var newMinY = minY + dTop
                        var newMaxY = maxY + dBottom

                        if (newMaxX - newMinX < 36f) {
                            if (dLeft != 0f) newMinX = newMaxX - 36f else newMaxX = newMinX + 36f
                        }
                        if (newMaxY - newMinY < 36f) {
                            if (dTop != 0f) newMinY = newMaxY - 36f else newMaxY = newMinY + 36f
                        }

                        val startIsLeft = sh.startX <= sh.endX
                        val startIsTop = sh.startY <= sh.endY
                        sh.copy(
                            startX = if (startIsLeft) newMinX else newMaxX,
                            endX = if (startIsLeft) newMaxX else newMinX,
                            startY = if (startIsTop) newMinY else newMaxY,
                            endY = if (startIsTop) newMaxY else newMinY
                        )
                    }
                }
            )
        }
    }

    fun scaleShapeUniform(id: String, zoomFactor: Float) {
        val factor = zoomFactor.coerceIn(0.85f, 1.15f)
        mutateCurrentPage(recordUndo = false) { page ->
            page.copy(
                shapes = page.shapes.map { sh ->
                    if (sh.id != id) sh else {
                        val cx = (sh.startX + sh.endX) / 2f
                        val cy = (sh.startY + sh.endY) / 2f
                        val halfW = ((sh.endX - sh.startX) / 2f * factor)
                        val halfH = ((sh.endY - sh.startY) / 2f * factor)
                        if (kotlin.math.abs(halfW) < 18f && kotlin.math.abs(halfH) < 18f) sh
                        else sh.copy(
                            startX = cx - halfW,
                            endX = cx + halfW,
                            startY = cy - halfH,
                            endY = cy + halfH
                        )
                    }
                }
            )
        }
    }

    fun duplicateObject(id: String) {
        val offset = 36f
        var newId: String? = null
        mutateCurrentPage { page ->
            val shape = page.shapes.find { it.id == id }
            if (shape != null) {
                val copy = shape.copy(
                    id = UUID.randomUUID().toString(),
                    startX = shape.startX + offset,
                    startY = shape.startY + offset,
                    endX = shape.endX + offset,
                    endY = shape.endY + offset
                )
                newId = copy.id
                return@mutateCurrentPage page.copy(shapes = page.shapes + copy)
            }
            val txt = page.texts.find { it.id == id }
            if (txt != null) {
                val copy = txt.copy(id = UUID.randomUUID().toString(), x = txt.x + offset, y = txt.y + offset)
                newId = copy.id
                return@mutateCurrentPage page.copy(texts = page.texts + copy)
            }
            val formula = page.formulas.find { it.id == id }
            if (formula != null) {
                val copy = formula.copy(id = UUID.randomUUID().toString(), x = formula.x + offset, y = formula.y + offset)
                newId = copy.id
                return@mutateCurrentPage page.copy(formulas = page.formulas + copy)
            }
            val table = page.tables.find { it.id == id }
            if (table != null) {
                val copy = table.copy(id = UUID.randomUUID().toString(), x = table.x + offset, y = table.y + offset)
                newId = copy.id
                return@mutateCurrentPage page.copy(tables = page.tables + copy)
            }
            val img = page.images.find { it.id == id }
            if (img != null) {
                val copy = img.copy(id = UUID.randomUUID().toString(), x = img.x + offset, y = img.y + offset)
                newId = copy.id
                return@mutateCurrentPage page.copy(images = page.images + copy)
            }
            page
        }
        if (newId != null) {
            _uiState.update { it.copy(selectedObjectId = newId) }
            showBanner("Duplicated item")
        }
    }

    fun deleteObject(id: String) {
        mutateCurrentPage { page ->
            page.copy(
                shapes = page.shapes.filterNot { it.id == id },
                texts = page.texts.filterNot { it.id == id },
                formulas = page.formulas.filterNot { it.id == id },
                tables = page.tables.filterNot { it.id == id },
                images = page.images.filterNot { it.id == id }
            )
        }
        _uiState.update { it.copy(selectedObjectId = null) }
    }

    // ==================== LAYERS ====================

    fun addLayer() {
        val current = _uiState.value.currentPage
        val newLayer = BoardLayer(name = "Layer ${current.layers.size + 1}")
        mutateCurrentPage { page -> page.copy(layers = page.layers + newLayer) }
        _uiState.update { it.copy(activeLayerId = newLayer.id) }
    }

    fun selectLayer(layerId: String) {
        _uiState.update { it.copy(activeLayerId = layerId) }
    }

    fun toggleLayerVisibility(layerId: String) {
        mutateCurrentPage { page ->
            page.copy(layers = page.layers.map { if (it.id == layerId) it.copy(visible = !it.visible) else it })
        }
    }

    fun toggleLayerLock(layerId: String) {
        mutateCurrentPage { page ->
            page.copy(layers = page.layers.map { if (it.id == layerId) it.copy(locked = !it.locked) else it })
        }
    }

    fun deleteLayer(layerId: String) {
        val current = _uiState.value.currentPage
        if (current.layers.size <= 1) {
            showBanner("At least one layer is required")
            return
        }
        val remaining = current.layers.filterNot { it.id == layerId }
        mutateCurrentPage { page ->
            page.copy(
                layers = remaining,
                strokes = page.strokes.filterNot { it.layerId == layerId },
                shapes = page.shapes.filterNot { it.layerId == layerId },
                texts = page.texts.filterNot { it.layerId == layerId },
                formulas = page.formulas.filterNot { it.layerId == layerId },
                tables = page.tables.filterNot { it.layerId == layerId },
                images = page.images.filterNot { it.layerId == layerId }
            )
        }
        if (_uiState.value.activeLayerId == layerId) {
            _uiState.update { it.copy(activeLayerId = remaining.first().id) }
        }
    }

    // ==================== MULTI-PAGE DECK & PDF ====================

    fun addNewPage(context: Context? = null) {
        val currentBg = _uiState.value.currentPage.backgroundColorArgb
        val currentGrid = _uiState.value.currentPage.gridPattern
        val newPage = BoardPage(backgroundColorArgb = currentBg, gridPattern = currentGrid)
        _uiState.update { state ->
            val updated = state.pages + newPage
            state.copy(
                pages = updated,
                currentPageIndex = updated.lastIndex,
                activeLayerId = newPage.layers.first().id,
                selectedObjectId = null,
                currentPdfBitmap = null
            )
        }
        refreshUndoRedoFlags(newPage.id)
        if (context != null) loadPdfBitmapIfNeeded(context)
        showBanner("Page ${_uiState.value.pages.size} added")
    }

    fun switchToPage(index: Int, context: Context) {
        val state = _uiState.value
        val clamped = index.coerceIn(0, state.pages.lastIndex)
        val target = state.pages[clamped]
        _uiState.update {
            it.copy(
                currentPageIndex = clamped,
                activeLayerId = target.layers.firstOrNull()?.id ?: "layer_default",
                selectedObjectId = null
            )
        }
        refreshUndoRedoFlags(target.id)
        loadPdfBitmapIfNeeded(context)
    }

    fun deleteCurrentPage(context: Context) {
        val state = _uiState.value
        if (state.pages.size <= 1) {
            clearCurrentPage()
            return
        }
        val newPages = state.pages.toMutableList().apply { removeAt(state.currentPageIndex) }
        val nextIndex = state.currentPageIndex.coerceAtMost(newPages.lastIndex)
        _uiState.update {
            it.copy(
                pages = newPages,
                currentPageIndex = nextIndex,
                activeLayerId = newPages[nextIndex].layers.first().id,
                selectedObjectId = null
            )
        }
        refreshUndoRedoFlags(newPages[nextIndex].id)
        loadPdfBitmapIfNeeded(context)
    }

    fun importPdfFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val pageCount = withContext(Dispatchers.IO) {
                runCatching {
                    try {
                        context.contentResolver.takePersistableUriPermission(
                            uri,
                            android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    } catch (_: SecurityException) {
                    }
                    context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                        PdfRenderer(pfd).use { renderer -> renderer.pageCount }
                    } ?: 0
                }.getOrDefault(0)
            }
            if (pageCount <= 0) {
                showBanner("Unable to open PDF document")
                return@launch
            }
            val limit = pageCount.coerceAtMost(20)
            val pdfPages = List(limit) { i ->
                BoardPage(
                    backgroundColorArgb = 0xFFFFFFFF,
                    gridPattern = GridPattern.NONE,
                    pdfUriString = uri.toString(),
                    pdfPageIndex = i
                )
            }
            _uiState.update {
                it.copy(
                    boardTitle = "PDF Lesson ($limit pages)",
                    pages = pdfPages,
                    currentPageIndex = 0,
                    activeLayerId = pdfPages.first().layers.first().id,
                    showPdfQuickDock = true,
                    activePanel = ActivePanel.NONE
                )
            }
            loadPdfBitmapIfNeeded(context)
            showBanner("Imported $limit PDF page(s) — ready to annotate")
        }
    }

    fun loadSampleBiologyPdf() {
        val samplePages = listOf(
            BoardPage(
                backgroundColorArgb = 0xFFFFFFFF,
                gridPattern = GridPattern.NONE,
                builtInSlideKey = "photosynthesis_1"
            ),
            BoardPage(
                backgroundColorArgb = 0xFFFFFFFF,
                gridPattern = GridPattern.NONE,
                builtInSlideKey = "photosynthesis_2"
            )
        )
        _uiState.update {
            it.copy(
                boardTitle = "Chapter 6 · Photosynthesis",
                pages = samplePages,
                currentPageIndex = 0,
                activeLayerId = samplePages.first().layers.first().id,
                currentPdfBitmap = null,
                showPdfQuickDock = true,
                activePanel = ActivePanel.NONE
            )
        }
        showBanner("Sample Biology PDF loaded (2 pages)")
    }

    fun loadPdfBitmapIfNeeded(context: Context) {
        val page = _uiState.value.currentPage
        val uriStr = page.pdfUriString
        if (uriStr == null) {
            _uiState.update { it.copy(currentPdfBitmap = null) }
            return
        }
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) {
                runCatching {
                    val uri = Uri.parse(uriStr)
                    context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                        PdfRenderer(pfd).use { renderer ->
                            val safeIndex = page.pdfPageIndex.coerceIn(0, renderer.pageCount - 1)
                            renderer.openPage(safeIndex).use { pdfPage ->
                                val scale = 2
                                val bitmap = Bitmap.createBitmap(
                                    (pdfPage.width * scale).coerceIn(400, 1800),
                                    (pdfPage.height * scale).coerceIn(400, 2400),
                                    Bitmap.Config.ARGB_8888
                                )
                                bitmap.eraseColor(android.graphics.Color.WHITE)
                                pdfPage.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                bitmap
                            }
                        }
                    }
                }.getOrNull()
            }
            _uiState.update { it.copy(currentPdfBitmap = bmp) }
        }
    }

    fun togglePdfQuickDock() {
        _uiState.update { it.copy(showPdfQuickDock = !it.showPdfQuickDock) }
    }

    // ==================== GEOMETRY BOX & CLASSROOM WIDGETS ====================

    fun toggleGeometryTool(tool: GeometryToolType) {
        _uiState.update { state ->
            val updated = state.activeGeometryTools.toMutableSet()
            if (!updated.add(tool)) updated.remove(tool)
            state.copy(activeGeometryTools = updated)
        }
    }

    fun closeGeometryTool(tool: GeometryToolType) {
        _uiState.update { it.copy(activeGeometryTools = it.activeGeometryTools - tool) }
    }

    fun toggleCalculatorWidget() {
        _uiState.update { it.copy(showCalculatorWidget = !it.showCalculatorWidget, activePanel = ActivePanel.NONE) }
    }

    fun toggleTimerWidget() {
        _uiState.update { it.copy(showTimerWidget = !it.showTimerWidget, activePanel = ActivePanel.NONE) }
    }

    fun toggleVideoWidget(videoUri: String? = null) {
        _uiState.update {
            it.copy(
                showVideoWidget = if (videoUri != null) true else !it.showVideoWidget,
                videoUriString = videoUri ?: it.videoUriString,
                activePanel = ActivePanel.NONE
            )
        }
    }

    // ==================== LESSON RECORDER & LIVE CLASS ====================

    fun setRecordVoice(enabled: Boolean) {
        _uiState.update { it.copy(recordVoiceEnabled = enabled) }
    }

    fun setFaceCamEnabled(enabled: Boolean) {
        _uiState.update { it.copy(faceCamEnabled = enabled) }
    }

    fun setFaceCamRound(round: Boolean) {
        _uiState.update { it.copy(faceCamRound = round) }
    }

    fun setRecordingQuality(quality: String) {
        _uiState.update { it.copy(recordingQuality = quality) }
    }

    fun startRecording() {
        recordTimerJob?.cancel()
        _uiState.update {
            it.copy(
                isRecording = true,
                isRecordingPaused = false,
                recordingSeconds = 0,
                activePanel = ActivePanel.NONE
            )
        }
        recordTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _uiState.update { st ->
                    if (st.isRecording && !st.isRecordingPaused) {
                        st.copy(recordingSeconds = st.recordingSeconds + 1)
                    } else st
                }
            }
        }
        showBanner("Lesson recording started (${_uiState.value.recordingQuality})")
    }

    fun togglePauseRecording() {
        _uiState.update { it.copy(isRecordingPaused = !it.isRecordingPaused) }
    }

    fun stopRecording() {
        val elapsed = _uiState.value.recordingSeconds
        recordTimerJob?.cancel()
        _uiState.update { it.copy(isRecording = false, isRecordingPaused = false, recordingSeconds = 0) }
        val mins = elapsed / 60
        val secs = elapsed % 60
        showBanner("Lesson session stopped (%d:%02d)".format(mins, secs))
    }

    fun toggleLivePresenterBar(enabled: Boolean) {
        _uiState.update {
            it.copy(
                showLivePresenterBar = enabled,
                liveStudentPreview = false,
                activePanel = ActivePanel.NONE
            )
        }
    }

    fun toggleLiveMic() {
        _uiState.update { it.copy(liveMicMuted = !it.liveMicMuted) }
    }

    fun toggleLiveCamera() {
        _uiState.update {
            val next = !it.liveCameraOn
            it.copy(liveCameraOn = next, faceCamEnabled = next)
        }
    }

    fun toggleLiveStudentPreview() {
        _uiState.update { it.copy(liveStudentPreview = !it.liveStudentPreview) }
    }

    // ==================== WIKIMEDIA IMAGE SEARCH ====================

    fun searchImages(query: String) {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(imageSearchState = ImageSearchUiState.Loading) }
            val result = imageSearchRepository.searchEducationalImages(cleaned)
            result.fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(imageSearchState = ImageSearchUiState.Success(cleaned, list))
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            imageSearchState = ImageSearchUiState.Error(
                                err.localizedMessage ?: "Image search failed. Check connection."
                            )
                        )
                    }
                }
            )
        }
    }

    // ==================== AI OCR SCANNER (PLACEHOLDER REPO) ====================

    fun runOcrScan(bitmap: Bitmap?, sourceLabel: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(ocrState = OcrUiState.Scanning) }
            runCatching {
                aiRepository.recognizeHandwriting(bitmap, sourceLabel)
            }.fold(
                onSuccess = { res ->
                    boardRepository.saveOcrScan(sourceLabel, res.extractedText, res.isSamplePreview)
                    _uiState.update { it.copy(ocrState = OcrUiState.Ready(res)) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(ocrState = OcrUiState.Error(err.localizedMessage ?: "OCR failed"))
                    }
                }
            )
        }
    }

    fun resetOcrState() {
        _uiState.update { it.copy(ocrState = OcrUiState.Idle) }
    }

    fun deleteOcrHistoryItem(id: Long) {
        viewModelScope.launch { boardRepository.deleteOcrScan(id) }
    }

    // ==================== LOCAL ROOM PERSISTENCE ====================

    fun saveCurrentBoard(customTitle: String? = null) {
        viewModelScope.launch {
            val st = _uiState.value
            val titleToSave = customTitle?.takeIf { it.isNotBlank() } ?: st.boardTitle
            boardRepository.saveBoard(st.boardId, titleToSave, st.pages)
            _uiState.update { it.copy(boardTitle = titleToSave) }
            showBanner("Saved \"$titleToSave\" locally")
        }
    }

    fun openSavedBoard(boardId: String, context: Context) {
        viewModelScope.launch {
            val loaded = boardRepository.loadBoardPages(boardId) ?: return@launch
            val (title, pages) = loaded
            undoStacks.clear()
            redoStacks.clear()
            _uiState.update {
                it.copy(
                    boardId = boardId,
                    boardTitle = title,
                    pages = pages,
                    currentPageIndex = 0,
                    activeLayerId = pages.first().layers.firstOrNull()?.id ?: "layer_default",
                    showBoardsGallery = false,
                    activePanel = ActivePanel.NONE,
                    selectedObjectId = null,
                    canUndo = false,
                    canRedo = false
                )
            }
            loadPdfBitmapIfNeeded(context)
            showBanner("Opened \"$title\"")
        }
    }

    fun createNewBoard() {
        undoStacks.clear()
        redoStacks.clear()
        val firstPage = BoardPage()
        _uiState.update {
            it.copy(
                boardId = UUID.randomUUID().toString(),
                boardTitle = "Untitled Board",
                pages = listOf(firstPage),
                currentPageIndex = 0,
                activeLayerId = firstPage.layers.first().id,
                showBoardsGallery = false,
                activePanel = ActivePanel.NONE,
                selectedObjectId = null,
                currentPdfBitmap = null,
                showPdfQuickDock = false,
                canUndo = false,
                canRedo = false
            )
        }
        showBanner("Created new whiteboard")
    }

    fun deleteSavedBoard(boardId: String) {
        viewModelScope.launch {
            boardRepository.deleteBoard(boardId)
            showBanner("Board deleted")
        }
    }

    class Factory(
        private val boardRepository: BoardRepository,
        private val aiRepository: AiRepository,
        private val imageSearchRepository: ImageSearchRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return WhiteboardViewModel(boardRepository, aiRepository, imageSearchRepository) as T
        }
    }
}
