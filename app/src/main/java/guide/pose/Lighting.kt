package guide.pose

import android.view.Window
import android.view.WindowManager
import androidx.camera.core.CameraControl
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import java.util.concurrent.Executor

internal enum class TorchSource { None, LED, Display }

internal fun torchSource(front:Boolean,hardware:Boolean,flash:Flash,active:Boolean)=when {
    !active || flash!=Flash.Torch -> TorchSource.None
    hardware -> TorchSource.LED
    front -> TorchSource.Display
    else -> TorchSource.None
}

@Composable
internal fun ContinuousLight(source:TorchSource,window:Window,control:CameraControl?,
                             main:Executor,onFailure:()->Unit) {
    val failed by rememberUpdatedState(onFailure)
    DisposableEffect(source,window,control) {
        var active=true
        val brightness=window.attributes.screenBrightness
        when(source) {
            TorchSource.Display -> window.attributes=window.attributes.apply {
                screenBrightness=WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL
            }
            TorchSource.LED -> if(control!=null) {
                try {
                    val request=control.enableTorch(true)
                    request.addListener({
                        if(active) try { request.get() } catch(_:Exception) { failed() }
                    },main)
                } catch(_:RuntimeException) { failed() }
            }
            else -> Unit
        }
        onDispose {
            active=false
            when(source) {
                TorchSource.Display -> window.attributes=window.attributes.apply { screenBrightness=brightness }
                TorchSource.LED -> try { control?.enableTorch(false) } catch(_:RuntimeException) { }
                else -> Unit
            }
        }
    }
}

// A steady perimeter light leaves the center clear for framing and never enters the JPEG.
@Composable
internal fun ScreenLight() {
    Canvas(Modifier.fillMaxSize()) {
        val rim=minOf(size.minDimension*.056f,27.dp.toPx())
        val cutout=androidx.compose.ui.geometry.RoundRect(
            androidx.compose.ui.geometry.Rect(rim,rim,size.width-rim,size.height-rim),
            androidx.compose.ui.geometry.CornerRadius(24.dp.toPx()))
        val path=Path().apply {
            fillType=PathFillType.EvenOdd
            addRect(androidx.compose.ui.geometry.Rect(androidx.compose.ui.geometry.Offset.Zero,size))
            addRoundRect(cutout)
        }
        drawPath(path,Color.White)
    }
}

@Composable
internal fun LightingMenu(modes:List<Flash>,current:Flash,screen:Boolean,choose:(Flash)->Unit) {
    val shape=RoundedCornerShape(24.dp)
    Column(Modifier.width(215.dp).background(Color(0xf2181921),shape)
        .glass(shape,dark=true).padding(6.dp)) {
        modes.forEach { mode ->
            val active=mode==current
            val text=when(mode) {
                Flash.Screen -> "Screen flash"
                Flash.Torch -> if(screen) "Screen torch" else "Torch"
                Flash.On -> "Flash on"
                else -> mode.name
            }
            Row(Modifier.fillMaxWidth().heightIn(min=46.dp).bounce { choose(mode) }
                .semantics { selected=active }
                .background(if(active) Color.White.copy(.14f) else Color.Transparent,CircleShape)
                .padding(horizontal=13.dp),verticalAlignment=Alignment.CenterVertically) {
                val tint=if(active) yellow else Color.White
                GlyphIcon(if(mode==Flash.Torch) Glyph.Torch else Glyph.Bolt,null,tint)
                Text(text,Modifier.weight(1f).padding(start=10.dp),color=tint,fontSize=15.sp)
                if(active) Box(Modifier.size(7.dp).background(yellow,CircleShape))
            }
        }
    }
}
