package guide.pose

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=[34])
class StudioTest {
    private fun image(width:Int=240,height:Int=160)=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888).apply {
        eraseColor(Color.rgb(47,98,135))
    }

    @Test fun rulerHistoryGroupsDragsAndSupportsBranchingAndCancel() {
        val history=EditHistory()
        for(v in 1..100) history.update(history.value.tune(Tune.Saturation,v))
        history.finish()
        assertTrue(history.canUndo)
        history.undo()
        assertFalse(history.canUndo)
        assertFalse(history.value.changed)
        history.redo()
        assertEquals(100,history.value.tuning[Tune.Saturation])
        history.update(Edits())
        history.finish(cancel=true)
        assertTrue(history.value.changed)
        history.undo()
        history.apply(Edits(look=Look.Mono))
        assertFalse(history.canRedo)
    }

    @Test fun aspectAndTouchCoordinatesSurvivePerspectiveAndRotation() {
        for(turn in 0..3) for(flip in listOf(true,false)) {
            val frame=FramingEdit(turn,flip,276,85,-75)
            val plane=PhotoPlane(1200,800,frame)
            for(x in 0..4) for(y in 0..4) {
                val p=Offset(x/4f,y/4f)
                val raw=plane.source(p)
                assertTrue(raw.x in -.001f..1.001f && raw.y in -.001f..1.001f)
                assertEquals(0f,(p-plane.projected(raw)).getDistance(),.001f)
            }
            val crop=frame.aspect(.75f,plane.ratio).drag(2,Offset(-.1f,-.2f)).zoom(1.2f).drag(-1,Offset(2f,-1f))
            assertEquals(.75f,crop.box.width*plane.ratio/crop.box.height,.001f)
            assertTrue(crop.box.top>=0f && crop.box.right<=1.0001f)
            val exported=finishPhoto(image(),Edits(frame=crop),null)
            assertEquals(.75f,exported.width.toFloat()/exported.height,.025f)
            for(i in listOf(0,exported.width-1)) for(j in listOf(0,exported.height-1))
                assertEquals(255,Color.alpha(exported.getPixel(i,j)))
        }
    }

    @Test fun flipAndQuarterTurnOutput() {
        val photo=image()
        Canvas(photo).drawRect(0f,0f,50f,50f,Paint().apply { color=Color.RED })
        val flip=finishPhoto(photo,Edits(frame=FramingEdit().flip()),null)
        assertEquals(Color.RED,flip.getPixel(225,12))
        val turn=finishPhoto(photo,Edits(frame=FramingEdit().turn()),null)
        assertEquals(160,turn.width)
        assertEquals(240,turn.height)
        assertEquals(Color.RED,turn.getPixel(148,12))
        assertTrue(photo.sameAs(finishPhoto(photo,Edits(),null)))
    }

    @Test fun maskSeparatesPeopleAndBackground() {
        val photo=image()
        val mask=image(2,1)
        mask.setPixel(0,0,Color.WHITE)
        mask.setPixel(1,0,Color.BLACK)
        val relit=finishPhoto(photo,Edits(relight=75),mask)
        val bg=finishPhoto(photo,Edits(backdrop=75),mask)
        assertEquals(photo.getPixel(200,12),relit.getPixel(200,12))
        assertNotEquals(photo.getPixel(12,12),relit.getPixel(12,12))
        assertEquals(photo.getPixel(12,12),bg.getPixel(12,12))
        assertNotEquals(photo.getPixel(200,12),bg.getPixel(200,12))
    }

    @Test fun brushRepairUsesSurroundingColorAndLeavesOriginalAlone() {
        val photo=image()
        Canvas(photo).drawCircle(120f,80f,4f,Paint().apply { color=Color.RED })
        val stroke=Mark(BrushTool.Erase,listOf(Offset(.47f,.5f),Offset(.53f,.5f)),Color.WHITE,70)
        val fixed=finishPhoto(photo,Edits(stamps=listOf(stroke)),null)
        assertEquals(Color.RED,photo.getPixel(120,80))
        assertTrue(Color.red(fixed.getPixel(120,80))<90)
        assertEquals(photo.getPixel(2,2),fixed.getPixel(2,2))
    }

    @Test fun adjustmentsAndAnnotationsRenderIntoCopy() {
        val photo=image()
        Canvas(photo).drawRect(100f,60f,140f,100f,Paint().apply { color=Color.LTGRAY })
        val before=photo.copy(Bitmap.Config.ARGB_8888,false)
        for(tune in Tune.entries) assertFalse(tune.name,photo.sameAs(finishPhoto(photo,Edits().tune(tune,75),null)))
        for(tool in BrushTool.entries.filterNot { it==BrushTool.Erase }) {
            val stroke=Mark(tool,listOf(Offset(.3f,.3f),Offset(.7f,.7f)),Color.YELLOW,80,"Studio")
            assertFalse(tool.name,photo.sameAs(finishPhoto(photo,Edits(stamps=listOf(stroke)),null)))
        }
        assertFalse(photo.sameAs(finishPhoto(photo,Edits(watermark=Stamp("PoseGuide")),null)))
        assertTrue(before.sameAs(photo))
    }
}
