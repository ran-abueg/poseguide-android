package guide.pose

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import kotlin.math.*

private fun Offset.unit()=Offset(x.coerceIn(0f,1f),y.coerceIn(0f,1f))
private fun Rect.relative(point:Offset)=Offset((point.x-left)/width,(point.y-top)/height)
private fun Rect.absolute(point:Offset)=Offset(left+point.x*width,top+point.y*height)
private fun Rect.corners()=listOf(topLeft,topRight,bottomRight,bottomLeft)
private fun Rect.sub(rect:Rect)=Rect(absolute(rect.topLeft),absolute(rect.bottomRight))

@Composable
internal fun StudioPreview(editor:EditorSession,photo:Bitmap,original:Bitmap,modifier:Modifier) {
    val edit=editor.history.value
    val panel=editor.panel
    val crop=panel==Panel.Crop
    val compare=editor.compare
    val current=if(compare) Edits() else edit
    val plane=remember(current.frame,photo) { PhotoPlane(photo.width,photo.height,current.frame) }
    val latest by rememberUpdatedState(plane)
    val showFull=crop && !compare
    val box=if(showFull) whole else plane.frame.box
    val blurred=remember(photo) { smallBlur(photo) }
    var live by remember { mutableStateOf<Mark?>(null) }
    val tool=when {
        panel==Panel.Markup -> editor.mark
        panel==Panel.AI && editor.smart==SmartTool.Erase -> BrushTool.Erase
        else -> null
    }
    val history=editor.history
    BoxWithConstraints(modifier.clipToBounds(),contentAlignment=Alignment.Center) {
        val aspect=plane.ratio*box.width/box.height
        val width=minOf(maxWidth,maxHeight*aspect)
        val height=width/aspect
        Canvas(Modifier.size(width,height).clipToBounds().semantics { contentDescription=if(compare) "Original" else "Photo preview" }
            .pointerInput(panel,tool,editor.compare) {
                if(editor.compare) return@pointerInput
                try {
                    awaitEachGesture {
                        val down=awaitFirstDown()
                        val frame=latest
                        val area=if(crop) whole else frame.frame.box
                        val bounds=Rect(0f,0f,size.width.toFloat(),size.height.toFloat())
                        fun local(p:Offset)=bounds.relative(p).unit()
                        fun source(p:Offset)=frame.source(area.absolute(local(p))).unit()
                        val handles=bounds.sub(frame.frame.box).corners()
                        val corner=handles.indices.minBy { (handles[it]-down.position).getDistance() }
                            .takeIf { (handles[it]-down.position).getDistance()<32.dp.toPx() } ?: -1
                        val points=mutableListOf(source(down.position))
                        val stamp=history.value.watermark
                        var moved=false
                        var last=down.position
                        var complete=false
                        if(tool!=null && tool!=BrushTool.Text)
                            live=Mark(tool,points.toList(),editor.color,editor.brushSize())
                        if(panel==Panel.Watermark && stamp!=null)
                            history.update(history.value.copy(watermark=stamp.copy(position=local(last))))
                        while(true) {
                            val event=awaitPointerEvent()
                            if(event.changes.any { it.isConsumed }) break
                            if(event.changes.none { it.pressed }) { complete=true;break }
                            val pos=event.changes.first().position
                            if((pos-down.position).getDistance()>viewConfiguration.touchSlop || event.changes.size>1) moved=true
                            if(moved) {
                                when {
                                    crop -> {
                                        val delta=event.calculatePan()
                                        val d=Offset(delta.x/size.width,delta.y/size.height)
                                        val f=history.value.frame
                                        val next=if(event.changes.size>1) f.zoom(event.calculateZoom().coerceIn(.25f,4f),f.box.center-d)
                                            else f.drag(corner,d)
                                        history.update(history.value.copy(frame=next))
                                    }
                                    tool!=null && tool!=BrushTool.Text -> {
                                        if((pos-last).getDistance()>1.dp.toPx()) {
                                            if(tool==BrushTool.Box || tool==BrushTool.Circle) {
                                                if(points.size>1) points.removeAt(1)
                                            }
                                            points.add(source(pos))
                                            live=live?.copy(points=points.toList())
                                            last=pos
                                        }
                                    }
                                    panel==Panel.Watermark && stamp!=null ->
                                        history.update(history.value.copy(watermark=stamp.copy(position=local(pos))))
                                }
                                event.changes.forEach { it.consume() }
                            }
                        }
                        history.finish(!complete)
                        if(complete && tool==BrushTool.Text) editor.textAt=points.first()
                        if(complete) live?.let { stroke ->
                            if(points.size>1 || tool!=BrushTool.Box && tool!=BrushTool.Circle)
                                history.apply(history.value.copy(stamps=history.value.stamps+stroke))
                        }
                        live=null
                    }
                } finally { live=null;history.finish() }
            }) {
            drawIntoCanvas { target ->
                val canvas=target.nativeCanvas
                canvas.save()
                canvas.scale(size.width/(plane.width*box.width),size.height/(plane.height*box.height))
                paintPhoto(canvas,if(compare) original else photo,plane,current,blurred,showFull,if(compare)null else live)
                canvas.restore()
            }
            if(showFull) {
                val r=Rect(Offset.Zero,size).sub(plane.frame.box)
                val shade=Color.Black.copy(.63f)
                drawRect(shade,size=Size(size.width,r.top))
                drawRect(shade,Offset(0f,r.bottom),Size(size.width,max(0f,size.height-r.bottom)))
                drawRect(shade,Offset(0f,r.top),Size(r.left,r.height))
                drawRect(shade,r.topRight,Size(max(0f,size.width-r.right),r.height))
                drawRect(Color.White.copy(.74f),r.topLeft,r.size,style=Stroke(1.dp.toPx()))
                if(editor.grid) for(i in 1..2) {
                    val line=Color.White.copy(.42f)
                    drawLine(line,r.absolute(Offset(i/3f,0f)),r.absolute(Offset(i/3f,1f)),1.dp.toPx())
                    drawLine(line,r.absolute(Offset(0f,i/3f)),r.absolute(Offset(1f,i/3f)),1.dp.toPx())
                }
                for((i,p) in r.corners().withIndex()) {
                    val sx=if(i==0 || i==3) 1f else -1f
                    val sy=if(i<2) 1f else -1f
                    val inside=p+Offset(sx,sy)*1.2.dp.toPx()
                    val len=min(16.dp.toPx(),r.size.minDimension*.28f)
                    drawLine(Color.White,inside,inside+Offset(sx*len,0f),3.dp.toPx(),StrokeCap.Square)
                    drawLine(Color.White,inside,inside+Offset(0f,sy*len),3.dp.toPx(),StrokeCap.Square)
                }
            }
        }
    }
}
