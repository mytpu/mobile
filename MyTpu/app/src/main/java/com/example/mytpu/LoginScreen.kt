package com.example.mytpu

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
