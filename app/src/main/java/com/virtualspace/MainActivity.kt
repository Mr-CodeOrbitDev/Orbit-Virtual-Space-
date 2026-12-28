package com.virtualspace

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virtualspace.camera.CameraApiDiagnosticsProbe
import com.virtualspace.container.ApkInspector
import com.virtualspace.container.InstalledApp
import com.virtualspace.container.InstalledAppRepository
import com.virtualspace.media.CameraCapabilityProbe
import com.virtualspace.media.MediaPicker
import com.virtualspace.media.MediaPreview
import com.virtualspace.media.PickedMedia
import com.virtualspace.engine.VirtualAppEngineProvider

private val Deep = Color(0xFF03151E)
private val DeepBlue = Color(0xFF06394E)
private val Cyan = Color(0xFF14C4F4)
private val Ink = Color(0xFF041520)
private val Glass = Color(0xFF253C4B)
private val GlassDark = Color(0xFF1B3140)
private val Muted = Color(0xFFB7C6D8)
private val Emerald = Color(0xFF34D399)
private val Red = Color(0xFFF87171)

private enum class OrbitScreen { START, HOME, VAULT, LIVE, AI, SETTINGS }
private enum class OrbitCategory(val label: String) { ALL("All Tools"), LIVE("Live Cam"), VAULT("App Vault"), AI("Media Tools") }

