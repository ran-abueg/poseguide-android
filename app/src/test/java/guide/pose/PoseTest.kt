package guide.pose

import org.junit.Assert.*
import org.junit.Test

class PoseTest {
    @Test fun collectionIntegrity() {
        assertEquals(70,poses.size)
        assertEquals(70,poses.distinctBy { it.name }.size)
        assertEquals(70,poses.distinctBy { Triple(it.sheet,it.left,it.top) }.size)
        CollectionType.entries.forEach { type ->
            val results=filterPoses(type,null,"",null)
            assertEquals(35,results.size)
            Style.entries.forEach { style -> assertTrue(results.any { it.style==style }) }
        }
    }
    @Test fun framingAndScoring() {
        poses.forEach { p ->
            assertTrue(p.name,p.width*p.scale<=68.01f && p.height*p.scale<=80.01f)
            for (mirror in listOf(false,true)) {
                val points=p.target(mirror)
                assertEquals(12,points.size)
                assertTrue(p.name,points.all { it.x in 0f..75f && it.y in 0f..100f })
                assertEquals(p.name,100,compare(points,points).score)
            }
        }
    }
    @Test fun occlusion() {
        val p=poses.first().joints
        assertNull(compare(p,emptyList()).score)
        val hidden=p.mapIndexed { i,pt -> if(i==4 || i==11)null else pt }
        assertEquals(100,compare(p,hidden).score)
        assertNull(compare(p,hidden.mapIndexed { i,pt -> if(i==10)null else pt }).score)
    }
    @Test fun shifted() {
        val p=poses.first().joints
        assertEquals("Shift left in frame",compare(p,p.map { it.copy(x=it.x+7) }).hint)
    }
    @Test fun searchAndFavorites() {
        val saved=setOf("Soft Lean","Rail Lean","Chair Forward")
        assertEquals("Chair Forward",filterPoses(CollectionType.Male,Style.Sitting," chair ",saved).single().name)
        assertEquals(2,filterPoses(CollectionType.Female,null,"lean",saved).size)
        assertTrue(filterPoses(null,null,"",emptySet()).isEmpty())
        assertTrue(filterPoses(null,null,"CAMERA",null).isNotEmpty())
    }
    @Test fun collectionSearch() {
        for (word in listOf("man","MEN","male","guy","woman","women","Female")) {
            val type=if(word.lowercase() in listOf("woman","women","female")) CollectionType.Female else CollectionType.Male
            assertEquals(poses.filter { it.collection==type },filterPoses(null,null,word,null))
        }
        assertEquals(filterPoses(CollectionType.Male,null,"chair",null),filterPoses(null,null,"men chair",null))
    }
    @Test fun flashByLens() {
        assertEquals(listOf(Flash.Off),flashModes(false,false))
        assertEquals(listOf(Flash.Off,Flash.Screen),flashModes(true,false))
        assertEquals(listOf(Flash.Off,Flash.Auto,Flash.On),flashModes(false,true))
    }
}
