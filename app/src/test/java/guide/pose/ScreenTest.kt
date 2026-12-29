package guide.pose

import androidx.compose.ui.graphics.asImageBitmap
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.compose.setContent
import androidx.compose.material3.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
import org.robolectric.Shadows.shadowOf
import java.io.File
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=[34], qualifiers="w412dp-h892dp-xxhdpi")
class ScreenTest {
    @Test fun screenshots() {
        val host = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = host.get()
        fun capture(name:String) {
            val root = activity.window.decorView
            shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofMillis(500))
            val bitmap=Bitmap.createBitmap(root.width,root.height,Bitmap.Config.ARGB_8888)
            root.draw(Canvas(bitmap))
            File("build/$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
        }
        capture("Library")
        val sample = javaClass.getResourceAsStream("/garden.png")!!.use {
            android.graphics.BitmapFactory.decodeStream(it).asImageBitmap()
        }
        activity.setContent {
            MaterialTheme(colorScheme=darkColorScheme(primary=peach,background=ink,onBackground=paper)) {
                Surface(Modifier.fillMaxSize(),color=ink,contentColor=paper) {
                    Box(Modifier.safeDrawingPadding()) { CameraScreen(activity,poses[1],sample) {} }
                }
            }
        }
        capture("RailLean")
        host.pause().stop().destroy()
    }
}
