package guide.pose

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlin.math.*

internal val gold=Color(0xffffbf26)
internal val graphite=Color(0xff242426)
internal val silver=Color(0xffb3b3b7)
internal enum class Symbol(val data:String) {
    More("M12 4 L12 5 M12 11.5 L12 12.5 M12 19 L12 20"),
    Back("M15 4 L7 12 L15 20"),
    Undo("M9 5 L3 11 L9 17 M4 11 H14 Q21 11 21 18 V20"),
    Redo("M15 5 L21 11 L15 17 M20 11 H10 Q3 11 3 18 V20"),
    Compare("M12 2 V22 M8 5 H4 Q2 5 2 7 V17 Q2 19 4 19 H8 M16 5 H20 Q22 5 22 7 V17 Q22 19 20 19 H16 M5 16 L8 12 M16 11 L19 15"),
    AI("M10 3 C11 10 12 11 19 12 C12 13 11 14 10 21 C9 14 8 13 1 12 C8 11 9 10 10 3 Z M19 2 V8 M16 5 H22 M19 16 V22 M16 19 H22"),
    Crop("M6 2 V16 Q6 18 8 18 H22 M2 6 H16 Q18 6 18 8 V22"),
    Adjust(Glyph.Adjust.path),
    Filter("M17 8 A5 5 0 1 1 7 8 A5 5 0 1 1 17 8 Z M12 15 A5 5 0 1 1 2 15 A5 5 0 1 1 12 15 Z M22 15 A5 5 0 1 1 12 15 A5 5 0 1 1 22 15 Z"),
    Watermark("M4 3 H20 Q22 3 22 5 V15 Q22 17 20 17 H4 Q2 17 2 15 V5 Q2 3 4 3 M4 21 H9 M16 21 H20"),
    Markup("M3 21 L4 16 L17 3 Q18 2 19 3 L21 5 Q22 6 21 7 L8 20 Z M14 6 L18 10 M13 21 H21"),
    Aspect("M5 3 H19 Q21 3 21 5 V19 Q21 21 19 21 H5 Q3 21 3 19 V5 Q3 3 5 3 M3 10 H12 Q14 10 14 12 V21"),
    Rotate("M3 9 A9.5 9.5 0 0 1 21 9 M3 15 A9.5 9.5 0 0 0 21 15 M1 12 H23"),
    Horizontal("M6 9 V4 L19 2 V9 M6 15 V20 L19 22 V15 M2 12 H22"),
    Vertical("M9 6 H4 L2 19 H9 M15 6 H20 L22 19 H15 M12 2 V22"),
    Turn("M16 2 L13 5 L16 8 M13 5 H17 Q22 5 22 11 M4 9 H14 Q16 9 16 11 V20 Q16 22 14 22 H4 Q2 22 2 20 V11 Q2 9 4 9"),
    Mirror(Glyph.Mirror.path), Reset(Glyph.Reset.path),
    Exposure("M3 3 H21 V21 H3 Z M3 21 L21 3 M6 8 H10 M8 6 V10 M14 16 H18"),
    Brightness("M17 12 A5 5 0 1 1 7 12 A5 5 0 1 1 17 12 Z M12 2 V4 M12 20 V22 M2 12 H4 M20 12 H22 M5 5 L6 6 M18 18 L19 19 M5 19 L6 18 M18 6 L19 5"),
    Contrast("M21 12 A9 9 0 1 1 3 12 A9 9 0 1 1 21 12 Z M12 3 V21 M15 5 V19 M18 7 V17"),
    Highlights("M3 15 A9 9 0 0 1 21 15 M1 15 H23 M5 19 H19 M12 9 V12 M9 12 H15"),
    Shadows("M3 10 A9 9 0 0 0 21 10 M1 10 H23 M6 14 H18 M9 17 H15 M5 6 H19"),
    Saturation("M12 2 C10 6 4 10 4 15 A8 8 0 0 0 20 15 C20 10 14 6 12 2 M8 15 Q8 18 11 18"),
    Temperature("M9 13 V5 A3 3 0 0 1 15 5 V13 A5 5 0 1 1 9 13 M12 11 V18 M18 6 H21 M18 10 H20"),
    Sharpness("M12 3 L22 20 H2 Z M12 3 V20 M15 10 V20 M18 15 V20"),
    Relight("M21 12 A9 9 0 1 1 3 12 A9 9 0 1 1 21 12 Z M15 10 A3 3 0 1 1 9 10 A3 3 0 1 1 15 10 Z M6 18 Q12 12 18 18"),
    Backdrop("M3 4 H21 V20 H3 Z M3 16 L8 11 L13 16 L16 13 L21 18 M18 9 A2 2 0 1 1 14 9 A2 2 0 1 1 18 9 Z"),
    Erase("M10 20 L3 13 L14 2 L22 10 L12 20 H10 M8 8 L16 16 M10 20 H22"),
    Pen("M3 21 L4 16 L17 3 Q18 2 19 3 L21 5 Q22 6 21 7 L8 20 Z M14 6 L18 10"),Text("M4 7 V4 H20 V7 M12 4 V20 M8 20 H16"),
    Circle("M21 12 A9 9 0 1 1 3 12 A9 9 0 1 1 21 12 Z"),
    Box("M3 4 H21 V20 H3 Z"),
    Blur("M3 3 H21 V21 H3 Z M9 3 V21 M15 3 V21 M3 9 H21 M3 15 H21"),
    Camera("M3 7 H7 L9 4 H15 L17 7 H21 V20 H3 Z M16 13 A4 4 0 1 1 8 13 A4 4 0 1 1 16 13 Z"),
    Date("M3 6 H21 V21 H3 Z M8 3 V9 M16 3 V9 M3 12 H21 M8 16 H12")
}

