package guide.pose

import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import android.net.Uri
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import androidx.compose.runtime.mutableStateOf
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.compose.setContent
import androidx.compose.material3.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
import org.robolectric.Shadows.shadowOf
import java.io.File
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=[34], qualifiers="w412dp-h892dp-xxhdpi")
class ScreenTest {
    private val captures=mutableSetOf<Long>()

    private fun MainActivity.capture(name:String) {
        val root = window.decorView
        val loop=shadowOf(android.os.Looper.getMainLooper())
        loop.idleFor(Duration.ofMillis(600))
        val bitmap=Bitmap.createBitmap(root.width,root.height,Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bitmap))
        val file=File("build/$name.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
        val checksum=java.util.zip.CRC32().apply { update(file.readBytes()) }.value
        check(captures.add(checksum)) { "Stale screenshot for $name" }
    }

    // Keep Compose on a single simulated main looper across all captures.
    @Test fun screenshots() {
        reviewLocalCapture()
        render(false)
        RuntimeEnvironment.setQualifiers("w892dp-h412dp-land-xxhdpi")
        landscape()
        RuntimeEnvironment.setQualifiers("w600dp-h800dp-xhdpi")
        transparentGuides()
        RuntimeEnvironment.setQualifiers("sw800dp-w800dp-h1280dp-xhdpi")
        render(true)
    }

