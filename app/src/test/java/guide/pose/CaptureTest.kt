package guide.pose

import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import androidx.camera.core.ImageCapture
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CaptureTest {
    @Test fun rotationLockAndPhotoRotation() {
        val app=RuntimeEnvironment.getApplication()
        val framing=Framing(app)
        assertFalse(framing.orientationLocked)
        framing.toggleOrientation()
        assertTrue(Framing(app).orientationLocked)
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_LOCKED,orientationPolicy(true))
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_SENSOR,orientationPolicy(false))
        for(display in 0..3) for(turn in 0..3) {
            assertEquals(turn,cameraTargetRotation(display,relativeRotation(turn*90,display)))
        }
        framing.toggleOrientation()
    }

    @Test fun torchFollowsTheActiveLensAndTurnsOffWhenPaused() {
        assertEquals(ImageCapture.FLASH_MODE_OFF,Flash.Torch.mode)
        for(front in listOf(true,false)) {
            assertEquals(TorchSource.LED,torchSource(front,true,Flash.Torch,true))
            assertEquals(TorchSource.None,torchSource(front,true,Flash.On,true))
            for(led in listOf(true,false)) {
                assertEquals(TorchSource.None,torchSource(front,led,Flash.Torch,false))
            }
        }
        assertEquals(TorchSource.None,torchSource(false,false,Flash.Torch,true))
        assertEquals(TorchSource.Display,torchSource(true,false,Flash.Torch,true))
    }

    @Test fun burstSavesFiveAndIgnoresRepeatedOrStaleMatches() = kotlinx.coroutines.runBlocking {
        val series=CaptureSeries(true)
        var step=0
        org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofSeconds(2))
        val now=android.os.SystemClock.elapsedRealtime()
        val times=listOf(now-1000,now-2,now-2,now-1,now)
        val scores=listOf(100,79,99,91,87)
        val saved=series.run(active={ true },progress={ step=it },
            match={ times[step-1] to scores[step-1] },
            shoot={ GalleryPhoto(Uri.parse("file:///$step.jpg"),step.toLong()) })
        assertTrue(saved)
        assertEquals((1L..5L).toList(),series.shots.map { it.first.timestamp })
        assertEquals(listOf(null,79,null,91,87),series.shots.map { it.second })
        val stopped=CaptureSeries(true)
        assertFalse(stopped.run(active={ stopped.shots.isEmpty() },progress={},
            match={ 0L to null },shoot={ series.shots.first().first }))
        assertEquals(1,stopped.shots.size)
        assertEquals(1,CaptureSeries(false).total)
    }

    @Test fun strongestTrackedFrameWinsWithoutDiscardingOthers() {
        val context=RuntimeEnvironment.getApplication()
        val takes=BestTakes(context)
        val frames=List(BURST_SIZE) { GalleryPhoto(Uri.parse("content://media/external/images/media/$it"),0L) }
        assertFalse(takes.mark(frames.zip(listOf(null,null,32,null,null))))
        assertTrue(takes.mark(frames.zip(listOf(55,72,95,null,89))))
        val restored=BestTakes(context)
        assertEquals(listOf(null,null,95,null,null),frames.map { restored.score(it.uri) })
        restored.forget(setOf(frames[2].uri))
        assertNull(takes.score(frames[2].uri))
    }

    @Test fun looksAreDistinctAndZeroStrengthMatchesOriginal() {
        val original=Bitmap.createBitmap(120,160,Bitmap.Config.ARGB_8888)
        val gray=Color.rgb(106,106,106)
        original.eraseColor(gray)
        val copy=Bitmap.createBitmap(120,160,Bitmap.Config.ARGB_8888)
        val result=Look.entries.map { effect ->
            drawLook(Canvas(copy),original,effect,0f)
            assertTrue(copy.sameAs(original))
            drawLook(Canvas(copy),original,effect,1f)
            assertEquals(gray,original.getPixel(60,80))
            copy.getPixel(60,80)
        }
        assertEquals(Look.entries.size,result.distinct().size)
        assertTrue(Color.red(result[0])>Color.blue(result[0]))
        assertTrue(Color.green(result[2])>106)
    }
}