class MainActivity : ComponentActivity() {
    private var mediaCallback: ((Uri?) -> Unit)? = null
    private val mediaPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) {
        mediaCallback?.invoke(it)
        mediaCallback = null
    }
    private val apkPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            selectedApkUri = uri
            apkInstallStatus = null
            apkInfo = ApkInspector.inspect(this, uri)
        }
    }
    private var apkInfo by mutableStateOf<String?>(null)
    private var selectedApkUri by mutableStateOf<Uri?>(null)
    private var apkInstallStatus by mutableStateOf<String?>(null)

    private fun installSelectedApk() {
        val uri = selectedApkUri ?: run {
            apkInstallStatus = "Choose an APK file first."
            return
        }
        val installIntent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            startActivity(installIntent)
            apkInstallStatus = "Android installer opened. Review the package details and confirm installation there."
        } catch (_: android.content.ActivityNotFoundException) {
            apkInstallStatus = "No compatible Android package installer was found on this device."
        } catch (error: Exception) {
            apkInstallStatus = "Could not open Android installer: ${error.message ?: "unknown error"}"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(3, 21, 30)
        window.navigationBarColor = android.graphics.Color.rgb(6, 36, 54)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Cyan, secondary = Cyan, background = Deep, surface = GlassDark,
                onPrimary = Ink, onBackground = Color.White, onSurface = Color.White
            )) {
                var screen by remember { mutableStateOf(OrbitScreen.START) }
                var category by remember { mutableStateOf(OrbitCategory.ALL) }
                var search by remember { mutableStateOf("") }
                var floating by remember { mutableStateOf(false) }
                var floatingMenu by remember { mutableStateOf(false) }
                var showAddApp by remember { mutableStateOf(false) }
                var selectedApp by remember { mutableStateOf("No app selected") }
                var media by remember { mutableStateOf<PickedMedia?>(null) }
                var rotation by remember { mutableIntStateOf(0) }
                var loop by remember { mutableStateOf(true) }
                var injecting by remember { mutableStateOf(false) }
                var selectedSource by remember { mutableStateOf("Choose a local video or image") }
                var selectedTab by remember { mutableStateOf(OrbitScreen.HOME) }
                val context = androidx.compose.ui.platform.LocalContext.current
                val cameraReport = remember { CameraCapabilityProbe.inspect(context).asText() }
                val apiReport = remember { CameraApiDiagnosticsProbe.inspect(context).asText() }
                val installedApps = remember { InstalledAppRepository.load(context) }
                val engineStatus = remember { VirtualAppEngineProvider.create().status() }

                Box(
                    Modifier.fillMaxSize().background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF07384E), Deep, Color(0xFF021019)),
                            center = androidx.compose.ui.geometry.Offset.Infinite,
                            radius = 1100f
                        )
                    )
                ) {
                    Column(Modifier.fillMaxSize()) {
                        if (screen != OrbitScreen.START) {
                            Row(
                                Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("9:41", color = Color.White.copy(alpha = .9f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                Box(Modifier.width(76.dp).height(15.dp).clip(CircleShape).background(Color(0xFF081B26)))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.SignalCellularAlt, null, tint = Color.White, modifier = Modifier.size(13.dp))
                                    Icon(Icons.Rounded.Wifi, null, tint = Color.White, modifier = Modifier.size(13.dp))
                                    Icon(Icons.Rounded.BatteryFull, null, tint = Cyan, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                        Box(Modifier.weight(1f)) {
                            when (screen) {
                                OrbitScreen.START -> StartScreen { screen = OrbitScreen.HOME }
                                OrbitScreen.HOME -> HomeScreen(
                                    search = search,
                                    onSearch = { search = it },
                                    category = category,
                                    onCategory = { category = it },
                                    onNavigate = { screen = it },
                                    floating = floating,
                                    onFloating = { floating = !floating },
                                    onDiagnostics = { screen = OrbitScreen.SETTINGS }
                                )
                                OrbitScreen.VAULT -> VaultScreen(
                                    onBack = { screen = OrbitScreen.HOME },
                                    onAdd = { showAddApp = true },
                                    onLaunch = { app ->
                                        runCatching { InstalledAppRepository.launch(this@MainActivity, app) }
                                    },
                                    installedApps = installedApps,
                                    engineStatus = engineStatus,
                                    apkInfo = apkInfo,
                                    onInstallApk = { installSelectedApk() },
                                    apkInstallStatus = apkInstallStatus
                                )
                                OrbitScreen.LIVE -> LiveScreen(
                                    selectedSource = selectedSource,
                                    media = media,
                                    injecting = injecting,
                                    rotation = rotation,
                                    loop = loop,
                                    onBack = { screen = OrbitScreen.HOME },
                                    onPick = {
                                        mediaCallback = { uri ->
                                            if (uri != null) {
                                                runCatching { contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                                                media = MediaPicker.describe(this@MainActivity, uri)
                                                selectedSource = media?.displayName ?: "Selected media"
                                            }
                                        }
                                        mediaPicker.launch(arrayOf("video/*", "image/*"))
                                    },
                                    onRotate = { rotation = (rotation + 90) % 360 },
                                    onLoop = { loop = it },
                                    onInject = { injecting = !injecting },
                                    onStop = { injecting = false }
                                )
                                OrbitScreen.AI -> MediaToolsScreen(
                                    onPick = {
                                        mediaCallback = { uri ->
                                            if (uri != null) {
                                                runCatching { contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                                                media = MediaPicker.describe(this@MainActivity, uri)
                                                selectedSource = media?.displayName ?: "Selected media"
                                                screen = OrbitScreen.LIVE
                                            }
                                        }
                                        mediaPicker.launch(arrayOf("image/*", "video/*"))
                                    }
                                )
                                OrbitScreen.SETTINGS -> SettingsScreen(cameraReport, apiReport, loop, { loop = it })
                            }
                        }
                    }

                    if (screen != OrbitScreen.START) {
                        BottomNavigation(
                            current = screen,
                            onSelect = { screen = it; selectedTab = it },
                            onCamera = { screen = OrbitScreen.LIVE }
                        )
                    }

                    if (floating && screen != OrbitScreen.START) {
                        Column(
                            Modifier.align(Alignment.CenterEnd).padding(end = 12.dp),
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (floatingMenu) {
                                GlassPanel(Modifier, radius = 18.dp, padding = 8.dp) {
                                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                        FloatingMenuButton(Icons.Rounded.Videocam, "Live Feed") { screen = OrbitScreen.LIVE; floatingMenu = false }
                                        FloatingMenuButton(Icons.Rounded.Shield, "App Vault") { screen = OrbitScreen.VAULT; floatingMenu = false }
                                        FloatingMenuButton(Icons.Rounded.FlipCameraAndroid, "Switch source") { selectedSource = "Select a new source"; floatingMenu = false }
                                    }
                                }
                            }
                            Button(
                                onClick = { floatingMenu = !floatingMenu },
                                modifier = Modifier.size(52.dp),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Ink),
                                contentPadding = PaddingValues(0.dp)
                            ) { Icon(Icons.Rounded.CameraAlt, null) }
                        }
                    }

                    if (showAddApp) {
                        AlertDialog(
                            onDismissRequest = { showAddApp = false },
                            containerColor = Color(0xFF0A2738),
                            title = { Text("Add to App Vault", color = Color.White, fontWeight = FontWeight.Bold) },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Import an APK to inspect its package metadata. Installing it uses Android's own installer and confirmation; it will not run inside an isolated Orbit container.", color = Muted, fontSize = 12.sp)
                                    Button(
                                        onClick = {
                                            showAddApp = false
                                            apkPicker.launch(arrayOf("application/vnd.android.package-archive", "application/octet-stream"))
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Ink)
                                    ) {
                                        Icon(Icons.Rounded.UploadFile, null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Choose APK")
                                    }
                                }
                            },
                            confirmButton = { TextButton(onClick = { showAddApp = false }) { Text("Close", color = Muted) } }
                        )
                    }

                    apkInfo?.let {
                        if (screen == OrbitScreen.HOME || screen == OrbitScreen.VAULT) {
                            // The inspection result is displayed in the relevant screen.
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StartScreen(onStart: () -> Unit) {
    Box(Modifier.fillMaxSize().background(
        Brush.radialGradient(listOf(Color(0xFF0A6D8F), Color(0xFF06394E), Color(0xFF031826)), radius = 950f)
    )) {
        Box(Modifier.size(8.dp).offset(38.dp, 70.dp).background(Cyan.copy(alpha = .7f), CircleShape).blur(2.dp))
        Box(Modifier.size(6.dp).align(Alignment.TopEnd).offset((-34).dp, 110.dp).background(Cyan.copy(alpha = .55f), CircleShape).blur(2.dp))
        Column(
            Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(Modifier.height(8.dp))
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Box(Modifier.size(230.dp).background(Cyan.copy(alpha = .16f), CircleShape).blur(55.dp))
                Column(
                    Modifier.width(190.dp).height(155.dp).clip(RoundedCornerShape(28.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF253C4B), Color(0xFF102838))))
                        .border(1.dp, Cyan.copy(alpha = .45f), RoundedCornerShape(28.dp)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(Modifier.size(88.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFF1B3A4B), Ink))).border(4.dp, Cyan.copy(alpha = .7f), CircleShape), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(48.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFF06394E), Cyan, Color.White.copy(alpha = .8f)))), contentAlignment = Alignment.Center) {
                            Box(Modifier.size(15.dp).clip(CircleShape).background(Deep))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("ORBIT CAMERA", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(17.dp)) {
                Text("Welcome to", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Text("Orbit Virtual Space", color = Cyan, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Text("A transparent media workspace, app library and camera capability assistant in one app.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
                Button(
                    onClick = onStart,
                    modifier = Modifier.width(192.dp).height(50.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Ink)
                ) { Text("Start", fontWeight = FontWeight.Bold, fontSize = 14.sp) }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun HomeScreen(
    search: String,
    onSearch: (String) -> Unit,
    category: OrbitCategory,
    onCategory: (OrbitCategory) -> Unit,
    onNavigate: (OrbitScreen) -> Unit,
    floating: Boolean,
    onFloating: () -> Unit,
    onDiagnostics: () -> Unit
) {
    val features = listOf(
        Feature("Live Cam Engine", "Local video / image preview", Icons.Rounded.Videocam, OrbitCategory.LIVE, "READY") { onNavigate(OrbitScreen.LIVE) },
        Feature("App Vault", "Installed app workspace", Icons.Rounded.Shield, OrbitCategory.VAULT, "LIBRARY") { onNavigate(OrbitScreen.VAULT) },
        Feature("Floating HUD", "In-app quick controller", Icons.Rounded.CameraAlt, OrbitCategory.LIVE, if (floating) "ON" else "OFF", onFloating),
        Feature("Media Tools", "Preview and rotate media", Icons.Rounded.AutoAwesome, OrbitCategory.AI, "TOOLS") { onNavigate(OrbitScreen.AI) },
        Feature("Device Diagnostics", "Camera capability report", Icons.Rounded.LocationOn, OrbitCategory.VAULT, "INFO", onDiagnostics),
        Feature("Loop Engine", "Repeat local video preview", Icons.Rounded.Repeat, OrbitCategory.LIVE, "READY") { onNavigate(OrbitScreen.LIVE) }
    )
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDiagnostics, modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Glass.copy(alpha = .75f))) {
                Icon(Icons.Rounded.GridView, null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Box(Modifier.size(38.dp).clip(CircleShape).background(GlassDark).border(2.dp, Cyan, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Person, null, tint = Cyan, modifier = Modifier.size(18.dp))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Hello Creator", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 21.sp)
            Text("Control your media workspace & app library", color = Muted, fontSize = 11.sp)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            OutlinedTextField(
                value = search, onValueChange = onSearch,
                modifier = Modifier.weight(1f).height(50.dp),
                placeholder = { Text("Search apps, media, tools...", fontSize = 11.sp, color = Muted) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Muted, modifier = Modifier.size(17.dp)) },
                singleLine = true, shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Cyan, unfocusedBorderColor = Color.White.copy(alpha = .1f),
                    focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                    cursorColor = Cyan, focusedContainerColor = Glass.copy(alpha = .8f),
                    unfocusedContainerColor = Glass.copy(alpha = .8f)
                )
            )
            IconButton(onClick = onDiagnostics, modifier = Modifier.size(45.dp).clip(RoundedCornerShape(13.dp)).background(Cyan)) {
                Icon(Icons.Rounded.Tune, null, tint = Ink)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Categories", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            Text("View all", color = Cyan, fontSize = 11.sp, modifier = Modifier.clickable { onCategory(OrbitCategory.ALL) })
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OrbitCategory.values().forEach { item ->
                val selected = category == item
                Surface(
                    onClick = { onCategory(item) }, shape = CircleShape,
                    color = if (selected) Cyan else Glass.copy(alpha = .8f)
                ) {
                    Text(item.label, modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp), color = if (selected) Ink else Color.White, fontSize = 10.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                }
            }
        }
        Text("Quick Modules", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            features.filter { (category == OrbitCategory.ALL || it.category == category) && (search.isBlank() || (it.title + " " + it.description).contains(search, true)) }
                .chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { feature -> FeatureCard(feature, Modifier.weight(1f)) }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
        }
        Spacer(Modifier.height(82.dp))
    }
}

private data class Feature(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val category: OrbitCategory,
    val badge: String,
    val action: () -> Unit
)

@Composable
private fun FeatureCard(feature: Feature, modifier: Modifier = Modifier) {
    GlassPanel(modifier.clickable(onClick = feature.action), radius = 18.dp, padding = 13.dp) {
        Column(Modifier.fillMaxWidth().heightIn(min = 126.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Cyan.copy(alpha = .16f)), contentAlignment = Alignment.Center) {
                    Icon(feature.icon, null, tint = Cyan, modifier = Modifier.size(21.dp))
                }
                Text(feature.badge, color = if (feature.badge == "ON") Emerald else Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(feature.title, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(feature.description, color = Muted, fontSize = 9.sp, lineHeight = 12.sp, minLines = 2)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Open module", color = Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Icon(Icons.Rounded.ArrowForward, null, tint = Ink, modifier = Modifier.size(23.dp).clip(RoundedCornerShape(7.dp)).background(Cyan).padding(5.dp))
            }
        }
    }
}

@Composable
private fun VaultScreen(
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onLaunch: (InstalledApp) -> Unit,
    installedApps: List<InstalledApp>,
    engineStatus: com.virtualspace.engine.EngineStatus,
    apkInfo: String?,
    onInstallApk: () -> Unit,
    apkInstallStatus: String?
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ScreenHeader("App Vault", onBack, onAdd, Icons.Rounded.Add)
        GlassPanel(Modifier.fillMaxWidth(), radius = 18.dp, padding = 14.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Memory, null, tint = Cyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Virtual runtime", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Text("NOT READY", color = Color(0xFFFBBF24), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                Text(engineStatus.detail, color = Muted, fontSize = 9.sp, lineHeight = 13.sp)
                Text("Virtual app install and launch are disabled until the engine passes API 35/36 validation.", color = Muted, fontSize = 9.sp)
            }
        }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Brush.horizontalGradient(listOf(Cyan.copy(alpha = .2f), GlassDark))).border(1.dp, Cyan.copy(alpha = .3f), RoundedCornerShape(20.dp)).padding(15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("APP WORKSPACE", color = Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Text("Installed app shortcuts", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Launches apps through Android. Isolated cloning is not available in this build.", color = Muted, fontSize = 10.sp, lineHeight = 14.sp)
            }
            Icon(Icons.Rounded.Shield, null, tint = Cyan, modifier = Modifier.size(42.dp))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Apps on this device", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text("${installedApps.size} found", color = Cyan, fontSize = 10.sp)
        }
        if (installedApps.isEmpty()) {
            InfoCard("No launcher apps found", "Android did not return any launcher-visible apps for this profile.")
        } else {
            installedApps.forEach { app ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
                        .background(Glass.copy(alpha = .78f))
                        .border(1.dp, Color.White.copy(alpha = .08f), RoundedCornerShape(15.dp))
                        .clickable { onLaunch(app) }
                        .padding(horizontal = 13.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(Cyan.copy(alpha = .15f)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Android, null, tint = Cyan, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(app.label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(app.packageName, color = Muted, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.Rounded.OpenInNew, null, tint = Cyan, modifier = Modifier.size(17.dp))
                }
            }
        }
        OutlinedButton(onClick = onAdd, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.outlinedButtonColors(contentColor = Cyan)) {
            Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(8.dp)); Text("Import APK for inspection")
        }
        if (apkInfo != null) {
            Button(onClick = onInstallApk, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Ink)) {
                Icon(Icons.Rounded.Android, null); Spacer(Modifier.width(8.dp)); Text("Continue to Android Installer")
            }
            apkInstallStatus?.let { InfoCard("Installation status", it) }
        }
        GlassPanel(Modifier.fillMaxWidth(), radius = 18.dp, padding = 15.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lock, null, tint = Cyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(9.dp))
                    Column {
                        Text("Privacy & permissions", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text("Transparent, user-controlled access", color = Muted, fontSize = 9.sp)
                    }
                }
                Divider(color = Color.White.copy(alpha = .08f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Visibility, null, tint = Cyan, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(9.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Visible app identity", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Text("No stealth icon or hidden background mode", color = Muted, fontSize = 9.sp)
                    }
                    Text("ON", color = Emerald, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CameraAlt, null, tint = Cyan, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(9.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Camera privacy", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Text("Camera is used only after a visible permission request", color = Muted, fontSize = 9.sp)
                    }
                    Text("USER", color = Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        apkInfo?.let { InfoCard("Last APK inspection", it) }
        Spacer(Modifier.height(85.dp))
    }
}

@Composable
private fun LiveScreen(
    selectedSource: String,
    media: PickedMedia?,
    injecting: Boolean,
    rotation: Int,
    loop: Boolean,
    onBack: () -> Unit,
    onPick: () -> Unit,
    onRotate: () -> Unit,
    onLoop: (Boolean) -> Unit,
    onInject: () -> Unit,
    onStop: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            IconButton(onClick = onBack, modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Glass)) { Icon(Icons.Rounded.ArrowBack, null, tint = Color.White) }
            Text("Orbit Live Feed", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            IconButton(onClick = onPick, modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(GlassDark)) { Icon(Icons.Rounded.Sync, null, tint = Cyan) }
        }
        Box(Modifier.weight(1f).padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(25.dp)).border(1.dp, Cyan.copy(alpha = .4f), RoundedCornerShape(25.dp)).background(Color(0xFF051D2A)), contentAlignment = Alignment.Center) {
            Column(Modifier.fillMaxSize().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Row(Modifier.align(Alignment.Start).clip(CircleShape).background(Color.Black.copy(alpha = .5f)).padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(if (injecting) Emerald else Red))
                    Spacer(Modifier.width(6.dp))
                    Text(if (injecting) "LOCAL PREVIEW ACTIVE" else "STANDBY", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.weight(1f))
                if (media != null) {
                    MediaPreview(uri = media.uri, isVideo = media.isVideo, rotation = rotation, loop = loop)
                } else {
                    Icon(Icons.Rounded.Videocam, null, tint = Cyan, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("No media selected", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    Text("Pick an image or video to preview", color = Muted, fontSize = 10.sp)
                }
                Spacer(Modifier.weight(1f))
                Text(selectedSource, color = Color.White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Local media preview • not a system-wide camera feed", color = Muted, fontSize = 9.sp)
            }
        }
        GlassPanel(Modifier.fillMaxWidth().padding(top = 15.dp), radius = 30.dp, padding = 19.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.width(40.dp).height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = .3f)).align(Alignment.CenterHorizontally))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Virtual Feed Controller", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("Preview", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Text("Select a local media file and control its preview.", color = Muted, fontSize = 10.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ControlTile("Pick media", Icons.Rounded.FolderOpen, Modifier.weight(1f), onPick)
                    ControlTile("Rotate", Icons.Rounded.ScreenRotation, Modifier.weight(1f), onRotate)
                    ControlTile(if (loop) "Loop ON" else "Loop OFF", Icons.Rounded.Repeat, Modifier.weight(1f), { onLoop(!loop) })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = { if (media != null) onInject() else onPick() },
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = if (injecting) Emerald else Cyan, contentColor = Ink)
                    ) { Text(if (injecting) "Preview Active" else "Start Local Preview", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                    IconButton(onClick = onStop, modifier = Modifier.size(45.dp).border(1.dp, Color.White.copy(alpha = .35f), CircleShape)) { Icon(Icons.Rounded.Stop, null, tint = Red) }
                }
            }
        }
        Spacer(Modifier.height(82.dp))
    }
}

@Composable
private fun MediaToolsScreen(onPick: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ScreenHeader("Media Tools", {}, null, null)
        GlassPanel(Modifier.fillMaxWidth(), radius = 20.dp, padding = 16.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Icon(Icons.Rounded.Face, null, tint = Cyan, modifier = Modifier.size(26.dp))
                Text("Media effects workspace", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("Import your own media for local preview and rotation. This build does not impersonate a person or alter identity signals.", color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
                Button(onClick = onPick, colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Ink), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Rounded.UploadFile, null); Spacer(Modifier.width(8.dp)); Text("Choose media")
                }
            }
        }
        GlassPanel(Modifier.fillMaxWidth(), radius = 20.dp, padding = 16.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Mic, null, tint = Cyan, modifier = Modifier.size(25.dp))
                Text("Microphone diagnostics", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Audio input permissions are requested only when a future audio feature needs them. No voice cloning or impersonation is active.", color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
            }
        }
        Spacer(Modifier.height(85.dp))
    }
}