    private fun render(tablet:Boolean) {
        val host = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = host.get()
        val library=LibraryState(activity)
        activity.capture(if(tablet) "Tablet" else "Library")
        if(tablet) check(activity.resources.configuration.screenWidthDp==800)
        fun filtered(type:CollectionType?,style:Style?) {
            activity.setContent {
                PoseTheme(false) {
                    Surface(Modifier.fillMaxSize(),color=paper,contentColor=ink) {
                        Box(Modifier.safeDrawingPadding()) {
                            androidx.compose.runtime.key(type,style) { Library(library,type,style,initialProps=style==null && type==null) { _,_-> } }
                        }
                    }
                }
            }
            activity.capture(style?.name ?: type?.name ?: "Props")
        }
        if(!tablet) {
            val icon=Bitmap.createBitmap(384,384,Bitmap.Config.ARGB_8888)
            activity.getDrawable(R.mipmap.ic_launcher)!!.apply {
                setBounds(0,0,384,384)
                draw(Canvas(icon))
            }
            File("build/Launcher.png").outputStream().use { icon.compress(Bitmap.CompressFormat.PNG,100,it) }
            activity.setContent { PoseTheme(true) { Library(library) { _,_ -> } } }
            activity.capture("LibraryDark")
            filtered(CollectionType.Duo,null)
            filtered(CollectionType.Group,null)
            filtered(null,null)
            filtered(null,Style.Portrait)
            filtered(CollectionType.Male,Style.Sitting)
            filtered(CollectionType.Female,Style.Leaning)
        }
        val framing=Framing(activity)
        framing.select(PhotoRatio.Portrait)
        framing.select(GridLines.Off)
        val sample = javaClass.getResourceAsStream("/garden.png")!!.use {
            android.graphics.BitmapFactory.decodeStream(it).asImageBitmap()
        }
        val turn=androidx.compose.runtime.mutableIntStateOf(0)
        val current=androidx.compose.runtime.mutableStateOf(if(tablet) "Side Push" else "Street Tote")
        activity.setContent {
            PoseTheme(true) {
                Surface(Modifier.fillMaxSize(),color=night,contentColor=paper) {
                    Box(Modifier.safeDrawingPadding()) {
                        CameraScreen(activity,poses.single { it.name==current.value },sample,poses.map { it.name },{},library,framing,turn.intValue) {}
                    }
                }
            }
        }
        if(tablet) {
            activity.capture("TabletCamera")
            host.pause().stop().destroy()
            return
        }
        activity.capture("StreetTote")
        check(framing.placement==poses.single { it.name=="Street Tote" }.composition)
        framing.placement=Placement(.35f,.5f,1.2f)
        framing.resetGuide()
        check(framing.placement.y==.64f)
        current.value="Archway Walk"
        activity.capture("Archway")
        check(framing.placement.zoom==.56f)
        current.value="First Rain"
        activity.capture("FirstRain")
        check(framing.placement==Placement())
        current.value="Soft Smile"
        activity.capture("SoftSmile")
        current.value="Rail Lean"
        activity.capture("RailLean")
        framing.select(GridLines.Thirds)
        framing.open=true
        activity.capture("Framing")
        framing.open=false
        framing.select(PhotoRatio.Square)
        framing.select(GridLines.Golden)
        framing.placement=Placement(.37f,.60f,.76f)
        framing.toggleTip()
        activity.capture("Square")
        val square=android.graphics.BitmapFactory.decodeFile("build/Square.png")
        for(y in listOf(.21f,.77f)) {
            check(square.getPixel(square.width/2,(square.height*y).toInt())==android.graphics.Color.BLACK) {
                "The area outside a square frame must be black"
            }
        }
        val restored=Framing(activity)
        check(!restored.showTip && restored.grid==GridLines.Golden && restored.ratio==PhotoRatio.Square)
        framing.placement=Placement()
        framing.select(GridLines.Thirds)
        framing.select(PhotoRatio.Tall)
        activity.capture("Tall")
        framing.select(PhotoRatio.Full)
        activity.capture("Full")
        val root=activity.window.decorView
        val loop=shadowOf(Looper.getMainLooper())
        val start=SystemClock.uptimeMillis()
        fun zoomTouch(action:Int,x:Float) {
            val event=MotionEvent.obtain(start,SystemClock.uptimeMillis(),action,
                root.width*x,root.height*.85f,0)
            event.source=android.view.InputDevice.SOURCE_TOUCHSCREEN
            root.dispatchTouchEvent(event)
            event.recycle()
            loop.idleFor(Duration.ofMillis(80))
        }
        zoomTouch(MotionEvent.ACTION_DOWN,.39f)
        repeat(8) { Thread.sleep(90);loop.idleFor(Duration.ofMillis(90)) }
        zoomTouch(MotionEvent.ACTION_MOVE,.51f)
        activity.capture("ZoomDial")
        zoomTouch(MotionEvent.ACTION_UP,.51f)
        zoomTouch(MotionEvent.ACTION_DOWN,.39f)
        zoomTouch(MotionEvent.ACTION_UP,.39f)
        turn.intValue=90
        activity.capture("LockedLeft")
        turn.intValue=270
        activity.capture("LockedRight")
        turn.intValue=0
        framing.toggleTip()
        framing.select(PhotoRatio.Full)
        framing.select(GridLines.Thirds)
        current.value="Center Stage"
        activity.capture("TrioCamera")
        framing.select(GridLines.Off)
        current.value="Side by Side"
        activity.capture("DuoCamera")
        current.value="Cover Story"
        activity.capture("GroupCamera")
        current.value="Heart to Heart"
        framing.burst=true
        framing.toggleOrientation()
        framing.open=true
        activity.capture("CaptureSettings")
        framing.open=false
        framing.toggleTip()
        activity.capture("Heart")
        fun tapAt(x:Float,y:Float) {
            val startTime=SystemClock.uptimeMillis()
            for(action in listOf(MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP)) {
                val event=MotionEvent.obtain(startTime,SystemClock.uptimeMillis(),action,
                    root.width*x,root.height*y,0)
                event.source=android.view.InputDevice.SOURCE_TOUCHSCREEN
                root.dispatchTouchEvent(event)
                event.recycle()
                loop.idleFor(Duration.ofMillis(80))
            }
        }
        tapAt(.262f,.04f)
        activity.capture("Lighting")
        tapAt(.39f,.205f)
        activity.capture("ScreenLight")
        framing.toggleOrientation()
        framing.burst=false
        activity.setContent { PoseTheme(false) { PhotoGallery(emptyList(),false) {} } }
        activity.capture("EmptyGallery")
        framing.toggleLevel()
        check(!Framing(activity).level)
        framing.toggleLevel()
        host.pause().stop().destroy()
    }

