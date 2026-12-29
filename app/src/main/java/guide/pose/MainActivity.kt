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
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import java.util.concurrent.Executors
import kotlinx.coroutines.delay

val ink = Color(0xff1d1820)
val paper = Color(0xfffff8ef)
val peach = Color(0xffffbb97)
val mint = Color(0xffacf3d1)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val permissions = if (Build.VERSION.SDK_INT<29) arrayOf(CAMERA,WRITE_EXTERNAL_STORAGE) else arrayOf(CAMERA)
            var selected by remember { mutableStateOf<Pose?>(null) }
            var pending by remember { mutableStateOf<Pose?>(null) }
            val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
                if (permissions.all { p -> it[p]==true }) selected=pending
                else Toast.makeText(this,"Allow camera access in Settings to take photos",Toast.LENGTH_LONG).show()
            }
            MaterialTheme(colorScheme=darkColorScheme(primary=peach,background=ink,onBackground=paper)) {
                Surface(Modifier.fillMaxSize(),color=if(selected==null) Color(0xfffffbf8) else ink,contentColor=paper) {
                    Box(Modifier.safeDrawingPadding()) {
                        val pose = selected
                        if (pose==null) Library {
                            pending=it
                            if (permissions.all { p -> checkSelfPermission(p)==PackageManager.PERMISSION_GRANTED }) selected=it
                            else ask.launch(permissions)
                        } else CameraScreen(this@MainActivity,pose) { selected=null }
                    }
                }
            }
        }
    }
}

@Composable
fun Guide(pose: Pose, modifier: Modifier, camera:Boolean=false) {
    val sheet=ImageBitmap.imageResource(R.drawable.mannequins)
    Canvas(modifier) {
        val scale=if(camera) size.height*.82f/pose.height
            else minOf(size.width/pose.width,size.height/pose.height)
        val width=(pose.width*scale).toInt()
        val height=(pose.height*scale).toInt()
        drawImage(sheet,IntOffset(pose.left,pose.top),IntSize(pose.width,pose.height),
            IntOffset(((size.width-width)/2).toInt(),if(camera) (size.height*.13f).toInt() else ((size.height-height)/2).toInt()),
            IntSize(width,height),filterQuality=FilterQuality.Medium)
    }
}

