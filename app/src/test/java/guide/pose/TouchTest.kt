package guide.pose

import android.graphics.RectF
import android.os.Looper
import android.os.SystemClock
import android.util.Rational
import android.view.MotionEvent
import androidx.activity.compose.setContent
import androidx.camera.core.ViewPort
import androidx.camera.core.internal.ViewPorts
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
import org.robolectric.Shadows.shadowOf
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34], qualifiers="w412dp-h892dp-xxhdpi")
class TouchTest {
    @Test fun rotationAccountsForTheDisplayAndIgnoresAmbiguousAngles() {
        assertEquals(90,controlRotation(270,0,0))
        assertEquals(270,controlRotation(90,0,0))
        assertEquals(0,controlRotation(270,1,90))
        assertEquals(0,controlRotation(90,3,270))
        assertEquals(180,controlRotation(180,0,0))
        assertEquals(0,controlRotation(358,0,90))
        assertEquals(90,controlRotation(45,0,90))
        assertEquals(270,controlRotation(-1,0,270))
    }

    // Compose retains the scheduler of the first simulated main looper.
    // Exercise both gesture sets in the same Robolectric session.
    @Test fun cameraAndStripGestures() {
        movePinchAndToggleInstruction()
        slidingCommitsOnlyOnReleaseAndRespectsRotation()
    }