@Composable
internal fun Sign(symbol:Symbol,tint:Color=Color.White,size:Dp=24.dp) {
    val path=remember(symbol) { PathParser().parsePathString(symbol.data).toPath() }
    Canvas(Modifier.size(size)) {
        scale(this.size.width/24f,this.size.height/24f,Offset.Zero) {
            drawPath(path,tint,style=Stroke(1.6f,cap=StrokeCap.Round,join=StrokeJoin.Round))
        }
    }
}

@Composable
internal fun StudioButton(symbol:Symbol,label:String,enabled:Boolean=true,filled:Boolean=true,click:()->Unit) {
    Box(Modifier.size(46.dp).bounce(enabled,onClick=click).semantics { contentDescription=label },
        contentAlignment=Alignment.Center) {
        Box(Modifier.size(41.dp).background(if(filled) graphite else Color.Transparent,CircleShape),
            contentAlignment=Alignment.Center) { Sign(symbol,if(enabled)Color.White else Color(0xff69696e),22.dp) }
    }
}

@Composable
internal fun PanelBar(panel:Panel,select:(Panel)->Unit) {
    Row(Modifier.fillMaxWidth().height(66.dp).padding(horizontal=6.dp,vertical=4.dp),
        verticalAlignment=Alignment.CenterVertically) {
        Panel.entries.forEach { item ->
            val active=item==panel
            val fill by animateColorAsState(if(active) graphite else Color.Transparent,label="Editor tab")
            val ink by animateColorAsState(if(active) Color.White else silver,label="Editor tint")
            val zoom by animateFloatAsState(if(active) 1.09f else 1f,spring(stiffness=650f),label="Editor icon")
            Column(Modifier.weight(if(active) 1.27f else if(item==Panel.Watermark) 1.23f else 1f)
                .fillMaxHeight().bounce { select(item) }.background(fill,CircleShape)
                .semantics { selected=active },horizontalAlignment=Alignment.CenterHorizontally,
                verticalArrangement=Arrangement.spacedBy(5.dp,Alignment.CenterVertically)) {
                Box(Modifier.scale(zoom)) { Sign(Symbol.valueOf(item.name),ink,21.dp) }
                Text(item.name,color=ink,fontSize=if(item==Panel.Watermark) 10.sp else 11.sp,
                    lineHeight=13.sp,letterSpacing=(-.28).sp,maxLines=1)
            }
        }
    }
}

