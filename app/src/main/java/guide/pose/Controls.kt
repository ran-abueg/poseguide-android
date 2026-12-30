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
import androidx.compose.ui.draw.*
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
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
    Album("M6 3 H18 Q21 3 21 6 V18 Q21 21 18 21 H6 Q3 21 3 18 V6 Q3 3 6 3 Z M12 6 V12 M9 9 H15 M3 17 L8 13 L13 18 L17 14 L21 18"),
    Photos("M6 3 H18 Q21 3 21 6 V18 Q21 21 18 21 H6 Q3 21 3 18 V6 Q3 3 6 3 Z M3 16 L8 11 L13 16 L16 13 L21 18 M16 7 A1.3 1.3 0 1 1 15.99 7"),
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

internal data class CameraAction(
    val glyph:Glyph?, val text:String?, val label:String, val active:Boolean,
    val enabled:Boolean, val click:()->Unit
)

@Composable
internal fun CameraTools(actions:List<CameraAction>,vertical:Boolean,modifier:Modifier) {
    SlidingStrip(actions.size,null,modifier.glass(dark=true).padding(3.dp),
        vertical=vertical,enabled={ actions[it].enabled },select={ actions[it].click() }) { i,hovered ->
        val action=actions[i]
        val color by animateColorAsState(when {
            !action.enabled -> Color.Gray
            action.active || hovered -> yellow
            else -> Color.White
        },label="Camera tool")
        Box(Modifier.fillMaxSize().clearAndSetSemantics {
            contentDescription=action.label
            selected=action.active
        },contentAlignment=Alignment.Center) {
            val scale by animateFloatAsState(if(hovered) 1.12f else 1f,label="Tool highlight")
            if(action.glyph!=null) Box(Modifier.scale(scale)) { GlyphIcon(action.glyph,null,color) }
            if(action.text!=null) {
                val badge=action.glyph!=null
                Text(action.text,if(badge) Modifier.align(Alignment.BottomEnd)
                    .background(night,CircleShape).padding(horizontal=3.dp) else Modifier,
                    color=color,fontSize=if(badge) 10.sp else 13.sp,lineHeight=14.sp,letterSpacing=0.sp,maxLines=1)
            }
        }
    }
}

@Composable
fun ZoomStrip(minZoom:Float,maxZoom:Float,zoom:Float,enabled:Boolean,modifier:Modifier,select:(Float)->Unit) {
    val presets=listOf(.5f,1f,2f,3f).filter { it in minZoom..maxZoom }
    if(presets.size<2) return
    val closest=presets.indices.minBy { abs(presets[it]-zoom) }
    SlidingStrip(presets.size,closest,modifier.width(44.dp*presets.size+6.dp).height(48.dp)
        .glass(dark=true).padding(3.dp),enabled={enabled},select={select(presets[it])}) { i,active ->
        val x=presets[i]
        val value=if(active && i==closest) (zoom*10).roundToInt()/10f else x
        val label=value.toString().removeSuffix(".0")+if(active)"×" else ""
        Text(label,Modifier.clearAndSetSemantics { contentDescription="Set zoom to $x" },
            fontSize=13.sp,color=if(!enabled) Color.Gray else if(active) yellow else Color.White)
    }
}

@Composable
internal fun PoseStack(pose:Pose,next:Boolean,enabled:Boolean,modifier:Modifier,click:()->Unit) {
    val shape=RoundedCornerShape(13.dp)
    val side=if(next) 1 else -1
    val description=if(next) "Next pose" else "Previous pose"
    Box(modifier.size(60.dp,60.dp).bounce(enabled,shape,onClick=click)
        .semantics { contentDescription="$description, ${pose.name}" }
        .alpha(if(enabled) 1f else .55f),contentAlignment=Alignment.Center) {
        Box(Modifier.offset((side*4).dp,(-2).dp).rotate(side*8f).size(40.dp,49.dp)
            .glass(shape,dark=true))
        Crossfade(pose,label="Adjacent guide") { guide ->
            Box(Modifier.size(40.dp,50.dp).clip(shape)
                .background(Brush.linearGradient(listOf(Color(0xfff7faff),Color(0xffcbd4ec))))
                .border(1.dp,Color.White,shape)) {
                Guide(guide,Modifier.fillMaxSize().padding(3.dp))
            }
        }
        Icon(if(next) Icons.AutoMirrored.Filled.KeyboardArrowRight else Icons.AutoMirrored.Filled.KeyboardArrowLeft,null,
            Modifier.align(if(next) Alignment.CenterEnd else Alignment.CenterStart)
                .size(19.dp).background(night.copy(.86f),CircleShape),tint=Color.White)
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
