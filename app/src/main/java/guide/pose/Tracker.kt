package guide.pose

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker

class Tracker(val context: Context, val pose: Pose, val front: Boolean,
              val report: (Feedback)->Unit): ImageAnalysis.Analyzer {
    private var detector: PoseLandmarker? = null
    private var disabled = false
    private var previous = emptyList<Point>()

    override fun analyze(frame: ImageProxy) {
        try {
            if (disabled) return
            val model = detector ?: PoseLandmarker.createFromOptions(context,
                PoseLandmarker.PoseLandmarkerOptions.builder()
                    .setBaseOptions(BaseOptions.builder().setModelAssetPath("pose.task").build())
                    .build()).also { detector = it }
            val crop = frame.cropRect
            val upright = Bitmap.createBitmap(frame.toBitmap(),crop.left,crop.top,crop.width(),crop.height(),
                Matrix().apply { postRotate(frame.imageInfo.rotationDegrees.toFloat()) },true)
            val image = BitmapImageBuilder(upright).build()
            val body = try { model.detect(image).landmarks().firstOrNull() } finally { image.close() }
            val indices = if (front) listOf(11,12,13,14,15,16,23,24,25,26,27,28)
                else listOf(12,11,14,13,16,15,24,23,26,25,28,27)
            val points = indices.mapNotNull { i ->
                val joint = body?.get(i) ?: return@mapNotNull null
                if (joint.visibility().orElse(0f)<.45f || joint.x() !in 0f..1f || joint.y() !in 0f..1f) null
                else Point((if (front) 1-joint.x() else joint.x())*75,joint.y()*100)
            }
            previous = if (points.size!=12) emptyList() else points.mapIndexed { i,p ->
                val old = previous.getOrNull(i) ?: p
                Point(.6f*p.x+.4f*old.x,.6f*p.y+.4f*old.y)
            }
            report(compare(pose.joints,previous))
        } catch (e: Exception) {
            disabled = true
            report(Feedback(null,"Tracking unavailable · line up manually"))
        } catch (e: LinkageError) {
            disabled = true
            report(Feedback(null,"Manual guide only on this phone"))
        } finally { frame.close() }
    }
    fun close() { detector?.close() }
}
