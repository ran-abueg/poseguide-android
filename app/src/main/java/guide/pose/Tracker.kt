package guide.pose

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker

class Tracker(val context: Context, val front: Boolean,
              val requestedPeople:()->Int,
              val backdrop:(Bitmap)->Unit,
              val report: (List<List<Point?>>?)->Unit): ImageAnalysis.Analyzer {
    private var detector: PoseLandmarker? = null
    private var disabled = false
    private var capacity=0
    private var previous = emptyList<Point?>()

    override fun analyze(frame: ImageProxy) {
        try {
            val requested=requestedPeople()
            if(requested!=capacity) {
                detector?.close()
                detector=null
                previous=emptyList()
                capacity=requested
                disabled=false
            }
            if(disabled) return
            val model = detector ?: PoseLandmarker.createFromOptions(context,
                PoseLandmarker.PoseLandmarkerOptions.builder()
                    .setNumPoses(requested)
                    .setBaseOptions(BaseOptions.builder().setModelAssetPath("pose.task").build())
                    .build()).also { detector = it }
            val crop = frame.cropRect
            val upright = Bitmap.createBitmap(frame.toBitmap(),crop.left,crop.top,crop.width(),crop.height(),
                Matrix().apply { postRotate(frame.imageInfo.rotationDegrees.toFloat()) },true)
            backdrop(upright)
            val image = BitmapImageBuilder(upright).build()
            val bodies = try { model.detect(image).landmarks() } finally { image.close() }
            val indices = if (front) listOf(11,12,13,14,15,16,23,24,25,26,27,28,0)
                else listOf(12,11,14,13,16,15,24,23,26,25,28,27,0)
            val observations=bodies.map { body ->
                indices.map { i ->
                    val joint=body[i]
                    if(joint.visibility().orElse(0f)<.45f || joint.x() !in 0f..1f || joint.y() !in 0f..1f) null
                    else Point(if(front) 1-joint.x() else joint.x(),joint.y())
                }
            }
            if(requested==1 && observations.isNotEmpty()) {
                previous=observations.first().mapIndexed { i,p ->
                    if(p==null) return@mapIndexed null
                    val old=previous.getOrNull(i) ?: p
                    Point(.6f*p.x+.4f*old.x,.6f*p.y+.4f*old.y)
                }
                report(listOf(previous))
            } else {
                previous=emptyList()
                report(observations)
            }
        } catch (e: Exception) {
            disabled = true
            report(null)
        } catch (e: LinkageError) {
            disabled = true
            report(null)
        } finally { frame.close() }
    }
    fun close() { detector?.close() }
}
