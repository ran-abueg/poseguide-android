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

    @Test fun movePinchAndToggleInstruction() {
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
        host.pause().stop().destroy()
    }
}
