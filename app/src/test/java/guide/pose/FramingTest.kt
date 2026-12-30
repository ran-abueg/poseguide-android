package guide.pose

import org.junit.Assert.*
import org.junit.Test

class FramingTest {
    @Test fun presetsAndGrids() {
        assertEquals(listOf(1f,.75f,.5625f,.46f),PhotoRatio.entries.map { it.aspect(.46f) })
        assertEquals(listOf(1f,4f/3,16f/9,2.2f),PhotoRatio.entries.map { it.aspect(2.2f) })
        assertEquals(listOf("1:1","4:3","16:9","Full"),PhotoRatio.entries.map { it.label(2f) })
        assertEquals(listOf("1:1","3:4","9:16","Full"),PhotoRatio.entries.map { it.label(.5f) })
        assertEquals(1f/3,GridLines.Thirds.fraction,1e-6f)
        assertEquals(.618034f,1-GridLines.Golden.fraction,1e-6f)
    }
    @Test fun resizePivotsAtFingersAndPansInFrameCoordinates() {
        val p=Placement().transform(Point(.2f,.4f),Point(.05f,-.1f),1.5f)
        assertEquals(.70f,p.x,1e-5f)
        assertEquals(.51f,p.y,1e-5f)
        assertEquals(1.5f,p.zoom,1e-5f)
        assertEquals(.3f,p.transform(Point(0f,0f),Point(0f,0f),0f).zoom,1e-5f)
    }
    @Test fun trackerFollowsGuideForAllPoses() {
        for(screen in listOf(.46f,2.2f)) for(p in poses) for(r in PhotoRatio.entries) for(mirror in listOf(false,true)) {
            val target=p.target(mirror)
            for(position in listOf(Placement(),Placement(.63f,.36f,.69f))) {
                val frame=GuideFrame(p,r.aspect(screen),position)
                val observed=target.map(frame::project)
                assertEquals("${p.name} $r $position",100,frame.match(target,observed).score)
                assertTrue(observed.all { it.x in 0f..1f && it.y in 0f..1f })
                if(position.x!=.5f) {
                    val original=GuideFrame(p,frame.aspect,Placement())
                    assertTrue((frame.match(target,target.map(original::project)).score ?: 0)<90)
                }
            }
        }
    }
    @Test fun suggestedCompositionsKeepPropsInsideCrop() {
        for(p in poses.filter { it.props.isNotEmpty() }) for(r in PhotoRatio.entries) {
            val frame=GuideFrame(p,r.aspect(.46f),p.composition)
            val halfHeight=p.height*frame.factor/2
            val halfWidth=p.width*frame.factor/(2*frame.aspect)
            assertTrue(p.name,p.composition.x in halfWidth..(1f-halfWidth))
            assertTrue(p.name,p.composition.y in halfHeight..(1f-halfHeight))
            for(mirror in listOf(false,true)) {
                val target=p.target(mirror)
                assertEquals(p.name,100,frame.match(target,target.map(frame::project)).score)
            }
        }
    }
    @Test fun outOfFrameNeverTriggersAuto() {
        val target=poses.first().target(false)
        val frame=GuideFrame(poses.first(),1f,Placement(0f,0f,2f))
        assertNull(frame.match(target,target.map(frame::project)).score)
    }
}
