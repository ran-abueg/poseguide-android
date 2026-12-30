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
fun FramingButton(state:Framing,screenAspect:Float,enabled:Boolean) {
    val label=state.ratio.label(screenAspect)
    Box(Modifier.size(49.dp,44.dp).bounce(enabled=enabled) { state.open=!state.open }
        .semantics { contentDescription="Photo ratio and grid, $label, ${state.grid.title}" },
        contentAlignment=Alignment.Center) {
        Text(label,color=if(enabled) yellow else Color.Gray,fontWeight=FontWeight.SemiBold,
            fontSize=13.sp,letterSpacing=0.sp)
    }
}

@Composable
private fun RowScope.Choice(title:String,active:Boolean,action:()->Unit,icon:@Composable (Color)->Unit) {
    val color=if(active) yellow else Color.White
    val highlight=if(active) Modifier.background(Color.White.copy(.17f),CircleShape)
        .border(.8.dp,Color.White.copy(.34f),CircleShape) else Modifier
    Column(Modifier.weight(1f).bounce(onClick=action).then(highlight)
        .semantics { selected=active }.padding(vertical=8.dp),
        horizontalAlignment=Alignment.CenterHorizontally) {
        Box(Modifier.height(22.dp),contentAlignment=Alignment.Center) { icon(color) }
        Spacer(Modifier.height(4.dp))
        Text(title,color=color,fontSize=12.sp,letterSpacing=0.sp,textAlign=TextAlign.Center,
            fontWeight=if(active) FontWeight.SemiBold else FontWeight.Medium)
    }
}

@Composable
private fun Options(content:@Composable RowScope.()->Unit) {
    Row(Modifier.fillMaxWidth().background(Color.Black.copy(.21f),CircleShape)
        .border(.7.dp,Color.White.copy(.16f),CircleShape).padding(4.dp),
        verticalAlignment=Alignment.CenterVertically,content=content)
}

@Composable
internal fun FramingPanel(state:Framing,screenAspect:Float,glass:CameraGlass,
                          header:@Composable RowScope.()->Unit,guide:@Composable ()->Unit) {
    val entry=remember { Animatable(0f) }
    LaunchedEffect(Unit) { entry.animateTo(1f,spring(dampingRatio=.86f,stiffness=380f)) }
    val shape=RoundedCornerShape(32.dp)
    val frost=with(glass) { Modifier.frost(.76f) }
    Column(Modifier.widthIn(max=if(screenAspect>1f) 366.dp else 460.dp).fillMaxWidth().graphicsLayer {
        translationY=(1f-entry.value)*40.dp.toPx()
        alpha=entry.value.coerceIn(0f,1f)
    }.clip(shape).then(frost)
        .background(Brush.verticalGradient(listOf(Color(0x80111216),Color(0x99090a0c))))
        .border(1.dp,Brush.linearGradient(listOf(Color.White.copy(.69f),
            Color.White.copy(.12f),Color.White.copy(.39f))),shape)
        .padding(12.dp)) {
        // Keep the dismiss action fixed even on very short landscape screens.
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            header()
            RoundButton({state.open=false},Modifier.padding(start=5.dp),diameter=40.dp) {
                Icon(Icons.Default.Close,"Close settings",Modifier.size(22.dp),tint=Color.White)
            }
        }
        Column(Modifier.verticalScroll(rememberScrollState())) {
            guide()
            HorizontalDivider(Modifier.padding(horizontal=8.dp,vertical=6.dp),color=Color.White.copy(.19f))
            Text("Photo ratio",Modifier.padding(start=8.dp,top=4.dp,bottom=8.dp),
                color=Color.White,fontSize=15.sp,fontWeight=FontWeight.SemiBold)
            Options {
                PhotoRatio.entries.forEach { item ->
                    Choice(item.label(screenAspect),item==state.ratio,{state.select(item)}) { tint ->
                        Canvas(Modifier.size(27.dp,20.dp)) {
                            val ratio=item.aspect(screenAspect)
                            val width=minOf(size.width,size.height*ratio)
                            val height=width/ratio
                            drawRoundRect(tint,Offset((size.width-width)/2,(size.height-height)/2),Size(width,height),
                                CornerRadius(3.dp.toPx()),Stroke(1.5.dp.toPx()))
                        }
                    }
                }
            }
            Row(Modifier.padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically) {
                Text("Grid",Modifier.weight(1f),color=Color.White,fontSize=15.sp,fontWeight=FontWeight.SemiBold)
                Text("Level",Modifier.padding(end=8.dp),color=Color.White,fontSize=14.sp)
                Switch(checked=state.level,onCheckedChange={ state.toggleLevel() },
                    modifier=Modifier.semantics { contentDescription="Level" },
                    colors=SwitchDefaults.colors(checkedTrackColor=yellow,checkedThumbColor=Color.Black))
            }
            Options {
                GridLines.entries.forEach { item ->
                    Choice(item.title,item==state.grid,{state.select(item)}) { tint ->
                        Canvas(Modifier.size(25.dp,19.dp)) {
                            drawRoundRect(tint,cornerRadius=CornerRadius(3.dp.toPx()),style=Stroke(1.4.dp.toPx()))
                            gridLines(item,tint,1.dp.toPx())
                        }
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
    Box(modifier.fillMaxWidth().padding(vertical=4.dp),
        contentAlignment=if(visible) Alignment.Center else Alignment.CenterEnd) {
        Row(Modifier.widthIn(max=440.dp).heightIn(min=44.dp).bounce { state.toggleTip() }
            .semantics { contentDescription=if(visible) "Hide pose instructions" else "Show pose instructions" }
            .glass(dark=true).padding(horizontal=if(visible) 16.dp else 11.dp,vertical=7.dp),
            verticalAlignment=Alignment.CenterVertically) {
            Icon(Icons.Default.Info,null,Modifier.size(18.dp),tint=Color.White)
            if(visible) Text(instruction,Modifier.weight(1f,fill=false).padding(horizontal=8.dp),
                fontSize=14.sp,lineHeight=18.sp,letterSpacing=0.sp,color=Color.White,textAlign=TextAlign.Center)
            Icon(if(visible)Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                null,Modifier.size(18.dp),tint=Color.White)
        }
    }
}
