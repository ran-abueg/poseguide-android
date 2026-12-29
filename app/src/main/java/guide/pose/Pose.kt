package guide.pose

import kotlin.math.*

data class Point(val x: Float, val y: Float) {
    operator fun minus(b: Point) = Point(x-b.x,y-b.y)
    val length get() = hypot(x,y)
}

// Coordinates in a 75 x 100 portrait frame, ordered from screen left to right.
data class Pose(val name: String, val tip: String, val joints: List<Point>)
fun pose(name: String, tip: String, vararg xy: Int) = Pose(name,tip,
    listOf(Point(28f,29f),Point(47f,29f)) +
    xy.toList().chunked(2).map { Point(it[0].toFloat(),it[1].toFloat()) }.let {
        it.take(4)+listOf(Point(31f,53f),Point(44f,53f))+it.drop(4)
    })

val poses = listOf(
    pose("Open air","Spread both arms and relax your hands",16,34,59,34,5,36,70,36,33,72,41,72,40,91,35,90),
    pose("Side line","Rest one hand on your hip",18,39,49,42,30,50,48,55,28,71,44,72,34,90,48,91),
    pose("Sunrise","Reach up in a wide V",19,19,56,19,11,8,64,8,29,72,46,72,26,91,49,91),
    pose("Easy stance","Relax your arms and widen your stance",25,42,50,42,26,55,49,55,28,72,47,72,23,91,52,91),
    pose("Frame","Point both elbows out, hands at your waist",18,39,57,39,30,49,45,49,31,72,44,72,29,91,46,91),
    pose("Wave","Lift one hand beside your head",26,42,60,28,27,55,60,14,31,72,45,72,30,91,52,91)
)
val links = listOf(0 to 2,1 to 3,2 to 4,3 to 5,6 to 8,7 to 9,8 to 10,9 to 11)
data class Feedback(val score: Int?, val hint: String)

fun compare(target: List<Point>, live: List<Point>): Feedback {
    if (live.size != 12) return Feedback(null,"Show your whole body")
    val span = (live[0]-live[6]).length
    if (span < 16) return Feedback(null,"Step closer")
    if (span > 33) return Feedback(null,"Step back")
    val delta = live.indices.map { live[it]-target[it] }
    val error = links.map { (a,b) ->
        val u = target[b]-target[a]
        val v = live[b]-live[a]
        val cosine = (u.x*v.x+u.y*v.y)/(u.length*v.length).coerceAtLeast(.01f)
        acos(cosine.coerceIn(-1f,1f))/PI
    }
    val worst = delta.indices.maxBy { delta[it].length }
    val d = delta[worst]
    val loss = error.average()*85 + delta.map { it.length }.average()*2 + d.length*1.1
    val score = (100-loss).roundToInt().coerceIn(0,100)
    val part = listOf("shoulder","elbow","hand","hip","knee","foot")[worst/2]
    val side = if (worst%2==0) "left" else "right"
    val direction = if (abs(d.x)>abs(d.y)) {
        if (d.x>0) "left" else "right"
    } else if (d.y>0) "up" else "down"
    return Feedback(score, when {
        score>=90 -> "Great match · hold still"
        abs(delta[6].x+delta[7].x)>10 -> if (delta[6].x+delta[7].x>0) "Shift left in frame" else "Shift right in frame"
        else -> "Move $part on screen $side $direction"
    })
}
