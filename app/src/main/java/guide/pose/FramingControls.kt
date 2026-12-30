package guide.pose

import androidx.compose.foundation.*
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*

private fun DrawScope.gridLines(lines:GridLines, color:Color,weight:Float) {
    if(lines==GridLines.Off) return
    for (f in listOf(lines.fraction,1f-lines.fraction)) {
        val x=size.width*f
        val y=size.height*f
        drawLine(color,Offset(x,0f),Offset(x,size.height),weight)
        drawLine(color,Offset(0f,y),Offset(size.width,y),weight)
    }
}

@Composable
fun GridOverlay(grid:GridLines) {
    if(grid!=GridLines.Off) Canvas(Modifier.fillMaxSize()) {
        gridLines(grid,Color.Black.copy(.24f),1.6.dp.toPx())
        gridLines(grid,Color.White.copy(.78f),.75.dp.toPx())
    }
}

// An unlocked overlay owns transforms. With it locked, touches pass straight
// through to PreviewView for CameraX focus and optical/digital zoom gestures.
@Composable
fun GuideGestures(framing:Framing, touching:(Boolean)->Unit, focus:(Offset)->Unit) {
    val tap by rememberUpdatedState(focus)
    val onTouch by rememberUpdatedState(touching)
    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    LaunchedEffect(focusPoint) {
        if(focusPoint!=null) { kotlinx.coroutines.delay(850);focusPoint=null }
    }
    Canvas(Modifier.fillMaxSize()
        .pointerInput(Unit) { detectTapGestures(onTap={ focusPoint=it; tap(it) }) }
        .pointerInput(Unit) {
            try {
                awaitEachGesture {
                    val down=awaitFirstDown(requireUnconsumed=false)
                    var transforming=false
                    onTouch(true)
                    do {
                        val event=awaitPointerEvent()
                        val anchor=event.calculateCentroid(useCurrent=false)
                        var pan=event.calculatePan()
                        // A focus tap often moves a few pixels. Wait for a real drag
                        // and include that initial distance once it crosses touch slop.
                        if(!transforming) {
                            if(event.changes.size==1) {
                                pan=event.changes.first().position-down.position
                                if(pan.getDistance() <= viewConfiguration.touchSlop) continue
                            }
                            transforming=true
                        }
                        val scale=event.calculateZoom()
                        if(anchor.isSpecified && (pan!=Offset.Zero || scale!=1f)) {
                            fun fraction(p:Offset)=Point(p.x/size.width,p.y/size.height)
                            framing.placement=framing.placement.transform(fraction(anchor),fraction(pan),scale)
                            event.changes.forEach { if(it.positionChanged()) it.consume() }
                        }
                    } while(event.changes.any { it.pressed })
                    onTouch(false)
                }
            } finally { onTouch(false) }
        }) {
        focusPoint?.let {
            val r=28.dp.toPx()
            drawRoundRect(yellow,it-Offset(r,r),Size(2*r,2*r),CornerRadius(6.dp.toPx()),Stroke(1.3.dp.toPx()))
        }
    }
}

@Composable
fun FramingButton(state:Framing,enabled:Boolean) {
    val accent=if(state.open || state.grid!=GridLines.Off) yellow else Color.White
    Box(Modifier.size(49.dp,44.dp).bounce(enabled=enabled) { state.open=!state.open }
        .semantics { contentDescription="Photo ratio and grid, ${state.ratio.title}, ${state.grid.title}" },
        contentAlignment=Alignment.Center) {
        Text(state.ratio.shortName,color=if(enabled)accent else Color.Gray,fontWeight=FontWeight.SemiBold,
            fontSize=13.sp,letterSpacing=0.sp)
    }
}

