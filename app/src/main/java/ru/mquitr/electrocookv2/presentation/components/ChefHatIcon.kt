package ru.mquitr.electrocookv2.presentation.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val ChefHatIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "ChefHat",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(6f, 13.87f)
            curveTo(4.18f, 13.12f, 3f, 11.4f, 3f, 9.5f)
            curveTo(3f, 7.29f, 4.79f, 5.5f, 7f, 5.5f)
            curveTo(7.8f, 3.47f, 9.74f, 2f, 12f, 2f)
            curveTo(14.26f, 2f, 16.2f, 3.47f, 17f, 5.5f)
            curveTo(19.21f, 5.5f, 21f, 7.29f, 21f, 9.5f)
            curveTo(21f, 11.4f, 19.82f, 13.12f, 18f, 13.87f)
            moveTo(6f, 17f)
            lineTo(18f, 17f)
            moveTo(7f, 21f)
            lineTo(17f, 21f)
            moveTo(8f, 17f)
            lineTo(8f, 21f)
            moveTo(16f, 17f)
            lineTo(16f, 21f)
            moveTo(12f, 2f)
            lineTo(12f, 4f)
        }
    }.build()
}
