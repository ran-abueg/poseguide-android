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
import androidx.compose.ui.geometry.*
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
                Surface(Modifier.fillMaxSize(),color=ink,contentColor=paper) {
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
fun Guide(pose: Pose, color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val s = size.height/100
        val pts = pose.joints.map { Offset((it.x-37.5f)*s+size.width/2,it.y*s) }
        fun limb(a: Offset,b: Offset,w: Float,v: Float) {
            val d = b-a
            val n = Offset(-d.y,d.x)*(s/d.getDistance())
            drawPath(Path().apply {
                val corners=listOf(a+n*w,b+n*v,b-n*v,a-n*w)
                moveTo(corners[0].x,corners[0].y)
                corners.drop(1).forEach { lineTo(it.x,it.y) }
                close()
            },color)
            drawCircle(color,w*s,a)
            drawCircle(color,v*s,b)
        }
        val mid=size.width/2
        drawOval(color,Offset(mid-5*s,12*s),Size(10*s,13*s))
        limb(Offset(mid,21*s),Offset(mid,30*s),2.5f,3f)
        limb(Offset(mid,32*s),Offset(mid,51*s),9.7f,8.5f)
        limb(pts[0],pts[1],3.4f,3.4f)
        links.forEach { (a,b) ->
            when(a) {
                0,1 -> limb(pts[a],pts[b],3.3f,2.1f)
                2,3 -> limb(pts[a],pts[b],2.1f,1.4f)
                6,7 -> limb(pts[a],pts[b],4.6f,2.9f)
                else -> limb(pts[a],pts[b],2.9f,1.7f)
            }
        }
        for (i in 4..5) limb(pts[i],pts[i]+(pts[i]-pts[i-2])*.25f,1.5f,1.2f)
        for (i in 10..11) limb(pts[i],pts[i]+Offset(if(i==10) -3*s else 3*s,2*s),1.7f,1.8f)
    }
}

@Composable
fun Library(select: (Pose)->Unit) {
    var filter by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Text("POSEGUIDE    /    01",color=peach,letterSpacing=3.sp,fontSize=12.sp)
        Text("Find your pose",fontFamily=FontFamily.Serif,fontSize=36.sp,modifier=Modifier.padding(vertical=12.dp))
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            listOf("All","Female","Male").forEachIndexed { i,label ->
                FilterChip(filter==i,{filter=i},{Text(label)})
            }
        }
        Spacer(Modifier.height(12.dp))
        val palette=listOf(peach,Color(0xffcdc4f6),mint,Color(0xfff6d792),Color(0xffb0d7ee),Color(0xfff5b6c7))
        poses.indices.filter { filter==0 || it/3==filter-1 }.chunked(2).forEach { row ->
            Row(Modifier.padding(bottom=12.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                row.forEach { i ->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).background(palette[i])
                        .clickable { select(poses[i]) }.padding(12.dp)) {
                        Text("0${i+1}   /   "+if(i<3)"FEMALE" else "MALE",color=ink,fontSize=10.sp,letterSpacing=1.sp)
                        Guide(poses[i],ink,Modifier.fillMaxWidth().aspectRatio(.85f))
                        Text(poses[i].name,color=ink,fontSize=18.sp,fontWeight=FontWeight.Medium)
                    }
                }
                if(row.size==1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun CameraScreen(activity: MainActivity, pose: Pose, back: ()->Unit) {
    var front by remember { mutableStateOf(true) }
    var opacity by remember { mutableFloatStateOf(.43f) }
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
    var feedback by remember(front) { mutableStateOf(Feedback(null,"Step into the outline")) }
    var ready by remember(front) { mutableStateOf(false) }
    var failed by remember(front) { mutableStateOf(false) }
    fun toast(message:String) = Toast.makeText(activity,message,Toast.LENGTH_SHORT).show()
    DisposableEffect(camera) {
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
                key(front) { AndroidView({preview},Modifier.fillMaxSize()) }
                val match=(feedback.score ?: 0)>=90
                Guide(pose,if(match) mint else Color.White,Modifier.fillMaxSize().alpha(opacity))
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
