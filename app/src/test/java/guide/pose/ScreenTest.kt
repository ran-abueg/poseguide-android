package guide.pose

import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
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
        val library=LibraryState(activity)
        fun capture(name:String) {
            val root = activity.window.decorView
            val loop=shadowOf(android.os.Looper.getMainLooper())
            loop.idleFor(Duration.ofMillis(600))
            val bitmap=Bitmap.createBitmap(root.width,root.height,Bitmap.Config.ARGB_8888)
            root.draw(Canvas(bitmap))
            File("build/$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
        }
        capture("Library")
        fun filtered(type:CollectionType,style:Style) {
            activity.setContent {
                MaterialTheme {
                    Surface(Modifier.fillMaxSize(),color=paper,contentColor=ink) {
                        Box(Modifier.safeDrawingPadding()) {
                            androidx.compose.runtime.key(type,style) { Library(library,type,style) { _,_-> } }
                        }
                    }
                }
            }
            capture(style.name)
        }
        filtered(CollectionType.Male,Style.Sitting)
        filtered(CollectionType.Female,Style.Leaning)
        val framing=Framing(activity)
        val sample = javaClass.getResourceAsStream("/garden.png")!!.use {
            android.graphics.BitmapFactory.decodeStream(it).asImageBitmap()
        }
        activity.setContent {
            MaterialTheme(colorScheme=darkColorScheme(primary=yellow,background=night,onBackground=paper)) {
                Surface(Modifier.fillMaxSize(),color=night,contentColor=paper) {
                    Box(Modifier.safeDrawingPadding()) {
                        CameraScreen(activity,poses.single { it.name=="Rail Lean" },sample,poses.map { it.name },{},library,framing) {}
                    }
                }
            }
        }
        capture("RailLean")
        framing.select(GridLines.Thirds)
        framing.open=true
        capture("Framing")
        framing.open=false
        framing.select(PhotoRatio.Square)
        framing.select(GridLines.Golden)
        framing.placement=Placement(.37f,.60f,.76f)
        framing.toggleTip()
        capture("Square")
        val restored=Framing(activity)
        check(!restored.showTip && restored.grid==GridLines.Golden && restored.ratio==PhotoRatio.Square)
        framing.placement=Placement()
        framing.select(GridLines.Thirds)
        framing.select(PhotoRatio.Tall)
        capture("Tall")
        framing.select(PhotoRatio.Full)
        capture("Full")
        framing.toggleTip()
        framing.select(PhotoRatio.Wide)
        capture("Wide")
        for(p in poses.sortedBy { it.sheet }) {
            val frame=Artwork.decode(activity.resources,p).asAndroidBitmap()
            val opaque=(0 until frame.width step 10).sumOf { x ->
                (0 until frame.height step 10).count { y -> frame.getPixel(x,y) ushr 24 > 180 }
            }
            check(opaque > frame.width*frame.height/1600) { "Missing artwork for ${p.name}" }
        }
        host.pause().stop().destroy()
    }
}
