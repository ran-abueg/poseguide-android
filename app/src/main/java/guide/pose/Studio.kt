package guide.pose

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*

@Composable
private fun LookImage(source:Bitmap,look:Look,strength:Float,modifier:Modifier,crop:Boolean=false) {
    Canvas(modifier) {
        val x=size.width/source.width
        val y=size.height/source.height
        val factor=if(crop) maxOf(x,y) else minOf(x,y)
        drawIntoCanvas { canvas ->
            canvas.save()
            canvas.translate((size.width-source.width*factor)/2,(size.height-source.height*factor)/2)
            canvas.scale(factor,factor)
            drawLook(canvas.nativeCanvas,source,look,strength)
            canvas.restore()
        }
    }
}

@Composable
internal fun Studio(uri:Uri,close:()->Unit,saved:(GalleryPhoto)->Unit) {
    val context=LocalContext.current
    var photo by remember(uri) { mutableStateOf<Bitmap?>(null) }
    var error by remember(uri) { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var look by rememberSaveable { mutableStateOf(Look.Golden) }
    var amount by rememberSaveable { mutableFloatStateOf(.8f) }
    var comparing by remember { mutableStateOf(false) }
    val scope=rememberCoroutineScope()
    BackHandler { if(!saving) close() }
    LaunchedEffect(uri) {
        try { photo=withContext(Dispatchers.IO) { loadPhoto(context,uri,1344) } }
        catch(e:CancellationException) { throw e }
        catch(_:Exception) { error=true }
    }
    fun save() {
        if(saving) return
        saving=true
        val effect=look
        val intensity=amount
        scope.launch {
            try {
                val copy=withContext(Dispatchers.IO) { renderCopy(context,uri,effect,intensity) }
                saved(copy)
                Toast.makeText(context,"Copy saved",Toast.LENGTH_SHORT).show()
            } catch(e:CancellationException) { throw e }
            catch(_:Exception) {
                Toast.makeText(context,"Couldn’t save a copy. Check storage.",Toast.LENGTH_LONG).show()
            } finally { saving=false }
        }
    }
    val original=photo
    Column(Modifier.fillMaxSize().background(colors.background)) {
        Row(Modifier.padding(horizontal=12.dp,vertical=5.dp),verticalAlignment=Alignment.CenterVertically) {
            RoundButton(close,dark=false,enabled=!saving) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft,"Back",tint=colors.onSurface)
            }
            Text("Studio",Modifier.weight(1f).padding(start=8.dp),color=colors.onSurface,
                fontWeight=FontWeight.Bold,fontSize=22.sp,letterSpacing=(-.6).sp)
            Button(::save,enabled=!saving && photo!=null && amount>0f,
                colors=ButtonDefaults.buttonColors(contentColor=colors.background)) {
                Text(if(saving) "Saving…" else "Save copy")
            }
        }
        if(original==null) {
            Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) {
                if(error) Text("Photo unavailable",color=colors.onSurface) else CircularProgressIndicator()
            }
            return@Column
        }
        @Composable fun preview(modifier:Modifier) {
            Box(modifier.background(Color.Black).pointerInput(uri) {
                detectTapGestures(onPress={
                    comparing=true
                    try { tryAwaitRelease() } finally { comparing=false }
                })
            }.semantics { contentDescription="Hold to compare with original" },contentAlignment=Alignment.Center) {
                LookImage(original,look,if(comparing) 0f else amount,Modifier.fillMaxSize())
                Text(if(comparing) "Original" else "Hold to compare",Modifier.align(Alignment.BottomCenter)
                    .padding(bottom=12.dp).background(Color.Black.copy(.64f),CircleShape)
                    .padding(horizontal=13.dp,vertical=6.dp),color=Color.White,fontSize=12.sp)
            }
        }
        @Composable fun adjustments(modifier:Modifier) {
            Column(modifier.verticalScroll(rememberScrollState()).padding(horizontal=18.dp,vertical=14.dp)) {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                    Text("Intensity",Modifier.weight(1f),fontWeight=FontWeight.SemiBold,color=colors.onSurface)
                    Text("${(amount*100).toInt()}%",fontWeight=FontWeight.Medium,color=colors.primary)
                }
                Slider(amount,{ amount=it },enabled=!saving,modifier=Modifier.semantics { contentDescription="Intensity" })
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    for(effect in Look.entries) {
                        val active=effect==look
                        val shape=RoundedCornerShape(16.dp)
                        Column(Modifier.weight(1f).bounce(!saving,shape) { look=effect }
                            .semantics { selected=active },horizontalAlignment=Alignment.CenterHorizontally) {
                            LookImage(original,effect,1f,Modifier.fillMaxWidth().height(68.dp)
                                .border(2.dp,if(active) colors.primary else Color.Transparent,shape)
                                .padding(4.dp).clip(RoundedCornerShape(12.dp)),crop=true)
                            Text(effect.title,Modifier.padding(vertical=4.dp),fontSize=12.sp,
                                fontWeight=if(active) FontWeight.Bold else FontWeight.Medium,letterSpacing=(-.25).sp,
                                color=if(active) colors.primary else colors.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            if(maxWidth>maxHeight && maxWidth>=560.dp) {
                Row(Modifier.fillMaxSize(),verticalAlignment=Alignment.CenterVertically) {
                    preview(Modifier.weight(1f).fillMaxHeight())
                    adjustments(Modifier.width(minOf(this@BoxWithConstraints.maxWidth*.49f,380.dp)))
                }
            } else Column(Modifier.fillMaxSize()) {
                preview(Modifier.fillMaxWidth().weight(1f))
                adjustments(Modifier.fillMaxWidth().heightIn(max=this@BoxWithConstraints.maxHeight*.46f))
            }
        }
    }
}
