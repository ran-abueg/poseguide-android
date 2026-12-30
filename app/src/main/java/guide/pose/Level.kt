package guide.pose

import android.content.Context
import android.hardware.*
import android.view.Surface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.*
import kotlin.math.*

data class Tilt(val roll:Float,val pitch:Float,val flat:Boolean=false)

// Gravity axes are relative to the device's natural orientation, which is
// landscape on some tablets. Convert to screen axes before computing roll.
fun measureTilt(x:Float,y:Float,z:Float,rotation:Int):Tilt? {
    val (right,up)=when(rotation) {
        Surface.ROTATION_90 -> -y to x
        Surface.ROTATION_180 -> -x to -y
        Surface.ROTATION_270 -> y to -x
        else -> x to y
    }
    val plane=hypot(right,up)
    if(hypot(plane,z)<3f) return null
    fun degrees(a:Float,b:Float)=Math.toDegrees(atan2(a,b).toDouble()).toFloat()
    // Near a tabletop there is no reliable horizon. Use the offset cross
    // to tell the photographer when the camera is pointing straight down/up.
    if(plane<abs(z)*.55f) return Tilt(degrees(right,abs(z)),degrees(up,abs(z)),true)
    return Tilt(degrees(right,up),degrees(z,plane))
}

@Composable
fun LevelOverlay(activity:MainActivity,sample:Tilt?=null) {
    val view=LocalView.current
    var reading by remember(sample) { mutableStateOf(sample) }
    if(sample==null) DisposableEffect(activity,view) {
        val manager=activity.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor=manager.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener=object:SensorEventListener {
            var previous:FloatArray?=null
            override fun onAccuracyChanged(sensor:Sensor?,accuracy:Int) {}
            override fun onSensorChanged(event:SensorEvent) {
                val values=previous ?: event.values.copyOf(3).also { previous=it }
                for(i in 0..2) values[i]+=(event.values[i]-values[i])*.23f
                reading=measureTilt(values[0],values[1],values[2],view.display?.rotation ?: 0)
            }
        }
        val observer=LifecycleEventObserver { _,event ->
            when(event) {
                Lifecycle.Event.ON_RESUME -> if(sensor!=null)
                    manager.registerListener(listener,sensor,SensorManager.SENSOR_DELAY_UI)
                Lifecycle.Event.ON_PAUSE -> {
                    manager.unregisterListener(listener)
                    listener.previous=null
                    reading=null
                }
                else -> Unit
            }
        }
        activity.lifecycle.addObserver(observer)
        onDispose {
            activity.lifecycle.removeObserver(observer)
            manager.unregisterListener(listener)
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        val value=reading ?: return@Canvas
        val straight=abs(value.roll)<=1.2f
        val centered=straight && abs(value.pitch)<=2f
        val radius=10.dp.toPx()
        fun mark(a:Offset,b:Offset,color:Color,width:Float) {
            drawLine(Color.Black.copy(.28f),a,b,width+1.dp.toPx(),StrokeCap.Round)
            drawLine(color,a,b,width,StrokeCap.Round)
        }
        fun cross(c:Offset,color:Color) {
            val h=Offset(radius,0f)
            val v=Offset(0f,radius)
            mark(c-h,c+h,color,1.dp.toPx())
            mark(c-v,c+v,color,1.dp.toPx())
        }
        cross(center,Color.White.copy(.7f))
        if(!value.flat) {
            val pivot=Offset(center.x,size.height/3)
            val angle=if(straight) 0f else Math.toRadians(value.roll.toDouble()).toFloat()
            val delta=Offset(cos(angle),sin(angle))*min(size.width/6,size.height*.13f)
            mark(pivot-delta,pivot+delta,if(straight)yellow else Color.White,1.6.dp.toPx())
        }
        val offset=Offset(value.roll,value.pitch)*(2.dp.toPx())
        cross(if(centered) center else center+Offset(offset.x.coerceIn(-radius*3,radius*3),
            offset.y.coerceIn(-radius*3,radius*3)),if(centered)yellow else Color.White.copy(.85f))
    }
}
