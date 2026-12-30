package guide.pose

import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.*
import androidx.core.view.doOnLayout
import androidx.lifecycle.Observer
import java.util.concurrent.Executor
import java.util.concurrent.Executors

// Bind all three use cases to one viewport. Explicit targets let rotation lock
// freeze the JPEG and pose analysis together with the on-screen controls.
internal class CameraSession(val activity:MainActivity,val front:Boolean) {
    val view=PreviewView(activity).apply {
        implementationMode=PreviewView.ImplementationMode.COMPATIBLE
        scaleType=PreviewView.ScaleType.FILL_CENTER
        setScreenFlashWindow(activity.window)
    }
    val capture=ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
    val analysis=ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
    var control by mutableStateOf<CameraControl?>(null)
    var hardware by mutableStateOf(false)

    fun rotate(target:Int) {
        if(capture.targetRotation!=target) capture.targetRotation=target
        if(analysis.targetRotation!=target) analysis.targetRotation=target
    }

    fun setZoom(ratio:Float) { control?.setZoomRatio(ratio) }
    fun focus(position:androidx.compose.ui.geometry.Offset) {
        val point=view.meteringPointFactory.createPoint(position.x,position.y)
        control?.startFocusAndMetering(FocusMeteringAction.Builder(point).build())
    }

    fun bind(main:Executor,tracker:Tracker,stream:(Boolean)->Unit,zoom:(ZoomState)->Unit,
             flipAvailable:(Boolean)->Unit,switchLens:()->Unit,failed:()->Unit):()->Unit {
        val worker=Executors.newSingleThreadExecutor()
        var active=true
        val preview=Preview.Builder().build()
        var provider:ProcessCameraProvider?=null
        var info:CameraInfo?=null
        val observer=Observer<PreviewView.StreamState> { stream(it==PreviewView.StreamState.STREAMING) }
        val zoomObserver=Observer<ZoomState> { zoom(it) }
        view.previewStreamState.observe(activity,observer)
        val future=ProcessCameraProvider.getInstance(activity)
        future.addListener({
            if(active) try {
                val cameras=future.get()
                val selfie=CameraSelector.DEFAULT_FRONT_CAMERA
                val rear=CameraSelector.DEFAULT_BACK_CAMERA
                val lens=if(front) selfie else rear
                val canFlip=cameras.hasCamera(if(front) rear else selfie)
                flipAvailable(canFlip)
                if(!cameras.hasCamera(lens)) {
                    if(canFlip) switchLens() else failed()
                    return@addListener
                }
                view.doOnLayout {
                    if(!active) return@doOnLayout
                    try {
                        val viewport=checkNotNull(view.viewPort)
                        provider=cameras
                        preview.setSurfaceProvider(view.surfaceProvider)
                        if(front) capture.screenFlash=view.screenFlash
                        analysis.setAnalyzer(worker,tracker)
                        val group=UseCaseGroup.Builder().setViewPort(viewport)
                            .addUseCase(preview).addUseCase(capture).addUseCase(analysis).build()
                        val bound=cameras.bindToLifecycle(activity,lens,group)
                        info=bound.cameraInfo
                        hardware=bound.cameraInfo.hasFlashUnit()
                        control=bound.cameraControl
                        bound.cameraInfo.zoomState.observe(activity,zoomObserver)
                    } catch(_:Exception) { failed() }
                }
            } catch(_:Exception) { failed() }
        },main)
        return {
            active=false
            view.previewStreamState.removeObserver(observer)
            info?.zoomState?.removeObserver(zoomObserver)
            analysis.clearAnalyzer()
            provider?.unbind(preview,capture,analysis)
            control=null
            worker.execute { tracker.close() }
            worker.shutdown()
        }
    }
}
