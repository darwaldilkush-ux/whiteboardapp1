package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BoardLayer
import com.example.model.GeometryToolType
import com.example.model.GridPattern
import com.example.model.PenStyle
import com.example.ui.theme.BoardChalkGreen
import com.example.ui.theme.BoardSkyTint
import com.example.ui.theme.BoardSlateBlack
import com.example.ui.theme.BoardSoftBlush
import com.example.ui.theme.BoardSoftMint
import com.example.ui.theme.BoardWarmCream
import com.example.ui.theme.BoardWhite
import com.example.ui.theme.CobaltLight
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CoralRecord
import com.example.ui.theme.JetBrainsMonoFontFamily

private val InkSwatches = listOf(
    0xFF111827L, 0xFFFFFFFFL, 0xFFE51D2EL, 0xFFF97316L, 0xFFFACC15L,
    0xFF16C60CL, 0xFF1D4ED8L, 0xFFE91EE9L, 0xFF06B6D4L, 0xFF7C3AEDL
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PenSettingsPanel(
    selectedColorArgb: Long,
    strokeWidth: Float,
    alpha: Float,
    penStyle: PenStyle,
    onSelectColor: (Long) -> Unit,
    onStrokeWidthChange: (Float) -> Unit,
    onAlphaChange: (Float) -> Unit,
    onSelectStyle: (PenStyle) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    PanelCard(title = "Pen & Ink", onClose = onClose, modifier = modifier.testTag("pen_settings_panel")) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PenStyle.entries.forEach { style ->
                FilterChip(
                    selected = penStyle == style,
                    onClick = { onSelectStyle(style) },
                    label = { Text(style.name.lowercase().replaceFirstChar { it.uppercase() }, fontSize = 12.sp) }
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("Ink Color", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            InkSwatches.forEach { argb ->
                val selected = argb == selectedColorArgb
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) CobaltPrimary else Color(0xFFCBD5E1),
                            shape = CircleShape
                        )
                        .clickable { onSelectColor(argb) }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("Thickness: ${strokeWidth.toInt()} px", style = MaterialTheme.typography.labelLarge)
        Slider(value = strokeWidth, onValueChange = onStrokeWidthChange, valueRange = 2f..36f)
        Text("Opacity: ${(alpha * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
        Slider(value = alpha, onValueChange = onAlphaChange, valueRange = 0.2f..1f)
    }
}

@Composable
fun EraserSettingsPanel(
    eraserRadius: Float,
    onRadiusChange: (Float) -> Unit,
    onClearPage: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    PanelCard(title = "Eraser", onClose = onClose, modifier = modifier.testTag("eraser_settings_panel")) {
        Text("Eraser Radius: ${eraserRadius.toInt()} px", style = MaterialTheme.typography.labelLarge)
        Slider(value = eraserRadius, onValueChange = onRadiusChange, valueRange = 14f..72f)
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                onClearPage()
                onClose()
            },
            colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralRecord),
            border = BorderStroke(1.dp, CoralRecord.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Clear Entire Page")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BoardBackgroundPanel(
    currentBgArgb: Long,
    currentGrid: GridPattern,
    onSelectBg: (Long) -> Unit,
    onSelectGrid: (GridPattern) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val boards = listOf(
        "White" to BoardWhite.value.toLong().ushr(32),
        "Chalk" to BoardChalkGreen.value.toLong().ushr(32),
        "Dark" to BoardSlateBlack.value.toLong().ushr(32),
        "Blush" to BoardSoftBlush.value.toLong().ushr(32),
        "Mint" to BoardSoftMint.value.toLong().ushr(32),
        "Cream" to BoardWarmCream.value.toLong().ushr(32),
        "Sky" to BoardSkyTint.value.toLong().ushr(32)
    )
    val boardHexList = listOf(
        "White" to 0xFFFFFFFFL,
        "Chalk" to 0xFF0E8A5FL,
        "Slate" to 0xFF1B2028L,
        "Blush" to 0xFFFCE2E6L,
        "Mint" to 0xFFD9F3DCL,
        "Cream" to 0xFFFFF8E7L,
        "Sky" to 0xFFE6F2FFL
    )
    if (boards.isEmpty()) Unit

    PanelCard(title = "Board Surface & Grid", onClose = onClose, modifier = modifier.testTag("board_bg_panel")) {
        Text("Background Color", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            boardHexList.forEach { (name, argb) ->
                val selected = currentBgArgb == argb
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(argb))
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) CobaltPrimary else Color(0xFFCBD5E1),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { onSelectBg(argb) }
                    )
                    Text(name, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("Grid & Ruling", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            GridPattern.entries.forEach { grid ->
                FilterChip(
                    selected = currentGrid == grid,
                    onClick = { onSelectGrid(grid) },
                    label = { Text(grid.displayName, fontSize = 12.sp) }
                )
            }
        }
    }
}

@Composable
fun TextComposerPanel(
    onAddText: (String, Float, Boolean, Boolean, Long) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var text by remember { mutableStateOf("") }
    var fontSize by remember { mutableStateOf(22f) }
    var bold by remember { mutableStateOf(false) }
    var sticky by remember { mutableStateOf(false) }
    var stickyBg by remember { mutableStateOf(0xFFFEF08AL) }

    PanelCard(title = "Add Text / Sticky Note", onClose = onClose, modifier = modifier.testTag("text_composer_panel")) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            placeholder = { Text("Type heading, note, or label…") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth().testTag("text_composer_input")
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Bold", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.width(6.dp))
                Switch(checked = bold, onCheckedChange = { bold = it })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Sticky Note", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.width(6.dp))
                Switch(checked = sticky, onCheckedChange = { sticky = it })
            }
        }
        if (sticky) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(0xFFFEF08AL, 0xFFBBF7D0L, 0xFFBFDBFEL, 0xFFFBCFE8L).forEach { bg ->
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(bg))
                            .border(if (stickyBg == bg) 2.5.dp else 1.dp, if (stickyBg == bg) CobaltPrimary else Color.Gray, CircleShape)
                            .clickable { stickyBg = bg }
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Size: ${fontSize.toInt()} sp", style = MaterialTheme.typography.labelLarge)
        Slider(value = fontSize, onValueChange = { fontSize = it }, valueRange = 14f..44f)
        Button(
            onClick = { onAddText(text, fontSize, bold, sticky, stickyBg) },
            enabled = text.isNotBlank(),
            modifier = Modifier.fillMaxWidth().testTag("insert_text_button")
        ) {
            Text("Place on Board")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FormulaComposerPanel(
    onAddFormula: (display: String, prefix: String, numerator: String?, denominator: String?) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var customExpr by remember { mutableStateOf("") }
    var useFraction by remember { mutableStateOf(false) }
    var prefix by remember { mutableStateOf("x =") }
    var num by remember { mutableStateOf("-b ± √(b² - 4ac)") }
    var den by remember { mutableStateOf("2a") }

    val presets = listOf(
        FormulaPreset("Quadratic", "x =", "-b ± √(b² - 4ac)", "2a", "x = (-b ± √(b²-4ac)) / 2a"),
        FormulaPreset("Pythagorean", "", null, null, "a² + b² = c²"),
        FormulaPreset("Photosynthesis", "", null, null, "6CO₂ + 6H₂O → C₆H₁₂O₆ + 6O₂"),
        FormulaPreset("Gravity", "F =", "G · m₁ · m₂", "r²", "F = G·m₁·m₂ / r²"),
        FormulaPreset("Einstein", "", null, null, "E = mc²"),
        FormulaPreset("Integral", "", null, null, "∫₀^π sin(x) dx = 2"),
        FormulaPreset("Trig Identity", "", null, null, "sin²θ + cos²θ = 1"),
        FormulaPreset("Slope", "m =", "y₂ - y₁", "x₂ - x₁", "m = (y₂ - y₁) / (x₂ - x₁)")
    )
    val symbols = listOf("±", "√", "²", "³", "π", "θ", "Σ", "∫", "≠", "≤", "≥", "→", "∞", "Δ")

    PanelCard(title = "Math & Science Formulas", onClose = onClose, modifier = modifier.testTag("formula_panel")) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            Text("Quick Templates (tap to insert)", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.forEach { preset ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CobaltLight.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                onAddFormula(preset.display, preset.prefix, preset.num, preset.den)
                            }
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text(preset.title, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = CobaltPrimary)
                            Text(preset.display, fontSize = 12.sp, fontFamily = JetBrainsMonoFontFamily)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Fraction Mode", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                Switch(checked = useFraction, onCheckedChange = { useFraction = it })
            }
            if (useFraction) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = prefix, onValueChange = { prefix = it }, label = { Text("Prefix") }, modifier = Modifier.weight(0.7f))
                    OutlinedTextField(value = num, onValueChange = { num = it }, label = { Text("Numerator") }, modifier = Modifier.weight(1.3f))
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = den, onValueChange = { den = it }, label = { Text("Denominator") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { onAddFormula("$prefix ($num)/($den)", prefix, num, den) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Insert Fraction Formula") }
            } else {
                OutlinedTextField(
                    value = customExpr,
                    onValueChange = { customExpr = it },
                    label = { Text("Custom Equation") },
                    placeholder = { Text("e.g. a² + b² = c²") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    symbols.forEach { sym ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { customExpr += sym }
                        ) {
                            Text(sym, fontFamily = JetBrainsMonoFontFamily, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { onAddFormula(customExpr, "", null, null) },
                    enabled = customExpr.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Insert Formula") }
            }
        }
    }
}

private data class FormulaPreset(
    val title: String,
    val prefix: String,
    val num: String?,
    val den: String?,
    val display: String
)

@Composable
fun TableCreatorPanel(
    onAddTable: (Int, Int, List<String>) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var rows by remember { mutableIntStateOf(3) }
    var cols by remember { mutableIntStateOf(3) }
    var headersText by remember { mutableStateOf("Metric, Trial 1, Trial 2") }

    PanelCard(title = "Insert Table", onClose = onClose, modifier = modifier.testTag("table_panel")) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Rows: $rows", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { if (rows > 2) rows-- }) { Text("-") }
                OutlinedButton(onClick = { if (rows < 6) rows++ }) { Text("+") }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Columns: $cols", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { if (cols > 2) cols-- }) { Text("-") }
                OutlinedButton(onClick = { if (cols < 5) cols++ }) { Text("+") }
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = headersText,
            onValueChange = { headersText = it },
            label = { Text("Header Row (comma-separated)") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = {
                val headers = headersText.split(",").map { it.trim() }
                val cells = List(rows * cols) { idx ->
                    if (idx < cols) headers.getOrElse(idx) { "Col ${idx + 1}" } else ""
                }
                onAddTable(rows, cols, cells)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Insert ${rows}×${cols} Table")
        }
    }
}

@Composable
fun LayersPanel(
    layers: List<BoardLayer>,
    activeLayerId: String,
    onSelectLayer: (String) -> Unit,
    onToggleVisibility: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onAddLayer: () -> Unit,
    onDeleteLayer: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    PanelCard(title = "Layers (${layers.size})", onClose = onClose, modifier = modifier.testTag("layers_panel")) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            layers.reversed().forEach { layer ->
                val isActive = layer.id == activeLayerId
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isActive) CobaltLight else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(if (isActive) 1.5.dp else 1.dp, if (isActive) CobaltPrimary else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth().clickable { onSelectLayer(layer.id) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = layer.name,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                            color = if (isActive) CobaltPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onToggleVisibility(layer.id) }, modifier = Modifier.size(34.dp)) {
                            Icon(
                                if (layer.visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = "Toggle layer visibility",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = { onToggleLock(layer.id) }, modifier = Modifier.size(34.dp)) {
                            Icon(
                                if (layer.locked) Icons.Default.Lock else Icons.Default.LockOpen,
                                contentDescription = "Toggle layer lock",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (layers.size > 1) {
                            IconButton(onClick = { onDeleteLayer(layer.id) }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete layer", tint = CoralRecord, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Button(onClick = onAddLayer, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add New Layer")
            }
        }
    }
}

@Composable
fun GeometryBoxPickerPanel(
    activeTools: Set<GeometryToolType>,
    onToggleTool: (GeometryToolType) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    PanelCard(title = "Geometry Box", onClose = onClose, modifier = modifier.testTag("geometry_box_panel")) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            GeometryToolType.entries.forEach { tool ->
                val active = tool in activeTools
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) CobaltLight else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) CobaltPrimary else MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onToggleTool(tool) }
                        .testTag("geometry_toggle_${tool.name.lowercase()}")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp)
                    ) {
                        Icon(Icons.Default.Straighten, contentDescription = null, tint = if (active) CobaltPrimary else MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(4.dp))
                        Text(tool.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun ClassroomWidgetsPickerPanel(
    showCalculator: Boolean,
    showTimer: Boolean,
    showVideo: Boolean,
    onToggleCalculator: () -> Unit,
    onToggleTimer: () -> Unit,
    onToggleVideo: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    PanelCard(title = "Classroom Tools", onClose = onClose, modifier = modifier.testTag("classroom_widgets_panel")) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            WidgetToggleCard("Calculator", Icons.Default.Calculate, showCalculator, onToggleCalculator, Modifier.weight(1f))
            WidgetToggleCard("Timer", Icons.Default.Timer, showTimer, onToggleTimer, Modifier.weight(1f))
            WidgetToggleCard("Video", Icons.Default.PlayCircle, showVideo, onToggleVideo, Modifier.weight(1f))
        }
    }
}

@Composable
private fun WidgetToggleCard(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (active) CobaltLight else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) CobaltPrimary else MaterialTheme.colorScheme.outline),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("toggle_widget_${label.lowercase()}")
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 14.dp)) {
            Icon(icon, contentDescription = null, tint = if (active) CobaltPrimary else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(26.dp))
            Spacer(Modifier.height(6.dp))
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun PanelCard(
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close $title")
                }
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}
