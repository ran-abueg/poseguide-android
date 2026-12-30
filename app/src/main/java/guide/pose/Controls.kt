package guide.pose

import androidx.camera.core.ImageCapture
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import kotlin.math.*

enum class Flash(val mode:Int) {
    Off(ImageCapture.FLASH_MODE_OFF), Auto(ImageCapture.FLASH_MODE_AUTO),
    On(ImageCapture.FLASH_MODE_ON), Screen(ImageCapture.FLASH_MODE_SCREEN)
}

fun flashModes(front:Boolean,hardware:Boolean)=when {
    hardware -> listOf(Flash.Off,Flash.Auto,Flash.On)
    front -> listOf(Flash.Off,Flash.Screen)
    else -> listOf(Flash.Off)
}

enum class Glyph(val path:String) {
    Adjust("M3 6 H7 M11 6 H21 M3 12 H13 M17 12 H21 M3 18 H7 M11 18 H21 M9 4 A2 2 0 1 0 9.01 4 M15 10 A2 2 0 1 0 15.01 10 M9 16 A2 2 0 1 0 9.01 16"),
    Lock("M7 10 V7 A5 5 0 0 1 17 7 V10 M5 10 H19 V21 H5 Z M12 14 V17"),
    Unlock("M7 10 V7 A5 5 0 0 1 17 7 M5 10 H19 V21 H5 Z M12 14 V17"),
    Reset("M4 10 A8.5 8.5 0 1 1 6 18 M4 4 V10 H10"),
    Bolt("M14 2 L4 14 H11 L10 22 L20 10 H13 Z"),
    Timer("M9 2 H15 M12 2 V5 M19 7 L21 5 M12 9 V14 L15 16 M12 5 A8.5 8.5 0 1 1 11.99 5"),
    Mirror("M12 2 V22 M8 5 L2 18 H8 Z M16 5 L22 18 H16 Z"),
    Frame("M3 8 V5 Q3 3 5 3 H8 M16 3 H19 Q21 3 21 5 V8 M3 16 V19 Q3 21 5 21 H8 M16 21 H19 Q21 21 21 19 V16 M12 8 A4 4 0 1 1 11.99 8"),
    Flip("M3 11 A9 9 0 0 1 19 6 L21 9 M21 4 V9 H16 M21 13 A9 9 0 0 1 5 18 L3 15 M3 20 V15 H8")
}

@Composable
fun GlyphIcon(glyph:Glyph,label:String?,color:Color) {
    val path=remember(glyph) { PathParser().parsePathString(glyph.path).toPath() }
    Canvas(Modifier.size(23.dp).semantics { if(label!=null) contentDescription=label }) {
        scale(size.width/24f,size.height/24f,Offset.Zero) {
            drawPath(path,color,style=Stroke(1.8f,cap=StrokeCap.Round,join=StrokeJoin.Round))
        }
    }
}

@Composable
fun Tool(glyph:Glyph,text:String?,label:String,active:Boolean,enabled:Boolean,click:()->Unit) {
    val color=if(!enabled)Color.Gray else if(active)yellow else Color.White
    Row(Modifier.defaultMinSize(42.dp,44.dp).bounce(enabled=enabled,onClick=click)
        .semantics { contentDescription=label; selected=active }.padding(horizontal=4.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center) {
        GlyphIcon(glyph,null,color)
        if(text!=null) Text(text,Modifier.padding(start=3.dp),color=color,fontSize=13.sp,letterSpacing=0.sp)
    }
}

@Composable
fun ZoomStrip(minZoom:Float,maxZoom:Float,zoom:Float,enabled:Boolean,modifier:Modifier,select:(Float)->Unit) {
    val presets=listOf(.5f,1f,2f,3f).filter { it in minZoom..maxZoom }
    if(!enabled || maxZoom<=1f) return
    val closest=presets.minByOrNull { abs(it-zoom) }
    Row(modifier.padding(bottom=4.dp).glass(dark=true)) {
        presets.forEach { x ->
            val active=x==closest
            val label=if(active) ((zoom*10).roundToInt()/10f).toString().removeSuffix(".0")+"×"
                else x.toString().removeSuffix(".0")
            Box(Modifier.size(43.dp).bounce {select(x)}.padding(3.dp).background(if(active)Color.White.copy(.13f) else Color.Transparent,CircleShape).semantics {
                contentDescription="Set zoom to $x"
            },contentAlignment=Alignment.Center) {
                Text(label,fontSize=13.sp,color=if(active)yellow else Color.White)
            }
        }
    }
}

@Composable
fun ShadowSlider(value:Float,change:(Float)->Unit,modifier:Modifier) {
    val set by rememberUpdatedState(change)
    Canvas(modifier.height(45.dp).semantics {
        contentDescription="Guide opacity"
        progressBarRangeInfo=ProgressBarRangeInfo(value,0f..1f)
        setProgress { set(it.coerceIn(0f,1f));true }
    }.pointerInput(Unit) {
        detectTapGestures { set((it.x/size.width).coerceIn(0f,1f)) }
    }.pointerInput(Unit) {
        detectDragGestures { event,_ -> set((event.position.x/size.width).coerceIn(0f,1f));event.consume() }
    }) {
        val x=size.width*value
        drawLine(Color(0xff46474c),Offset(0f,center.y),Offset(size.width,center.y),4.dp.toPx(),StrokeCap.Round)
        drawLine(yellow,Offset(0f,center.y),Offset(x,center.y),4.dp.toPx(),StrokeCap.Round)
        drawCircle(Color.White,11.dp.toPx(),Offset(x,center.y))
    }
}
