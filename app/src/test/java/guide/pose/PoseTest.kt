package guide.pose

import org.junit.Assert.*
import org.junit.Test

class PoseTest {
    @Test fun collectionIntegrity() {
        assertEquals(112,poses.size)
        assertEquals(112,poses.distinctBy { it.name }.size)
        assertEquals(112,poses.distinctBy { Triple(it.sheet,it.left,it.top) }.size)
        CollectionType.entries.filterNot { it.multi }.forEach { type ->
            val results=filterPoses(type,null,"",null)
            assertEquals(if(type==CollectionType.Female) 53 else 43,results.size)
            Style.entries.forEach { style -> assertTrue(results.any { it.style==style }) }
        }
    }
    @Test fun framingAndScoring() {
        poses.forEach { p ->
            assertTrue(p.name,p.width*p.scale<=68.01f && p.height*p.scale<=80.01f)
            for (mirror in listOf(false,true)) {
                val points=p.target(mirror)
                if(p.style==Style.Portrait) assertTrue(points.size in 3..4) else assertEquals(if(p.people>1) 5*p.people else 12,points.size)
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
    @Test fun propSearchAndFilters() {
        val props=filterPoses(null,null,"",null,propsOnly=true)
        assertEquals(12,props.size)
        assertTrue(props.all { !it.angle.isNullOrBlank() && it.props.isNotEmpty() })
        for(type in CollectionType.entries.filterNot { it.multi }) {
            assertEquals(6,props.count { it.collection==type })
            for(prop in Prop.entries) {
                val selected=filterPoses(type,null,"",null,propsOnly=true,prop=prop)
                assertTrue(selected.isNotEmpty())
                assertEquals(selected,filterPoses(type,null,prop.name,null))
            }
        }
        assertEquals("Mirror Check",filterPoses(null,null,"phone handbag",null).single().name)
        assertEquals("Beach Break",filterPoses(CollectionType.Male,Style.Floor,"high angle",null,prop=Prop.Phone).single().name)
        assertEquals("First Rain",filterPoses(null,null,"",setOf("First Rain","Rail Lean"),prop=Prop.Umbrella).single().name)
    }
    @Test fun portraitsMatchWithoutLegs() {
        val portraits=filterPoses(null,null,"close-up",null)
        assertEquals(6,portraits.size)
        assertEquals(portraits,filterPoses(null,Style.Portrait,"",null))
        for(p in portraits) for(mirror in listOf(false,true)) {
            val target=p.target(mirror)
            val tracked=MutableList<Point?>(13) { null }
            tracked[0]=target[0]
            tracked[1]=target[1]
            tracked[12]=target[2]
            if(target.size==4) {
                assertNull(compare(target,p.matchingPoints(tracked)).score)
                tracked[if(mirror) 5 else 4]=target[3]
            }
            assertEquals(100,compare(target,p.matchingPoints(tracked)).score)
            tracked[12]=null
            assertNull(compare(target,p.matchingPoints(tracked)).score)
            assertNull(compare(poses.first().joints,poses.first().matchingPoints(tracked)).score)
        }
    }
    @Test fun flashByLens() {
        assertEquals(listOf(Flash.Off),flashModes(false,false))
        assertEquals(listOf(Flash.Off,Flash.Screen,Flash.Torch),flashModes(true,false))
        assertEquals(listOf(Flash.Off,Flash.Auto,Flash.On,Flash.Torch),flashModes(false,true))
    }
}
