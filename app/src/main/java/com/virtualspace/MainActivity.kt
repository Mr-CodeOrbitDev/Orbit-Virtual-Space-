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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.virtualspace.media.MediaPreview
import com.virtualspace.media.PickedMedia
import com.virtualspace.media.MediaPicker
import com.virtualspace.media.CameraCapabilityProbe
import com.virtualspace.container.ApkInspector
import com.virtualspace.camera.CameraApiDiagnosticsProbe

class MainActivity : ComponentActivity() {
    private var mediaCallback: ((Uri?) -> Unit)? = null
    private val mediaPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) {
        mediaCallback?.invoke(it)
        mediaCallback = null
    }
    private val apkPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            apkInfo = ApkInspector.inspect(this, uri)
        }
    }
    private var apkInfo by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                val context = LocalContext.current
                val cameraReport = remember { CameraCapabilityProbe.inspect(context).asText() }
                val cameraApiReport = remember { CameraApiDiagnosticsProbe.inspect(context).asText() }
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
                        Text("Orbit Virtual Space", style = MaterialTheme.typography.headlineLarge)
                        Text(
                            "Non-root media workspace • Camera API diagnostics",
                            color = MaterialTheme.colorScheme.secondary
                        )

                        Card {
                            Column(
                                Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Virtual Camera Compatibility", style = MaterialTheme.typography.titleLarge)
                                Text(cameraReport, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "এই রিপোর্ট ডিভাইসের ঘোষিত camera feature এবং Android Virtual Device API পরীক্ষা করে। " +
                                        "এটি নিজে থেকে system camera provider চালু বা অন্য অ্যাপের camera feed পরিবর্তন করে না।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        Card {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Camera1 / Camera2 Hardware Diagnostics", style = MaterialTheme.typography.titleLarge)
                                Text(cameraApiReport, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "এই অংশ শুধু ফোনের physical camera inventory পরীক্ষা করে। এটি অন্য অ্যাপের camera stream পরিবর্তন বা virtual camera injection করে না।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        Card {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("১. APK Metadata Inspector", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "APK নির্বাচন করে package, version ও activity metadata দেখা যাবে। " +
                                        "নিরাপত্তার কারণে এটি APK install, clone বা execute করে না।"
                                )
                                Button(onClick = {
                                    apkPicker.launch(arrayOf("application/vnd.android.package-archive"))
                                }) {
                                    Text("APK নির্বাচন ও পরীক্ষা")
                                }
                                apkInfo?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                            }
                        }

                        Card {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("২. Virtual Media Source", style = MaterialTheme.typography.titleLarge)
                                Text(status)
                                Button(onClick = {
                                    mediaCallback = { uri ->
                                        if (uri != null) {
                                            runCatching {
                                                contentResolver.takePersistableUriPermission(
                                                    uri,
                                                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                                                )
                                            }
                                            val picked = MediaPicker.describe(this@MainActivity, uri)
                                            selected = picked
                                            status = picked.displayName
                                        }
                                    }
                                    mediaPicker.launch(arrayOf("video/*", "image/*"))
                                }) { Text("ছবি / ভিডিও নির্বাচন") }
                                selected?.let { media ->
                                    Text("নির্বাচিত: ${media.displayName}")
                                    MediaPreview(
                                        uri = media.uri,
                                        isVideo = media.isVideo,
                                        rotation = rotation,
                                        loop = loop
                                    )
                                }
                            }
                        }

                        Card {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("৩. Media Controls", style = MaterialTheme.typography.titleLarge)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { rotation = (rotation + 90) % 360 }) {
                                        Text("Rotation: $rotation°")
                                    }
                                    OutlinedButton(onClick = { rotation = 0 }) { Text("Reset") }
                                }
                                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    Text("ভিডিও লুপ")
                                    Spacer(Modifier.width(12.dp))
                                    Switch(checked = loop, onCheckedChange = { loop = it })
                                }
                            }
                        }

                        Text(
                            "গুরুত্বপূর্ণ: Android-এর system-wide virtual camera HAL/VirtualDevice service " +
                                "ডিভাইস নির্মাতার system image ও platform permission-এর ওপর নির্ভরশীল। " +
                                "এই APK কেবল নিজস্ব preview ও diagnostics দেয়; IMO/WhatsApp-সহ অন্য অ্যাপের " +
                                "camera API-তে feed inject করার ক্ষমতা দাবি করে না।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }
}
