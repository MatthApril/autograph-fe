package com.example.autograph_fe.ui.screens.editor.ink

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.autograph_fe.R
import com.example.autograph_fe.ui.screens.editor.EditorMode
import com.example.autograph_fe.ui.screens.editor.InkTool
import com.example.autograph_fe.ui.screens.editor.ToolChip

/** The Figma switch at the bottom: Aa Type | ✏ Draw. */
@Composable
fun ModeToggle(mode: EditorMode, onChange: (EditorMode) -> Unit, enabled: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    val isDraw = mode == EditorMode.Draw
    val outerShape = RoundedCornerShape(14.dp)
    val pillShape = RoundedCornerShape(11.dp)

    Row(
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp, top = 2.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(outerShape)
                .background(colors.onSurface.copy(alpha = 0.06f), outerShape)
                .then(
                    if (isDraw) Modifier.border(1.dp, colors.primary.copy(alpha = 0.45f), outerShape)
                    else Modifier
                )
                .padding(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(pillShape)
                    .background(if (!isDraw) colors.surface else Color.Transparent, pillShape)
                    .clickable(enabled = enabled) { onChange(EditorMode.Type) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    text = "Aa  Type",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (!isDraw) colors.primary else colors.onSurfaceVariant,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(pillShape)
                    .background(if (isDraw) colors.primary else Color.Transparent, pillShape)
                    .clickable(enabled = enabled) { onChange(EditorMode.Draw) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_edit),
                    contentDescription = null,
                    tint = if (isDraw) colors.onPrimary else colors.onSurfaceVariant,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Draw",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isDraw) colors.onPrimary else colors.onSurfaceVariant,
                )
            }
        }
    }
}

/** Tools shown in Draw mode. Tapping the selected Pen / Highlighter again opens its settings. */
@Composable
fun DrawToolbar(tool: InkTool, onSelect: (InkTool) -> Unit, enabled: Boolean = true) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        ToolChip("Pen", selected = tool == InkTool.Pen, enabled = enabled) { onSelect(InkTool.Pen) }
        ToolChip("Highlighter", selected = tool == InkTool.Highlighter, enabled = enabled) { onSelect(InkTool.Highlighter) }
        ToolChip("Eraser", selected = tool == InkTool.Eraser, enabled = enabled) { onSelect(InkTool.Eraser) }
        ToolChip("Hand", selected = tool == InkTool.Hand, enabled = enabled) { onSelect(InkTool.Hand) }
        Spacer(Modifier.weight(1f))
        if (tool == InkTool.Pen || tool == InkTool.Highlighter) {
            Text(
                text = "tap again ⚙",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                modifier = Modifier.padding(end = 6.dp),
            )
        }
    }
}
