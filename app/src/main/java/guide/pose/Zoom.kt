package guide.pose

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlin.math.*

internal fun zoomStops(low:Float,high:Float):List<Float> {
    if(high<=low || low<=0) return emptyList()
    val stops=listOf(.5f,1f,2f,3f).filter { it in low..high }.toMutableList()
    if(low<1f && .5f !in stops) stops.add(0,low)
    if(stops.size<2) return listOf(low,high)
    return stops
}

// A quick slide covers the labeled stops in one motion. The precise dial
// travels logarithmically, so the same distance always doubles magnification.
internal fun dragZoom(start:Float,dxDp:Float,detailed:Boolean,low:Float,high:Float):Float {
    val value=if(detailed) start*2f.pow(dxDp/122f) else {
        fun position(ratio:Float)=when {
            ratio<1 -> 2f*(ratio-1)
            ratio<=3 -> ratio-1
            else -> 2+log2(ratio/3)
        }
        val x=position(start)+dxDp/46f
        when {
            x<0 -> 1+x/2
            x<=2 -> 1+x
            else -> 3*2f.pow(x-2)
        }
    }
    return value.coerceIn(low,high)
}

private fun label(value:Float)=((value*10).roundToInt()/10f).toString().removeSuffix(".0")

@Composable
internal fun ZoomStrip(minZoom:Float,maxZoom:Float,zoom:Float,enabled:Boolean,
                       modifier:Modifier,detail:(Boolean)->Unit,select:(Float)->Unit) {
    val stops=remember(minZoom,maxZoom) { zoomStops(minZoom,maxZoom) }
    if(stops.isEmpty()) return
    val current by rememberUpdatedState(zoom)
    val show by rememberUpdatedState(detail)
    val update by rememberUpdatedState(select)
    val haptic=LocalHapticFeedback.current
    val rtl=LocalLayoutDirection.current==LayoutDirection.Rtl
    val closest=stops.indices.minBy { abs(stops[it]-zoom) }
    val position by animateFloatAsState(closest.toFloat(),label="Zoom lens")
    BoxWithConstraints(modifier.width(46.dp*stops.size+8.dp).height(48.dp).glass(dark=true)
        .pointerInput(enabled,stops,rtl) {
            if(!enabled) return@pointerInput
            awaitEachGesture {
                val down=awaitFirstDown()
                down.consume()
                val start=current
                var fine=false
                var dragging=false
                var remaining=viewConfiguration.longPressTimeoutMillis
                try {
                    while(true) {
                        val event=if(dragging || fine) awaitPointerEvent()
                            else withTimeoutOrNull(remaining) { awaitPointerEvent() }
                        if(event==null) {
                            fine=true
                            show(true)
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            continue
                        }
                        val change=event.changes.singleOrNull() ?: break
                        if(change.isConsumed || change.id!=down.id) break
                        remaining=viewConfiguration.longPressTimeoutMillis-(change.uptimeMillis-down.uptimeMillis)
                        change.consume()
                        val delta=change.position-down.position
                        if(abs(delta.x)>viewConfiguration.touchSlop) dragging=true
                        if(dragging || fine) {
                            val travel=delta.x/1.dp.toPx()*(if(rtl) -1 else 1)
                            update(dragZoom(start,travel,fine,minZoom,maxZoom))
                        } else if(!change.pressed && delta.getDistance()<=viewConfiguration.touchSlop) {
                            val i=(down.position.x/size.width*stops.size).toInt().coerceIn(stops.indices)
                            update(stops[if(rtl) stops.lastIndex-i else i])
                        }
                        if(!change.pressed) break
                    }
                } finally { if(fine) show(false) }
            }
        }.padding(4.dp)) {
        val w=maxWidth/stops.size
        Box(Modifier.offset { IntOffset((w.toPx()*position).roundToInt(),0) }.width(w).fillMaxHeight()
            .background(Color.White.copy(.18f),CircleShape).border(.7.dp,Color.White.copy(.28f),CircleShape))
        Row(Modifier.fillMaxSize()) {
            stops.forEachIndexed { i,x ->
                val active=i==closest
                Box(Modifier.weight(1f).fillMaxHeight().clearAndSetSemantics {
                    contentDescription="Zoom to ${label(x)} times"
                    selected=active
                    if(!enabled) disabled()
                    else onClick { update(x);true }
                },contentAlignment=Alignment.Center) {
                    Text(if(active) "${label(zoom)}×" else label(x),maxLines=1,
                        fontSize=if(active && zoom>=10f) 11.sp else 13.sp,fontWeight=FontWeight.SemiBold,
                        color=if(!enabled) Color.Gray else if(active) yellow else Color.White)
                }
            }
        }
    }
}

@Composable
internal fun ZoomDial(value:Float,low:Float,high:Float,modifier:Modifier=Modifier) {
    val ticks=remember(low,high) {
        (1..(high*10).roundToInt()).map { it/10f }.filter { it in low..high &&
            (it<=3 || it<=10 && it*2%1f==0f || it%1f==0f) }
    }
    BoxWithConstraints(modifier.fillMaxWidth().height(90.dp),contentAlignment=Alignment.TopCenter) {
        val radius=maxWidth*.72f
        val rtl=LocalLayoutDirection.current==LayoutDirection.Rtl
        fun angle(tick:Float)=log2(tick/value)*.53f*if(rtl) -1f else 1f
        Canvas(Modifier.matchParentSize()) {
            val r=radius.toPx()
            val origin=Offset(center.x,r)
            fun polar(a:Float,d:Float)=origin+Offset(sin(a),-cos(a))*d
            drawCircle(Brush.verticalGradient(listOf(Color.Black.copy(.86f),Color.Black.copy(.76f),
                Color.Transparent)),r,origin)
            for(tick in ticks) {
                val a=angle(tick)
                if(abs(a)>.71f) continue
                val major=tick%1f==0f || tick==low
                drawLine(Color.White.copy(if(major) .96f else .56f),polar(a,r-5.dp.toPx()),
                    polar(a,r-(if(major) 24 else 15).dp.toPx()),(if(major) 1.6f else 1f).dp.toPx())
            }
            drawLine(yellow,Offset(center.x,0f),Offset(center.x,27.dp.toPx()),3.dp.toPx(),StrokeCap.Round)
        }
        for(tick in ticks) {
            val a=angle(tick)
            if(abs(a) in 0.15f..0.65f && (tick==low || tick==1f || tick==2f || tick==3f ||
                tick==5f || tick==10f || tick%10f==0f)) {
                Text(label(tick),Modifier.offset(x=(radius-33.dp)*sin(a)*(if(rtl) -1f else 1f),
                    y=radius-(radius-33.dp)*cos(a)-8.dp).graphicsLayer { rotationZ=a*57.296f },
                    color=Color.White,fontSize=12.sp,lineHeight=16.sp)
            }
        }
        Text("${label(value)}×",Modifier.padding(top=30.dp),color=yellow,
            fontWeight=FontWeight.SemiBold,fontSize=16.sp)
    }
}
