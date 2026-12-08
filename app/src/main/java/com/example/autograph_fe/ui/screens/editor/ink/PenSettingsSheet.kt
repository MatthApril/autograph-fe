package com.example.autograph_fe.ui.screens.editor.ink

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.example.autograph_fe.data.model.ColorHex
import com.example.autograph_fe.data.preferences.PenSettings
import kotlin.math.roundToInt

/** Indigo, amber, red, teal, green, near-black (from the app's palette). */
private val InkColors = listOf(
    0xFF3849B9.toInt(),
    0xFFF2B84B.toInt(),
    0xFFD64545.toInt(),
    0xFF0F7B8A.toInt(),
    0xFF3A9D6E.toInt(),
    0xFF1C1B1F.toInt(),
)

/** The Figma "pen properties" sheet. Changes show live; they're remembered when the sheet closes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PenSettingsSheet(
    title: String,
    settings: PenSettings,
    onChange: (PenSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 32.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
            Spacer(Modifier.height(16.dp))

            // Colors
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                InkColors.forEach { c ->
                    val selected = c == settings.color
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(c))
                            .border(if (selected) 3.dp else 0.dp, colors.onSurface, CircleShape)
                            .clickable { onChange(settings.copy(color = c)) },
                    )
                }
            }
            Spacer(Modifier.height(20.dp))

            // Width (in page widths: 0.002 = hairline, 0.04 = fat marker)
            Text("Width", style = MaterialTheme.typography.labelMedium, color = colors.onSurface)
            Slider(
                value = settings.width,
                onValueChange = { onChange(settings.copy(width = it)) },
                valueRange = 0.002f..0.04f,
            )

            // Opacity
            Text("Opacity ${(settings.opacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = colors.onSurface)
            Slider(
                value = settings.opacity,
                onValueChange = { onChange(settings.copy(opacity = it)) },
                valueRange = 0.1f..1f,
            )

            // Preview: the sheet is about as wide as the page, so the width looks right
            Canvas(Modifier.fillMaxWidth().height(56.dp)) {
                drawLine(
                    color = Color(ColorHex.withOpacity(settings.color, settings.opacity)),
                    start = Offset(24f, size.height / 2),
                    end = Offset(size.width - 24f, size.height / 2),
                    strokeWidth = settings.width * size.width,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}
