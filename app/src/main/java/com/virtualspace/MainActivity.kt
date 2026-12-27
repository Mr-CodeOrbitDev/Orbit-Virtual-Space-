package com.virtualspace

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virtualspace.camera.CameraApiDiagnosticsProbe
import com.virtualspace.container.ApkInspector
import com.virtualspace.media.CameraCapabilityProbe
import com.virtualspace.media.MediaPicker
import com.virtualspace.media.MediaPreview
import com.virtualspace.media.PickedMedia

private val navy=Color(0xFF080D1C)
private val panel=Color(0xFF111B31)
private val cyan=Color(0xFF42E8F5)
private val violet=Color(0xFF9B78FF)
private val muted=Color(0xFF9AA9C4)

class MainActivity:ComponentActivity(){
 private var mediaCallback:((Uri?)->Unit)?=null
 private val mediaPicker=registerForActivityResult(ActivityResultContracts.OpenDocument()){mediaCallback?.invoke(it);mediaCallback=null}
 private val apkPicker=registerForActivityResult(ActivityResultContracts.OpenDocument()){uri->if(uri!=null){runCatching{contentResolver.takePersistableUriPermission(uri,android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)};apkInfo=ApkInspector.inspect(this,uri)}}
 private var apkInfo by mutableStateOf<String?>(null)
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{
  MaterialTheme(colorScheme=darkColorScheme(primary=cyan,secondary=violet,background=navy,surface=panel,onPrimary=navy)){
   var tab by remember{mutableIntStateOf(0)}
   var media by remember{mutableStateOf<PickedMedia?>(null)}
   var rotation by remember{mutableIntStateOf(0)}
   var loop by remember{mutableStateOf(true)}
   val ctx=androidx.compose.ui.platform.LocalContext.current
   val cam=remember{CameraCapabilityProbe.inspect(ctx).asText()}
   val api=remember{CameraApiDiagnosticsProbe.inspect(ctx).asText()}
   Scaffold(containerColor=navy,bottomBar={NavigationBar(containerColor=Color(0xFF0D1528)){
    listOf(Triple("Home",Icons.Rounded.Home,0),Triple("Apps",Icons.Rounded.Apps,1),Triple("Media",Icons.Rounded.PermMedia,2),Triple("Settings",Icons.Rounded.Settings,3)).forEach{n->NavigationBarItem(selected=tab==n.third,onClick={tab=n.third},icon={Icon(n.second,n.first)},label={Text(n.first,fontSize=10.sp)},colors=NavigationBarItemDefaults.colors(selectedIconColor=cyan,selectedTextColor=cyan,indicatorColor=cyan.copy(alpha=.12f),unselectedIconColor=muted,unselectedTextColor=muted))}
   }}){p->Column(Modifier.fillMaxSize().padding(p).verticalScroll(rememberScrollState()).padding(18.dp),verticalArrangement=Arrangement.spacedBy(15.dp)){
    Row(verticalAlignment=Alignment.CenterVertically){Icon(Icons.Rounded.Public,null,tint=cyan,modifier=Modifier.size(38.dp));Spacer(Modifier.width(10.dp));Column(Modifier.weight(1f)){Text("ORBIT",fontWeight=FontWeight.Black,color=Color.White,letterSpacing=3.sp,fontSize=18.sp);Text("VIRTUAL SPACE",color=muted,fontSize=9.sp,letterSpacing=2.sp)};Icon(Icons.Rounded.NotificationsNone,null,tint=Color.White)}
    when(tab){
     0->{OrbitHero();Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){SmallStat("APP SPACE","Ready to set up",Modifier.weight(1f));SmallStat("ANDROID",android.os.Build.VERSION.RELEASE,Modifier.weight(1f))}
      Heading("Quick actions","YOUR WORKSPACE")
      Action("Import APK","Inspect package and version details",Icons.Rounded.FileOpen){apkPicker.launch(arrayOf("application/vnd.android.package-archive"))}
      Action("Open media workspace","Preview image or video",Icons.Rounded.PermMedia){tab=2}
      apkInfo?.let{Info("APK inspection result",it)}
      Heading("Device diagnostics","READ-ONLY CHECKS");Info("Camera capability",cam);Info("Camera API inventory",api)
      Text("APK cloning and isolated app execution are not enabled in this build. Diagnostics do not inject camera feeds into other apps.",color=muted,fontSize=11.sp)
     }
     1->{Heading("App library","VIRTUAL WORKSPACE");OrbitHero();Action("Choose APK","Inspect an APK from device storage",Icons.Rounded.Add){apkPicker.launch(arrayOf("application/vnd.android.package-archive"))};apkInfo?.let{Info("APK details",it)};Info("Runtime status","The library UI is ready. APK cloning and launching require a verified virtualization runtime and are not active yet.")}
     2->{Heading("Media workspace","LOCAL PREVIEW");Action("Choose image or video","Open Android document picker",Icons.Rounded.PhotoLibrary){mediaCallback={u->if(u!=null){runCatching{contentResolver.takePersistableUriPermission(u,android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)};media=MediaPicker.describe(this@MainActivity,u)}};mediaPicker.launch(arrayOf("video/*","image/*"))};media?.let{m->Text(m.displayName,color=Color.White);MediaPreview(uri=m.uri,isVideo=m.isVideo,rotation=rotation,loop=loop);Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedButton(onClick={rotation=(rotation+90)%360}){Text("Rotate $rotation°")};OutlinedButton(onClick={rotation=0}){Text("Reset")}};Row(verticalAlignment=Alignment.CenterVertically){Text("Loop video",color=Color.White);Switch(checked=loop,onCheckedChange={loop=it})}}?:Info("No media selected","Choose an image or video to preview it here.")}
     else->{Heading("Settings","PERSONALIZE YOUR SPACE");Info("Appearance","Orbit Dark • Neon Cyan and Violet");Info("Permissions","Permissions are requested only when a feature needs them.");Info("Privacy & isolation","This build does not claim OS-level isolation or privileged device control.");Info("About Orbit","Orbit Virtual Space • Version 1.0.0")}
    }
   }}
  }
 }}
}
@Composable private fun OrbitHero(){
 val t=rememberInfiniteTransition(label="orbit");val angle by t.animateFloat(0f,360f,infiniteRepeatable(tween(9000,easing=LinearEasing)),label="rotation")
 Row(Modifier.fillMaxWidth().height(160.dp).background(Brush.linearGradient(listOf(Color(0xFF182D50),Color(0xFF211A45),Color(0xFF10182D))),RoundedCornerShape(24.dp)).padding(18.dp),verticalAlignment=Alignment.CenterVertically){
  Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)){Text("YOUR SPACE.\nYOUR CONTROL.",color=Color.White,fontSize=21.sp,lineHeight=25.sp,fontWeight=FontWeight.ExtraBold);Text("A smarter workspace for Android.",color=Color(0xFFB7C6DF),fontSize=11.sp);Text("● ORBIT WORKSPACE",color=cyan,fontSize=9.sp,letterSpacing=1.3.sp)}
  Icon(Icons.Rounded.Public,null,tint=cyan,modifier=Modifier.size(75.dp).rotate(angle))
 }
}
@Composable private fun Heading(title:String,sub:String){Column{Text(title,color=Color.White,fontSize=18.sp,fontWeight=FontWeight.Bold);Text(sub,color=muted,fontSize=9.sp,letterSpacing=1.5.sp)}}
@Composable private fun SmallStat(title:String,value:String,modifier:Modifier){Card(modifier,colors=CardDefaults.cardColors(containerColor=panel),shape=RoundedCornerShape(16.dp)){Column(Modifier.padding(14.dp)){Text(title,color=muted,fontSize=9.sp);Text(value,color=Color.White,fontWeight=FontWeight.SemiBold,fontSize=13.sp)}}}
@Composable private fun Action(title:String,desc:String,icon:androidx.compose.ui.graphics.vector.ImageVector,click:()->Unit){Card(onClick=click,colors=CardDefaults.cardColors(containerColor=panel),shape=RoundedCornerShape(17.dp)){Row(Modifier.fillMaxWidth().padding(15.dp),verticalAlignment=Alignment.CenterVertically){Icon(icon,null,tint=cyan,modifier=Modifier.size(30.dp));Spacer(Modifier.width(13.dp));Column(Modifier.weight(1f)){Text(title,color=Color.White,fontWeight=FontWeight.SemiBold);Text(desc,color=muted,fontSize=11.sp)};Icon(Icons.Rounded.ChevronRight,null,tint=violet)}}}
@Composable private fun Info(title:String,body:String){Card(colors=CardDefaults.cardColors(containerColor=panel),shape=RoundedCornerShape(16.dp)){Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){Text(title,color=cyan,fontWeight=FontWeight.SemiBold,fontSize=13.sp);Text(body,color=Color(0xFFC0CBE0),fontSize=11.sp,lineHeight=16.sp)}}}
