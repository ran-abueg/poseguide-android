package guide.pose

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore.Images.Media
import androidx.camera.core.*
import java.util.concurrent.Executor
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

internal const val BURST_SIZE=5

// Wait for each write before the next shutter. Keep partial results on failure or pause.
// A slow tracker may report one sample across two shots. Count that sample only once.
internal class CaptureSeries(burst:Boolean) {
    val total=if(burst) BURST_SIZE else 1
    val shots=mutableListOf<Pair<GalleryPhoto,Int?>>()

    suspend fun run(active:()->Boolean,progress:(Int)->Unit,match:()->Pair<Long,Int?>,
                    shoot:suspend ()->GalleryPhoto?):Boolean {
        var previous=0L
        repeat(total) { index ->
            if(index>0) kotlinx.coroutines.delay(240)
            if(!active()) return false
            progress(index+1)
            val (time,value)=match()
            val age=android.os.SystemClock.elapsedRealtime()-time
            val score=value?.takeIf { time>previous && age in 0L until 800L }
            val photo=checkNotNull(shoot()) { "Camera returned no saved photo" }
            shots.add(photo to score)
            previous=time
        }
        return true
    }
}

internal fun photoValues(timestamp:Long)=ContentValues().apply {
    put(Media.DISPLAY_NAME,"PoseGuide_${timestamp}.jpg")
    put(Media.MIME_TYPE,"image/jpeg")
    if(Build.VERSION.SDK_INT>=29) put(Media.RELATIVE_PATH,"Pictures/PoseGuide")
}

internal suspend fun ImageCapture.savePhoto(context:Context,front:Boolean,main:Executor):GalleryPhoto? =
    suspendCancellableCoroutine { continuation ->
        val timestamp=System.currentTimeMillis()
        val options=ImageCapture.OutputFileOptions.Builder(context.contentResolver,
            Media.EXTERNAL_CONTENT_URI,photoValues(timestamp)).setMetadata(
            ImageCapture.Metadata().apply { isReversedHorizontal=front }).build()
        takePicture(options,main,object:ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(output:ImageCapture.OutputFileResults) {
                continuation.resume(output.savedUri?.let { GalleryPhoto(it,timestamp) })
            }
            override fun onError(error:ImageCaptureException) { continuation.resumeWithException(error) }
        })
    }

internal class BestTakes(context:Context) {
    private val prefs=context.getSharedPreferences("best_takes",0)

    fun mark(shots:List<Pair<GalleryPhoto,Int?>>):Boolean {
        val scored=shots.filter { it.second!=null }
        if(scored.size<2) return false
        val (photo,score)=scored.maxBy { it.second!! }
        prefs.edit().putInt(albumId(photo.uri.toString()),score!!).apply()
        return true
    }

    fun score(uri:Uri)=prefs.getInt(albumId(uri.toString()),-1).takeIf { it>=0 }
    fun forget(deleted:Set<Uri>) {
        prefs.edit().apply { deleted.forEach { remove(albumId(it.toString())) } }.apply()
    }
}
