package com.virtualspace.media

import android.net.Uri
import android.view.ViewGroup
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.unit.dp

@Composable
fun MediaPreview(uri: Uri, isVideo: Boolean, rotation: Int, loop: Boolean) {
    val context = LocalContext.current
    if (isVideo) {
        val player = remember(uri) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(uri))
                repeatMode = if (loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                prepare()
                playWhenReady = true
            }
        }
        SideEffect { player.repeatMode = if (loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF }
        DisposableEffect(player) { onDispose { player.release() } }
        AndroidView(
            modifier = Modifier.fillMaxWidth().height(230.dp).graphicsLayer { rotationZ = rotation.toFloat() },
            factory = {
                PlayerView(it).apply {
                    this.player = player
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    useController = true
                }
            },
            update = { it.player = player }
        )
    } else {
        TextImagePlaceholder(uri = uri, rotation = rotation)
    }
}

@Composable
private fun TextImagePlaceholder(uri: Uri, rotation: Int) {
    val context = LocalContext.current
    val bitmap = remember(uri) {
        runCatching {
            context.contentResolver.openInputStream(uri)?.use {
                android.graphics.BitmapFactory.decodeStream(it)
            }
        }.getOrNull()
    }
    bitmap?.let {
        androidx.compose.foundation.Image(
            bitmap = androidx.compose.ui.graphics.asImageBitmap(it),
            contentDescription = "Selected image",
            modifier = Modifier.fillMaxWidth().height(230.dp).graphicsLayer { rotationZ = rotation.toFloat() }
        )
    } ?: androidx.compose.material3.Text("ছবি দেখানো যাচ্ছে না")
}
