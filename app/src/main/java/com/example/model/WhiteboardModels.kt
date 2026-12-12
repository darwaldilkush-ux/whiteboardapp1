package com.example.model

import com.squareup.moshi.JsonClass
import java.util.UUID

enum class ToolType {
    PEN,
    HIGHLIGHTER,
    SMART_PEN,
    SHAPE,
    ERASER,
    SELECT,
    LASER
}

enum class PenStyle {
    BALLPOINT,
    MARKER,
    HIGHLIGHTER,
    DASHED,
    LASER
}

enum class GridPattern(val displayName: String) {
    NONE("Blank"),
    SQUARE("Square Grid"),
    GRAPH("Graph Paper"),
    DOTS("Dot Grid"),
    RULED("Ruled Lines"),
    ISOMETRIC("Isometric")
}

enum class ShapeCategory(val title: String) {
    BASIC_2D("2D SHAPES"),
    SOLID_3D("3D SHAPES"),
    MATH_SCIENCE("MATH & SCIENCE"),
    DIAGRAM("DIAGRAM TOOLS")
}

// 45 distinct shapes across 2D, 3D, Math & Science, and Diagrams
enum class ShapeKind(val label: String, val category: ShapeCategory) {
    // 2D Shapes (19)
    LINE("Line", ShapeCategory.BASIC_2D),
    ARROW("Arrow", ShapeCategory.BASIC_2D),
    RECTANGLE("Rectangle", ShapeCategory.BASIC_2D),
    ROUNDED_RECT("Rounded", ShapeCategory.BASIC_2D),
    CIRCLE("Circle", ShapeCategory.BASIC_2D),
    OVAL("Oval", ShapeCategory.BASIC_2D),
    TRIANGLE("Triangle", ShapeCategory.BASIC_2D),
    RIGHT_TRIANGLE("Right Tri", ShapeCategory.BASIC_2D),
    RHOMBUS("Rhombus", ShapeCategory.BASIC_2D),
    PARALLELOGRAM("Parallel", ShapeCategory.BASIC_2D),
    TRAPEZOID("Trapezoid", ShapeCategory.BASIC_2D),
    PENTAGON("Pentagon", ShapeCategory.BASIC_2D),
    HEXAGON("Hexagon", ShapeCategory.BASIC_2D),
    STAR("Star", ShapeCategory.BASIC_2D),
    HEART("Heart", ShapeCategory.BASIC_2D),
    CROSS("Cross", ShapeCategory.BASIC_2D),
    SEMICIRCLE("Semicircle", ShapeCategory.BASIC_2D),
    SECTOR("Sector", ShapeCategory.BASIC_2D),
    RIGHT_ANGLE("Right \u2220", ShapeCategory.BASIC_2D),

    // 3D Shapes (10)
    CUBE("Cube", ShapeCategory.SOLID_3D),
    CYLINDER("Cylinder", ShapeCategory.SOLID_3D),
    CONE("Cone", ShapeCategory.SOLID_3D),
    SPHERE("Sphere", ShapeCategory.SOLID_3D),
    PYRAMID("Pyramid", ShapeCategory.SOLID_3D),
    TORUS("Torus", ShapeCategory.SOLID_3D),
    PRISM("Prism", ShapeCategory.SOLID_3D),
    CUBOID("Cuboid", ShapeCategory.SOLID_3D),
    HEMISPHERE("Hemisphere", ShapeCategory.SOLID_3D),
    FRUSTUM("Frustum", ShapeCategory.SOLID_3D),

    // Math & Science (10)
    XY_AXES("X-Y Axes", ShapeCategory.MATH_SCIENCE),
    NUMBER_LINE("Num Line", ShapeCategory.MATH_SCIENCE),
    SINE_WAVE("Sine", ShapeCategory.MATH_SCIENCE),
    PARABOLA("Parabola", ShapeCategory.MATH_SCIENCE),
    DOUBLE_ARROW("Dbl Arrow", ShapeCategory.MATH_SCIENCE),
    CURVED_ARROW("Curved \u21B7", ShapeCategory.MATH_SCIENCE),
    COORD_GRAPH("Graph", ShapeCategory.MATH_SCIENCE),
    ATOM_BOHR("Atom (C)", ShapeCategory.MATH_SCIENCE),
    LAB_FLASK("Flask", ShapeCategory.MATH_SCIENCE),
    LAB_BEAKER("Beaker", ShapeCategory.MATH_SCIENCE),

