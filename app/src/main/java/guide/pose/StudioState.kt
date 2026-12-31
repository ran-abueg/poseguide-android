package guide.pose

import android.graphics.Matrix
import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlin.math.*

internal enum class Panel { AI, Crop, Adjust, Filter, Watermark, Markup }
internal enum class Tune { Exposure, Brightness, Contrast, Highlights, Shadows, Saturation, Temperature, Sharpness }
internal enum class BrushTool { Pen, Text, Circle, Box, Blur, Erase }
internal enum class CropTool { Aspect, Rotate, Horizontal, Vertical }
internal enum class SmartTool { Relight, Backdrop, Erase }
internal data class Stamp(val label:String,val position:Offset=Offset(.5f,.91f),val size:Int=36,val color:Int=-1)
internal data class Mark(val tool:BrushTool,val points:List<Offset>,val color:Int,val size:Int,val text:String="")
internal val whole=Rect(0f,0f,1f,1f)

internal data class FramingEdit(
    val turns:Int=0,val mirror:Boolean=false,val angle:Int=0,
    val horizontal:Int=0,val vertical:Int=0,val box:Rect=whole,val ratio:Float?=null
) {
    fun turn():FramingEdit=copy(turns=(turns+1)%4,box=Rect(1-box.bottom,box.left,1-box.top,box.right),
        ratio=ratio?.let { 1f/it },horizontal=-vertical,vertical=horizontal)
    fun flip()=copy(mirror=!mirror,box=Rect(1-box.right,box.top,1-box.left,box.bottom),
        angle=-angle,horizontal=-horizontal)
    fun aspect(target:Float?,imageRatio:Float):FramingEdit {
        if(target==null) return copy(box=whole,ratio=null)
        val normalized=target/imageRatio
        val w=min(1f,normalized)
        val h=min(1f,1f/normalized)
        return copy(box=Rect((1-w)/2,(1-h)/2,(1+w)/2,(1+h)/2),ratio=target)
    }
    fun zoom(scale:Float,center:Offset=box.center):FramingEdit {
        val factor=scale.coerceIn(max(box.width,box.height),max(1f,min(box.width,box.height)/.08f))
        val w=box.width/factor
        val h=box.height/factor
        val x=(center.x-w/2).coerceIn(0f,1f-w)
        val y=(center.y-h/2).coerceIn(0f,1f-h)
        return copy(box=Rect(x,y,x+w,y+h))
    }
    // A corner drag holds its opposite corner fixed. Interior drags move the crop.
    fun drag(corner:Int,delta:Offset):FramingEdit {
        if(corner<0) return zoom(1f,box.center+delta)
        val left=corner==0 || corner==3
        val top=corner<2
        val x=if(left) box.right else box.left
        val y=if(top) box.bottom else box.top
        val maxW=if(left) x else 1-x
        val maxH=if(top) y else 1-y
        var w=(box.width+if(left) -delta.x else delta.x).coerceIn(min(.08f,maxW),maxW)
        var h=(box.height+if(top) -delta.y else delta.y).coerceIn(min(.08f,maxH),maxH)
        if(ratio!=null) {
            val limit=min(maxW/box.width,maxH/box.height)
            val dw=w/box.width
            val dh=h/box.height
            val scale=(if(abs(dw-1)>abs(dh-1)) dw else dh)
                .coerceIn(min(limit,.08f/min(box.width,box.height)),limit)
            w=box.width*scale
            h=box.height*scale
        }
        return copy(box=Rect(if(left)x-w else x,if(top)y-h else y,if(left)x else x+w,if(top)y else y+h))
    }
}

internal data class Edits(
    val frame:FramingEdit=FramingEdit(),val tuning:Map<Tune,Int> = emptyMap(),
    val look:Look?=null,val strength:Int=80,val stamps:List<Mark> = emptyList(),
    val watermark:Stamp?=null,val relight:Int=0,val backdrop:Int=0
) {
    fun tune(key:Tune,value:Int)=copy(tuning=if(value==0) tuning-key else tuning+(key to value))
    val changed get()=copy(strength=80,look=look?.takeIf { strength>0 })!=Edits()
}

// A gesture can emit hundreds of positions. Only its starting state enters history.
internal class EditHistory {
    var value by mutableStateOf(Edits())
        private set
    private val past=mutableStateListOf<Edits>()
    private val future=mutableStateListOf<Edits>()
    private var start:Edits?=null
    val canUndo get()=past.isNotEmpty()
    val canRedo get()=future.isNotEmpty()
    fun begin() { if(start==null) start=value }
    fun update(edit:Edits) { begin();value=edit }
    fun finish(cancel:Boolean=false) {
        val original=start ?: return
        start=null
        if(cancel) value=original
        if(original!=value) {
            if(past.size>=60) past.removeAt(0)
            past.add(original)
            future.clear()
        }
    }
    fun apply(edit:Edits) { finish();update(edit);finish() }
    fun undo() { finish();if(canUndo) { future.add(value);value=past.removeAt(past.lastIndex) } }
    fun redo() { finish();if(canRedo) { past.add(value);value=future.removeAt(future.lastIndex) } }
}

// The visible plane samples a convex quadrilateral inside the original photo.
// The same homography drives preview, hit testing, annotations and full-size export.
internal class PhotoPlane(val w:Int,val h:Int,val frame:FramingEdit) {
    val width=if(frame.turns%2==0) w else h
    val height=if(frame.turns%2==0) h else w
    val ratio=width.toFloat()/height
    val transform=Matrix()
    private val inverse=Matrix()
    init {
        val corners=floatArrayOf(0f,0f,width.toFloat(),0f,width.toFloat(),height.toFloat(),0f,height.toFloat())
        val sample=FloatArray(8)
        val radians=Math.toRadians(-frame.angle/10.0)
        val c=cos(radians).toFloat()
        val s=sin(radians).toFloat()
        var shrink=1f
        for(i in 0..6 step 2) {
            val x=corners[i]/width-.5f
            val y=corners[i+1]/height-.5f
            val z=1f+(x*frame.horizontal+y*frame.vertical)*.0036f
            val a=(x*width*c-y*height*s)/z*(if(frame.mirror) -1 else 1)
            val b=(x*width*s+y*height*c)/z
            val (u,v)=when(frame.turns) {
                1 -> b to -a
                2 -> -a to -b
                3 -> -b to a
                else -> a to b
            }
            shrink=max(shrink,2f*max(abs(u)/w,abs(v)/h))
            sample[i]=u
            sample[i+1]=v
        }
        for(i in sample.indices) sample[i]=sample[i]/shrink+(if(i%2==0) w else h)*.5f
        check(transform.setPolyToPoly(sample,0,corners,0,4))
        check(transform.invert(inverse))
    }
    fun source(point:Offset):Offset {
        val p=floatArrayOf(point.x*width,point.y*height)
        inverse.mapPoints(p)
        return Offset(p[0]/w,p[1]/h)
    }
    fun projected(point:Offset):Offset {
        val p=floatArrayOf(point.x*w,point.y*h)
        transform.mapPoints(p)
        return Offset(p[0]/width,p[1]/height)
    }
}
