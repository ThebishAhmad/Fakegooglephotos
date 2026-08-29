package com.example.googlephotos.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Official Google Photos 4-blade Pinwheel Logo (2020 Design):
 * - Top (Red #EA4335): Vertical straight edge on the left (at center x), semicircular arc on right, from (cx, cy) to (cx, cy - 2r).
 * - Right (Blue #4285F4): Horizontal straight edge on top (at center y), semicircular arc on bottom, from (cx, cy) to (cx + 2r, cy).
 * - Bottom (Green #34A853): Vertical straight edge on the right (at center x), semicircular arc on left, from (cx, cy) to (cx, cy + 2r).
 * - Left (Yellow #FBBC05): Horizontal straight edge on bottom (at center y), semicircular arc on top, from (cx, cy) to (cx - 2r, cy).
 */
@Composable
fun GooglePhotosLogo(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp
) {
    val red = Color(0xFFEA4335)
    val blue = Color(0xFF4285F4)
    val green = Color(0xFF34A853)
    val yellow = Color(0xFFFBBC05)

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = w / 4f // Radius of each semicircle (diameter = 2r = w/2)

        // 1. Top Petal (Red): Semicircle on the right of the vertical centerline
        val topPath = Path().apply {
            moveTo(cx, cy)
            lineTo(cx, cy - 2 * r)
            arcTo(
                rect = Rect(
                    offset = Offset(cx - r, cy - 2 * r),
                    size = Size(2 * r, 2 * r)
                ),
                startAngleDegrees = 270f,
                sweepAngleDegrees = 180f,
                forceMoveTo = false
            )
            close()
        }
        drawPath(topPath, red)

        // 2. Right Petal (Blue): Semicircle below the horizontal centerline
        val rightPath = Path().apply {
            moveTo(cx, cy)
            lineTo(cx + 2 * r, cy)
            arcTo(
                rect = Rect(
                    offset = Offset(cx, cy - r),
                    size = Size(2 * r, 2 * r)
                ),
                startAngleDegrees = 0f,
                sweepAngleDegrees = 180f,
                forceMoveTo = false
            )
            close()
        }
        drawPath(rightPath, blue)

        // 3. Bottom Petal (Green): Semicircle on the left of the vertical centerline
        val bottomPath = Path().apply {
            moveTo(cx, cy)
            lineTo(cx, cy + 2 * r)
            arcTo(
                rect = Rect(
                    offset = Offset(cx - r, cy),
                    size = Size(2 * r, 2 * r)
                ),
                startAngleDegrees = 90f,
                sweepAngleDegrees = 180f,
                forceMoveTo = false
            )
            close()
        }
        drawPath(bottomPath, green)

        // 4. Left Petal (Yellow): Semicircle above the horizontal centerline
        val leftPath = Path().apply {
            moveTo(cx, cy)
            lineTo(cx - 2 * r, cy)
            arcTo(
                rect = Rect(
                    offset = Offset(cx - 2 * r, cy - r),
                    size = Size(2 * r, 2 * r)
                ),
                startAngleDegrees = 180f,
                sweepAngleDegrees = 180f,
                forceMoveTo = false
            )
            close()
        }
        drawPath(leftPath, yellow)
    }
}
