package guide.pose

import kotlin.math.*

const val PERSON_POINTS=5

// MediaPipe's detection order is not stable. Assign subjects by screen position
// after rotation and front-camera reflection, before the frame transform.
fun Pose.observations(bodies:List<List<Point?>>):List<Point?> {
    if(people==1) return matchingPoints(bodies.firstOrNull().orEmpty())
    return bodies.mapNotNull { body ->
        fun center(i:Int):Point? {
            val a=body.getOrNull(i)
            val b=body.getOrNull(i+1)
            if(a==null || b==null) return a ?: b
            return Point((a.x+b.x)/2,(a.y+b.y)/2)
        }
        val shoulders=center(0) ?: return@mapNotNull null
        val hips=center(6) ?: return@mapNotNull null
        listOf(shoulders,hips,center(10),body.getOrNull(4),body.getOrNull(5))
    }.sortedBy { it[1]!!.x }.flatten()
}

fun comparePeople(target:List<Point>,live:List<Point?>):Feedback {
    val count=target.size/PERSON_POINTS
    if(live.size!=target.size) return Feedback(null,"Keep all $count people in view")
    var worst=0f
    var hint=""
    for(i in 0 until count) {
        val start=i*PERSON_POINTS
        val person=if(count==2) (if(i==0) "Left" else "Right") else "Person ${i+1}"
        // One wrist can disappear behind a friend. Missing bodies cannot
        // trigger automatic capture, even when everyone else is aligned.
        if((0..2).any { live[start+it]==null }) return Feedback(null,"$person · show head to feet")
        if(live[start+3]==null && live[start+4]==null) return Feedback(null,"$person · show a hand")
        val expected=(target[start]-target[start+2]).length
        val actual=(live[start]!!-live[start+2]!!).length
        val errors=(0 until PERSON_POINTS).mapNotNull { j ->
            live[start+j]?.let { j to (it-target[start+j]) }
        }
        val (joint,delta)=errors.maxBy { it.second.length }
        val loss=(delta.length*.8f+errors.map { it.second.length }.average().toFloat()*1.5f)*60f/expected
        if(loss>worst) {
            worst=loss
            val direction=if(abs(delta.x)>abs(delta.y)) {
                if(delta.x>0) "left" else "right"
            } else if(delta.y>0) "up" else "down"
            hint="$person · "+when {
                actual<expected*.80f -> "move closer"
                actual>expected*1.20f -> "step back"
                joint>=3 -> "move hand $direction"
                else -> "shift $direction"
            }
        }
    }
    val score=(100-worst).roundToInt().coerceIn(0,100)
    return Feedback(score,if(score>=90) "Great match · hold still" else hint)
}