    // Diagram Tools (6)
    FLOW_DECISION("Decision", ShapeCategory.DIAGRAM),
    FLOW_DATABASE("Database", ShapeCategory.DIAGRAM),
    CALLOUT("Callout", ShapeCategory.DIAGRAM),
    BRACKET("Bracket", ShapeCategory.DIAGRAM),
    VENN_DIAGRAM("Venn", ShapeCategory.DIAGRAM),
    TIMELINE("Timeline", ShapeCategory.DIAGRAM)
}

enum class GeometryToolType(val label: String) {
    RULER("Ruler"),
    PROTRACTOR("Protractor"),
    COMPASS("Compass"),
    SET_SQUARE("Set Square")
}

@JsonClass(generateAdapter = true)
data class StrokePoint(
    val x: Float,
    val y: Float
)

@JsonClass(generateAdapter = true)
data class BoardLayer(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Layer 1",
    val visible: Boolean = true,
    val locked: Boolean = false
)

@JsonClass(generateAdapter = true)
data class DrawStroke(
    val id: String = UUID.randomUUID().toString(),
    val layerId: String = "layer_default",
    val points: List<StrokePoint>,
    val colorArgb: Long,
    val strokeWidth: Float,
    val alpha: Float = 1f,
    val penStyle: PenStyle = PenStyle.BALLPOINT
)

@JsonClass(generateAdapter = true)
data class BoardShape(
    val id: String = UUID.randomUUID().toString(),
    val layerId: String = "layer_default",
    val kind: ShapeKind,
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val colorArgb: Long,
    val strokeWidth: Float = 6f,
    val filled: Boolean = false,
    val label: String = "",
    val rotationDeg: Float = 0f
)

@JsonClass(generateAdapter = true)
data class BoardText(
    val id: String = UUID.randomUUID().toString(),
    val layerId: String = "layer_default",
    val x: Float,
    val y: Float,
    val text: String,
    val colorArgb: Long,
    val fontSizeSp: Float = 22f,
    val bold: Boolean = false,
    val isStickyNote: Boolean = false,
    val stickyBgArgb: Long = 0xFFFEF08A,
    val rotationDeg: Float = 0f,
    val widthPx: Float = 0f
)

@JsonClass(generateAdapter = true)
data class BoardFormula(
    val id: String = UUID.randomUUID().toString(),
    val layerId: String = "layer_default",
    val x: Float,
    val y: Float,
    val displayLatex: String,
    val numerator: String? = null,
    val denominator: String? = null,
    val prefix: String = "",
    val colorArgb: Long = 0xFF111827,
    val scale: Float = 1.0f,
    val rotationDeg: Float = 0f
)

@JsonClass(generateAdapter = true)
data class BoardTable(
    val id: String = UUID.randomUUID().toString(),
    val layerId: String = "layer_default",
    val x: Float,
    val y: Float,
    val width: Float = 420f,
    val height: Float = 240f,
    val rows: Int = 3,
    val cols: Int = 3,
    val cells: List<String> = List(9) { "" },
    val borderColorArgb: Long = 0xFF334155,
    val headerBgArgb: Long = 0xFFE8F0FE,
    val rotationDeg: Float = 0f
)

@JsonClass(generateAdapter = true)
data class BoardImageItem(
    val id: String = UUID.randomUUID().toString(),
    val layerId: String = "layer_default",
    val x: Float,
    val y: Float,
    val width: Float = 360f,
    val height: Float = 260f,
    val uriOrUrl: String,
    val caption: String = "",
    val rotationDeg: Float = 0f
)

@JsonClass(generateAdapter = true)
data class BoardPage(
    val id: String = UUID.randomUUID().toString(),
    val backgroundColorArgb: Long = 0xFFFFFFFF,
    val gridPattern: GridPattern = GridPattern.NONE,
    val pdfUriString: String? = null,
    val pdfPageIndex: Int = 0,
    val builtInSlideKey: String? = null,
    val layers: List<BoardLayer> = listOf(BoardLayer(id = "layer_default", name = "Layer 1")),
    val strokes: List<DrawStroke> = emptyList(),
    val shapes: List<BoardShape> = emptyList(),
    val texts: List<BoardText> = emptyList(),
    val formulas: List<BoardFormula> = emptyList(),
    val tables: List<BoardTable> = emptyList(),
    val images: List<BoardImageItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class BoardPagesEnvelope(
    val pages: List<BoardPage>
)
