package guide.pose

import kotlin.math.*

enum class CollectionType { Female, Male }
enum class Style { Sitting, Leaning, Standing, Floor, Walking }
enum class Sheet {
    Original, Fsit, Msit, Flean, Mlean, Fstreet, Mstreet, Fstudio, Mstudio;
    val file get()=if(this==Original) "mannequins" else name.lowercase()
}

data class Point(val x: Float, val y: Float) {
    operator fun minus(b: Point) = Point(x-b.x,y-b.y)
    val length get() = hypot(x,y)
}

data class Pose(val sheet:Sheet, val collection:CollectionType, val style:Style,
                val name:String, val tip:String, val left:Int, val top:Int,
                val width:Int, val height:Int, val joints:List<Point>, val scale:Float) {
    val keywords = buildString {
        append("$name $tip $style $collection ")
        if (style==Style.Sitting) append("seated sit bench ")
        if (style==Style.Sitting && (sheet==Sheet.Fstudio || sheet==Sheet.Mstudio)) append("chair ")
        if (style==Style.Floor) append("ground sitting ")
        if (collection==CollectionType.Male) append("guy man men") else append("woman women")
    }.lowercase()
    // A reflected guide also swaps anatomical sides. A back-facing subject
    // reverses that ordering again when observed by the detector.
    fun target(mirror:Boolean):List<Point> {
        val swap = mirror xor (name=="Over Shoulder")
        return joints.indices.map { i ->
            val p=joints[if(swap) i xor 1 else i]
            if(mirror) Point(75f-p.x,p.y) else p
        }
    }
}

// Coordinates in a 75 x 100 viewport. Wide floor poses need room at both sides.
fun pose(sheet:Sheet, collection:CollectionType, style:Style, name:String, tip:String,
         left:Int, top:Int, right:Int, bottom:Int, vararg xy:Int):Pose {
    require(xy.size==24)
    val w=right-left
    val h=bottom-top
    val scale=minOf(80f/h,68f/w)
    val joints=xy.toList().chunked(2).map { (x,y) ->
        Point(37.5f+(x-left-w/2f)*scale,54f+(y-top-h/2f)*scale)
    }
    return Pose(sheet,collection,style,name,tip,left,top,w,h,joints,scale)
}

private val links = listOf(0 to 2,1 to 3,2 to 4,3 to 5,6 to 8,7 to 9,8 to 10,9 to 11)
data class Feedback(val score: Int?, val hint: String)

fun compare(target: List<Point>, live: List<Point?>): Feedback {
    val missing=Feedback(null,"Keep your whole body in frame")
    if(live.size!=12) return missing
    val visible=live.indices.filter { live[it]!=null }
    // Allow two occluded extremities, but never score a cropped upper body.
    if(visible.size<10 || !visible.containsAll(listOf(0,1,6,7)) ||
        visible.none { it>=10 } || visible.none { it==4 || it==5 }) return missing
    fun torso(p:List<Point?>) = ((p[0]!!-p[6]!!).length+(p[1]!!-p[7]!!).length)/2
    val ratio=torso(live)/torso(target)
    if(ratio<.68f) return Feedback(null,"Move closer to the camera")
    if(ratio>1.4f) return Feedback(null,"Move farther from the camera")
    val delta=visible.associateWith { live[it]!!-target[it] }
    val error=links.mapNotNull { (a,b) ->
        val u=target[b]-target[a]
        val v=(live[b] ?: return@mapNotNull null)-(live[a] ?: return@mapNotNull null)
        // Foreshortened bones can point straight into the lens.
        if(u.length<3f) return@mapNotNull null
        val cosine=(u.x*v.x+u.y*v.y)/(u.length*v.length).coerceAtLeast(.01f)
        acos(cosine.coerceIn(-1f,1f))/PI
    }
    val (worst,d)=delta.maxBy { it.value.length }
    val loss=error.average()*68+delta.values.map { it.length }.average()*1.5+d.length*.85
    val score=(100-loss).roundToInt().coerceIn(0,100)
    val part=listOf("shoulder","elbow","hand","hip","knee","foot")[worst/2]
    val side=if(target[worst].x<target[worst xor 1].x) "left" else "right"
    val direction=if(abs(d.x)>abs(d.y)) {
        if(d.x>0) "left" else "right"
    } else if(d.y>0) "up" else "down"
    val shift=delta.getValue(6).x+delta.getValue(7).x
    return Feedback(score,when {
        score>=90 -> "Great match · hold still"
        abs(shift)>10 -> if(shift>0) "Shift left in frame" else "Shift right in frame"
        else -> "Move the $side $part $direction"
    })
}
