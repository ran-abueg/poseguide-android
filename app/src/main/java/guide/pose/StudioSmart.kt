package guide.pose

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.framework.image.ByteBufferExtractor
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import java.nio.ByteOrder
import java.time.*
import java.time.format.DateTimeFormatter
import kotlin.math.*

internal data class PhotoLabels(val date:String?,val camera:String?)
internal fun readLabels(context:Context,uri:Uri):PhotoLabels {
    val exif=runCatching { context.contentResolver.openInputStream(uri)?.use { ExifInterface(it) } }.getOrNull()
    val timestamp=exif?.dateTimeOriginal?.takeIf { it>0 } ?: exif?.dateTime?.takeIf { it>0 }
    val date=timestamp?.let { Instant.ofEpochMilli(it).atZone(ZoneId.of("UTC")).toLocalDate() }
        ?: runCatching { context.contentResolver.query(uri,arrayOf("_display_name"),null,null,null)?.use {
            if(!it.moveToFirst()) null else it.getString(0)?.substringAfter("PoseGuide_")?.substringBefore(".")
                ?.toLongOrNull()?.let { ms -> Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate() }
        } }.getOrNull()
    val info=listOfNotNull(exif?.getAttribute(ExifInterface.TAG_MODEL),
        exif?.getAttributeDouble(ExifInterface.TAG_FOCAL_LENGTH,0.0)?.takeIf { it>0 }?.let { "%.1f mm".format(it) },
        exif?.getAttributeDouble(ExifInterface.TAG_F_NUMBER,0.0)?.takeIf { it>0 }?.let { "ƒ/%.1f".format(it) },
        exif?.getAttribute(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY)?.let { "ISO $it" })
    return PhotoLabels(date?.format(DateTimeFormatter.ofPattern("MMM d, yyyy")),
        info.joinToString("  ·  ").takeIf { it.isNotBlank() })
}

// One detection per photo, combined across up to four subjects. Never send pixels off device.
internal fun detectPeople(context:Context,photo:Bitmap):Bitmap? {
    val scale=min(1f,768f/max(photo.width,photo.height))
    // MPImage.close recycles its bitmap. Always give it a private ARGB buffer,
    // including when the original is already smaller than the inference limit.
    val input=Bitmap.createBitmap(max(1,(photo.width*scale).roundToInt()),max(1,(photo.height*scale).roundToInt()),
        Bitmap.Config.ARGB_8888)
    Canvas(input).drawBitmap(photo,null,android.graphics.Rect(0,0,input.width,input.height),Paint(Paint.FILTER_BITMAP_FLAG))
    val options=PoseLandmarker.PoseLandmarkerOptions.builder().setNumPoses(4).setOutputSegmentationMasks(true)
        .setBaseOptions(BaseOptions.builder().setModelAssetPath("pose.task").build()).build()
    val detector=PoseLandmarker.createFromOptions(context.applicationContext,options)
    try {
        val image=BitmapImageBuilder(input).build()
        try {
            val masks=detector.detect(image).segmentationMasks().orElse(emptyList())
            if(masks.isEmpty()) return null
            try {
                val width=masks.first().width
                val height=masks.first().height
                val values=IntArray(width*height)
                for(mask in masks) {
                    val buf=ByteBufferExtractor.extract(mask).order(ByteOrder.nativeOrder()).asFloatBuffer()
                    for(i in values.indices) {
                        val confidence=((buf.get(i)-.1f)/.8f).coerceIn(0f,1f)
                        values[i]=max(values[i],(confidence*255).roundToInt())
                    }
                }
                for(i in values.indices) values[i]=0xff000000.toInt() or values[i]
                return Bitmap.createBitmap(values,width,height,Bitmap.Config.ARGB_8888)
            } finally { masks.forEach { it.close() } }
        } finally { image.close() }
    } finally { detector.close() }
}

