package com.example.autograph_fe.ui.screens.editor.ink

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.autograph_fe.ui.screens.editor.EditorMode
import com.example.autograph_fe.ui.screens.editor.InkTool
import com.example.autograph_fe.ui.screens.editor.ToolChip

/** The Figma switch at the bottom: Aa Type | ✏ Draw. */
@Composable
fun ModeToggle(mode: EditorMode, onChange: (EditorMode) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
    ) {
        Row(
            Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                .padding(3.dp),
        ) {
            ToolChip("Aa  Type", selected = mode == EditorMode.Type) { onChange(EditorMode.Type) }
            ToolChip("✏  Draw", selected = mode == EditorMode.Draw) { onChange(EditorMode.Draw) }
        }
    }
}

/** Tools shown in Draw mode. Tapping the selected Pen / Highlighter again opens its settings. */
@Composable
fun DrawToolbar(tool: InkTool, onSelect: (InkTool) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        ToolChip("Pen", selected = tool == InkTool.Pen) { onSelect(InkTool.Pen) }
        ToolChip("Highlighter", selected = tool == InkTool.Highlighter) { onSelect(InkTool.Highlighter) }
        ToolChip("Eraser", selected = tool == InkTool.Eraser) { onSelect(InkTool.Eraser) }
        ToolChip("Hand", selected = tool == InkTool.Hand) { onSelect(InkTool.Hand) }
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
