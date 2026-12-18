package com.example.mytpu

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

/** Аватар с сайта: фото из профиля ТПУ, а при его отсутствии/ошибке — инициалы, как на сайте. */
@Composable
internal fun ProfileAvatar(
    profile: UserProfile,
    modifier: Modifier = Modifier,
    shape: Shape,
    textStyle: TextStyle,
    backgroundColor: Color = MaterialTheme.colorScheme.onSurface,
    contentColor: Color = MaterialTheme.colorScheme.surface,
) {
    val url = profile.photo?.trim()?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
    var bitmap by remember(url) { mutableStateOf(url?.let(avatarCache::get)) }
    var failed by remember(url) { mutableStateOf(url != null && bitmap == null && url in failedAvatars) }

    LaunchedEffect(url) {
        if (url == null || bitmap != null || url in failedAvatars) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) { loadAvatar(url) }
        if (loaded != null) avatarCache[url] = loaded
        else failedAvatars.add(url)
        bitmap = loaded
        failed = loaded == null
    }

    Surface(
        shape = shape,
        color = backgroundColor,
        contentColor = contentColor,
        modifier = modifier,
    ) {
        val image = bitmap
        if (image != null && !failed) {
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    profile.name.trim().split(Regex("\\s+")).filter(String::isNotBlank).take(2)
                        .joinToString("") { it.take(1).uppercase() },
                    style = textStyle,
                )
            }
        }
    }
}

private val avatarCache = ConcurrentHashMap<String, ImageBitmap>()
private val failedAvatars = ConcurrentHashMap.newKeySet<String>()

/** Без Referer-заголовка, как referrerPolicy="no-referrer" на сайте. */
private fun loadAvatar(url: String): ImageBitmap? = runCatching {
    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 8_000
        readTimeout = 8_000
        instanceFollowRedirects = true
        setRequestProperty("Accept", "image/*")
    }
    try {
        if (connection.responseCode !in 200..299) return null
        val bytes = connection.inputStream.use { it.readBytes() }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    } finally {
        connection.disconnect()
    }
}.getOrNull()