// Estimate a small horizon correction from strong near-horizontal and vertical edges.
internal fun straighten(photo:Bitmap):Int {
    val scale=min(1f,480f/max(photo.width,photo.height))
    val w=max(1,(photo.width*scale).roundToInt())
    val h=max(1,(photo.height*scale).roundToInt())
    val pixels=IntArray(w*h)
    Bitmap.createScaledBitmap(photo,w,h,true).getPixels(pixels,0,w,0,0,w,h)
    for(i in pixels.indices) {
        val p=pixels[i]
        pixels[i]=((p shr 16 and 255)+2*(p shr 8 and 255)+(p and 255))/4
    }
    val bins=DoubleArray(61)
    for(y in 2 until h-2) for(x in 2 until w-2) {
        val i=y*w+x
        val dx=pixels[i+2]-pixels[i-2]
        val dy=pixels[i+2*w]-pixels[i-2*w]
        val weight=dx*dx+dy*dy
        if(weight<1200) continue
        val degrees=(Math.toDegrees(atan2(dy.toDouble(),dx.toDouble()))+225)%90-45
        val bin=(degrees*2).roundToInt()+30
        if(bin in bins.indices) bins[bin]+=weight.toDouble()
    }
    val peak=(1..59).maxBy { bins[it-1]+2*bins[it]+bins[it+1] }
    return if(bins[peak]<=bins.sum()/25) 0 else (30-peak)*5
}

internal data class Tone(val tuning:Map<Tune,Int>,val look:Look?,val strength:Int,
                         val relight:Int,val backdrop:Int,val repairs:List<Mark>)
internal fun Edits.tone()=Tone(tuning,look,strength,relight,backdrop,stamps.filter { it.tool==BrushTool.Erase })

internal fun tonePhoto(photo:Bitmap,tone:Tone,mask:Bitmap?):Bitmap {
    val w=photo.width
    val h=photo.height
    if(tone.tuning.isEmpty() && tone.look==null && tone.relight==0 && tone.backdrop==0 && tone.repairs.isEmpty()) return photo
    val out=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
    if(tone.look!=null) drawLook(Canvas(out),photo,tone.look,tone.strength/100f)
    else Canvas(out).drawBitmap(photo,0f,0f,Paint())
    if(tone.tuning.isNotEmpty() || tone.relight!=0 || tone.backdrop!=0) {
        fun knob(t:Tune)=(tone.tuning[t] ?: 0)/100f
        val gain=2f.pow(knob(Tune.Exposure)*1.65f)
        val offset=knob(Tune.Brightness)*78
        val contrast=1f+knob(Tune.Contrast)*.88f
        val sat=1f+knob(Tune.Saturation)
        val temp=knob(Tune.Temperature)*38
        val sharp=knob(Tune.Sharpness)*.64f
        val hi=knob(Tune.Highlights)*90
        val lo=knob(Tune.Shadows)*90
        val bg=tone.backdrop/100f
        val fg=tone.relight/100f
        val line=IntArray(w)
        val upper=IntArray(w)
        val lower=IntArray(w)
        val result=IntArray(w)
        val row=IntArray(mask?.width ?: 0)
        fun gray(c:Int)=((c shr 16 and 255)*54+(c shr 8 and 255)*183+(c and 255)*19)/256f
        fun channel(v:Float)=v.roundToInt().coerceIn(0,255)
        for(y in 0 until h) {
            out.getPixels(line,0,w,0,y,w,1)
            if(sharp!=0f) out.getPixels(lower,0,w,0,min(h-1,y+1),w,1)
            if(mask!=null) mask.getPixels(row,0,row.size,0,y*mask.height/h,row.size,1)
            for(x in 0 until w) {
                val p=line[x]
                val light=gray(p)
                val t=light/255f
                val person=if(mask==null) 0f else (row[x*row.size/w] and 255)/255f
                val ambient=bg*(1f-person)
                val detail=if(sharp==0f || y==0 || x==0 || x==w-1 || y==h-1) 0f else
                    (4*light-gray(line[x-1])-gray(line[x+1])-gray(upper[x])-gray(lower[x]))*sharp
                val mid=(light*gain-128)*(contrast+.23f*ambient)+128+offset+hi*t*t+lo*(1-t)*(1-t)+
                    fg*person*99*(1-.85f*t)+ambient*8+detail
                val chroma=sat*(1f+.58f*ambient)*gain
                val r=channel(mid+((p shr 16 and 255)-light)*chroma+temp)
                val g=channel(mid+((p shr 8 and 255)-light)*chroma)
                val b=channel(mid+((p and 255)-light)*chroma-temp)
                result[x]=0xff000000.toInt() or (r shl 16) or (g shl 8) or b
            }
            if(sharp!=0f) line.copyInto(upper)
            out.setPixels(result,0,w,0,y,w,1)
        }
    }
    if(tone.repairs.isNotEmpty()) heal(out,tone.repairs)
    return out
}
