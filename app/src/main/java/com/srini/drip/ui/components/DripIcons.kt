package com.srini.drip.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Small hand-made icon set (rounded strokes to match the bubbly fonts). */
object DripIcons {

    private fun stroked(name: String, vararg paths: String) = ImageVector.Builder(
        name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f,
    ).apply {
        paths.forEach { d ->
            addPath(
                pathData = addPathNodes(d),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()

    private fun filled(name: String, d: String) = ImageVector.Builder(
        name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f,
    ).apply { addPath(pathData = addPathNodes(d), fill = SolidColor(Color.Black)) }.build()

    /** Curved arrow back. */
    val Undo: ImageVector = stroked("Undo", "M9,14 L4,9 L9,4", "M4,9 H14.5 A5.5,5.5 0 0 1 14.5,20 H11")

    /** Glass tipping out. */
    val Empty: ImageVector = stroked(
        "Empty",
        "M6,5 H18 L16.6,19.2 A2,2 0 0 1 14.6,21 H9.4 A2,2 0 0 1 7.4,19.2 Z",
        "M10,10 L14,14", "M14,10 L10,14",
    )

    val Check: ImageVector = stroked("Check", "M5,12.5 L10,17.5 L19,7")

    val Drop: ImageVector = filled("Drop", "M12,2.5 C12,2.5 5.5,9.8 5.5,14.5 A6.5,6.5 0 0 0 18.5,14.5 C18.5,9.8 12,2.5 12,2.5 Z")

    val DropOutline: ImageVector = stroked("DropOutline", "M12,3.5 C12,3.5 6.2,10.2 6.2,14.5 A5.8,5.8 0 0 0 17.8,14.5 C17.8,10.2 12,3.5 12,3.5 Z")

    val Close: ImageVector = stroked("Close", "M6,6 L18,18", "M18,6 L6,18")

    val Back: ImageVector = stroked("Back", "M14.5,5 L7.5,12 L14.5,19")
    val ChevronLeft: ImageVector = stroked("ChevronLeft", "M14.5,5 L7.5,12 L14.5,19")
    val ChevronRight: ImageVector = stroked("ChevronRight", "M9.5,5 L16.5,12 L9.5,19")

    val Calendar: ImageVector = stroked(
        "Calendar",
        "M5,6 H19 A1.5,1.5 0 0 1 20.5,7.5 V18.5 A1.5,1.5 0 0 1 19,20 H5 A1.5,1.5 0 0 1 3.5,18.5 V7.5 A1.5,1.5 0 0 1 5,6 Z",
        "M3.5,10.5 H20.5", "M8,3.5 V7.5", "M16,3.5 V7.5",
    )

    /** Settings as sliders (friendlier than a gear). */
    val Sliders: ImageVector = stroked(
        "Sliders",
        "M4,7 H6.6", "M11.4,7 H20", "M9,4.8 A2.2,2.2 0 1 1 8.99,4.8",
        "M4,17 H12.6", "M17.4,17 H20", "M15,14.8 A2.2,2.2 0 1 1 14.99,14.8",
    )

    val Share: ImageVector = stroked("Share", "M12,3.5 V14.5", "M7.5,8 L12,3.5 L16.5,8", "M5,12 V19 A1,1 0 0 0 6,20 H18 A1,1 0 0 0 19,19 V12")

    val Home: ImageVector = stroked("Home", "M4,11 L12,4 L20,11", "M6.2,9.2 V19 A1,1 0 0 0 7.2,20 H16.8 A1,1 0 0 0 17.8,19 V9.2")

    val Play: ImageVector = filled("Play", "M8,5.2 C8,4.4 8.9,3.9 9.6,4.4 L18.6,10.6 C19.2,11 19.2,12 18.6,12.4 L9.6,18.6 C8.9,19.1 8,18.6 8,17.8 Z")

    val Sound: ImageVector = stroked("Sound", "M4,9.5 H7.5 L12,5.5 V18.5 L7.5,14.5 H4 Z", "M15.5,9 A4,4 0 0 1 15.5,15", "M18.2,6.5 A7.5,7.5 0 0 1 18.2,17.5")

    val Vibrate: ImageVector = stroked(
        "Vibrate",
        "M9,4 H15 A1.5,1.5 0 0 1 16.5,5.5 V18.5 A1.5,1.5 0 0 1 15,20 H9 A1.5,1.5 0 0 1 7.5,18.5 V5.5 A1.5,1.5 0 0 1 9,4 Z",
        "M4,9 V15", "M20,9 V15",
    )

    val Wave: ImageVector = stroked("Wave", "M3,13 C5.5,9.5 8,9.5 10.5,13 C13,16.5 15.5,16.5 18,13 C19,11.6 20,11 21,11", "M3,18 H21")

    val Eye: ImageVector = stroked(
        "Eye",
        "M2.5,12 C5,7.3 8.4,5.3 12,5.3 C15.6,5.3 19,7.3 21.5,12 C19,16.7 15.6,18.7 12,18.7 C8.4,18.7 5,16.7 2.5,12 Z",
        "M12,9.3 A2.7,2.7 0 1 1 11.99,9.3",
    )

    val Moon: ImageVector = stroked("Moon", "M19.5,14.5 A8,8 0 1 1 9.5,4.5 A6.3,6.3 0 0 0 19.5,14.5 Z")

    val Trash: ImageVector = stroked(
        "Trash",
        "M4.5,7 H19.5", "M9.5,7 V4.8 H14.5 V7",
        "M6.5,7 L7.4,19 A1.2,1.2 0 0 0 8.6,20 H15.4 A1.2,1.2 0 0 0 16.6,19 L17.5,7",
    )

    val Bell: ImageVector = stroked(
        "Bell",
        "M6,16.5 V11 A6,6 0 0 1 18,11 V16.5 L19.5,18 H4.5 Z",
        "M10,20.5 A2.2,2.2 0 0 0 14,20.5",
    )

    val Sparkle: ImageVector = filled("Sparkle", "M12,2.5 L13.9,9.1 L20.5,11 L13.9,12.9 L12,19.5 L10.1,12.9 L3.5,11 L10.1,9.1 Z")

    val Shield: ImageVector = stroked("Shield", "M12,3.5 L19,6.5 V11.5 C19,15.8 16,19.2 12,20.5 C8,19.2 5,15.8 5,11.5 V6.5 Z", "M9,12 L11.2,14.2 L15,10.2")
    val Book: ImageVector = stroked("Book", "M5,4.5 H17 A1.5,1.5 0 0 1 18.5,6 V19.5 H6.5 A1.5,1.5 0 0 1 5,18 Z", "M5,18 A1.5,1.5 0 0 1 6.5,16.5 H18.5", "M9,8.5 H14.5")
}
