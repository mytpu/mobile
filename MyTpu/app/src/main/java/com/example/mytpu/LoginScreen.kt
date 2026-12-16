package com.example.mytpu

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

@Composable
fun LoginScreen(error: Int?, onLogin: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BrandMark()
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
        }
        Text(stringResource(R.string.auth_title), style = MaterialTheme.typography.headlineMedium)
        if (error != null) {
            Text(stringResource(error), color = MaterialTheme.colorScheme.error)
        }
        Button(
            onClick = onLogin,
            shape = CutCornerShape(topEnd = 12.dp, bottomStart = 12.dp)
        ) {
            Text(stringResource(R.string.auth_login_button))
        }
    }
}

/** Микрологотип сайта: зелёный крест на сетке 3×3, углы графитовые. */
@Composable
private fun BrandMark() {
    val cross = MaterialTheme.colorScheme.primary
    val corner = MaterialTheme.colorScheme.onSurface
    Canvas(Modifier.size(36.dp)) {
        val cell = size.width / 3f
        for (row in 0..2) {
            for (col in 0..2) {
                val isCorner = row != 1 && col != 1
                drawRoundRect(
                    color = if (isCorner) corner else cross,
                    topLeft = Offset(col * cell + cell * 0.05f, row * cell + cell * 0.05f),
                    size = Size(cell * 0.9f, cell * 0.9f),
                    cornerRadius = CornerRadius(cell * 0.15f)
                )
            }
        }
    }
}
