package com.virtualspace.media

import android.net.Uri
import android.view.ViewGroup
import android.widget.ImageView
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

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

        SideEffect {
            player.repeatMode = if (loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        }

        DisposableEffect(player) {
            onDispose { player.release() }
        }

        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .graphicsLayer { rotationZ = rotation.toFloat() },
            factory = { viewContext ->
                PlayerView(viewContext).apply {
                    player = player
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    useController = true
                }
            },
            update = { it.player = player }
        )
    } else {
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .graphicsLayer { rotationZ = rotation.toFloat() },
            factory = { viewContext ->
                ImageView(viewContext).apply {
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    setImageURI(uri)
                }
            },
            update = { imageView ->
                if (imageView.tag != uri) {
                    imageView.setImageURI(uri)
                    imageView.tag = uri
                }
            }
        )
    }
}
