package guide.pose

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.*

// Draw translucent layers locally so the camera never needs a screen readback.
fun Modifier.glass(
    shape:Shape=CircleShape, dark:Boolean=false, depth:Dp=3.dp
):Modifier=composed {
    if(dark) {
        val edge=Brush.linearGradient(
            0f to Color.White.copy(.53f),.24f to Color.White.copy(.26f),
            .55f to Color.White.copy(.09f),.84f to Color.White.copy(.34f),1f to Color.White.copy(.42f))
        return@composed clip(shape)
            .background(Brush.verticalGradient(
                0f to Color(0x8a252531), .45f to Color(0x87080811),1f to Color(0x940c0c14)))
            .border(.85.dp,edge,shape)
            .drawWithCache {
                val light=Brush.verticalGradient(0f to Color.White.copy(.15f),
                    .14f to Color.White.copy(.05f),.48f to Color.Transparent,
                    .86f to Color.White.copy(.02f),1f to Color.White.copy(.12f))
                onDrawBehind { drawRect(light) }
            }
    }
    val dim=isNight
    val fill=if(dim) listOf(0xf545465b,0xe12e3043,0xf6333449)
        else listOf(0xfaffffff,0xbfffffff,0xe1f7fbff)
    val rim=if(dim) listOf<Long>(0x55ffffff,0x08ffffff,0x21ffffff)
        else listOf(0xffffffff,0x52ffffff,0xdbffffff)
    shadow(depth,shape,clip=false,ambientColor=Color(0xff596489),spotColor=Color(0xff364670))
        .clip(shape)
        .background(Brush.verticalGradient(fill.map { Color(it) }))
        .border(1.dp,Brush.linearGradient(rim.map { Color(it) }),shape)
        .drawWithCache {
            val gleam=Brush.radialGradient(listOf(Color.White.copy(if(dim) .08f else .54f),
                Color.Transparent),Offset(size.width*.27f,-size.height*.24f),size.height*.88f)
            onDrawBehind { drawRect(gleam) }
        }
}

// An explicit click pulse survives even a tap shorter than one animation frame.
// The same interaction source supports mouse/stylus hover and finger presses.
fun Modifier.bounce(
    enabled:Boolean=true,shape:Shape=CircleShape,compact:Boolean=false,onClick:()->Unit
):Modifier=composed {
    val source=remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val hovered by source.collectIsHoveredAsState()
    var taps by remember { mutableIntStateOf(0) }
    val pulse=remember { Animatable(0f) }
    LaunchedEffect(taps) {
        if(taps>0) {
            pulse.snapTo(1f)
            pulse.animateTo(0f,spring(dampingRatio=.52f,stiffness=460f))
        }
    }
    val down by animateFloatAsState(if(pressed) 1f else 0f,tween(80),label="Press")
    val lift by animateFloatAsState(if(hovered && enabled) 1f else 0f,tween(160),label="Hover")
    graphicsLayer {
        val compression=maxOf(down,pulse.value)
        val scale=1f+lift*(if(compact) .012f else .035f)-compression*(if(compact) .035f else .085f)
        scaleX=scale
        scaleY=scale
        translationY=-lift*1.dp.toPx()
    }.clip(shape).drawWithContent {
        drawContent()
        val glow=(lift*.12f+maxOf(down,pulse.value)*.20f).coerceIn(0f,.4f)
        if(glow>0f) drawRect(Color.White.copy(glow))
    }.clickable(interactionSource=source,indication=null,enabled=enabled,role=Role.Button) {
        taps++
        onClick()
    }
}

@Composable
fun RoundButton(onClick:()->Unit,modifier:Modifier=Modifier,enabled:Boolean=true,
                dark:Boolean=true,diameter:Dp=39.dp,content:@Composable ()->Unit) {
    Box(modifier.size(48.dp).bounce(enabled,onClick=onClick),contentAlignment=Alignment.Center) {
        Box(Modifier.size(diameter).glass(dark=dark),contentAlignment=Alignment.Center) { content() }
    }
}
