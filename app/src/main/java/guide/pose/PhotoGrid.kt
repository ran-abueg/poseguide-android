package guide.pose

import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import coil.compose.AsyncImage
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

internal fun dayTitle(day:LocalDate,today:LocalDate)=when(day) {
    today -> "Today"
    today.minusDays(1) -> "Yesterday"
    else -> day.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
}

internal fun columnLimit(width:Dp)=(width/46.dp).toInt().coerceIn(5,12)

// A single finger belongs to scrolling and selection. Take over only for
// multi-touch and consume the rest of the pinch so lifting cannot open a tile.
internal fun Modifier.gridPinch(maximum:Int,step:(Int)->Unit)=pointerInput(maximum) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed=false,pass=PointerEventPass.Initial)
        var scale=1f
        var pinching=false
        do {
            val e=awaitPointerEvent(PointerEventPass.Initial)
            if(e.changes.count { it.pressed }>=2) {
                pinching=true
                val zoom=e.calculateZoom()
                if(zoom.isFinite() && zoom>0f) scale*=zoom
                if(scale<=.81f || scale>=1f/.81f) {
                    step(if(scale<1f) 1 else -1)
                    scale=1f
                }
            }
            if(pinching) e.changes.forEach { it.consume() }
        } while(e.changes.any { it.pressed })
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PhotoGrid(
    photos:List<GalleryPhoto>,columns:Int,maximum:Int,state:LazyGridState,
    selected:Set<Uri>,resize:(Int)->Unit,toggle:(Uri)->Unit,open:(Uri)->Unit
) {
    val context=LocalContext.current
    val best=remember { BestTakes(context) }
    val days=remember(photos) { photos.groupBy { it.date } }
    val today=LocalDate.now()
    val haptics=LocalHapticFeedback.current
    val onResize by rememberUpdatedState(resize)
    val current by rememberUpdatedState(columns)
    val choosing=selected.isNotEmpty()
    LazyVerticalGrid(GridCells.Fixed(columns),state=state,
        modifier=Modifier.fillMaxSize().gridPinch(maximum) { step ->
            val next=(current+step).coerceIn(2,maximum)
            if(next!=current) {
                onResize(next)
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        },contentPadding=PaddingValues(bottom=104.dp),
        verticalArrangement=Arrangement.spacedBy(1.5.dp),
        horizontalArrangement=Arrangement.spacedBy(1.5.dp)) {
        days.forEach { (day,group) ->
            val label=dayTitle(day,today)
            item(key=day.toString(),span={ GridItemSpan(maxLineSpan) },contentType="day") {
                Row(Modifier.fillMaxWidth().padding(horizontal=22.dp,vertical=13.dp),
                    verticalAlignment=Alignment.CenterVertically) {
                    Text(label,fontSize=16.sp,fontWeight=FontWeight.SemiBold,color=colors.onSurface)
                    Text("  /  ${group.size} "+if(group.size==1)"photo" else "photos",
                        fontSize=14.sp,color=colors.onSurfaceVariant)
                }
            }
            itemsIndexed(group,key={ _,p -> p.uri.toString() },contentType={ _,_ -> "photo" }) { i,p ->
                val marked=p.uri in selected
                val size by animateFloatAsState(if(marked) .91f else 1f,label="Selected photo")
                Box(Modifier.animateItem().aspectRatio(1f).background(if(marked) blue else colors.surfaceVariant)
                    .combinedClickable(onClick={ if(choosing) toggle(p.uri) else open(p.uri) },
                        onLongClickLabel="Select photo",onLongClick={
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            toggle(p.uri)
                        }).semantics { this.selected=marked }) {
                    AsyncImage(p.uri,"$label, photo ${i+1}",Modifier.fillMaxSize().scale(size),
                        contentScale=ContentScale.Crop)
                    if(!choosing && best.score(p.uri)!=null) {
                        Icon(Icons.Default.Star,"Best Take",Modifier.align(Alignment.TopStart).padding(4.dp)
                            .size(21.dp).background(Color.Black.copy(.62f),CircleShape).padding(3.dp),tint=yellow)
                    }
                    if(choosing) {
                        if(marked) Box(Modifier.matchParentSize().background(Color.Black.copy(.22f)))
                        Box(Modifier.align(Alignment.BottomEnd).padding(4.dp).size(21.dp)
                            .background(if(marked) blue else Color.Black.copy(.25f),CircleShape)
                            .border(1.5.dp,Color.White,CircleShape),contentAlignment=Alignment.Center) {
                            if(marked) Icon(Icons.Default.Check,null,Modifier.size(15.dp),tint=Color.White)
                        }
                    }
                }
            }
        }
    }
}
