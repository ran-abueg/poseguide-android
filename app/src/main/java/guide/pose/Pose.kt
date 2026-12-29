package guide.pose

import kotlin.math.*

data class Point(val x: Float, val y: Float) {
    operator fun minus(b: Point) = Point(x-b.x,y-b.y)
    val length get() = hypot(x,y)
}

// Source rectangles and anatomical landmarks share the original artwork's pixel grid.
// The camera fits each crop between 13% and 95% of the preview height.
data class Pose(val name: String, val tip: String, val left:Int, val top:Int,
                val width:Int, val height:Int, val joints: List<Point>)
private fun pose(name:String, tip:String, left:Int, top:Int, right:Int, bottom:Int, vararg xy:Int):Pose {
    val scale = 82f/(bottom-top)
    val joints=xy.toList().chunked(2).map { (x,y) ->
        Point(37.5f+(x-(left+right)/2f)*scale,13+(y-top)*scale)
    }
    return Pose(name,tip,left,top,right-left,bottom-top,joints)
}

val poses = listOf(
    pose("Soft Lean","Sit sideways and cross one knee",19,50,435,600,
        147,183,242,189,132,275,268,274,99,371,288,280,175,347,217,353,304,309,288,357,368,461,306,532),
    pose("Rail Lean","Rest both hands on a rail and cross your ankles",438,1,812,607,
        566,109,670,109,546,192,700,194,506,261,743,261,602,252,663,252,645,381,633,381,686,543,611,543),
    pose("Cozy Cross","Fold your arms and shift your weight",945,1,1185,607,
        991,113,1091,110,993,169,1100,168,1092,149,1007,147,993,254,1052,250,1001,377,1084,376,1010,546,1141,546),
    pose("Strong Stance","Rest both hands on your hips",65,611,372,1248,
        151,741,284,742,99,807,339,806,148,874,290,872,183,908,253,908,163,1035,273,1034,128,1191,303,1192),
    pose("Neck Tilt","Touch your neck and soften one knee",489,610,738,1248,
        561,737,678,747,551,757,698,832,604,703,709,922,588,901,649,901,566,1036,657,1037,540,1188,660,1190),
    pose("Easy Stride","Step forward with relaxed shoulders",917,608,1151,1249,
        973,742,1096,746,948,832,1114,836,943,901,1125,924,1001,900,1069,904,1001,1025,1047,1015,1009,1156,1035,1190)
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
