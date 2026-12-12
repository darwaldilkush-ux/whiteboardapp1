package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.OcrScanEntity
import com.example.model.BoardPage
import com.example.ui.theme.CobaltLight
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CoralRecord
import com.example.ui.theme.EmeraldChalk
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SlateDark
import com.example.ui.whiteboard.ImageSearchUiState
import com.example.ui.whiteboard.OcrUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImageSearchPanel(
    searchState: ImageSearchUiState,
    onSearch: (String) -> Unit,
    onAddImageUrl: (String, String) -> Unit,
    onPickLocalPhoto: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("solar system") }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 470.dp)
            .testTag("image_search_panel")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF0891B2))
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text("Image Search & Gallery", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close image search")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search Wikimedia diagrams…") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch(query) }),
                    trailingIcon = {
                        IconButton(onClick = { onSearch(query) }, modifier = Modifier.testTag("run_image_search")) {
                            Icon(Icons.Default.Search, contentDescription = "Search")
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = onPickLocalPhoto,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                    modifier = Modifier.testTag("pick_gallery_photo_btn")
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = "Pick from device", modifier = Modifier.size(20.dp))
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("solar system", "photosynthesis", "human heart", "periodic table").forEach { topic ->
                    FilterChip(
                        selected = query.equals(topic, ignoreCase = true),
                        onClick = {
                            query = topic
                            onSearch(topic)
                        },
                        label = { Text(topic, fontSize = 11.sp) }
                    )
                }
            }

            when (searchState) {
                ImageSearchUiState.Idle -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxWidth().height(120.dp)
                    ) {
                        Button(onClick = { onSearch(query) }) {
                            Text("Search \"$query\"")
                        }
                    }
                }
                ImageSearchUiState.Loading -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxWidth().height(160.dp)
                    ) {
                        CircularProgressIndicator()
                    }
                }
                is ImageSearchUiState.Error -> {
                    Text(
                        text = searchState.message,
                        color = CoralRecord,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
                is ImageSearchUiState.Success -> {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("${searchState.items.size} results", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Tap + to add", style = MaterialTheme.typography.labelMedium, color = Color(0xFF0891B2))
                    }
                    if (searchState.items.isEmpty()) {
                        Text("No diagrams matched \"${searchState.query}\". Try another topic.", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.heightIn(max = 240.dp)
                        ) {
                            items(searchState.items, key = { it.pageId }) { item ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Column {
                                        Box(modifier = Modifier.fillMaxWidth().height(86.dp)) {
                                            AsyncImage(
                                                model = item.thumbnailUrl,
                                                contentDescription = item.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxWidth().height(86.dp)
                                            )
                                            IconButton(
                                                onClick = { onAddImageUrl(item.fullUrl, item.title) },
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(4.dp)
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFF0891B2))
                                            ) {
                                                Icon(Icons.Default.Add, contentDescription = "Add image to board", tint = Color.White, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        Text(
                                            text = item.title,
                                            fontSize = 11.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OcrScannerPanel(
    ocrState: OcrUiState,
    history: List<OcrScanEntity>,
    rewardCredits: Int,
    onWatchRewardedAd: () -> Unit,
    onScanCanvas: () -> Unit,
    onTakePhoto: () -> Unit,
    onPickGallery: () -> Unit,
    onInsertTextToBoard: (String) -> Unit,
    onDeleteHistory: (Long) -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showHistory by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 14.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 500.dp)
            .testTag("ocr_scanner_panel")
    ) {
        Column {
            // Dark studio OCR header matching Image 8
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SlateDark)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(CobaltPrimary)
                ) {
                    Icon(Icons.Default.DocumentScanner, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Handwriting to Text", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("AI OCR Scanner · $rewardCredits bonus credits", color = Color(0xFFFBBF24), fontSize = 12.sp)
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Close OCR scanner", tint = Color.White)
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(14.dp)
            ) {
                // Explicit Firebase requirement notice per declined Firebase rule
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFEF3C7),
                    border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(10.dp)
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFFB45309), modifier = Modifier.size(18.dp))
                        Text(
                            text = stringResource(R.string.ocr_firebase_notice),
                            color = Color(0xFF78350F),
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                }

                when (ocrState) {
                    OcrUiState.Scanning -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(12.dp))
                            Text("Analyzing handwriting…", style = MaterialTheme.typography.titleSmall)
                        }
                    }

                    is OcrUiState.Ready -> {
                        var editableResult by remember(ocrState.result) { mutableStateOf(ocrState.result.extractedText) }
                        Text(ocrState.result.confidenceNote, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedTextField(
                            value = editableResult,
                            onValueChange = { editableResult = it },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = onReset, modifier = Modifier.weight(1f)) {
                                Text("Scan Another")
                            }
                            Button(
                                onClick = {
                                    onInsertTextToBoard(editableResult)
                                    onReset()
                                },
                                modifier = Modifier.weight(1.3f).testTag("ocr_insert_board_btn")
                            ) {
                                Text("Insert on Board")
                            }
                        }
                    }

                    is OcrUiState.Error -> {
                        Text(ocrState.message, color = CoralRecord)
                        OutlinedButton(onClick = onReset) { Text("Try Again") }
                    }

                    OcrUiState.Idle -> {
                        if (showHistory) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Scan History (${history.size})", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                OutlinedButton(onClick = { showHistory = false }) { Text("Back") }
                            }
                            if (history.isEmpty()) {
                                Text("No scans saved yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.heightIn(max = 200.dp)
                                ) {
                                    items(history, key = { it.id }) { scan ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.fillMaxWidth().clickable {
                                                onInsertTextToBoard(scan.extractedText)
                                            }
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(10.dp)
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(scan.sourceLabel, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CobaltPrimary)
                                                    Text(scan.extractedText, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                }
                                                IconButton(onClick = { onDeleteHistory(scan.id) }) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Delete scan", tint = CoralRecord, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            OcrOptionButton(Icons.Default.Draw, "Scan Current Whiteboard", onClick = onScanCanvas, tag = "ocr_scan_canvas")
                            OcrOptionButton(Icons.Default.CameraAlt, "Take Photo", onClick = onTakePhoto, tag = "ocr_take_photo")
                            OcrOptionButton(Icons.Default.Image, "Choose from Gallery", onClick = onPickGallery, tag = "ocr_pick_gallery")
                            OcrOptionButton(Icons.Default.History, "Scan History (${history.size})", onClick = { showHistory = true }, tag = "ocr_history_btn")
                            OcrOptionButton(Icons.Default.PlayCircle, "Watch Ad (+10 Bonus Credits)", onClick = onWatchRewardedAd, tag = "ocr_watch_rewarded_ad_btn")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OcrOptionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = CobaltPrimary, modifier = Modifier.size(22.dp))
            Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun ScreenRecorderPanel(
    recordVoice: Boolean,
    faceCamEnabled: Boolean,
    faceCamRound: Boolean,
    quality: String,
    isRecording: Boolean,
    onToggleVoice: (Boolean) -> Unit,
    onToggleFaceCam: (Boolean) -> Unit,
    onSetFaceCamRound: (Boolean) -> Unit,
    onSetQuality: (String) -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 14.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.fillMaxWidth().testTag("screen_recorder_panel")
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(Color(0xFFFFE4E6), Color(0xFFFFF1F2))))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Icon(Icons.Default.FiberManualRecord, contentDescription = null, tint = CoralRecord, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text("Lesson Recorder", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF881337), modifier = Modifier.weight(1f))
                IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close recorder", tint = Color(0xFF881337))
                }
            }

            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Mic, contentDescription = null, tint = CoralRecord, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Record my voice", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Switch(checked = recordVoice, onCheckedChange = onToggleVoice)
                }

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Videocam, contentDescription = null, tint = CoralRecord, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Face cam bubble", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Switch(checked = faceCamEnabled, onCheckedChange = onToggleFaceCam)
                }

                if (faceCamEnabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FilterChip(
                            selected = faceCamRound,
                            onClick = { onSetFaceCamRound(true) },
                            label = { Text("Round") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = !faceCamRound,
                            onClick = { onSetFaceCamRound(false) },
                            label = { Text("Square") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text("Video quality", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("480p", "720p", "1080p").forEach { q ->
                        val active = quality == q
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) CoralRecord else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSetQuality(q) }
                        ) {
                            Text(
                                text = q,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(vertical = 8.dp).align(Alignment.CenterVertically),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }

                Button(
                    onClick = { if (isRecording) onStopRecording() else onStartRecording() },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralRecord),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("start_stop_recording_btn")
                ) {
                    Text(
                        text = if (isRecording) "Stop Recording" else "Start Recording",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
fun PdfToolsPanel(
    showQuickDock: Boolean,
    onImportPdf: () -> Unit,
    onLoadSamplePdf: () -> Unit,
    onToggleQuickDock: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    PanelCard(title = "Teach on PDFs", onClose = onClose, modifier = modifier.testTag("pdf_tools_panel")) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onImportPdf,
                modifier = Modifier.fillMaxWidth().testTag("import_pdf_btn")
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Import PDF from Device")
            }
            OutlinedButton(
                onClick = onLoadSamplePdf,
                modifier = Modifier.fillMaxWidth().testTag("load_sample_pdf_btn")
            ) {
                Text("Load Sample Biology PDF (Photosynthesis)")
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Floating Highlighter Dock", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Switch(checked = showQuickDock, onCheckedChange = { onToggleQuickDock() })
            }
        }
    }
}

@Composable
fun LiveClassPanel(
    roomCode: String,
    presenterActive: Boolean,
    onStartPresenter: () -> Unit,
    onStopPresenter: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    PanelCard(title = "Live Class Presenter", onClose = onClose, modifier = modifier.testTag("live_class_panel")) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFFEF3C7),
                border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(10.dp)
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFFB45309), modifier = Modifier.size(18.dp))
                    Text(
                        text = stringResource(R.string.live_class_firebase_notice),
                        color = Color(0xFF78350F),
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SlateDark,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Sensors, contentDescription = null, tint = Color(0xFF22C55E))
                        Text("Room Code", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                    Text(roomCode, color = Color(0xFF22C55E), fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }
            Button(
                onClick = { if (presenterActive) onStopPresenter() else onStartPresenter() },
                colors = ButtonDefaults.buttonColors(containerColor = if (presenterActive) CoralRecord else EmeraldChalk),
                modifier = Modifier.fillMaxWidth().testTag("toggle_live_presenter_btn")
            ) {
                Text(if (presenterActive) "End Presenter Overlay" else "Start Presenter Mode")
            }
        }
    }
}

@Composable
fun PageManagerPanel(
    pages: List<BoardPage>,
    currentIndex: Int,
    onSelectPage: (Int) -> Unit,
    onAddPage: () -> Unit,
    onDeleteCurrentPage: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    PanelCard(title = "Pages (${currentIndex + 1} / ${pages.size})", onClose = onClose, modifier = modifier.testTag("page_manager_panel")) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                pages.forEachIndexed { idx, page ->
                    val selected = idx == currentIndex
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(page.backgroundColorArgb),
                        border = BorderStroke(if (selected) 2.5.dp else 1.dp, if (selected) CobaltPrimary else MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .size(width = 58.dp, height = 74.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectPage(idx) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${idx + 1}",
                                fontWeight = FontWeight.Bold,
                                color = if (page.backgroundColorArgb == 0xFF1B2028L || page.backgroundColorArgb == 0xFF0E8A5FL) Color.White else Color(0xFF0F172A)
                            )
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = onAddPage, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Page")
                }
                if (pages.size > 1) {
                    OutlinedButton(
                        onClick = onDeleteCurrentPage,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralRecord),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Delete Page")
                    }
                }
            }
        }
    }
}
