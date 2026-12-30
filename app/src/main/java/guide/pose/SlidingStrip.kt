package guide.pose

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import kotlin.math.roundToInt

// One hit map for taps, drags and accessible buttons. A drag only commits on
// release, so crossing a lens setting or Auto never fires an intermediate action.
@Composable
internal fun SlidingStrip(
    count:Int, current:Int?, modifier:Modifier, vertical:Boolean=false,
    light:Boolean=false, enabled:(Int)->Boolean={ true }, select:(Int)->Unit,
    item:@Composable (Int,Boolean)->Unit
) {
    val haptic=LocalHapticFeedback.current
    val rtl=!vertical && LocalLayoutDirection.current==LayoutDirection.Rtl
    val available by rememberUpdatedState(enabled)
    val commit by rememberUpdatedState(select)
    var drag by remember(count,vertical,rtl) { mutableStateOf<Float?>(null) }
    val hovered=drag?.roundToInt() ?: current
    val position by animateFloatAsState(drag ?: current?.toFloat() ?: 0f,
        if(drag!=null || current==null) snap() else spring(.78f,470f),label="Selection")
    Box(modifier.pointerInput(count,vertical,rtl) {
        fun move(offset:Offset) {
            val fraction=if(vertical) offset.y/size.height else offset.x/size.width
            val pos=(((if(rtl) 1f-fraction else fraction)*count)-.5f).coerceIn(0f,count-1f)
            if(drag?.roundToInt()!=pos.roundToInt() && available(pos.roundToInt()))
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            drag=pos
        }
        // Observe before the individual clickable cells so moving off the
        // original button cancels its click but never loses the strip gesture.
        awaitEachGesture {
            val down=awaitFirstDown(requireUnconsumed=false,pass=PointerEventPass.Initial)
            try {
                while(true) {
                    val event=awaitPointerEvent(PointerEventPass.Initial)
                    val change=event.changes.singleOrNull() ?: break
                    if(change.id!=down.id || change.isConsumed) break
                    val delta=change.position-down.position
                    if(drag==null) {
                        val along=kotlin.math.abs(if(vertical) delta.y else delta.x)
                        val across=kotlin.math.abs(if(vertical) delta.x else delta.y)
                        if(across>viewConfiguration.touchSlop && across>along) break
                        if(along<=viewConfiguration.touchSlop) {
                            if(!change.pressed) break
                            continue
                        }
                    }
                    change.consume()
                    move(change.position)
                    if(!change.pressed) {
                        val index=drag!!.roundToInt()
                        if(available(index)) commit(index)
                        break
                    }
                }
            } finally { drag=null }
        }
    }) {
        if(hovered!=null) BoxWithConstraints(Modifier.matchParentSize()) {
            val w=if(vertical) maxWidth else maxWidth/count
            val h=if(vertical) maxHeight/count else maxHeight
            val pill=if(light) Modifier.glass() else Modifier.background(Color.White.copy(.17f),CircleShape)
                .border(.8.dp,Color.White.copy(.30f),CircleShape)
            Box(Modifier.offset { if(vertical) IntOffset(0,(h.toPx()*position).roundToInt())
                else IntOffset((w.toPx()*position).roundToInt(),0) }.size(w,h).then(pill))
        }
        @Composable fun cell(index:Int,slot:Modifier) {
            Box(slot.bounce(enabled(index)) { select(index) }.semantics {
                if(current!=null) selected=index==current
            },contentAlignment=Alignment.Center) { item(index,index==hovered) }
        }
        if(vertical) Column(Modifier.fillMaxSize()) {
            repeat(count) { cell(it,Modifier.weight(1f).fillMaxWidth()) }
        } else Row(Modifier.fillMaxSize()) {
            repeat(count) { cell(it,Modifier.weight(1f).fillMaxHeight()) }
        }
    }
}
