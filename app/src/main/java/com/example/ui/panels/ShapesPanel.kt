package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.canvas.drawShapeGeometry
import com.example.model.ShapeCategory
import com.example.model.ShapeKind
import com.example.ui.theme.CobaltLight
import com.example.ui.theme.CobaltPrimary

@Composable
fun ShapesFloatingPanel(
    activeKind: ShapeKind,
    filled: Boolean,
    onSelectKind: (ShapeKind) -> Unit,
    onToggleFilled: (Boolean) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 460.dp)
            .testTag("shapes_panel")
    ) {
        Column {
            // Header with subtle lavender-cobalt studio tint matching reference
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFFEDE9FE), Color(0xFFE8F0FE))
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF7C3AED))
                ) {
                    Icon(Icons.Default.Category, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "45 Shapes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E1B4B),
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = filled,
                    onClick = { onToggleFilled(!filled) },
                    label = { Text(if (filled) "Filled" else "Outline", fontSize = 11.sp) },
                    modifier = Modifier.testTag("shape_fill_toggle")
                )
                IconButton(onClick = onClose, modifier = Modifier.testTag("close_shapes_panel")) {
                    Icon(Icons.Default.Close, contentDescription = "Close shapes", tint = Color(0xFF334155))
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ShapeCategory.entries.forEach { category ->
                    val shapes = ShapeKind.entries.filter { it.category == category }
                    item(key = category.name) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = category.title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                letterSpacing = 0.8.sp,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )
                            shapes.chunked(4).forEach { rowShapes ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    rowShapes.forEach { kind ->
                                        val isSelected = kind == activeKind
                                        ShapeTile(
                                            kind = kind,
                                            selected = isSelected,
                                            onClick = { onSelectKind(kind) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(4 - rowShapes.size) {
                                        Spacer(Modifier.weight(1f))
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
private fun ShapeTile(
    kind: ShapeKind,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) CobaltLight else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) CobaltPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
        ),
        modifier = modifier
            .height(68.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("shape_tile_${kind.name.lowercase()}")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(4.dp)
        ) {
            val iconColor = if (selected) CobaltPrimary else MaterialTheme.colorScheme.onSurface
            Canvas(modifier = Modifier.size(28.dp)) {
                val pad = 4f
                drawShapeGeometry(
                    kind = kind,
                    start = Offset(pad, size.height - pad),
                    end = Offset(size.width - pad, pad),
                    left = pad,
                    top = pad,
                    width = size.width - pad * 2f,
                    height = size.height - pad * 2f,
                    color = iconColor,
                    strokeWidth = 3f,
                    filled = false
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = kind.label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) CobaltPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
