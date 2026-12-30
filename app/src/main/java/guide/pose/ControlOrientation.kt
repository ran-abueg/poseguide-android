package guide.pose

import android.view.OrientationEventListener
import android.hardware.display.DisplayManager
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Constraints
import androidx.lifecycle.*

// OrientationEventListener counts clockwise from the natural device orientation.
// Subtract the turn Android already applied to the window, including on tablets.
internal fun controlRotation(degrees:Int,displayRotation:Int,previous:Int):Int {
    if(degrees==OrientationEventListener.ORIENTATION_UNKNOWN) return previous
    val quadrant=((degrees+45)/90)%4
    val distance=kotlin.math.abs(degrees-quadrant*90)
    if(minOf(distance,360-distance)>35) return previous
    return ((4-quadrant-displayRotation+4)%4)*90
}

@Composable
internal fun rememberControlRotation(activity:MainActivity):Int {
    val view=LocalView.current
    var device by remember { mutableIntStateOf(-1) }
    var display by remember { mutableIntStateOf(view.display?.rotation ?: 0) }
    DisposableEffect(activity,view) {
        val manager=activity.getSystemService(DisplayManager::class.java)
        val listener=object:DisplayManager.DisplayListener {
            override fun onDisplayAdded(id:Int) {}
            override fun onDisplayRemoved(id:Int) {}
            override fun onDisplayChanged(id:Int) {
                display=view.display?.rotation ?: 0
            }
        }
        manager.registerDisplayListener(listener,null)
        val sensor=object:OrientationEventListener(activity) {
            override fun onOrientationChanged(orientation:Int) {
                device=controlRotation(orientation,0,device)
            }
        }
        val observer=LifecycleEventObserver { _,event ->
            when(event) {
                Lifecycle.Event.ON_RESUME -> if(sensor.canDetectOrientation()) sensor.enable()
                Lifecycle.Event.ON_PAUSE -> sensor.disable()
                else -> Unit
            }
        }
        activity.lifecycle.addObserver(observer)
        onDispose {
            manager.unregisterDisplayListener(listener)
            activity.lifecycle.removeObserver(observer)
            sensor.disable()
        }
    }
    return if(device<0) 0 else (device+360-display*90)%360
}

// Rotate the entire interactive layer, including hit targets, in a locked or
// letterboxed window. Leave CameraX and tracking in their own viewport coordinates.
@Composable
internal fun OrientedControls(rotation:Int,content:@Composable BoxScope.()->Unit) {
    Layout(content={ Box(Modifier.fillMaxSize(),content=content) },modifier=Modifier.fillMaxSize()) { items,c ->
        val width=c.maxWidth
        val height=c.maxHeight
        val child=items.single().measure(if(rotation%180==0) c else Constraints.fixed(height,width))
        layout(width,height) {
            child.placeWithLayer((width-child.width)/2,(height-child.height)/2) {
                rotationZ=rotation.toFloat()
            }
        }
    }
}
