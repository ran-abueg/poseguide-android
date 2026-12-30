package guide.pose

import android.view.Surface
import org.junit.Assert.*
import org.junit.Test

class PeopleTest {
    @Test fun collections() {
        val pairs=filterPoses(CollectionType.Duo,null,"",null)
        val groups=filterPoses(CollectionType.Group,null,"",null)
        assertEquals(12,pairs.size)
        assertEquals(4,groups.size)
        assertEquals(setOf(3,4),groups.map { it.people }.toSet())
        for(series in Series.entries) {
            val subset=filterPoses(series.collection,null,"",null,series=series)
            assertEquals(if(series.collection==CollectionType.Duo) 4 else 2,subset.size)
            assertTrue(subset.all { it.series==series })
        }
    }

    @Test fun allPeopleMustMatchIncludingAfterReflection() {
        for(pose in poses.filter { it.people>1 }) for(mirror in listOf(false,true)) {
            val target=pose.target(mirror)
            val frame=GuideFrame(pose,.53f,Placement())
            val bodies=target.chunked(PERSON_POINTS).map { points ->
                val (s,h,a,l,r)=points.map(frame::project)
                listOf(s,s,null,null,l,r,h,h,null,null,a,a,null)
            }
            val observed=pose.observations(bodies.reversed())
            assertEquals(pose.name,100,frame.match(target,observed).score)
            assertNull(frame.match(target,pose.observations(bodies.dropLast(1))).score)
            val shifted=observed.toMutableList()
            shifted[0]=shifted[0]!!.copy(y=shifted[0]!!.y+.2f)
            assertTrue(frame.match(target,shifted).score!!<90)
            shifted[0]=null
            assertNull(frame.match(target,shifted).score)
        }
    }

    @Test fun levelRotationsAndFlatLay() {
        assertEquals(Tilt(0f,0f),measureTilt(0f,9.81f,0f,Surface.ROTATION_0))
        assertEquals(0f,measureTilt(9.81f,0f,0f,Surface.ROTATION_90)!!.roll,.001f)
        assertEquals(0f,measureTilt(-9.81f,0f,0f,Surface.ROTATION_270)!!.roll,.001f)
        assertEquals(-45f,measureTilt(-7f,7f,0f,0)!!.roll,.01f)
        assertEquals(45f,measureTilt(0f,7f,7f,0)!!.pitch,.01f)
        assertTrue(measureTilt(0f,0f,9.8f,0)!!.flat)
        assertTrue(measureTilt(.5f,.2f,-9f,0)!!.flat)
        assertNull(measureTilt(0f,0f,0f,0))
    }
}
