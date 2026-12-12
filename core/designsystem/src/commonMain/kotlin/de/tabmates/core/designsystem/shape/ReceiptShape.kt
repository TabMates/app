package de.tabmates.core.designsystem.shape

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import de.tabmates.core.designsystem.preview.PreviewThemes
import de.tabmates.core.designsystem.theme.TabMatesTheme
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * A card whose bottom edge is torn like a till receipt, the same edge the TabMates logo has.
 *
 * Reserved for balance summaries — the one figure a screen is about — so it stays a signature
 * rather than a texture. Add [ReceiptShape.TEETH_DEPTH] of extra bottom padding to the content,
 * since the teeth cut into the card.
 */
class ReceiptShape(
    private val cornerRadius: Dp = 16.dp,
    private val toothWidth: Dp = 16.dp,
    private val toothDepth: Dp = TEETH_DEPTH,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val r = with(density) { cornerRadius.toPx() }
        val depth = with(density) { toothDepth.toPx() }
        // Whole teeth only, so both bottom corners end on the same point of the zigzag.
        val count = max(1, (size.width / with(density) { toothWidth.toPx() }).roundToInt())
        val tooth = size.width / count
        val bottom = size.height
        val path =
            Path().apply {
                moveTo(0f, r)
                arcTo(Rect(0f, 0f, 2 * r, 2 * r), 180f, 90f, false)
                lineTo(size.width - r, 0f)
                arcTo(Rect(size.width - 2 * r, 0f, size.width, 2 * r), 270f, 90f, false)
                lineTo(size.width, bottom - depth)
                for (i in count downTo 1) {
                    val right = i * tooth
                    lineTo(right - tooth / 2, bottom)
                    lineTo(right - tooth, bottom - depth)
                }
                close()
            }
        return Outline.Generic(path)
    }

    companion object {
        val TEETH_DEPTH: Dp = 8.dp
    }
}

@PreviewThemes
@Composable
private fun ReceiptShapePreview() {
    TabMatesTheme {
        Surface(
            shape = ReceiptShape(),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier.padding(16.dp),
        ) {
            Text(
                text = "+194,70 €",
                style = MaterialTheme.typography.displaySmall,
                modifier =
                    Modifier.padding(
                        start = 20.dp,
                        top = 20.dp,
                        end = 20.dp,
                        bottom =
                            20.dp + ReceiptShape.TEETH_DEPTH,
                    ),
            )
        }
    }
}
