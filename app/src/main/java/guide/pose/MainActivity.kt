package guide.pose

import android.Manifest.permission.*
import android.content.ContentValues
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.view.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import java.util.concurrent.Executors
import kotlinx.coroutines.delay

import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.text.style.TextAlign

val ink = Color(0xff111217)
val paper = Color(0xfff7f8fb)
val blue = Color(0xff0075f6)
val mint = Color(0xff82efbc)
val yellow = Color(0xffffd457)
val night = Color(0xff090a0c)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val permissions = if (Build.VERSION.SDK_INT<29) arrayOf(CAMERA,WRITE_EXTERNAL_STORAGE) else arrayOf(CAMERA)
            val library = remember { LibraryState(this) }
            var selected by rememberSaveable { mutableStateOf<String?>(null) }
            var pending by rememberSaveable { mutableStateOf<String?>(null) }
            var sequence by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
            val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
                if (permissions.all { p -> it[p]==true }) selected=pending
                else Toast.makeText(this,"Allow camera access in Settings to take photos",Toast.LENGTH_LONG).show()
            }
            val light=selected==null
            val view=LocalView.current
            SideEffect {
                WindowCompat.getInsetsController(window,view).apply {
                    isAppearanceLightStatusBars=light
                    isAppearanceLightNavigationBars=light
                }
            }
            MaterialTheme(colorScheme=if(light) lightColorScheme(primary=blue,background=paper,onBackground=ink)
                    else darkColorScheme(primary=yellow,background=night,onBackground=paper)) {
                Surface(Modifier.fillMaxSize(),color=if(light) paper else night,contentColor=if(light) ink else paper) {
                    Box(Modifier.safeDrawingPadding()) {
                        val state=androidx.compose.runtime.saveable.rememberSaveableStateHolder()
                        val pose = poses.find { it.name==selected }
                        if (pose==null) state.SaveableStateProvider("library") {
                            Library(library) { chosen,results ->
                                sequence=ArrayList(results.map { it.name })
                                pending=chosen.name
                                if (permissions.all { p -> checkSelfPermission(p)==PackageManager.PERMISSION_GRANTED }) selected=chosen.name
                                else ask.launch(permissions)
                            }
                        } else CameraScreen(this@MainActivity,pose,sequence=sequence,change={selected=it},library=library) {
                            selected=null
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CameraScreen(activity:MainActivity, pose:Pose, sample:ImageBitmap?=null,
                 sequence:List<String>, change:(String)->Unit, library:LibraryState, back:()->Unit) {
    var mirror by rememberSaveable { mutableStateOf(false) }
    val target by rememberUpdatedState(remember(pose,mirror) { pose.target(mirror) })
    var front by remember { mutableStateOf(true) }
    var opacity by remember { mutableFloatStateOf(.58f) }
    var timer by remember { mutableIntStateOf(0) }
    var count by remember { mutableIntStateOf(-1) }
    var saving by remember { mutableStateOf(false) }
    var automatic by remember { mutableStateOf(false) }
    var lastMatch by remember { mutableLongStateOf(0L) }
    val busy = count>=0 || saving
    fun leave() {
        if(count>=0) { count=-1; automatic=false }
        else if(!saving) back()
    }
    BackHandler { leave() }
    val main = ContextCompat.getMainExecutor(activity)
    val camera = remember(front) { LifecycleCameraController(activity) }
    val preview = remember(front) { PreviewView(activity).apply {
        implementationMode=PreviewView.ImplementationMode.COMPATIBLE
        setScreenFlashWindow(activity.window)
    } }
    var feedback by remember(front) { mutableStateOf(Feedback(null,"Line up with the guide")) }
    var ready by remember(front) { mutableStateOf(sample!=null) }
    var hardware by remember(front) { mutableStateOf(false) }
    var flash by remember(front) { mutableStateOf(Flash.Off) }
    val modes=flashModes(front,hardware)
    var zoom by remember(front) { mutableFloatStateOf(1f) }
    var maxZoom by remember(front) { mutableFloatStateOf(if(sample==null) 1f else 3f) }
    var minZoom by remember(front) { mutableFloatStateOf(1f) }
    var tracking by remember(front) { mutableStateOf(true) }
    LaunchedEffect(pose,mirror,front) {
        lastMatch=0L
        feedback=Feedback(null,if(tracking) "Line up with the guide" else "Line up manually")
    }
    var failed by remember(front) { mutableStateOf(false) }
    fun toast(message:String) = Toast.makeText(activity,message,Toast.LENGTH_SHORT).show()
    if (sample==null) DisposableEffect(camera) {
        val worker=Executors.newSingleThreadExecutor()
        var active=true
        val tracker=Tracker(activity.applicationContext,front) { points ->
            main.execute {
                if(active) {
                    val result=if(points==null) {
                        tracking=false
                        automatic=false
                        Feedback(null,"Tracking unavailable · line up manually")
                    } else compare(target,points)
                    feedback=result
                    lastMatch=if ((result.score ?: 0)>=90) android.os.SystemClock.elapsedRealtime() else 0L
                    if (automatic && lastMatch==0L && count>=0) count=-1
                }
            }
        }
        val observer=androidx.lifecycle.Observer<PreviewView.StreamState> {
            ready=it==PreviewView.StreamState.STREAMING
            if(!ready) { count=-1; lastMatch=0L }
            else hardware=camera.cameraInfo?.hasFlashUnit()==true
        }
        preview.previewStreamState.observe(activity,observer)
        val zoomObserver=androidx.lifecycle.Observer<androidx.camera.core.ZoomState?> { value ->
            if(value!=null) {
                zoom=value.zoomRatio
                maxZoom=value.maxZoomRatio
                minZoom=value.minZoomRatio
            }
        }
        camera.zoomState.observe(activity,zoomObserver)
        val init=camera.initializationFuture
        init.addListener({
            if(active) try {
                init.get()
                camera.cameraSelector=if(front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                camera.setEnabledUseCases(CameraController.IMAGE_CAPTURE or CameraController.IMAGE_ANALYSIS)
                camera.setImageAnalysisAnalyzer(worker,tracker)
                camera.bindToLifecycle(activity)
                preview.controller=camera
            } catch(e:Exception) { failed=true }
        },main)
        onDispose {
            active=false
            preview.previewStreamState.removeObserver(observer)
            camera.zoomState.removeObserver(zoomObserver)
            camera.clearImageAnalysisAnalyzer()
            preview.controller=null
            camera.unbind()
            worker.execute { tracker.close() }
            worker.shutdown()
        }
    }
    fun freshMatch() = android.os.SystemClock.elapsedRealtime()-lastMatch < 800L && lastMatch>0
    LaunchedEffect(automatic,ready,front,pose,mirror,(feedback.score ?: 0)>=90,busy) {
        if (automatic && ready && !busy && freshMatch()) {
            repeat(15) {
                delay(100)
                if (!freshMatch()) return@LaunchedEffect
            }
            count=3
        }
    }
    LaunchedEffect(count) {
        if(count>0) {
            delay(1000)
            if (automatic && !freshMatch()) count=-1 else count--
        } else if(count==0 && ready) {
            count=-1
            if (automatic && !freshMatch()) return@LaunchedEffect
            automatic=false
            saving=true
            val values=ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME,"PoseGuide_${System.currentTimeMillis()}.jpg")
                put(MediaStore.Images.Media.MIME_TYPE,"image/jpeg")
                if(Build.VERSION.SDK_INT>=29) put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/PoseGuide")
            }
            val options=ImageCapture.OutputFileOptions.Builder(activity.contentResolver,
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values).setMetadata(
                ImageCapture.Metadata().apply { isReversedHorizontal=front }).build()
            try {
                camera.takePicture(options,main,object:ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                        saving=false
                        toast("Saved to gallery")
                    }
                    override fun onError(error: ImageCaptureException) {
                        saving=false
                        toast("Couldn't save photo. Check storage.")
                    }
                })
            } catch(e:Exception) { saving=false; toast("Camera unavailable") }
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal=10.dp),horizontalAlignment=Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().heightIn(min=54.dp),verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.SpaceBetween) {
            IconButton(::leave,enabled=!saving) {
                Icon(Icons.Default.KeyboardArrowLeft,"Back to library",Modifier.size(32.dp),tint=Color.White)
            }
            Tool(Glyph.Bolt,if(modes.size==1) "No flash" else flash.name,
                "Flash: ${flash.name}",flash!=Flash.Off,!busy && ready && modes.size>1) {
                val next=modes[(modes.indexOf(flash)+1)%modes.size]
                try {
                    if(sample==null) camera.imageCaptureFlashMode=next.mode
                    flash=next
                } catch(e:RuntimeException) { toast("Flash unavailable on this lens") }
            }
            Tool(Glyph.Timer,if(timer==0)"Off" else "${timer}s","Timer: $timer seconds",timer>0,!busy) {
                automatic=false
                timer=when(timer){0->3;3->5;5->10;else->0}
            }
            Tool(Glyph.Mirror,null,"Mirror guide",mirror,!busy) { mirror=!mirror }
            Tool(Glyph.Frame,"Auto","Automatic capture",automatic,!busy && tracking) {
                automatic=!automatic
                timer=0
                if(automatic) toast("Hold a 90% match to start a 3-second timer")
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center) {
            Box(Modifier.aspectRatio(.75f).clip(RoundedCornerShape(24.dp)).background(Color.Black)) {
                if(sample!=null) Image(sample,null,Modifier.fillMaxSize(),contentScale=androidx.compose.ui.layout.ContentScale.Crop)
                else key(front) { AndroidView({preview},Modifier.fillMaxSize()) }
                Guide(pose,Modifier.fillMaxSize().alpha(opacity),camera=true,mirror=mirror)
                Text(if(failed)"Camera unavailable · try switching lenses" else pose.tip,
                    Modifier.align(Alignment.TopCenter).padding(10.dp).background(Color.Black.copy(.62f),RoundedCornerShape(18.dp))
                        .padding(horizontal=14.dp,vertical=8.dp),fontSize=14.sp,letterSpacing=0.sp,
                    color=Color.White,textAlign=TextAlign.Center)
                if(count>0) Text(count.toString(),Modifier.align(Alignment.Center),fontSize=80.sp,color=Color.White)
                ZoomStrip(minZoom,maxZoom,zoom,ready && !busy,Modifier.align(Alignment.BottomCenter)) {
                    if(sample==null) camera.setZoomRatio(it) else zoom=it
                }
            }
        }
        Text(if(count>0) "Tap the shutter to cancel" else if(failed)"Check your camera permissions"
            else (feedback.score?.let { "$it%   ·   " } ?: "")+feedback.hint,
            color=if((feedback.score ?: 0)>=90) mint else paper,fontSize=14.sp,letterSpacing=0.sp,
            modifier=Modifier.padding(top=9.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically) {
            Text("Guide",color=Color.White,fontSize=14.sp)
            ShadowSlider(opacity,{opacity=it},Modifier.weight(1f).padding(horizontal=14.dp))
            Text("${(opacity*100).toInt()}%",color=Color.White,fontSize=14.sp)
        }
        val idx=sequence.indexOf(pose.name)
        val canSwitch=sequence.size>1 && !busy
        Row(Modifier.fillMaxWidth().padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.Center) {
            IconButton({change(sequence[(idx+sequence.size-1)%sequence.size])},enabled=canSwitch) {
                Icon(Icons.Default.KeyboardArrowLeft,"Previous pose")
            }
            Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally) {
                Text(pose.name,fontSize=18.sp,fontWeight=FontWeight.SemiBold,color=Color.White,letterSpacing=(-.3).sp)
                Text("${idx+1} of ${sequence.size}",fontSize=12.sp,color=Color(0xffb4b4bb))
            }
            IconButton({change(sequence[(idx+1)%sequence.size])},enabled=canSwitch) {
                Icon(Icons.Default.KeyboardArrowRight,"Next pose")
            }
        }
        Box(Modifier.fillMaxWidth().padding(horizontal=24.dp,vertical=10.dp),contentAlignment=Alignment.Center) {
            val saved=pose.name in library.favorites
            IconButton({library.toggle(pose.name)},Modifier.align(Alignment.CenterStart).background(Color(0xff28282c),CircleShape)) {
                Icon(if(saved)Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    if(saved)"Remove favorite" else "Save pose",tint=if(saved)Color(0xffff4869) else Color.White)
            }
            Box(Modifier.size(76.dp).border(3.dp,Color.White,CircleShape).padding(6.dp)
                .clip(if(count>0)RoundedCornerShape(15.dp) else CircleShape)
                .background(when { count>0->yellow; ready && !saving->Color.White;else->Color.Gray })
                .clickable(enabled=ready && !saving) { automatic=false; count=if(count>0) -1 else timer }
                .semantics { contentDescription=if(count>0)"Cancel timer" else "Take photo" })
            IconButton({front=!front},Modifier.align(Alignment.CenterEnd).background(Color(0xff28282c),CircleShape),enabled=!busy) {
                GlyphIcon(Glyph.Flip,"Switch camera",Color.White)
            }
        }
    }
}
