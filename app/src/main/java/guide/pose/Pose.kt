package guide.pose

import kotlin.math.*

enum class CollectionType { Female, Male, Duo, Group;
    val multi get()=this==Duo || this==Group
}
enum class Series(val label:String,val collection:CollectionType) {
    Couple("Couple",CollectionType.Duo), Besties("Besties",CollectionType.Duo),
    Bros("Bros",CollectionType.Duo), Trio("3 people",CollectionType.Group), Four("4 people",CollectionType.Group)
}
enum class Style { Portrait, Sitting, Leaning, Standing, Floor, Walking;
    val label get()=if(this==Portrait) "Close-up" else name
}
enum class Prop { Handbag, Phone, Umbrella }
enum class Sheet {
    Original, Fsit, Msit, Flean, Mlean, Fstreet, Mstreet, Fstudio, Mstudio, Fprops, Mprops, Fdaily, Portraits, Duos, Pairs, Heart, Groups;
    val file get()=if(this==Original) "mannequins" else name.lowercase()
}

data class Point(val x: Float, val y: Float) {
    operator fun minus(b: Point) = Point(x-b.x,y-b.y)
    val length get() = hypot(x,y)
}

data class Pose(val sheet:Sheet, val collection:CollectionType, val style:Style,
                val name:String, val tip:String, val left:Int, val top:Int,
                val width:Int, val height:Int, val joints:List<Point>, val scale:Float,
                val props:Set<Prop> = emptySet(), val angle:String?=null,
                val composition:Placement=Placement(), val rearView:Boolean=false,
                val series:Series?=null) {
    val people=if(collection.multi) joints.size/PERSON_POINTS else 1
    val keywords = buildString {
        append("$name $tip $style $collection ")
        if(series!=null) append("$series ${series.label} friends $people people ")
        if(people==2) append("pair two ")
        if(style==Style.Portrait) append("close-up close up closeup face headshot ")
        if(props.isNotEmpty()) append("props ${props.joinToString(" ")} ")
        if(angle!=null) append("$angle ")
        if (style==Style.Sitting) append("seated sit bench ")
        if (style==Style.Sitting && (sheet==Sheet.Fstudio || sheet==Sheet.Mstudio)) append("chair ")
        if (style==Style.Floor) append("ground sitting ")
    }.lowercase()
    // Full-body guides use twelve paired joints. Portraits use two
    // shoulders, the nose and, for hand gestures, the wrist nearest the face.
    fun matchingPoints(tracked:List<Point?>):List<Point?> {
        if(style!=Style.Portrait) return tracked.take(12)
        val nose=tracked.getOrNull(12)
        return buildList {
            add(tracked.getOrNull(0))
            add(tracked.getOrNull(1))
            add(nose)
            if(joints.size==4) {
                val hands=listOfNotNull(tracked.getOrNull(4),tracked.getOrNull(5))
                add(nose?.let { center -> hands.minByOrNull { (it-center).length } })
            }
        }
    }

    // A reflected guide also swaps anatomical sides. A back-facing subject
    // reverses that ordering again when observed by the detector.
    fun target(mirror:Boolean):List<Point> {
        if(people>1) {
            if(!mirror) return joints
            return joints.chunked(PERSON_POINTS).asReversed().flatMap { person ->
                listOf(0,1,2,4,3).map { i -> Point(75f-person[i].x,person[i].y) }
            }
        }
        val swap = mirror xor rearView
        return joints.indices.map { i ->
            val p=joints[if(swap && (style!=Style.Portrait || i<2)) i xor 1 else i]
            if(mirror) Point(75f-p.x,p.y) else p
        }
    }
}

// Coordinates in a 75 x 100 viewport. Wide floor poses need room at both sides.
fun pose(sheet:Sheet, collection:CollectionType, style:Style, name:String, tip:String,
         left:Int, top:Int, right:Int, bottom:Int, vararg xy:Int):Pose {
    require(when {
        collection==CollectionType.Duo -> xy.size==20
        collection==CollectionType.Group -> xy.size==30 || xy.size==40
        style==Style.Portrait -> xy.size==6 || xy.size==8
        else -> xy.size==24
    })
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

private fun comparePortrait(target:List<Point>,live:List<Point?>):Feedback {
    if(live.size!=target.size || live.take(3).any { it==null })
        return Feedback(null,"Keep your face and shoulders in view")
    if(live.last()==null) return Feedback(null,"Bring your hand near your face")
    val points=live.filterNotNull()
    val width=(points[1]-points[0]).length
    val ratio=width/(target[1]-target[0]).length
    if(ratio<.70f) return Feedback(null,"Move closer to the camera")
    if(ratio>1.35f) return Feedback(null,"Move farther from the camera")
    val delta=target.indices.map { points[it]-target[it] }
    val worst=delta.indices.maxBy { delta[it].length }
    val d=delta[worst]
    val score=(100-d.length*1.1-delta.map { it.length }.average()*1.3).roundToInt().coerceIn(0,100)
    val part=listOf("left shoulder","right shoulder","face","hand")[worst]
    val direction=if(abs(d.x)>abs(d.y)) {
        if(d.x>0) "left" else "right"
    } else if(d.y>0) "up" else "down"
    return Feedback(score,if(score>=90) "Great match · hold still" else "Move your $part $direction")
}

fun compare(target: List<Point>, live: List<Point?>): Feedback {
    if(target.size in listOf(10,15,20)) return comparePeople(target,live)
    if(target.size in 3..4) return comparePortrait(target,live)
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