@Composable
private fun SettingsScreen(cameraReport: String, apiReport: String, loop: Boolean, onLoop: (Boolean) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
        ScreenHeader("Engine Settings", {}, null, null)
        GlassPanel(Modifier.fillMaxWidth(), radius = 20.dp, padding = 16.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SettingRow("Preview quality", "Uses the selected source resolution", "AUTO")
                Divider(color = Color.White.copy(alpha = .08f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Loop local video", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                        Text("Repeat the selected preview", color = Muted, fontSize = 9.sp)
                    }
                    Switch(checked = loop, onCheckedChange = onLoop)
                }
                Divider(color = Color.White.copy(alpha = .08f))
                SettingRow("Floating assist", "In-app shortcut only", "MANUAL")
                SettingRow("Permissions", "Requested only when a feature needs access", "USER")
            }
        }
        InfoCard("Camera hardware capability", cameraReport)
        InfoCard("Camera API inventory", apiReport)
        InfoCard("Platform limitation", "A normal third-party app cannot install a camera HAL or replace the camera feed in unrelated apps. This build currently provides local media preview and read-only capability diagnostics.")
        Spacer(Modifier.height(85.dp))
    }
}

@Composable
private fun BottomNavigation(current: OrbitScreen, onSelect: (OrbitScreen) -> Unit, onCamera: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(72.dp).background(Color(0xF5062436)).border(width = 1.dp, color = Color.White.copy(alpha = .07f)).padding(horizontal = 21.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        NavItem(Icons.Rounded.Home, current == OrbitScreen.HOME) { onSelect(OrbitScreen.HOME) }
        NavItem(Icons.Rounded.Shield, current == OrbitScreen.VAULT) { onSelect(OrbitScreen.VAULT) }
        Button(onClick = onCamera, modifier = Modifier.size(56.dp).offset(y = (-9).dp), shape = CircleShape, colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Ink), contentPadding = PaddingValues(0.dp)) {
            Icon(Icons.Rounded.CameraAlt, null, modifier = Modifier.size(23.dp))
        }
        NavItem(Icons.Rounded.AutoAwesome, current == OrbitScreen.AI) { onSelect(OrbitScreen.AI) }
        NavItem(Icons.Rounded.Settings, current == OrbitScreen.SETTINGS) { onSelect(OrbitScreen.SETTINGS) }
    }
}

