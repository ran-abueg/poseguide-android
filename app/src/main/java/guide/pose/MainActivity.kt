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
import androidx.camera.core.FocusMeteringAction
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
                 sequence:List<String>, change:(String)->Unit, library:LibraryState,
                 framing:Framing=remember { Framing(activity) }, back:()->Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        CameraView(activity,pose,sample,sequence,change,library,framing,maxWidth/maxHeight,back)
    }
}

@Composable
private fun CameraView(activity:MainActivity,pose:Pose,sample:ImageBitmap?,sequence:List<String>,
                       change:(String)->Unit,library:LibraryState,framing:Framing,screenAspect:Float,back:()->Unit) {
    LaunchedEffect(pose.name,framing) { framing.select(pose) }
    val aspect=framing.ratio.aspect(screenAspect)
    val frame by rememberUpdatedState(remember(pose,aspect,framing.placement) {
        GuideFrame(pose,aspect,framing.placement)
    })
    var touching by remember { mutableStateOf(false) }
    val editing=framing.open || touching
    val paused by rememberUpdatedState(editing)
    var mirror by rememberSaveable { mutableStateOf(false) }
    val target by rememberUpdatedState(remember(pose,mirror) { pose.target(mirror) })
    var front by remember { mutableStateOf(true) }
    var customOpacity by remember { mutableStateOf<Float?>(null) }
    val opacity=customOpacity ?: when {
        pose.style==Style.Portrait -> .52f
        pose.props.isNotEmpty() || pose.people>1 -> .70f
        else -> .58f
    }
    var timer by remember { mutableIntStateOf(0) }
    var count by remember { mutableIntStateOf(-1) }
    var saving by remember { mutableStateOf(false) }
    var automatic by remember { mutableStateOf(false) }
    var lastMatch by remember { mutableLongStateOf(0L) }
    val busy = count>=0 || saving
    fun leave() {
        if(framing.open) framing.open=false
        else if(count>=0) { count=-1; automatic=false }
        else if(!saving) back()
    }
    BackHandler { leave() }
    val main = ContextCompat.getMainExecutor(activity)
    // FILL_CENTER gives PreviewView, ImageCapture and ImageAnalysis a shared
    // CameraX ViewPort. Rebind even between ratios using the same sensor mode.
    val camera = remember(front,aspect) { LifecycleCameraController(activity) }
    val preview = remember(camera) { PreviewView(activity).apply {
        implementationMode=PreviewView.ImplementationMode.COMPATIBLE
        scaleType=PreviewView.ScaleType.FILL_CENTER
        setScreenFlashWindow(activity.window)
    } }
    var feedback by remember(camera) { mutableStateOf(Feedback(null,"Line up with the guide")) }
    var ready by remember(camera) { mutableStateOf(sample!=null) }
    var canFlip by remember(camera) { mutableStateOf(sample!=null) }
    var hardware by remember(camera) { mutableStateOf(false) }
    var flash by remember(front) { mutableStateOf(Flash.Off) }
    val modes=flashModes(front,hardware)
    var zoom by remember(camera) { mutableFloatStateOf(1f) }
    var maxZoom by remember(camera) { mutableFloatStateOf(if(sample==null) 1f else 3f) }
    var minZoom by remember(camera) { mutableFloatStateOf(1f) }
    var tracking by remember(camera) { mutableStateOf(true) }
    LaunchedEffect(pose.people) { tracking=true }
    LaunchedEffect(pose,mirror,front,aspect,framing.placement,editing) {
        lastMatch=0L
        feedback=Feedback(null,if(tracking) "Line up with the guide" else "Line up manually")
    }
    var failed by remember(camera) { mutableStateOf(false) }
    fun toast(message:String) = Toast.makeText(activity,message,Toast.LENGTH_SHORT).show()
    if (sample==null) DisposableEffect(camera) {
        val worker=Executors.newSingleThreadExecutor()
        var active=true
        val tracker=Tracker(activity.applicationContext,front,{ frame.pose.people }) { points ->
            main.execute {
                if(active && !paused) {
                    val result=if(points==null) {
                        tracking=false
                        automatic=false
                        Feedback(null,"Tracking unavailable · line up manually")
                    } else frame.match(target,frame.pose.observations(points))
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
                val selfie=CameraSelector.DEFAULT_FRONT_CAMERA
                val rear=CameraSelector.DEFAULT_BACK_CAMERA
                val requested=if(front) selfie else rear
                canFlip=camera.hasCamera(if(front) rear else selfie)
                if(!camera.hasCamera(requested)) {
                    // Recreate the controller and tracker together to keep mirroring correct.
                    if(canFlip) front=!front else failed=true
                    return@addListener
                }
                camera.cameraSelector=requested
                camera.setEnabledUseCases(CameraController.IMAGE_CAPTURE or CameraController.IMAGE_ANALYSIS)
                camera.setImageAnalysisAnalyzer(worker,tracker)
                camera.bindToLifecycle(activity)
                preview.controller=camera
                if(flash!=Flash.Off) {
                    try { camera.imageCaptureFlashMode=flash.mode }
                    catch(e:RuntimeException) { flash=Flash.Off }
                }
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
    fun freshMatch() = !paused && android.os.SystemClock.elapsedRealtime()-lastMatch < 800L && lastMatch>0
    LaunchedEffect(automatic,ready,front,pose,mirror,editing,aspect,framing.placement,(feedback.score ?: 0)>=90,busy) {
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
    Box(Modifier.fillMaxSize().background(Color.Black),contentAlignment=Alignment.Center) {
        Box(Modifier.aspectRatio(aspect)) {
            if(sample!=null) Image(sample,null,Modifier.fillMaxSize(),contentScale=androidx.compose.ui.layout.ContentScale.Crop)
            else key(preview) { AndroidView({preview},Modifier.fillMaxSize()) }
            Guide(pose,Modifier.fillMaxSize().alpha(opacity),frame=frame,mirror=mirror)
            GridOverlay(framing.grid)
            if(framing.level) LevelOverlay(activity,if(sample==null) null else
                if(framing.grid==GridLines.Thirds) Tilt(-7f,6f) else Tilt(0f,0f))
            if(!framing.locked && !busy && !framing.open) {
                GuideGestures(framing,{touching=it}) { position ->
                    if(sample==null && ready) {
                        val point=preview.meteringPointFactory.createPoint(position.x,position.y)
                        camera.cameraControl?.startFocusAndMetering(FocusMeteringAction.Builder(point).build())
                    }
                }
            }
            if(count>0) Text(count.toString(),Modifier.align(Alignment.Center),fontSize=80.sp,color=Color.White)
        }
        // Keep controls out of the CameraX viewport calculation. The preview
        // and photo share a crop even while a panel is open.
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to Color.Black.copy(.38f),.17f to Color.Transparent,
            .73f to Color.Transparent,1f to Color.Black.copy(.57f))))
        Column(Modifier.align(Alignment.TopCenter).padding(horizontal=12.dp,vertical=7.dp),
            horizontalAlignment=Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
                horizontalArrangement=Arrangement.SpaceBetween) {
                RoundButton(::leave,enabled=!saving,diameter=42.dp) {
                    Icon(Icons.Default.Close,"Back",Modifier.size(21.dp),tint=Color.White)
                }
                Row(Modifier.widthIn(max=310.dp).weight(1f,fill=false).glass(dark=true)
                    .padding(horizontal=4.dp),verticalAlignment=Alignment.CenterVertically,
                    horizontalArrangement=Arrangement.SpaceEvenly) {
                    Tool(Glyph.Bolt,when(flash) { Flash.Auto->"A"; Flash.Screen->"S"; else->null },
                        "Flash: ${flash.name}",flash!=Flash.Off,!busy && ready && modes.size>1) {
                        val next=modes[(modes.indexOf(flash)+1)%modes.size]
                        try {
                            if(sample==null) camera.imageCaptureFlashMode=next.mode
                            flash=next
                            toast("Flash: ${next.name}")
                        } catch(e:RuntimeException) { toast("Flash unavailable on this lens") }
                    }
                    Tool(Glyph.Timer,if(timer==0)null else "${timer}s","Timer: $timer seconds",timer>0,!busy) {
                        automatic=false
                        timer=when(timer){0->3;3->5;5->10;else->0}
                    }
                    FramingButton(framing,!busy)
                    Tool(Glyph.Mirror,null,"Mirror guide",mirror,!busy) { mirror=!mirror }
                    Tool(Glyph.Frame,null,"Automatic capture",automatic,!busy && tracking) {
                        automatic=!automatic
                        timer=0
                        if(automatic) toast("Hold a 90% match to start a 3-second timer")
                    }
                }
            }
            if(!touching && !framing.open) {
                val instruction=if(!failed) pose.tip else if(canFlip) "Try switching lenses" else "Camera unavailable"
                TipButton(framing,instruction)
            }
        }
        @Composable fun zoomView(modifier:Modifier) {
            ZoomStrip(minZoom,maxZoom,zoom,ready && !busy && !touching,modifier) {
                if(sample==null) camera.setZoomRatio(it) else zoom=it
            }
        }
        val saved=pose.name in library.favorites
        val index=sequence.indexOf(pose.name)
        val canSwitch=sequence.size>1 && !busy
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal=12.dp,vertical=9.dp),
            horizontalAlignment=Alignment.CenterHorizontally) {
            if(framing.open) {
                FramingPanel(framing,screenAspect) {
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                        RoundButton({library.toggle(pose.name)}) {
                            Icon(if(saved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                if(saved)"Remove favorite" else "Save pose",tint=if(saved)Color(0xffff4869) else Color.White)
                        }
                        Text(pose.name,Modifier.weight(1f).padding(horizontal=8.dp),color=Color.White,
                            fontSize=17.sp,fontWeight=FontWeight.SemiBold)
                        Text("${index+1} / ${sequence.size}",color=Color.LightGray,fontSize=13.sp)
                    }
                    GuideRow(framing,opacity,!busy) {customOpacity=it}
                }
            } else {
                val message=when {
                    count>0 -> "Tap shutter to cancel"
                    failed -> "Camera unavailable"
                    touching || feedback.hint=="Line up with the guide" -> null
                    else -> (feedback.score?.let { "$it%  ·  " } ?: "")+feedback.hint
                }
                if(message!=null) Text(message,Modifier.padding(bottom=6.dp).glass(dark=true)
                    .padding(horizontal=14.dp,vertical=6.dp),fontSize=13.sp,letterSpacing=0.sp,
                    color=if((feedback.score ?: 0)>=90) mint else Color.White)
                Box(Modifier.fillMaxWidth().height(52.dp),contentAlignment=Alignment.Center) {
                    RoundButton({change(sequence[(index+sequence.size-1)%sequence.size])},
                        Modifier.align(Alignment.CenterStart),enabled=canSwitch,diameter=36.dp) {
                        Icon(Icons.Default.KeyboardArrowLeft,"Previous pose",tint=if(canSwitch)Color.White else Color.Gray)
                    }
                    zoomView(Modifier)
                    RoundButton({change(sequence[(index+1)%sequence.size])},
                        Modifier.align(Alignment.CenterEnd),enabled=canSwitch,diameter=36.dp) {
                        Icon(Icons.Default.KeyboardArrowRight,"Next pose",tint=if(canSwitch)Color.White else Color.Gray)
                    }
                }
                Box(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=4.dp),contentAlignment=Alignment.Center) {
                    RoundButton({framing.open=true},Modifier.align(Alignment.CenterStart),enabled=!busy,diameter=48.dp) {
                        GlyphIcon(Glyph.Adjust,"Guide, favorite and camera settings",Color.White)
                    }
                    Box(Modifier.size(76.dp).bounce(enabled=ready && !saving) {
                        automatic=false
                        count=if(count>0) -1 else timer
                    }.border(3.dp,Color.White,CircleShape).padding(6.dp)
                        .background(when { count>0->yellow; ready && !saving->Color.White;else->Color.Gray },CircleShape)
                        .semantics { contentDescription=if(count>0)"Cancel timer" else "Take photo" })
                    RoundButton({front=!front},Modifier.align(Alignment.CenterEnd),enabled=canFlip && !busy,diameter=48.dp) {
                        GlyphIcon(Glyph.Flip,"Switch camera",if(canFlip) Color.White else Color.Gray)
                    }
                }
            }
        }
    }
}
