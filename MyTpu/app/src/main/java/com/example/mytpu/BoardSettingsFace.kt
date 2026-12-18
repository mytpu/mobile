package com.example.mytpu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun RowScope.BoardPresets(item: BoardItem, onGrid: (String, Int, Int) -> Unit) {
    BoardModel.PRESETS.forEach { (label, size) ->
        val active = item.cols == size.first && item.rows == size.second
        Surface(
            onClick = { onGrid(item.id, size.first, size.second) },
            shape = RoundedCornerShape(6.dp),
            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
            contentColor = if (active) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        ) {
            Text(
                label,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Composable
internal fun BoardSettingsFace(
    item: BoardItem,
    narrow: Boolean,
    onGrid: (String, Int, Int) -> Unit,
    onHide: (String) -> Unit,
    onClose: () -> Unit,
) {
    val meta = BoardModel.widget(item.id)
    OutlinedCard(
        modifier = Modifier.fillMaxWidth().then(
            if (narrow) Modifier.heightIn(min = 210.dp) else Modifier.fillMaxSize()
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        val columnModifier = if (narrow) {
            Modifier.fillMaxWidth().padding(16.dp)
        } else {
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)
        }
        Column(columnModifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(meta.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = onClose) { Text("×") }
            }
            if (!narrow) {
                Text("Ширина", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BoardModel.COLS.forEach { cols ->
                        BoardChoice(cols.toString(), item.cols == cols) { onGrid(item.id, cols, item.rows) }
                    }
                }
            }
            Text("Высота", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BoardModel.ROWS.forEach { rows ->
                    BoardChoice(if (rows == 1) "один ряд" else "два ряда", item.rows == rows) {
                        onGrid(item.id, item.cols, rows)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onHide(item.id) }) { Text("Скрыть с доски") }
                Box(Modifier.weight(1f))
                Button(onClick = onClose) { Text("Готово") }
            }
        }
    }
}

@Composable
private fun BoardChoice(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}
