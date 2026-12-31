package guide.pose

import android.graphics.*
import androidx.compose.ui.geometry.Offset
import kotlin.math.*

private fun path(points:List<Offset>,w:Int,h:Int)=Path().apply {
    moveTo(points.first().x*w,points.first().y*h)
    for(i in 1..points.lastIndex) lineTo(points[i].x*w,points[i].y*h)
    if(points.size==1) rLineTo(.01f,.01f)
}

// Diffuse the colors surrounding the painted hole from coarse to fine scales.
// Working at a bounded size keeps temporary repair layers independent of camera resolution.
internal fun heal(photo:Bitmap,repairs:List<Mark>) {
    val scale=min(1f,960f/max(photo.width,photo.height))
    val w=max(1,(photo.width*scale).roundToInt())
    val h=max(1,(photo.height*scale).roundToInt())
    val mask=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
    val brush=Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap=Paint.Cap.ROUND
        strokeJoin=Paint.Join.ROUND
        style=Paint.Style.STROKE
    }
    val cutout=Canvas(mask)
    for(mark in repairs) {
        brush.strokeWidth=max(3f,min(w,h)*mark.size/560f)
        cutout.drawPath(path(mark.points,w,h),brush)
    }
    val filtered=Paint(Paint.FILTER_BITMAP_FLAG)
    val image=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
    val rect=Rect(0,0,w,h)
    Canvas(image).apply {
        drawBitmap(photo,null,rect,filtered)
        drawBitmap(mask,0f,0f,Paint().apply { xfermode=PorterDuffXfermode(PorterDuff.Mode.DST_OUT) })
    }
    val levels=mutableListOf(image)
    while(levels.last().let { it.width>1 || it.height>1 }) {
        val src=levels.last()
        levels.add(Bitmap.createScaledBitmap(src,max(1,src.width/2),max(1,src.height/2),true))
    }
    val behind=Paint(filtered).apply { xfermode=PorterDuffXfermode(PorterDuff.Mode.DST_OVER) }
    for(i in levels.lastIndex-1 downTo 0) {
        val layer=levels[i]
        val under=levels[i+1]
        val canvas=Canvas(layer)
        repeat(3) { canvas.drawBitmap(under,null,Rect(0,0,layer.width,layer.height),behind) }
        under.recycle()
    }
    Canvas(image).drawBitmap(mask,0f,0f,Paint().apply { xfermode=PorterDuffXfermode(PorterDuff.Mode.DST_IN) })
    Canvas(photo).drawBitmap(image,null,Rect(0,0,photo.width,photo.height),filtered)
    image.recycle()
    mask.recycle()
}

internal fun smallBlur(photo:Bitmap):Bitmap {
    val factor=min(1f,56f/min(photo.width,photo.height))
    return Bitmap.createScaledBitmap(photo,max(1,(photo.width*factor).roundToInt()),max(1,(photo.height*factor).roundToInt()),true)
}

private fun Canvas.label(text:String,x:Float,y:Float,w:Float,h:Float,size:Int,color:Int) {
    val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color=color
        textAlign=Paint.Align.CENTER
        typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL)
        textSize=min(w,h)*(.025f+size*.00064f)
        textSize*=min(1f,w*.92f/max(1f,measureText(text)))
        setShadowLayer(textSize*.12f,0f,textSize*.05f,0xb5000000.toInt())
    }
    val side=min(w*.5f,paint.measureText(text)/2+w*.025f)
    val vertical=min(h*.5f,paint.textSize*.72f)
    drawText(text,x.coerceIn(side,w-side),y.coerceIn(vertical,h-vertical)-(paint.ascent()+paint.descent())/2,paint)
}

// All annotation coordinates are in original image space. Later crops preserve their location.
internal fun paintPhoto(canvas:Canvas,photo:Bitmap,plane:PhotoPlane,edits:Edits,
                        blurred:Bitmap?,showFull:Boolean=false,live:Mark?=null) {
    val w=photo.width
    val h=photo.height
    val box=plane.frame.box
    val outW=box.width*plane.width
    val outH=box.height*plane.height
    canvas.save()
    if(!showFull) {
        canvas.clipRect(0f,0f,outW,outH)
        canvas.translate(-box.left*plane.width,-box.top*plane.height)
    }
    canvas.save()
    canvas.concat(plane.transform)
    val base=Paint(Paint.FILTER_BITMAP_FLAG).apply {
        shader=BitmapShader(photo,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP)
    }
    canvas.drawRect(-2f,-2f,w+2f,h+2f,base)
    val marks=if(live==null) edits.stamps else edits.stamps+live
    for(mark in marks) {
        if(mark.tool==BrushTool.Erase && mark!==live) continue
        val a=mark.points.first()
        val b=mark.points.last()
        val paint=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            color=mark.color
            strokeWidth=min(w,h)*mark.size/2000f
            strokeCap=Paint.Cap.ROUND
            strokeJoin=Paint.Join.ROUND
            style=Paint.Style.STROKE
        }
        when(mark.tool) {
            BrushTool.Box,BrushTool.Circle -> {
                val bounds=RectF(min(a.x,b.x)*w,min(a.y,b.y)*h,max(a.x,b.x)*w,max(a.y,b.y)*h)
                if(mark.tool==BrushTool.Box) canvas.drawRect(bounds,paint) else canvas.drawOval(bounds,paint)
            }
            BrushTool.Text -> canvas.label(mark.text,a.x*w,a.y*h,w.toFloat(),h.toFloat(),mark.size,mark.color)
            else -> {
                if(mark.tool==BrushTool.Blur && blurred!=null) {
                    paint.strokeWidth=min(w,h)*mark.size/500f
                    paint.color=Color.WHITE
                    paint.shader=BitmapShader(blurred,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP).apply {
                        setLocalMatrix(Matrix().apply { setScale(w.toFloat()/blurred.width,h.toFloat()/blurred.height) })
                    }
                } else if(mark.tool==BrushTool.Erase) {
                    paint.strokeWidth=min(w,h)*mark.size/560f
                    paint.color=0xBBFFBA25.toInt()
                }
                canvas.drawPath(path(mark.points,w,h),paint)
            }
        }
    }
    canvas.restore()
    edits.watermark?.let {
        canvas.translate(box.left*plane.width,box.top*plane.height)
        canvas.label(it.label,it.position.x*outW,it.position.y*outH,outW,outH,it.size,it.color)
    }
    canvas.restore()
}

internal fun finishPhoto(source:Bitmap,edits:Edits,mask:Bitmap?):Bitmap {
    val photo=tonePhoto(source,edits.tone(),mask)
    val plane=PhotoPlane(photo.width,photo.height,edits.frame)
    val w=max(1,(plane.width*edits.frame.box.width).roundToInt())
    val h=max(1,(plane.height*edits.frame.box.height).roundToInt())
    val output=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
    val canvas=Canvas(output)
    canvas.scale(w/(plane.width*edits.frame.box.width),h/(plane.height*edits.frame.box.height))
    paintPhoto(canvas,photo,plane,edits,if(edits.stamps.any { it.tool==BrushTool.Blur }) smallBlur(photo) else null)
    if(photo!==source) photo.recycle()
    return output
}
