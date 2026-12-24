package com.virtualspace

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.virtualspace.media.MediaPreview
import com.virtualspace.media.PickedMedia
import com.virtualspace.media.MediaPicker
import com.virtualspace.container.ApkInspector

class MainActivity : ComponentActivity() {
    private var mediaCallback: ((Uri?) -> Unit)? = null
    private val mediaPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) {
        mediaCallback?.invoke(it)
        mediaCallback = null
    }
    private val apkPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            apkInfo = ApkInspector.inspect(this, uri)
        }
    }
    private var apkInfo by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                var selected by remember { mutableStateOf<PickedMedia?>(null) }
                var rotation by remember { mutableIntStateOf(0) }
                var loop by remember { mutableStateOf(true) }
                var status by remember { mutableStateOf("কোনো মিডিয়া নির্বাচন করা হয়নি") }

                Scaffold { padding ->
                    Column(
                        Modifier.fillMaxSize().padding(padding).padding(18.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("VirtualSpace", style = MaterialTheme.typography.headlineLarge)
                        Text("নন-রুট মিডিয়া টেস্টিং পরিবেশ", color = MaterialTheme.colorScheme.secondary)
                        Card {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("১. APK পরীক্ষা", style = MaterialTheme.typography.titleLarge)
                                Text("APK নির্বাচন করে package metadata দেখুন। এটি APK চালায় বা clone করে না।")
                                Button(onClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive")) }) {
                                    Text("APK নির্বাচন")
                                }
                                apkInfo?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                            }
                        }
                        Card {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("২. মিডিয়া সোর্স", style = MaterialTheme.typography.titleLarge)
                                Text(status)
                                Button(onClick = {
                                    mediaCallback = { uri ->
                                        if (uri != null) {
                                            val picked = MediaPicker.describe(this@MainActivity, uri)
                                            selected = picked
                                            status = picked.displayName
                                        }
                                    }
                                    mediaPicker.launch(arrayOf("video/*", "image/*"))
                                }) { Text("ছবি / ভিডিও নির্বাচন") }
                                selected?.let { media ->
                                    Text("নির্বাচিত: ${media.displayName}")
                                    MediaPreview(uri = media.uri, isVideo = media.isVideo, rotation = rotation, loop = loop)
                                }
                            }
                        }
                        Card {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("৩. মিডিয়া নিয়ন্ত্রণ", style = MaterialTheme.typography.titleLarge)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { rotation = (rotation + 90) % 360 }) {
                                        Text("Rotation: $rotation°")
                                    }
                                    OutlinedButton(onClick = { rotation = 0 }) { Text("Reset") }
                                }
                                Row {
                                    Text("ভিডিও লুপ")
                                    Spacer(Modifier.width(12.dp))
                                    Switch(checked = loop, onCheckedChange = { loop = it })
                                }
                            }
                        }
                        Text(
                            "নোট: নির্বাচিত মিডিয়া এই অ্যাপের preview ও নিজস্ব test integration-এ ব্যবহৃত হয়। " +
                                "অন্য কোনো অ্যাপের camera feed এখানে পরিবর্তন করা হয় না।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }

    private fun attachMediaCallback(callback: (Uri?) -> Unit) {
        mediaCallback = callback
    }

    private fun launchMediaPicker() {
        mediaPicker.launch(arrayOf("video/*", "image/*"))
    }
}
