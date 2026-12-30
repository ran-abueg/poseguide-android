package guide.pose

import android.content.Context
import androidx.compose.runtime.*
import kotlin.math.min

enum class PhotoRatio(private val portrait:String,private val landscape:String=portrait) {
    Square("1:1"), Portrait("3:4","4:3"), Tall("9:16","16:9"), Full("Full");

    fun label(screen:Float)=if(screen>1f) landscape else portrait

    fun aspect(screen:Float) = when(this) {
        Square -> 1f
        Portrait -> if(screen>1f) 4f/3 else 3f/4
        Tall -> if(screen>1f) 16f/9 else 9f/16
        Full -> screen
    }
}

enum class GridLines(val title:String,val fraction:Float) {
    Off("Off",0f), Thirds("Rule of thirds",1f/3), Golden("Golden ratio",.38196602f)
}

class Framing(context:Context) {
    private val prefs=context.getSharedPreferences("framing",Context.MODE_PRIVATE)
    var ratio by mutableStateOf(PhotoRatio.entries.find { it.name==prefs.getString("ratio",null) } ?: PhotoRatio.Full)
        private set
    var grid by mutableStateOf(GridLines.entries.find { it.name==prefs.getString("grid",null) } ?: GridLines.Off)
        private set
    var showTip by mutableStateOf(prefs.getBoolean("showTip",true))
        private set
    fun toggleTip() {
        showTip=!showTip
        prefs.edit().putBoolean("showTip",showTip).apply()
    }

    var level by mutableStateOf(prefs.getBoolean("level",true))
        private set
    fun toggleLevel() {
        level=!level
        prefs.edit().putBoolean("level",level).apply()
    }

    var burst by mutableStateOf(false)
    var orientationLocked by mutableStateOf(prefs.getBoolean("orientationLocked",false))
        private set
    fun toggleOrientation() {
        orientationLocked=!orientationLocked
        prefs.edit().putBoolean("orientationLocked",orientationLocked).apply()
    }

    var open by mutableStateOf(false)
    var locked by mutableStateOf(false)
    // Keep manual adjustments across lens and aspect switches, but give each
    // newly selected pose its own starting composition.
    private var composition=Placement()
    private var group=false
    private var landscape=false
    fun orient(horizontal:Boolean) {
        val reset=placement==initial && !locked
        landscape=horizontal
        if(reset) placement=initial
    }
    // On long previews the controls float over the image. Start the figure
    // between the tool strip and shutter and keep its full drag range.
    private val initial get()=if(landscape)
        composition.copy(y=.51f+(composition.y-.54f)*.8f,zoom=composition.zoom*.92f)
        else if(ratio==PhotoRatio.Full || ratio==PhotoRatio.Tall)
        composition.copy(y=.48f+(composition.y-.54f)*.8f,zoom=composition.zoom*(if(group) .96f else .81f))
        else composition
    var placement by mutableStateOf(initial)
    fun select(pose:Pose) {
        composition=pose.composition
        group=pose.people>=3
        resetGuide()
    }
    fun resetGuide() {
        placement=initial
        locked=false
    }

    fun select(value:PhotoRatio) {
        val reset=placement==initial && !locked
        ratio=value
        if(reset) placement=initial
        prefs.edit().putString("ratio",value.name).apply()
    }
    fun select(value:GridLines) {
        grid=value
        prefs.edit().putString("grid",value.name).apply()
    }
}

// Positions and gesture pivots are fractions of the active CameraX viewport.
data class Placement(val x:Float=.5f,val y:Float=.54f,val zoom:Float=1f) {
    fun transform(pivot:Point,pan:Point,scale:Float):Placement {
        val next=(zoom*scale).coerceIn(.3f,2.5f)
        fun move(center:Float,anchor:Float,delta:Float)=
            (anchor+(center-anchor)*(next/zoom)+delta).coerceIn(0f,1f)
        return Placement(move(x,pivot.x,pan.x),move(y,pivot.y,pan.y),next)
    }
}

// Canvas and tracking use inverse mappings. The catalog uses 75 x 100 units;
// scale both axes equally in physical pixels, even for a landscape crop.
class GuideFrame(val pose:Pose, val aspect:Float, val placement:Placement) {
    val factor=min(.8f/pose.height,.90f*aspect/pose.width)*placement.zoom
    private val unit=factor/pose.scale

    fun project(p:Point)=Point(placement.x+(p.x-37.5f)*unit/aspect,placement.y+(p.y-54f)*unit)
    fun reference(p:Point)=Point(37.5f+(p.x-placement.x)*aspect/unit,54f+(p.y-placement.y)/unit)

    fun match(target:List<Point>,observed:List<Point?>):Feedback {
        if(target.any { val pt=project(it); pt.x !in 0f..1f || pt.y !in 0f..1f })
            return Feedback(null,"Fit the full guide in frame for matching")
        return compare(target,observed.map { it?.let(::reference) })
    }
}
