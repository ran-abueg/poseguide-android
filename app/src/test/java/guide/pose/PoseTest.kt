package guide.pose

import org.junit.Assert.*
import org.junit.Test

class PoseTest {
    @Test fun selfMatch() {
        assertEquals(6,poses.size)
        poses.forEach { assertEquals(100,compare(it.joints,it.joints).score) }
    }
    @Test fun incomplete() {
        assertNull(compare(poses.first().joints,emptyList()).score)
    }
    @Test fun distinct() {
        for(a in poses) for(b in poses) if(a!=b)
            assertTrue(compare(a.joints,b.joints).score!! < 90)
    }
    @Test fun shifted() {
        val p=poses.first().joints
        assertEquals("Shift left in frame",compare(p,p.map { it.copy(x=it.x+7) }).hint)
    }
}
