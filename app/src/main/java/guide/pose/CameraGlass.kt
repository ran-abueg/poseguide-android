package guide.pose

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

// Reuse the already cropped, upright analysis image. Keep only a small, soft
// color field for the settings panel inside the viewfinder.
internal fun cameraColors(source:Bitmap,mirror:Boolean):ImageBitmap {
    val scale=56f/maxOf(source.width,source.height)
    val w=(source.width*scale).roundToInt().coerceAtLeast(1)
    val h=(source.height*scale).roundToInt().coerceAtLeast(1)
    val small=Bitmap.createScaledBitmap(source,w*3,h*3,true)
    return Bitmap.createBitmap(small,0,0,w*3,h*3,Matrix().apply {
        setScale(if(mirror) -1f/3 else 1f/3,1f/3)
    },true).asImageBitmap()
}

internal class CameraGlass(sample:ImageBitmap?) {
    var colors by mutableStateOf(sample?.let { cameraColors(it.asAndroidBitmap(),false) })
    var origin by mutableStateOf(Offset.Zero)
    var viewport by mutableStateOf(IntSize.Zero)

    fun Modifier.trackViewport()=onGloballyPositioned {
        origin=it.positionInRoot()
        viewport=it.size
    }

    // Match the viewfinder in root coordinates. The outer margins stay black.
    fun Modifier.frost(alpha:Float):Modifier=composed {
        var position by remember { mutableStateOf(Offset.Zero) }
        onGloballyPositioned { position=it.positionInRoot() }.drawWithContent {
            val image=colors
            if(image!=null && viewport!=IntSize.Zero) {
                val shader=android.graphics.BitmapShader(image.asAndroidBitmap(),
                    android.graphics.Shader.TileMode.CLAMP,android.graphics.Shader.TileMode.CLAMP)
                shader.setLocalMatrix(Matrix().apply {
                    setScale(viewport.width.toFloat()/image.width,viewport.height.toFloat()/image.height)
                    postTranslate(origin.x-position.x,origin.y-position.y)
                })
                val offset=origin-position
                drawRect(ShaderBrush(shader),topLeft=offset,
                    size=androidx.compose.ui.geometry.Size(viewport.width.toFloat(),viewport.height.toFloat()),alpha=alpha)
            }
            drawContent()
        }
    }
}
