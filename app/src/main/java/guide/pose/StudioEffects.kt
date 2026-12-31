package guide.pose

import android.content.Context
import android.graphics.*
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Build
import android.provider.MediaStore.Images.Media
import coil.imageLoader
import coil.request.*
import coil.size.Precision
import coil.size.Scale
import kotlin.random.Random

internal enum class Look(val title:String,val matrix:FloatArray) {
    Golden("Golden Hour",floatArrayOf(
        1.08f,.04f,0f,0f,4f, .02f,1f,0f,0f,1f, 0f,.04f,.83f,0f,1f, 0f,0f,0f,1f,0f)),
    Film("Film",floatArrayOf(
        .89f,.08f,.03f,0f,8f, .06f,.83f,.07f,0f,11f, .05f,.10f,.76f,0f,17f, 0f,0f,0f,1f,0f)),
    Soft("Soft Flash",floatArrayOf(
        .96f,.04f,.02f,0f,9f, .02f,.96f,.02f,0f,9f, .03f,.04f,.97f,0f,11f, 0f,0f,0f,1f,0f)),
    Cinema("Cinema",floatArrayOf(
        1.15f,-.04f,-.05f,0f,-10f, -.04f,1.05f,.02f,0f,0f, -.08f,.08f,.97f,0f,9f, 0f,0f,0f,1f,0f)),
    Mono("Noir",floatArrayOf(
        .30f,.82f,.12f,0f,-28f, .30f,.82f,.12f,0f,-28f, .30f,.82f,.12f,0f,-28f, 0f,0f,0f,1f,0f))
}

private val grain by lazy {
    val random=Random(38)
    val paper=IntArray(128*128) {
        val c=random.nextInt(256)
        Color.rgb(c,c,c)
    }
    Bitmap.createBitmap(paper,128,128,Bitmap.Config.ARGB_8888)
}

// The preview, thumbnails and export use identical transforms in image coordinates.
internal fun drawLook(canvas:Canvas,source:Bitmap,look:Look,strength:Float) {
    val t=strength.coerceIn(0f,1f)
    if(t==0f) {
        canvas.drawBitmap(source,0f,0f,Paint(Paint.FILTER_BITMAP_FLAG))
        return
    }
    val width=source.width.toFloat()
    val height=source.height.toFloat()
    val matrix=FloatArray(20) { i ->
        val identity=if(i%6==0) 1f else 0f
        identity+(look.matrix[i]-identity)*t
    }
    val paint=Paint(Paint.FILTER_BITMAP_FLAG)
    paint.colorFilter=ColorMatrixColorFilter(matrix)
    canvas.drawBitmap(source,0f,0f,paint)
    paint.colorFilter=null
    val longest=maxOf(width,height)
    when(look) {
        Look.Cinema,Look.Mono -> return
        Look.Golden -> paint.shader=RadialGradient(width*.15f,height*.20f,longest*.9f,
            0x5affbb56,0x00ffb052,Shader.TileMode.CLAMP)
        Look.Film -> paint.shader=BitmapShader(grain,Shader.TileMode.REPEAT,Shader.TileMode.REPEAT).apply {
            val unit=longest/1180f
            setLocalMatrix(Matrix().apply { setScale(unit,unit) })
        }
        Look.Soft -> paint.shader=RadialGradient(width*.5f,height*.42f,longest*.61f,
            intArrayOf(0x40fffaf6,0x20fffafa,0x161f1c31),floatArrayOf(0f,.6f,1f),Shader.TileMode.CLAMP)
    }
    paint.alpha=((if(look==Look.Film) 23 else 255)*t).toInt()
    canvas.drawRect(0f,0f,width,height,paint)
}

internal suspend fun loadPhoto(context:Context,uri:Uri,limit:Int):Bitmap {
    // Coil applies EXIF rotation and reflection before the image reaches Studio.
    val bounds=BitmapFactory.Options().apply { inJustDecodeBounds=true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it,null,bounds) }
    val size=minOf(limit,maxOf(bounds.outWidth,bounds.outHeight))
    require(size>0)
    val request=ImageRequest.Builder(context).data(uri).size(size,size)
        .scale(Scale.FIT).precision(Precision.EXACT).allowHardware(false)
        .memoryCachePolicy(CachePolicy.DISABLED).build()
    val result=context.imageLoader.execute(request)
    return (result.drawable as? BitmapDrawable)?.bitmap ?: error("Cannot decode photo")
}

internal suspend fun renderCopy(context:Context,uri:Uri,edits:Edits,mask:Bitmap?):GalleryPhoto {
    // Leave room for the camera, decoder and a second bitmap on smaller heaps.
    val heap=Runtime.getRuntime().maxMemory()
    val limit=when {
        heap>=384L*1024*1024 -> 4096
        heap>=224L*1024*1024 -> 3072
        else -> 2048
    }
    val source=loadPhoto(context,uri,limit)
    val output=finishPhoto(source,edits,mask)
    try {
        val resolver=context.contentResolver
        val timestamp=System.currentTimeMillis()
        val values=photoValues(timestamp)
        if(Build.VERSION.SDK_INT>=29) values.put(Media.IS_PENDING,1)
        val copy=checkNotNull(resolver.insert(Media.EXTERNAL_CONTENT_URI,values))
        try {
            checkNotNull(resolver.openOutputStream(copy)).use { stream ->
                check(output.compress(Bitmap.CompressFormat.JPEG,96,stream))
            }
            if(Build.VERSION.SDK_INT>=29) {
                values.clear()
                values.put(Media.IS_PENDING,0)
                check(resolver.update(copy,values,null,null)>0)
            }
            return GalleryPhoto(copy,timestamp)
        } catch(e:Exception) {
            runCatching { resolver.delete(copy,null,null) }
            throw e
        }
    } finally {
        output.recycle()
    }
}
