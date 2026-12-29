package guide.pose

import android.content.res.Resources
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*

// Only keep recently displayed sprites. The APK contains one small file per pose.
internal object Artwork {
    private val cache=object : LruCache<String,ImageBitmap>(12*1024*1024) {
        override fun sizeOf(key:String,value:ImageBitmap)=value.width*value.height*4
    }

    fun decode(resources:Resources,p:Pose):ImageBitmap {
        cache.get(p.name)?.let { return it }
        val path="guides/${p.sheet.file}_${p.left}_${p.top}.png"
        return resources.assets.open(path).use {
            checkNotNull(BitmapFactory.decodeStream(it)).asImageBitmap().also { image -> cache.put(p.name,image) }
        }
    }
}

// Keep highlights opaque while excluding faint translucent matte pixels.
private val matte=ColorFilter.colorMatrix(ColorMatrix().apply {
    this[3,3]=2.7f
    this[3,4]=-385f
})

@Composable
fun Guide(pose:Pose,modifier:Modifier,frame:GuideFrame?=null,mirror:Boolean=false) {
    val res=LocalContext.current.resources
    val image=remember(pose.name) { Artwork.decode(res,pose) }
    Canvas(modifier) {
        val factor=if(frame!=null) size.height*frame.factor else minOf(size.width/pose.width,size.height/pose.height)
        val width=(pose.width*factor).toInt()
        val height=(pose.height*factor).toInt()
        val pivot=androidx.compose.ui.geometry.Offset(size.width*(frame?.placement?.x ?: .5f),size.height*(frame?.placement?.y ?: .5f))
        scale(if(mirror) -1f else 1f,1f,pivot) {
            drawImage(image,dstOffset=IntOffset((pivot.x-width/2f).toInt(),(pivot.y-height/2f).toInt()),
                dstSize=IntSize(width,height),colorFilter=matte,filterQuality=FilterQuality.Medium)
        }
    }
}