@Composable
internal fun ToolTile(symbol:Symbol,title:String,chosen:Boolean,changed:Boolean=false,
                      preview:(@Composable ()->Unit)?=null,select:()->Unit) {
    val shape=RoundedCornerShape(16.dp)
    val rim by animateColorAsState(if(chosen) gold else Color.Transparent,label="Tool selection")
    val view=LocalView.current
    Box(Modifier.width(if(preview==null) 88.dp else 82.dp).height(79.dp)
        .bounce(shape=shape) { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);select() }
        .semantics { selected=chosen }.border(2.5.dp,rim,shape).padding(4.dp)
        .clip(RoundedCornerShape(12.dp)).background(graphite),contentAlignment=Alignment.Center) {
        if(preview!=null) {
            preview()
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent,Color.Black.copy(.8f)))))
        }
        Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)) {
            if(preview==null) Sign(symbol,size=25.dp) else Spacer(Modifier.height(31.dp))
            Text(title,fontSize=11.sp,letterSpacing=(-.25).sp,lineHeight=13.sp,color=Color.White,maxLines=1)
        }
        if(changed && !chosen) Box(Modifier.align(Alignment.TopEnd).padding(7.dp).size(5.dp).background(gold,CircleShape))
    }
}

@Composable
internal fun PrecisionRuler(name:String,value:Int,range:IntRange,default:Int,history:EditHistory,
                           degrees:Boolean=false,onValue:(Int)->Unit) {
    val view=LocalView.current
    val current by rememberUpdatedState(value)
    val change by rememberUpdatedState(onValue)
    val step=if(degrees) 5 else if(range.last-range.first>100) 2 else 1
    val spacing=if(degrees) 10.dp else 9.dp
    val display=if(degrees) "%.1f°".format(value/10f) else if(value>0 && range.first<0) "+$value" else "$value"
    Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally) {
        Text(display,color=gold,fontSize=14.sp,lineHeight=17.sp,fontWeight=FontWeight.SemiBold)
        Canvas(Modifier.fillMaxWidth().height(44.dp).clipToBounds()
            .semantics {
                contentDescription=name
                stateDescription=display
                progressBarRangeInfo=ProgressBarRangeInfo(value.toFloat(),range.first.toFloat()..range.last.toFloat())
                setProgress { change(it.roundToInt().coerceIn(range));history.finish();true }
            }
            .pointerInput(name) {
                detectTapGestures(onDoubleTap={ change(default);history.finish() },onTap={
                    val delta=((it.x-size.width/2f)/spacing.toPx()*step).roundToInt()
                    change((current+delta).coerceIn(range));history.finish()
                })
            }
            .pointerInput(name) {
                var start=0
                var travel=0f
                var tick=0
                try {
                    detectHorizontalDragGestures(onDragStart={
                        history.begin();start=current;tick=start/step;travel=0f
                    },onDragEnd={history.finish()},onDragCancel={history.finish(true)}) { event,dx ->
                        event.consume()
                        travel-=dx*step/spacing.toPx()
                        val next=(start+travel.roundToInt()).coerceIn(range)
                        if(tick!=next/step) {
                            tick=next/step
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                        change(next)
                    }
                } finally { history.finish() }
            }) {
            val pitch=spacing.toPx()
            val mid=center.x
            val limit=(mid/pitch).toInt()+1
            for(i in -limit..limit) {
                val v=(value/step+i)*step
                if(v !in range) continue
                val x=mid+(v-value)*pitch/step
                val tall=v%(step*5)==0
                val half=if(tall) 9.dp.toPx() else 6.dp.toPx()
                val fade=(1f-abs(x-mid)/mid).coerceIn(0f,1f)
                val ink=if(v==default) gold else Color.White
                drawLine(ink.copy(alpha=(if(tall) .86f else .56f)*min(1f,fade*4)),
                    Offset(x,center.y-half),Offset(x,center.y+half),1.25.dp.toPx(),StrokeCap.Round)
            }
            drawLine(gold,Offset(mid,center.y-13.dp.toPx()),Offset(mid,center.y+13.dp.toPx()),2.6.dp.toPx(),StrokeCap.Round)
        }
    }
}