    private fun slidingCommitsOnlyOnReleaseAndRespectsRotation() {
        val host=Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity=host.get()
        val root=activity.window.decorView
        val selections=mutableListOf<Int>()
        val rotation=androidx.compose.runtime.mutableIntStateOf(0)
        activity.setContent {
            OrientedControls(rotation.intValue) {
                SlidingStrip(5,null,Modifier.align(Alignment.Center).fillMaxWidth().height(72.dp),
                    enabled={ it!=3 },select={ selections.add(it) }) { _,_-> }
            }
        }
        fun settle()=shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(120))
        settle()
        var start=SystemClock.uptimeMillis()
        fun send(action:Int,x:Float,y:Float=.5f) {
            if(action==MotionEvent.ACTION_DOWN) start=SystemClock.uptimeMillis()
            val props=MotionEvent.PointerProperties().apply { id=0; toolType=MotionEvent.TOOL_TYPE_FINGER }
            val coords=MotionEvent.PointerCoords().apply {
                this.x=root.width*x; this.y=root.height*y; pressure=1f; size=1f
            }
            val e=MotionEvent.obtain(start,SystemClock.uptimeMillis(),action,1,arrayOf(props),arrayOf(coords),
                0,0,1f,1f,0,0,android.view.InputDevice.SOURCE_TOUCHSCREEN,0)
            root.dispatchTouchEvent(e)
            e.recycle()
            settle()
        }
        send(MotionEvent.ACTION_DOWN,.1f)
        send(MotionEvent.ACTION_MOVE,.5f)
        send(MotionEvent.ACTION_MOVE,.9f)
        assertTrue(selections.isEmpty())
        send(MotionEvent.ACTION_UP,.9f)
        assertEquals(listOf(4),selections)
        send(MotionEvent.ACTION_DOWN,.3f)
        send(MotionEvent.ACTION_UP,.3f)
        send(MotionEvent.ACTION_DOWN,.1f)
        send(MotionEvent.ACTION_MOVE,.7f)
        send(MotionEvent.ACTION_UP,.7f)
        assertEquals(listOf(4,1),selections)
        rotation.intValue=90
        settle()
        send(MotionEvent.ACTION_DOWN,.5f,.9f)
        send(MotionEvent.ACTION_MOVE,.5f,.1f)
        send(MotionEvent.ACTION_UP,.5f,.1f)
        assertEquals(listOf(4,1,0),selections)
        val ratio=androidx.compose.runtime.mutableFloatStateOf(1f)
        var dial=false
        activity.setContent {
            Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) {
                ZoomStrip(1f,4f,ratio.floatValue,true,Modifier,{dial=it}) { ratio.floatValue=it }
            }
        }
        settle()
        send(MotionEvent.ACTION_DOWN,.39f)
        send(MotionEvent.ACTION_MOVE,.47f)
        assertTrue("Zoom must change before lifting",ratio.floatValue in 1.5f..1.9f)
        send(MotionEvent.ACTION_MOVE,.39f)
        send(MotionEvent.ACTION_UP,.39f)
        assertEquals(1f,ratio.floatValue,.01f)
        send(MotionEvent.ACTION_DOWN,.50f)
        send(MotionEvent.ACTION_UP,.50f)
        assertEquals(2f,ratio.floatValue,.01f)
        send(MotionEvent.ACTION_DOWN,.50f)
        repeat(7) { Thread.sleep(100);settle() }
        assertTrue("Hold to show detailed zoom",dial)
        send(MotionEvent.ACTION_MOVE,.45f)
        assertTrue(ratio.floatValue in 1.6f..1.9f)
        send(MotionEvent.ACTION_UP,.45f)
        assertFalse(dial)
        val window=activity.window
        window.attributes=window.attributes.apply { screenBrightness=.41f }
        val light=androidx.compose.runtime.mutableStateOf(TorchSource.Display)
        activity.setContent {
            ContinuousLight(light.value,window,null,java.util.concurrent.Executor { it.run() }) {
                error("Unexpected lighting error")
            }
        }
        settle()
        assertEquals(1f,window.attributes.screenBrightness,.001f)
        light.value=TorchSource.None
        settle()
        assertEquals(.41f,window.attributes.screenBrightness,.001f)
        host.pause().stop().destroy()
    }

    @Test fun zoomRangesStayWithinLensLimits() {
        assertEquals(emptyList<Float>(),zoomStops(1f,1f))
        assertEquals(listOf(.6f,1f,2f,3f),zoomStops(.6f,10f))
        assertEquals(listOf(1f,1.8f),zoomStops(1f,1.8f))
        for(fine in listOf(false,true)) {
            assertEquals(8f,dragZoom(1f,800f,fine,.6f,8f),.001f)
            assertEquals(.6f,dragZoom(1f,-800f,fine,.6f,8f),.001f)
        }
        assertEquals(2f,dragZoom(1f,122f,true,1f,4f),.001f)
    }

    @Test fun cameraXCenterCropForEachPreset() {
        for(screen in listOf(9f/20,20f/9)) {
        val bounds=if(screen>1) RectF(0f,0f,4000f,3000f) else RectF(0f,0f,3000f,4000f)
        for(preset in PhotoRatio.entries) for(front in listOf(false,true)) {
            val ratio=preset.aspect(screen)
            val rect=ViewPorts.getScaledRect(bounds,Rational((ratio*14400).toInt(),14400),
                ViewPort.FILL_CENTER,front,0,0)
            assertEquals(ratio,rect.width()/rect.height(),.001f)
            assertEquals(bounds.centerX(),rect.centerX(),.01f)
            assertEquals(bounds.centerY(),rect.centerY(),.01f)
        }
        }
    }

    @Test fun rotationAndLegacyPreference() {
        val app=RuntimeEnvironment.getApplication()
        val prefs=app.getSharedPreferences("framing",0)
        prefs.edit().putString("ratio","Wide").commit()
        val state=Framing(app)
        assertEquals(PhotoRatio.Full,state.ratio)
        state.select(PhotoRatio.Tall)
        val initial=state.placement
        state.orient(true)
        assertEquals(16f/9,state.ratio.aspect(2f),.001f)
        state.orient(false)
        assertEquals(initial,state.placement)
        state.placement=Placement(.35f,.52f,.79f)
        state.locked=true
        state.orient(true)
        assertTrue(state.locked)
        assertEquals(Placement(.35f,.52f,.79f),state.placement)
        assertEquals(PhotoRatio.Tall,Framing(app).ratio)
    }

    private fun movePinchAndToggleInstruction() {
        val host=Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity=host.get()
        val state=Framing(activity)
        val initial=state.placement
        assertEquals(PhotoRatio.Full,state.ratio)
        val root=activity.window.decorView
        var touched=false
        var taps=0
        activity.setContent {
            Box(Modifier.fillMaxSize()) {
                GuideGestures(state,{touched=it},{taps++})
                TipButton(state,"Look ahead",Modifier.align(androidx.compose.ui.Alignment.TopCenter))
            }
        }
        fun settle()=shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(120))
        settle()
        val start=SystemClock.uptimeMillis()
        fun send(action:Int,vararg xs:Float,y:Float=.5f) {
            val props=Array(xs.size) { i -> MotionEvent.PointerProperties().apply {
                id=i; toolType=MotionEvent.TOOL_TYPE_FINGER
            } }
            val coords=Array(xs.size) { i -> MotionEvent.PointerCoords().apply {
                x=root.width*xs[i]; this.y=root.height*y; pressure=1f;size=1f
            } }
            val event=MotionEvent.obtain(start,SystemClock.uptimeMillis(),action,xs.size,props,coords,
                0,0,1f,1f,0,0,android.view.InputDevice.SOURCE_TOUCHSCREEN,0)
            root.dispatchTouchEvent(event)
            event.recycle()
            settle()
        }
        send(MotionEvent.ACTION_DOWN,.5f)
        send(MotionEvent.ACTION_MOVE,.502f)
        send(MotionEvent.ACTION_UP,.502f)
        assertEquals(1,taps)
        assertEquals(initial,state.placement)
        send(MotionEvent.ACTION_DOWN,.45f)
        assertTrue(touched)
        send(MotionEvent.ACTION_MOVE,.55f,y=.55f)
        send(MotionEvent.ACTION_UP,.55f,y=.55f)
        assertFalse(touched)
        assertEquals(1,taps)
        assertEquals(.6f,state.placement.x,.01f)
        assertEquals(initial.y+.05f,state.placement.y,.01f)
        send(MotionEvent.ACTION_DOWN,.3f)
        send(MotionEvent.ACTION_POINTER_DOWN or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT),.3f,.7f)
        send(MotionEvent.ACTION_MOVE,.4f,.6f)
        send(MotionEvent.ACTION_POINTER_UP or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT),.4f,.6f)
        send(MotionEvent.ACTION_UP,.4f)
        assertEquals(initial.zoom*.5f,state.placement.zoom,.01f)
        for (visible in listOf(false,true)) {
            val x=if(visible) .93f else .5f
            send(MotionEvent.ACTION_DOWN,x,y=.026f)
            send(MotionEvent.ACTION_UP,x,y=.026f)
            assertEquals(visible,state.showTip)
        }
        var columns=4
        activity.setContent {
            Box(Modifier.fillMaxSize().gridPinch(8) { columns=(columns+it).coerceIn(2,8) })
        }
        settle()
        fun pinch(from:Float,to:Float) {
            send(MotionEvent.ACTION_DOWN,from)
            send(MotionEvent.ACTION_POINTER_DOWN or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT),from,1f-from)
            send(MotionEvent.ACTION_MOVE,to,1f-to)
            send(MotionEvent.ACTION_POINTER_UP or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT),to,1f-to)
            send(MotionEvent.ACTION_UP,to)
        }
        pinch(.2f,.3f)
        assertEquals(5,columns)
        repeat(5) { pinch(.2f,.3f) }
        assertEquals(8,columns)
        pinch(.3f,.2f)
        assertEquals(7,columns)
        host.pause().stop().destroy()
    }
}
