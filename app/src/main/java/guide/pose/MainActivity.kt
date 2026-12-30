package guide.pose

import android.Manifest.permission.*
import android.content.ContentValues
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.net.Uri
import androidx.compose.animation.core.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.*

val ink = Color(0xff111217)
val paper = Color(0xfff7f8fb)
val blue = Color(0xff0075f6)
val mint = Color(0xff82efbc)
val yellow = Color(0xffffd766)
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
            val reviewing=rememberSaveable { mutableStateOf(false) }
            val inCamera=selected!=null && !reviewing.value
            val dark=when(library.appearance) {
                Appearance.System -> isSystemInDarkTheme()
                Appearance.Light -> false
                Appearance.Dark -> true
            }
            val light=!inCamera && !dark
            LaunchedEffect(selected==null) {
                requestedOrientation=if(selected==null) ActivityInfo.SCREEN_ORIENTATION_USER
                    else ActivityInfo.SCREEN_ORIENTATION_SENSOR
            }
            val view=LocalView.current
            SideEffect {
                WindowCompat.getInsetsController(window,view).apply {
                    isAppearanceLightStatusBars=light
                    isAppearanceLightNavigationBars=light
                }
            }
            PoseTheme(dark) {
                Surface(Modifier.fillMaxSize(),color=if(inCamera) Color.Black else colors.background,
                    contentColor=if(inCamera) Color.White else colors.onBackground) {
                    Box(Modifier.safeDrawingPadding()) {
                        val state=androidx.compose.runtime.saveable.rememberSaveableStateHolder()
                        val pose = poses.find { it.name==selected }
                        if (pose==null && reviewing.value) {
                            LibraryGallery(this@MainActivity) { reviewing.value=false }
                        } else if (pose==null) state.SaveableStateProvider("library") {
                            Library(library,photos={ reviewing.value=true }) { chosen,results ->
                                sequence=ArrayList(results.map { it.name })
                                pending=chosen.name
                                if (permissions.all { p -> checkSelfPermission(p)==PackageManager.PERMISSION_GRANTED }) selected=chosen.name
                                else ask.launch(permissions)
                            }
                        } else CameraScreen(this@MainActivity,pose,sequence=sequence,change={selected=it},library=library,reviewState=reviewing) {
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
                 framing:Framing=remember { Framing(activity) }, sampleRotation:Int=0,
                 reviewState:MutableState<Boolean> = rememberSaveable { mutableStateOf(false) }, back:()->Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        CameraView(activity,pose,sample,sequence,change,library,framing,maxWidth/maxHeight,
            if(sample==null) rememberControlRotation(activity) else sampleRotation,reviewState,back)
    }
}

@Composable
private fun CameraView(activity:MainActivity,pose:Pose,sample:ImageBitmap?,sequence:List<String>,
                       change:(String)->Unit,library:LibraryState,framing:Framing,screenAspect:Float,rotation:Int,reviewState:MutableState<Boolean>,back:()->Unit) {
    LaunchedEffect(pose.name,framing) { framing.select(pose) }
    val landscape=screenAspect>1f
    LaunchedEffect(landscape,framing) { framing.orient(landscape) }
    val aspect=framing.ratio.aspect(screenAspect)
    val frame by rememberUpdatedState(remember(pose,aspect,framing.placement) {
        GuideFrame(pose,aspect,framing.placement)
    })
    var touching by remember { mutableStateOf(false) }
    var reviewing by reviewState
    var incoming by remember { mutableStateOf<Uri?>(null) }
    var photos by remember { mutableStateOf<List<GalleryPhoto>?>(null) }
    var galleryFailed by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    DisposableEffect(activity) {
        val observer=LifecycleEventObserver { _,event ->
            if(event==Lifecycle.Event.ON_RESUME) refresh++
        }
        activity.lifecycle.addObserver(observer)
        onDispose { activity.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(refresh,reviewing,incoming) {
        if(sample==null && incoming==null) {
            galleryFailed=false
            try {
                photos=withContext(Dispatchers.IO) { readCaptures(activity.contentResolver) }
            } catch(e:RuntimeException) {
                if(e is kotlinx.coroutines.CancellationException) throw e
                galleryFailed=true
            }
        }
    }
    var fineZoom by remember { mutableStateOf(false) }
    val editing=framing.open || touching || reviewing || fineZoom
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
    val busy = count>=0 || saving || incoming!=null
    fun leave() {
        if(reviewing) reviewing=false
        else if(framing.open) framing.open=false
        else if(count>=0) { count=-1; automatic=false }
        else if(!saving) back()
    }
    BackHandler { leave() }
    val main = ContextCompat.getMainExecutor(activity)
    // FILL_CENTER gives PreviewView, ImageCapture and ImageAnalysis a shared
    // CameraX ViewPort. Rebind even between ratios using the same sensor mode.
    val camera = remember(front,aspect,landscape) { LifecycleCameraController(activity) }
    val glass=remember(camera,sample) { CameraGlass(sample) }
    val needColors by rememberUpdatedState(framing.open)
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
    if (sample==null && !reviewing) DisposableEffect(camera) {
        val worker=Executors.newSingleThreadExecutor()
        var active=true
        val tracker=Tracker(activity.applicationContext,front,{ frame.pose.people },backdrop={ bitmap ->
            if(needColors) {
                val colors=cameraColors(bitmap,front)
                main.execute { if(active) glass.colors=colors }
            }
        }) { points ->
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
            ready=false
            preview.previewStreamState.removeObserver(observer)
            camera.zoomState.removeObserver(zoomObserver)
            camera.clearImageAnalysisAnalyzer()
            preview.controller=null
            camera.unbind()
            worker.execute { tracker.close() }
            worker.shutdown()
        }
    }
    if(reviewing) {
        OrientedControls(rotation) {
            PhotoGallery(photos,galleryFailed,removed={ deleted ->
                photos=photos?.filterNot { it.uri in deleted }
                refresh++
            }) { reviewing=false }
        }
        return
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
                        incoming=output.savedUri
                        if(incoming==null) {
                            refresh++
                            toast("Photo saved")
                        }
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
        Box(with(glass) { Modifier.aspectRatio(aspect).clipToBounds().trackViewport() }) {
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
            val shutterPulse=remember { Animatable(0f) }
            LaunchedEffect(saving) {
                if(saving) shutterPulse.snapTo(.32f)
                shutterPulse.animateTo(0f,tween(190))
            }
            Canvas(Modifier.fillMaxSize()) { drawRect(Color.White,alpha=shutterPulse.value) }
            if(count>0) Text(count.toString(),Modifier.align(Alignment.Center).rotate(rotation.toFloat()),fontSize=80.sp,color=Color.White)
        }
        OrientedControls(rotation) {
            val controlAspect=if(rotation%180==0) screenAspect else 1f/screenAspect
            val wide=controlAspect>1f
            // The controls never change the CameraX viewport or the saved crop.
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                0f to Color.Black.copy(.23f),.18f to Color.Transparent,
                .72f to Color.Transparent,1f to Color.Black.copy(.32f))))
            val saved=pose.name in library.favorites
            val index=sequence.indexOf(pose.name)
            val canSwitch=sequence.size>1 && !busy
            if(framing.open) {
                Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { framing.open=false } })
                Box(Modifier.align(if(wide) Alignment.CenterEnd else Alignment.BottomCenter)
                    .padding(12.dp)) {
                    FramingPanel(framing,controlAspect,glass,header={
                        RoundButton({library.toggle(pose.name)}) {
                            Icon(if(saved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                if(saved)"Remove favorite" else "Save pose",tint=if(saved)Color(0xffff4869) else Color.White)
                        }
                        Text(pose.name,Modifier.weight(1f).padding(horizontal=6.dp),color=Color.White,
                            fontSize=17.sp,fontWeight=FontWeight.SemiBold)
                        Text("${index+1} / ${sequence.size}",color=Color.White.copy(.85f),fontSize=13.sp)
                    }) {
                        GuideRow(framing,opacity,!busy) {customOpacity=it}
                    }
                }
            } else {
                @Composable fun closeCamera() {
                    RoundButton(::leave,enabled=!saving,diameter=44.dp) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft,"Back",Modifier.size(28.dp),tint=Color.White)
                    }
                }
                val actions=listOf(
                    CameraAction(Glyph.Bolt,when(flash) { Flash.Auto->"A"; Flash.Screen->"S"; else->null },
                        "Flash: ${flash.name}",flash!=Flash.Off,!busy && ready && modes.size>1) {
                        val next=modes[(modes.indexOf(flash)+1)%modes.size]
                        try {
                            if(sample==null) camera.imageCaptureFlashMode=next.mode
                            flash=next
                            toast("Flash: ${next.name}")
                        } catch(e:RuntimeException) { toast("Flash unavailable on this lens") }
                    },
                    CameraAction(Glyph.Timer,if(timer==0)null else "${timer}s","Timer: $timer seconds",timer>0,!busy) {
                        automatic=false
                        timer=when(timer){0->3;3->5;5->10;else->0}
                    },
                    CameraAction(null,framing.ratio.label(controlAspect),"Photo ratio and grid, ${framing.ratio.label(controlAspect)}, ${framing.grid.title}",true,!busy) {
                        framing.open=true
                    },
                    CameraAction(Glyph.Mirror,null,"Mirror guide",mirror,!busy) { mirror=!mirror },
                    CameraAction(Glyph.Frame,null,"Automatic capture",automatic,!busy && tracking) {
                        automatic=!automatic
                        timer=0
                        if(automatic) toast("Hold a 90% match to start a 3-second timer")
                    },
                    CameraAction(Glyph.Adjust,null,"Guide, favorite and camera settings",false,!busy) { framing.open=true }
                )
                @Composable fun instructions() {
                    if(!touching) TipButton(framing,if(!failed) pose.tip else if(canFlip) "Try switching lenses" else "Camera unavailable")
                }
                @Composable fun navigation(modifier:Modifier) {
                    Column(modifier.widthIn(max=460.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                        val message=when {
                            count>0 -> "Tap shutter to cancel"
                            failed -> "Camera unavailable"
                            touching || feedback.hint=="Line up with the guide" -> null
                            else -> (feedback.score?.let { "$it%  ·  " } ?: "")+feedback.hint
                        }
                        if(message!=null) Text(message,Modifier.alpha(if(fineZoom) 0f else 1f).padding(bottom=4.dp).glass(dark=true)
                            .padding(horizontal=14.dp,vertical=6.dp),fontSize=13.sp,letterSpacing=0.sp,
                            color=if((feedback.score ?: 0)>=90) mint else Color.White)
                        Box(Modifier.fillMaxWidth().height(60.dp),contentAlignment=Alignment.Center) {
                            if(sequence.size>1 && index>=0) {
                                for(next in listOf(false,true)) {
                                    val name=sequence[(index+sequence.size+if(next) 1 else -1)%sequence.size]
                                    val neighbor=remember(name) { poses.first { it.name==name } }
                                    PoseStack(neighbor,next,canSwitch,
                                        Modifier.align(if(next) Alignment.CenterEnd else Alignment.CenterStart)) { change(name) }
                                }
                            }
                            if(fineZoom) ZoomDial(zoom,minZoom,maxZoom,
                                Modifier.align(Alignment.BottomCenter).offset(y=(-64).dp).wrapContentHeight(Alignment.Bottom,unbounded=true))
                            ZoomStrip(minZoom,maxZoom,zoom,ready && !busy && !touching,
                                Modifier.padding(horizontal=60.dp),detail={ fineZoom=it }) { ratio ->
                                if(sample==null) camera.setZoomRatio(ratio)
                                zoom=ratio
                            }
                        }
                    }
                }
                @Composable fun captureControls(modifier:Modifier) {
                    Box(modifier,contentAlignment=Alignment.Center) {
                        val turn by animateFloatAsState(if(front) 0f else 180f,tween(360),label="Switch lens")
                        Box(Modifier.size(76.dp).bounce(enabled=ready && !saving && incoming==null) {
                            automatic=false
                            count=if(count>0) -1 else timer
                        }.border(2.5.dp,Color.White,CircleShape).padding(6.dp)
                            .background(when { count>0->yellow; ready && !saving->Color.White;else->Color.Gray },CircleShape)
                            .semantics { contentDescription=if(count>0)"Cancel timer" else "Take photo" })
                        RoundButton({front=!front},Modifier.align(if(wide) Alignment.BottomCenter else Alignment.CenterEnd),
                            enabled=canFlip && !busy,diameter=48.dp) {
                            Box(Modifier.rotate(turn)) {
                                GlyphIcon(Glyph.Flip,"Switch camera",if(canFlip) Color.White else Color.Gray)
                            }
                        }
                    }
                }
                if(wide) {
                    Box(Modifier.align(Alignment.TopStart).padding(start=12.dp,top=8.dp)) { closeCamera() }
                    CameraTools(actions,true,Modifier.align(Alignment.CenterStart).padding(start=12.dp,top=68.dp,bottom=68.dp)
                        .width(48.dp).heightIn(max=300.dp).fillMaxHeight())
                    Box(Modifier.align(Alignment.TopCenter).padding(horizontal=98.dp,vertical=8.dp)) { instructions() }
                    navigation(Modifier.align(Alignment.BottomCenter).padding(horizontal=98.dp,vertical=8.dp))
                    captureControls(Modifier.align(Alignment.CenterEnd).padding(end=12.dp,top=20.dp,bottom=20.dp)
                        .heightIn(max=350.dp).fillMaxHeight())
                } else {
                    Column(Modifier.align(Alignment.TopCenter).padding(horizontal=16.dp,vertical=12.dp),
                        horizontalAlignment=Alignment.CenterHorizontally) {
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
                            horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                            closeCamera()
                            CameraTools(actions,false,Modifier.weight(1f,fill=false).widthIn(max=322.dp)
                                .fillMaxWidth().height(48.dp))
                        }
                        instructions()
                    }
                    Column(Modifier.align(Alignment.BottomCenter).padding(horizontal=16.dp,vertical=14.dp),
                        horizontalAlignment=Alignment.CenterHorizontally) {
                        navigation(Modifier)
                        captureControls(Modifier.widthIn(max=460.dp).fillMaxWidth().padding(horizontal=2.dp,vertical=7.dp))
                    }
                }
                PhotoDock(photos?.firstOrNull()?.uri,incoming,if(rotation%180==0) aspect else 1f/aspect,wide,!busy,
                    open={ automatic=false; reviewing=true },
                    finished={
                        incoming?.let { uri ->
                            photos=listOf(GalleryPhoto(uri,System.currentTimeMillis()))+photos.orEmpty().filterNot { it.uri==uri }
                        }
                        incoming=null
                    })
            }
        }
    }
}