    private fun landscape() {
        val host=Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity=host.get()
        val library=LibraryState(activity)
        val framing=Framing(activity)
        val pose=poses.single { it.name=="Cover Story" }
        val sample=javaClass.getResourceAsStream("/garden.png")!!.use {
            android.graphics.BitmapFactory.decodeStream(it).asImageBitmap()
        }
        framing.select(PhotoRatio.Tall)
        if(framing.showTip) framing.toggleTip()
        activity.setContent {
            PoseTheme(true) {
                Box(Modifier.safeDrawingPadding()) {
                    CameraScreen(activity,pose,sample,poses.map { it.name },{},library,framing) {}
                }
            }
        }
        activity.capture("Landscape")
        check(activity.window.decorView.width>activity.window.decorView.height)
        framing.open=true
        activity.capture("LandscapeSettings")
        framing.open=false
        framing.toggleTip()
        framing.select(PhotoRatio.Full)
        activity.capture("LandscapeFull")
        val photo=Uri.fromFile(File(activity.cacheDir,"sample.png"))
        activity.setContent { PoseTheme(false) { Studio(photo,{},{}) } }
        repeat(55) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(32));Thread.sleep(24) }
        activity.capture("StudioLandscape")
        host.pause().stop().destroy()
    }

    private fun transparentGuides() {
        val host=Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity=host.get()
        for(p in poses.sortedBy { it.sheet }) {
            val frame=Artwork.decode(activity.resources,p).asAndroidBitmap()
            check(frame.width==p.width && frame.height==p.height)
            fun clear(x:Int,y:Int)=frame.getPixel(x,y) ushr 24 == 0
            check((0 until frame.width).all { clear(it,0) && clear(it,frame.height-1) } &&
                (0 until frame.height).all { clear(0,it) && clear(frame.width-1,it) }) {
                "Visible crop edge on ${p.name}"
            }
            if(p.props.isNotEmpty() || p.sheet==Sheet.Fdaily || p.style==Style.Portrait) {
                for(point in p.joints) {
                    val x=Math.round((point.x-37.5f)/p.scale+p.width/2f)
                    val y=Math.round((point.y-54f)/p.scale+p.height/2f)
                    check(frame.getPixel(x,y) ushr 24 > 128) { "Landmark off silhouette on ${p.name}" }
                }
            }
            val opaque=(0 until frame.width step 10).sumOf { x ->
                (0 until frame.height step 10).count { y -> frame.getPixel(x,y) ushr 24 > 180 }
            }
            check(opaque > frame.width*frame.height/1600) { "Missing artwork for ${p.name}" }
        }
        fun sheet(name:String, guides:List<Pose>,columns:Int,colors:List<Color>) {
            activity.setContent {
                Column(Modifier.fillMaxSize()) {
                    colors.forEach { color ->
                        guides.chunked(columns).forEach { row ->
                            Row(Modifier.fillMaxWidth().weight(1f).background(color)) {
                                row.forEach { pose ->
                                    Guide(pose,Modifier.weight(1f).fillMaxHeight().padding(4.dp))
                                }
                            }
                        }
                    }
                }
            }
            activity.capture(name)
        }
        sheet("Dark",poses,8,listOf(Color.Black))
        sheet("Light",poses,8,listOf(Color.White))
        sheet("Pairs",poses.filter { it.sheet==Sheet.Pairs || it.sheet==Sheet.Heart },3,listOf(Color(0xff252535),Color.White))
        sheet("Daily",poses.filter { it.sheet==Sheet.Fdaily },4,listOf(Color(0xfff7ede4)))
        sheet("Portraits",poses.filter { it.style==Style.Portrait },3,listOf(Color(0xff20232b),Color.White))
        val props=poses.filter { it.props.isNotEmpty() }
        sheet("Accessories",props,4,listOf(Color(0xffeeeaf7)))
        sheet("PropEdges",props,4,listOf(Color.Black,Color.White))
        val affected=poses.filter { it.sheet==Sheet.Mlean }.sortedWith(compareBy({ it.top / 540 },{ it.left }))
        check(affected.size==8)
        sheet("CleanGuides",affected,4,listOf(Color.Black,Color.White))
        host.pause().stop().destroy()
    }

    private fun reviewLocalCapture() {
        val host=Robolectric.buildActivity(MainActivity::class.java).setup()
        try {
            val activity=host.get()
            val root=activity.window.decorView
            val source=File(activity.cacheDir,"sample.png")
            javaClass.getResourceAsStream("/garden.png")!!.use { input ->
                source.outputStream().use { input.copyTo(it) }
            }
            val photo=Uri.fromFile(source)
            val reviewing=mutableStateOf(false)
            activity.setContent {
                if(reviewing.value) PhotoViewer(listOf(photo),0) { reviewing.value=false }
                else PhotoDock(null,photo,.75f,false,false,{}, { reviewing.value=true })
            }
            val loop=shadowOf(Looper.getMainLooper())
            val bitmap=Bitmap.createBitmap(root.width,root.height,Bitmap.Config.ARGB_8888)
            fun hasImage():Boolean {
                root.draw(Canvas(bitmap))
                return (2..8).map { bitmap.getPixel(root.width*it/10,root.height/2) }.distinct().size>=5
            }
            // Image decoding runs on a worker thread outside the simulated clock.
            for(i in 0..150) {
                loop.idleFor(Duration.ofMillis(40))
                if(reviewing.value && hasImage()) break
                Thread.sleep(25)
            }
            check(reviewing.value && hasImage())
            File("build/Review.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
            activity.setContent { PoseTheme(true) { Studio(photo,{},{}) } }
            repeat(45) { loop.idleFor(Duration.ofMillis(32));Thread.sleep(24) }
            activity.capture("Studio")
            val start=SystemClock.uptimeMillis()
            fun touch(action:Int,x:Float=.59f,y:Float=.032f) {
                val event=MotionEvent.obtain(start,SystemClock.uptimeMillis(),action,root.width*x,root.height*y,0)
                event.source=android.view.InputDevice.SOURCE_TOUCHSCREEN
                root.dispatchTouchEvent(event)
                event.recycle()
                loop.idleFor(Duration.ofMillis(60))
            }
            fun tap(x:Float,y:Float) {
                touch(MotionEvent.ACTION_DOWN,x,y)
                touch(MotionEvent.ACTION_UP,x,y)
                loop.idleFor(Duration.ofMillis(360))
            }
            tap(.40f,.96f)
            tap(.32f,.865f)
            tap(.30f,.80f)
            repeat(20) { loop.idleFor(Duration.ofMillis(32));Thread.sleep(20) }
            activity.capture("StudioAdjust")
            tap(.565f,.96f)
            tap(.115f,.865f)
            repeat(20) { loop.idleFor(Duration.ofMillis(32));Thread.sleep(20) }
            activity.capture("StudioFilter")
            touch(MotionEvent.ACTION_DOWN)
            activity.capture("StudioOriginal")
            touch(MotionEvent.ACTION_UP)
            tap(.76f,.96f)
            tap(.83f,.865f)
            activity.capture("StudioWatermark")
            tap(.92f,.96f)
            touch(MotionEvent.ACTION_DOWN,.25f,.42f)
            touch(MotionEvent.ACTION_MOVE,.5f,.3f)
            touch(MotionEvent.ACTION_MOVE,.72f,.36f)
            touch(MotionEvent.ACTION_UP,.72f,.36f)
            activity.capture("StudioMarkup")
            galleryGrid(activity)
        } finally {
            host.pause().stop().destroy()
        }
    }

    // Generate small local fixtures with actual guide illustrations. The grid
    // and viewer still decode each file through the production Coil path.
    private fun galleryGrid(activity:MainActivity) {
        val now=System.currentTimeMillis()
        val palette=intArrayOf(0xffdfd3fb.toInt(),0xfff3d2c1.toInt(),0xffcbe4ee.toInt(),
            0xffcce5cf.toInt(),0xffeae1cd.toInt(),0xffc5cee7.toInt(),0xfff0cdda.toInt())
        val photos=List(32) { index ->
            val guide=Artwork.decode(activity.resources,poses[index]).asAndroidBitmap()
            val sample=Bitmap.createBitmap(300,300,Bitmap.Config.ARGB_8888)
            val canvas=Canvas(sample)
            canvas.drawColor(palette[index%palette.size])
            val scale=275f/maxOf(guide.width,guide.height)
            canvas.translate(150f-guide.width*scale/2,150f-guide.height*scale/2)
            canvas.scale(scale,scale)
            canvas.drawBitmap(guide,0f,0f,android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
            val file=File(activity.cacheDir,"grid$index.jpg")
            file.outputStream().use { sample.compress(Bitmap.CompressFormat.JPEG,90,it) }
            GalleryPhoto(Uri.fromFile(file),now-if(index<12) 0L else 86400000L)
        }
        PhotoAlbums(activity).add("Weekend",photos.take(3).map { it.uri })
        BestTakes(activity).mark(photos.take(5).zip(listOf(75,85,94,65,89)))
        val entries=mutableStateOf(photos)
        var closed=false
        val dark=mutableStateOf(false)
        activity.setContent {
            PoseTheme(dark.value) {
                PhotoGallery(entries.value,false,created={ entries.value=listOf(it)+entries.value }) { closed=true }
            }
        }
        val root=activity.window.decorView
        val loop=shadowOf(Looper.getMainLooper())
        fun waitForThumbnails() {
            repeat(40) {
                loop.idleFor(Duration.ofMillis(32))
                Thread.sleep(20)
            }
        }
        waitForThumbnails()
        activity.capture("GalleryLight")
        dark.value=true
        activity.capture("GalleryGrid")
        fun press(x:Float,hold:Long,at:Float=.24f) {
            val start=SystemClock.uptimeMillis()
            for(action in listOf(MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP)) {
                val props=MotionEvent.PointerProperties().apply { id=0;toolType=MotionEvent.TOOL_TYPE_FINGER }
                val pos=MotionEvent.PointerCoords().apply {
                    this.x=x*root.width; y=root.height*at; pressure=1f; size=1f
                }
                val e=MotionEvent.obtain(start,SystemClock.uptimeMillis(),action,1,arrayOf(props),arrayOf(pos),
                    0,0,1f,1f,0,0,android.view.InputDevice.SOURCE_TOUCHSCREEN,0)
                root.dispatchTouchEvent(e)
                e.recycle()
                // Compose pointer timeouts run on the coroutine clock, separately
                // from Robolectric's simulated looper. Let both advance during a hold.
                if(action==MotionEvent.ACTION_DOWN && hold>500L) {
                    repeat((hold/25).toInt()) {
                        loop.idleFor(Duration.ofMillis(25))
                        Thread.sleep(25)
                    }
                } else loop.idleFor(Duration.ofMillis(if(action==MotionEvent.ACTION_DOWN) hold else 120L))
            }
        }
        press(.54f,60,.945f)
        activity.capture("AlbumList")
        press(.26f,60,.28f)
        activity.capture("InsideAlbum")
        press(.115f,60)
        waitForThumbnails()
        activity.capture("AlbumDetail")
        press(.85f,60,.033f)
        waitForThumbnails()
        activity.capture("AlbumStudio")
        press(.56f,60,.96f)
        press(.32f,60,.865f)
        waitForThumbnails()
        activity.capture("FilmPreview")
        press(.53f,60,.865f)
        waitForThumbnails()
        activity.capture("SoftFlashPreview")
        val copyUri=Uri.parse("content://media/external/images/media/5555")
        val output=File(activity.cacheDir,"studio-export.jpg")
        val provider=object:android.content.ContentProvider() {
            override fun onCreate()=true
            override fun insert(uri:Uri,values:android.content.ContentValues?):Uri {
                check(values?.getAsInteger("is_pending")==1)
                return copyUri
            }
            override fun update(uri:Uri,values:android.content.ContentValues?,where:String?,args:Array<out String>?):Int {
                check(uri==copyUri && values?.getAsInteger("is_pending")==0)
                return 1
            }
            override fun delete(uri:Uri,where:String?,args:Array<out String>?)=0
            override fun getType(uri:Uri)="image/jpeg"
            override fun query(uri:Uri,projection:Array<out String>?,selection:String?,
                               args:Array<out String>?,order:String?)=null
            override fun openFile(uri:Uri,mode:String)=android.os.ParcelFileDescriptor.open(output,
                android.os.ParcelFileDescriptor.MODE_READ_ONLY)
        }
        org.robolectric.shadows.ShadowContentResolver.registerProviderInternal("media",provider)
        shadowOf(activity.contentResolver).registerOutputStreamSupplier(copyUri) { output.outputStream() }
        shadowOf(activity.contentResolver).registerInputStreamSupplier(copyUri) { output.inputStream() }
        val original=File(activity.cacheDir,"grid0.jpg")
        val before=original.readBytes()
        press(.76f,60,.033f)
        waitForThumbnails()
        for(attempt in 0..120) {
            if(entries.value.first().uri==copyUri) break
            loop.idleFor(Duration.ofMillis(40))
            Thread.sleep(25)
        }
        if(!output.exists()) {
            error("Save copy failed. ${org.robolectric.shadows.ShadowToast.getTextOfLatestToast()} " +
                org.robolectric.shadows.ShadowLog.getLogsForTag("PoseGuide"))
        }
        check(original.readBytes().contentEquals(before))
        check(!output.readBytes().contentEquals(before))
        check(android.graphics.BitmapFactory.decodeFile(output.path).width==300)
        check(PhotoAlbums(activity).members["Weekend"]?.size==4)
        check(entries.value.first().uri==copyUri)
        // The exported file and the viewer's Coil request finish independently.
        val viewBitmap=Bitmap.createBitmap(root.width,root.height,Bitmap.Config.ARGB_8888)
        fun copyVisible():Boolean {
            root.draw(Canvas(viewBitmap))
            return (10..30).map { viewBitmap.getPixel(root.width*it/40,root.height/2) }.distinct().size>=5
        }
        for(i in 0..150) {
            loop.idleFor(Duration.ofMillis(40))
            if(copyVisible()) break
            Thread.sleep(25)
        }
        check(copyVisible()) { "Saved JPEG did not load in the album" }
        activity.capture("EditedCopy")
        repeat(3) {
            activity.onBackPressedDispatcher.onBackPressed()
            loop.idleFor(Duration.ofMillis(360))
            check(!closed) { "Unexpected album back at step $it" }
        }
        press(.125f,850)
        press(.625f,60)
        activity.capture("GallerySelection")
        val selection=android.graphics.BitmapFactory.decodeFile("build/GallerySelection.png")
        // Selection blue borders the first and third thumbnails, leaving the second unchanged.
        fun marked(x:Int):Boolean {
            val pixel=selection.getPixel(x,(root.height*.24f).toInt())
            return android.graphics.Color.red(pixel)<20 && android.graphics.Color.blue(pixel)>155
        }
        check(marked(2) && marked(root.width/2+5) && !marked(root.width/4+5)) {
            "Expected photos 1 and 3 to be selected"
        }
        activity.onBackPressedDispatcher.onBackPressed()
        loop.idleFor(Duration.ofMillis(300))
        check(!closed) { "Back should clear selection first" }
        press(.875f,60)
        waitForThumbnails()
        activity.capture("GalleryDetail")
        activity.onBackPressedDispatcher.onBackPressed()
        loop.idleFor(Duration.ofMillis(300))
        check(!closed) { "Back should return to the grid" }
        activity.onBackPressedDispatcher.onBackPressed()
        check(closed)
    }
}