@Composable
fun Library(select: (Pose)->Unit) {
    val prefs=LocalContext.current.getSharedPreferences("library",0)
    var saved by remember { mutableStateOf(prefs.getStringSet("saved",emptySet()).orEmpty().toSet()) }
    var filter by remember { mutableIntStateOf(0) }
    val rose=Color(0xff873e51)
    val cream=Color(0xfffffbf8)
    val items=poses.indices.filter { when(filter) {
        1 -> poses[it].name in saved
        2 -> it<3
        3 -> it>=3
        else -> true
    } }
    Column(Modifier.fillMaxSize().background(cream).padding(horizontal=14.dp)) {
        Text("PoseGuide",fontFamily=FontFamily.Serif,fontSize=31.sp,color=ink,
            modifier=Modifier.align(Alignment.CenterHorizontally).padding(top=18.dp,bottom=14.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            listOf("All  ${poses.size}","Favorites  ${saved.size}","Female","Male").forEachIndexed { i,label ->
                Box(Modifier.heightIn(min=48.dp).clickable { filter=i }.padding(vertical=4.dp)
                    .clip(CircleShape).background(if(filter==i) rose else Color(0xfff5ede9))
                    .padding(horizontal=14.dp,vertical=10.dp),contentAlignment=Alignment.Center) {
                    Text(label,color=if(filter==i) Color.White else ink,fontSize=14.sp,fontWeight=FontWeight.Medium)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        if(items.isEmpty()) Text("Tap a heart to save a pose here.",color=rose,modifier=Modifier.padding(20.dp))
        key(filter) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                items.chunked(2).forEach { row ->
                    Row(Modifier.padding(bottom=10.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                        row.forEach { i ->
                            val pose=poses[i]
                            val favorite=pose.name in saved
                            Box(Modifier.weight(1f).aspectRatio(.72f).clip(RoundedCornerShape(22.dp))
                                .background(Brush.verticalGradient(listOf(Color(0xfffbf0eb),Color(0xffefdadc))))
                                .clickable { select(pose) }) {
                                Guide(pose,Modifier.fillMaxSize().padding(start=8.dp,end=8.dp,top=14.dp,bottom=32.dp))
                                IconButton({
                                    saved=if(favorite) saved-pose.name else saved+pose.name
                                    prefs.edit().putStringSet("saved",saved).apply()
                                },Modifier.align(Alignment.TopEnd).semantics {
                                    contentDescription=if(favorite) "Remove from favorites" else "Add to favorites"
                                }) {
                                    Box(Modifier.size(32.dp).background(Color.White.copy(.92f),CircleShape),contentAlignment=Alignment.Center) {
                                        Text(if(favorite)"♥" else "♡",fontSize=21.sp,color=if(favorite)rose else ink)
                                    }
                                }
                                Text(pose.name,color=ink,fontSize=16.sp,fontWeight=FontWeight.SemiBold,
                                    modifier=Modifier.align(Alignment.BottomStart).padding(start=14.dp,bottom=10.dp))
                            }
                        }
                        if(row.size==1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun CameraScreen(activity: MainActivity, pose: Pose, sample: ImageBitmap? = null, back: ()->Unit) {
    var front by remember { mutableStateOf(true) }
    var opacity by remember { mutableFloatStateOf(.58f) }
    var timer by remember { mutableIntStateOf(0) }
    var count by remember { mutableIntStateOf(-1) }
    var saving by remember { mutableStateOf(false) }
    var automatic by remember { mutableStateOf(false) }
    var lastMatch by remember { mutableLongStateOf(0L) }
    val busy = count>=0 || saving
    BackHandler { if(count>=0) count=-1 else if(!saving) back() }
    val main = ContextCompat.getMainExecutor(activity)
    val camera = remember(front) { LifecycleCameraController(activity) }
    val preview = remember(front) { PreviewView(activity).apply {
        implementationMode=PreviewView.ImplementationMode.COMPATIBLE
    } }
    var feedback by remember(front) { mutableStateOf(Feedback(null,"Line up with the guide")) }
    var ready by remember(front) { mutableStateOf(false) }
    var failed by remember(front) { mutableStateOf(false) }
    fun toast(message:String) = Toast.makeText(activity,message,Toast.LENGTH_SHORT).show()
    if (sample==null) DisposableEffect(camera) {
        val worker=Executors.newSingleThreadExecutor()
        var active=true
        val tracker=Tracker(activity.applicationContext,pose,front) { result ->
            main.execute {
                if(active) {
                    feedback=result
                    lastMatch=if ((result.score ?: 0)>=90) android.os.SystemClock.elapsedRealtime() else 0L
                    if (automatic && lastMatch==0L && count>=0) count=-1
                }
            }
        }
        val observer=androidx.lifecycle.Observer<PreviewView.StreamState> {
            ready=it==PreviewView.StreamState.STREAMING
            if(!ready) count=-1
        }
        preview.previewStreamState.observe(activity,observer)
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
            camera.clearImageAnalysisAnalyzer()
            preview.controller=null
            camera.unbind()
            worker.execute { tracker.close() }
            worker.shutdown()
        }
    }
    fun freshMatch() = android.os.SystemClock.elapsedRealtime()-lastMatch < 600L && lastMatch>0
    LaunchedEffect(automatic,ready,front,(feedback.score ?: 0)>=90,busy) {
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
    Column(Modifier.fillMaxSize().padding(horizontal=12.dp),horizontalAlignment=Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
            TextButton(back,enabled=!busy) { Text("‹ Poses") }
            Text(pose.name,fontFamily=FontFamily.Serif,fontSize=22.sp)
            TextButton({
                automatic=false
                timer=when(timer){0->3;3->5;5->10;else->0}
            },enabled=!busy) {
                Text(if(automatic)"Auto" else if(timer==0)"Timer off" else "$timer s")
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center) {
            Box(Modifier.aspectRatio(.75f).clip(RoundedCornerShape(28.dp)).background(Color.Black)) {
                if (sample!=null) Image(sample,null,Modifier.fillMaxSize(),contentScale=androidx.compose.ui.layout.ContentScale.Crop)
                else key(front) { AndroidView({preview},Modifier.fillMaxSize()) }
                Guide(pose,Modifier.fillMaxSize().alpha(opacity),camera=true)
                Text(if(failed)"Camera unavailable · try Flip" else pose.tip,
                    Modifier.align(Alignment.TopCenter).padding(8.dp).background(Color.Black.copy(.68f),CircleShape)
                        .padding(horizontal=14.dp,vertical=6.dp),fontSize=13.sp)
                if(count>0) Text(count.toString(),Modifier.align(Alignment.Center),fontSize=80.sp)
            }
        }
        Text((feedback.score?.let { "$it%   ·   " } ?: "")+feedback.hint,
            color=if((feedback.score ?: 0)>=90) mint else paper,modifier=Modifier.padding(top=8.dp))
        Row(verticalAlignment=Alignment.CenterVertically) {
            FilterChip(automatic,{
                automatic=!automatic
                timer=0
            },{Text("Auto")},enabled=!busy)
            Spacer(Modifier.width(10.dp))
            Text("Shadow",fontSize=13.sp)
            Slider(opacity,{opacity=it},Modifier.weight(1f).padding(horizontal=12.dp))
            Text("${(opacity*100).toInt()}%",fontSize=13.sp)
        }
        Box(Modifier.fillMaxWidth().padding(bottom=12.dp),contentAlignment=Alignment.Center) {
            TextButton({front=!front},Modifier.align(Alignment.CenterStart),enabled=!busy) { Text("Flip") }
            Box(Modifier.size(76.dp).border(2.dp,paper,CircleShape).padding(6.dp).clip(CircleShape)
                .background(if(ready && !saving) paper else Color.Gray)
                .clickable(enabled=ready && !saving) { automatic=false; count=if(count>0) -1 else timer }
                .semantics { contentDescription=if(count>0)"Cancel timer" else "Take photo" })
            TextButton({camera.setZoomRatio(1f)},Modifier.align(Alignment.CenterEnd),enabled=ready && !busy) { Text("Reset 1×") }
        }
    }
}