@Composable
private fun NavItem(icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(42.dp)) {
        Icon(icon, null, tint = if (selected) Cyan else Muted.copy(alpha = .7f), modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun ScreenHeader(title: String, onBack: () -> Unit, onAdd: (() -> Unit)?, addIcon: ImageVector?) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        IconButton(onClick = onBack, modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Glass)) {
            Icon(Icons.Rounded.ArrowBack, null, tint = Color.White, modifier = Modifier.size(16.dp))
        }
        Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        if (onAdd != null && addIcon != null) {
            IconButton(onClick = onAdd, modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Cyan)) {
                Icon(addIcon, null, tint = Ink, modifier = Modifier.size(16.dp))
            }
        } else Spacer(Modifier.size(38.dp))
    }
}

@Composable
private fun ControlTile(title: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(13.dp)).background(GlassDark).clickable(onClick = onClick).padding(vertical = 11.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, null, tint = Cyan, modifier = Modifier.size(16.dp))
        Text(title, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun FloatingMenuButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(Cyan.copy(alpha = .18f))) {
        Icon(icon, contentDescription = label, tint = Cyan, modifier = Modifier.size(17.dp))
    }
}

@Composable
private fun GlassPanel(modifier: Modifier = Modifier, radius: androidx.compose.ui.unit.Dp = 18.dp, padding: androidx.compose.ui.unit.Dp = 14.dp, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(radius)).background(Glass.copy(alpha = .72f)).border(1.dp, Color.White.copy(alpha = .08f), RoundedCornerShape(radius)).padding(padding),
        content = content
    )
}

@Composable
private fun InfoCard(title: String, body: String) {
    GlassPanel(Modifier.fillMaxWidth(), radius = 17.dp, padding = 14.dp) {
        Text(title, color = Cyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(5.dp))
        Text(body, color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
    }
}

@Composable
private fun SettingRow(title: String, description: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text(description, color = Muted, fontSize = 9.sp)
        }
        Text(value, color = Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}