@Composable
private fun RowScope.Choice(title:String,active:Boolean,action:()->Unit,icon:@Composable (Color)->Unit) {
    val color=if(active) yellow else Color.White
    Column(Modifier.weight(1f).padding(horizontal=2.dp).bounce(onClick=action)
        .glass(dark=true,active=active).semantics { selected=active }.padding(vertical=7.dp),
        horizontalAlignment=Alignment.CenterHorizontally) {
        Box(Modifier.height(27.dp),contentAlignment=Alignment.Center) { icon(color) }
        Spacer(Modifier.height(4.dp))
        Text(title,color=color,fontSize=12.sp,letterSpacing=0.sp,textAlign=TextAlign.Center,
            fontWeight=if(active) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
fun FramingPanel(state:Framing,screenAspect:Float,guide:@Composable ()->Unit) {
    val entry=remember { Animatable(0f) }
    LaunchedEffect(Unit) { entry.animateTo(1f,spring(dampingRatio=.86f,stiffness=380f)) }
    Column(Modifier.fillMaxWidth().padding(vertical=6.dp).graphicsLayer {
        translationY=(1f-entry.value)*52.dp.toPx()
        alpha=entry.value.coerceIn(0f,1f)
    }.glass(RoundedCornerShape(32.dp),dark=true)
        .background(Color(0xad11131a)).verticalScroll(rememberScrollState()).padding(12.dp)) {
        guide()
        Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.fillMaxWidth()) {
            Text("Photo ratio",modifier=Modifier.weight(1f).padding(start=8.dp),color=Color.White,fontSize=17.sp,fontWeight=FontWeight.SemiBold)
            Text("Done",Modifier.bounce { state.open=false }.padding(12.dp),color=yellow,fontSize=16.sp)
        }
        Row(Modifier.fillMaxWidth()) {
            PhotoRatio.entries.forEach { item ->
                Choice(if(item==PhotoRatio.Wide)"Wide" else item.title,item==state.ratio,{state.select(item)}) { tint ->
                    Canvas(Modifier.size(32.dp,24.dp)) {
                        val ratio=item.aspect(screenAspect)
                        val width=minOf(size.width,size.height*ratio)
                        val height=width/ratio
                        drawRoundRect(tint,Offset((size.width-width)/2,(size.height-height)/2),Size(width,height),
                            CornerRadius(3.dp.toPx()),Stroke(1.6.dp.toPx()))
                    }
                }
            }
        }
        HorizontalDivider(Modifier.padding(horizontal=8.dp,vertical=8.dp),color=Color.White.copy(.13f))
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text("Level",Modifier.weight(1f).padding(start=8.dp),color=Color.White,fontSize=17.sp,fontWeight=FontWeight.SemiBold)
            Switch(checked=state.level,onCheckedChange={ state.toggleLevel() },
                colors=SwitchDefaults.colors(checkedTrackColor=yellow,checkedThumbColor=Color.Black))
        }
        Text("Grid",Modifier.padding(start=8.dp,bottom=5.dp),color=Color.White,fontSize=17.sp,fontWeight=FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth()) {
            GridLines.entries.forEach { item ->
                Choice(item.title,item==state.grid,{state.select(item)}) { tint ->
                    Canvas(Modifier.size(29.dp,22.dp)) {
                        drawRoundRect(tint,cornerRadius=CornerRadius(3.dp.toPx()),style=Stroke(1.4.dp.toPx()))
                        gridLines(item,tint,1.dp.toPx())
                    }
                }
            }
        }
    }
}

@Composable
fun GuideRow(state:Framing,opacity:Float,enabled:Boolean,set:(Float)->Unit) {
    val context=androidx.compose.ui.platform.LocalContext.current
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
        RoundButton({
            state.locked=!state.locked
            android.widget.Toast.makeText(context,if(state.locked)"Guide locked · pinch to zoom camera"
                else "Drag to move · pinch to resize guide",android.widget.Toast.LENGTH_SHORT).show()
        },enabled=enabled) {
            GlyphIcon(if(state.locked)Glyph.Lock else Glyph.Unlock,
                if(state.locked)"Unlock guide" else "Lock guide",if(state.locked)yellow else Color.White)
        }
        Text("Guide",color=Color.White,fontSize=14.sp)
        ShadowSlider(opacity,set,Modifier.weight(1f).padding(horizontal=15.dp))
        Text("${(opacity*100).toInt()}%",color=Color.White,fontSize=14.sp)
        RoundButton({state.resetGuide()},enabled=enabled) {
            GlyphIcon(Glyph.Reset,"Reset guide size and position",Color.White)
        }
    }
}

@Composable
fun TipButton(state:Framing,instruction:String,modifier:Modifier=Modifier) {
    val visible=state.showTip
    Box(modifier.padding(horizontal=8.dp,vertical=3.dp)
        .defaultMinSize(44.dp,44.dp).bounce { state.toggleTip() }
        .semantics { contentDescription=if(visible) "Hide pose instructions" else "Show pose instructions" },
        contentAlignment=Alignment.Center) {
        Row(Modifier.glass(dark=true)
            .padding(horizontal=if(visible) 17.dp else 9.dp,vertical=6.dp),
            verticalAlignment=Alignment.CenterVertically) {
            if(visible) Text(instruction,Modifier.weight(1f,fill=false).padding(end=6.dp),
                fontSize=14.sp,lineHeight=18.sp,letterSpacing=0.sp,color=Color.White,textAlign=TextAlign.Center)
            Icon(if(visible)Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                null,Modifier.size(21.dp),tint=Color.White)
        }
    }
}
