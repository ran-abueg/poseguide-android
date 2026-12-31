package guide.pose

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlin.math.*

@Composable
private fun ControlLine(content:@Composable RowScope.()->Unit) {
    Row(Modifier.fillMaxWidth().height(46.dp).padding(horizontal=12.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween,content=content)
}

@Composable
private fun Tiles(key:Any,content:@Composable RowScope.()->Unit) {
    key(key) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal=8.dp),
            horizontalArrangement=Arrangement.spacedBy(3.dp,Alignment.CenterHorizontally),content=content)
    }
}

@Composable
private fun Note(text:String) {
    Text(text,fontSize=13.sp,letterSpacing=(-.2).sp,color=silver,maxLines=1)
}

@Composable
private fun Chip(text:String,selected:Boolean=false,click:()->Unit) {
    Box(Modifier.height(44.dp).bounce(onClick=click).padding(4.dp).border(1.dp,if(selected) gold else Color(0xff65656a),
        RoundedCornerShape(11.dp)).padding(horizontal=11.dp),contentAlignment=Alignment.Center) {
        Text(text,fontSize=13.sp,fontWeight=FontWeight.Medium,color=if(selected) gold else Color.White,maxLines=1)
    }
}

@Composable
internal fun StudioControls(editor:EditorSession,source:Bitmap) {
    val history=editor.history
    val edit=history.value
    val panel=editor.panel
    Column(Modifier.fillMaxWidth()) {
        when(panel) {
            Panel.Crop -> CropTools(editor,source)
            Panel.Adjust -> {
                val key=editor.tune
                ControlLine {
                    Note(key.name)
                    Chip("Reset",click={history.apply(edit.tune(key,0))})
                }
                PrecisionRuler(key.name,edit.tuning[key] ?: 0,
                    if(key==Tune.Sharpness) 0..100 else -100..100,0,history) {
                    history.update(history.value.tune(key,it))
                }
                Tiles(panel) {
                    for(item in Tune.entries) ToolTile(Symbol.valueOf(item.name),item.name,
                        key==item,item in edit.tuning) { editor.tune=item }
                }
            }
            Panel.Filter -> Filters(editor,source)
            Panel.Watermark -> Watermarks(editor)
            Panel.Markup -> {
                val pen=editor.mark
                ControlLine {
                    if(pen==BrushTool.Blur) Note("Brush over an area to blur")
                    else Palette(editor)
                    if(pen==BrushTool.Text) Note("Tap photo")
                }
                PrecisionRuler("Size",editor.size,4..100,22,history) {editor.size=it}
                Tiles(panel) {
                    for(item in BrushTool.entries.filterNot { it==BrushTool.Erase })
                        ToolTile(Symbol.valueOf(item.name),if(item==BrushTool.Box)"Rectangle" else item.name,pen==item) {
                            editor.mark=item
                        }
                }
            }
            Panel.AI -> SmartTools(editor)
        }
        Spacer(Modifier.height(9.dp))
        PanelBar(panel) { editor.panel=it;editor.compare=false }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun CropTools(editor:EditorSession,photo:Bitmap) {
    val history=editor.history
    val edit=history.value
    val f=edit.frame
    val selected=editor.crop
    val context=LocalContext.current
    val aspect=if(f.turns%2==0) photo.width.toFloat()/photo.height else photo.height.toFloat()/photo.width
    fun change(frame:FramingEdit)=history.apply(edit.copy(frame=frame))
    ControlLine {
        StudioButton(Symbol.Mirror,"Flip horizontally",filled=false) { change(f.flip()) }
        Row(verticalAlignment=Alignment.CenterVertically) {
            Chip("Auto") {
                val straight=straighten(photo)*(if(f.mirror) -1 else 1)
                if(straight==0) Toast.makeText(context,"No tilt detected",Toast.LENGTH_SHORT).show()
                editor.crop=CropTool.Rotate
                change(f.copy(angle=straight))
            }
            if(f!=FramingEdit()) Chip("Reset") { change(FramingEdit()) }
        }
        StudioButton(Symbol.Turn,"Rotate 90 degrees",filled=false) { change(f.turn()) }
    }
    if(selected==CropTool.Aspect) {
        Row(Modifier.height(61.dp).fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal=8.dp),
            verticalAlignment=Alignment.CenterVertically) {
            val ratios=listOf("Free" to null,"Original" to aspect,"1:1" to 1f,"3:4" to .75f,
                "4:5" to .8f,"9:16" to 9f/16,"4:3" to 4f/3,"16:9" to 16f/9)
            for((name,ratio) in ratios) Chip(name,f.ratio==ratio && (name=="Original" || ratio!=aspect)) {
                change(f.aspect(ratio,aspect))
            }
        }
    } else {
        val rotation=selected==CropTool.Rotate
        val value=when(selected) {
            CropTool.Horizontal -> f.horizontal
            CropTool.Vertical -> f.vertical
            else -> f.angle
        }
        PrecisionRuler(selected.name,value,if(rotation) -450..450 else -100..100,0,history,rotation) { v ->
            val frame=history.value.frame
            history.update(history.value.copy(frame=when(selected) {
                CropTool.Horizontal -> frame.copy(horizontal=v)
                CropTool.Vertical -> frame.copy(vertical=v)
                else -> frame.copy(angle=v)
            }))
        }
    }
    Tiles(Panel.Crop) {
        for(item in CropTool.entries) ToolTile(Symbol.valueOf(item.name),
            if(item==CropTool.Aspect)"Aspect ratio" else item.name,selected==item,when(item) {
                CropTool.Aspect -> f.box!=whole
                CropTool.Rotate -> f.angle!=0
                CropTool.Horizontal -> f.horizontal!=0
                CropTool.Vertical -> f.vertical!=0
            }) { editor.crop=item }
    }
}

@Composable
private fun Filters(editor:EditorSession,photo:Bitmap) {
    val history=editor.history
    val edit=history.value
    val thumb=remember(photo) {
        val w=photo.width
        val h=photo.height
        val side=min(w,h)
        Bitmap.createScaledBitmap(Bitmap.createBitmap(photo,(w-side)/2,(h-side)/2,side,side),192,192,true)
    }
    ControlLine {
        Note(edit.look?.title ?: "Choose a filter")
        if(edit.look!=null) Chip("Remove") { history.apply(edit.copy(look=null,strength=80)) }
    }
    if(edit.look!=null) {
        PrecisionRuler("Intensity",edit.strength,0..100,80,history) { history.update(history.value.copy(strength=it)) }
    } else Spacer(Modifier.height(61.dp))
    Tiles(Panel.Filter) {
        for(item in Look.entries) ToolTile(Symbol.Filter,item.title,edit.look==item,preview={
            Canvas(Modifier.fillMaxSize()) {
                drawIntoCanvas {
                    val c=it.nativeCanvas
                    c.save()
                    c.scale(size.width/thumb.width,size.height/thumb.height)
                    drawLook(c,thumb,item,1f)
                    c.restore()
                }
            }
        }) { history.apply(edit.copy(look=item,strength=if(edit.strength==0)80 else edit.strength)) }
    }
}

@Composable
private fun Palette(editor:EditorSession) {
    val palette=listOf(0xffffffff,0xff171717,0xffff525f,0xffffbf26,0xff52e1ae,0xff5191ff)
    Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.widthIn(max=222.dp).horizontalScroll(rememberScrollState())) {
        for((index,value) in palette.withIndex()) {
            val active=editor.color==value.toInt()
            val label=listOf("White","Black","Red","Gold","Mint","Blue")[index]
            Box(Modifier.size(36.dp).bounce {
                editor.color=value.toInt()
                val current=editor.history.value
                if(editor.panel==Panel.Watermark && current.watermark!=null)
                    editor.history.apply(current.copy(watermark=current.watermark.copy(color=editor.color)))
            }.semantics { selected=active;contentDescription=label },contentAlignment=Alignment.Center) {
                Box(Modifier.size(if(active) 28.dp else 22.dp)
                    .border(if(active) 2.dp else 1.dp,if(active) Color.White else Color.Gray,CircleShape)
                    .padding(if(active) 4.dp else 1.dp).background(Color(value),CircleShape))
            }
        }
    }
}

@Composable
private fun Watermarks(editor:EditorSession) {
    val history=editor.history
    val edit=history.value
    val stamp=edit.watermark
    val context=LocalContext.current
    fun set(label:String?) {
        if(label==null) Toast.makeText(context,"This photo has no matching metadata",Toast.LENGTH_SHORT).show()
        else history.apply(edit.copy(watermark=(stamp ?: Stamp(label,color=editor.color)).copy(label=label)))
    }
    ControlLine {
        if(stamp==null) Note("Choose a watermark") else {
            Palette(editor)
            Chip("Remove") { history.apply(edit.copy(watermark=null)) }
        }
    }
    if(stamp!=null) PrecisionRuler("Text size",stamp.size,4..100,36,history) {
        history.update(history.value.copy(watermark=stamp.copy(size=it)))
    } else Box(Modifier.height(61.dp).fillMaxWidth(),contentAlignment=Alignment.Center) {
        Note("Drag on the photo to position it")
    }
    Tiles(Panel.Watermark) {
        ToolTile(Symbol.Text,"Custom",stamp!=null && stamp.label !in listOf("PoseGuide",editor.labels.date,editor.labels.camera)) {
            editor.stampDialog=true
        }
        ToolTile(Symbol.Date,"Date",stamp!=null && stamp.label==editor.labels.date) { set(editor.labels.date) }
        ToolTile(Symbol.Camera,"Camera",stamp!=null && stamp.label==editor.labels.camera) { set(editor.labels.camera) }
        ToolTile(Symbol.Watermark,"PoseGuide",stamp?.label=="PoseGuide") { set("PoseGuide") }
    }
}

@Composable
private fun SmartTools(editor:EditorSession) {
    val history=editor.history
    val edit=history.value
    val key=editor.smart
    val erase=key==SmartTool.Erase
    val person=key==SmartTool.Relight
    ControlLine {
        Note(when {
            erase -> "Brush over a small object"
            editor.scanning -> "Finding people…"
            editor.mask==null -> editor.scanError ?: "Looking for people…"
            person -> "Subject lighting"
            else -> "Background color"
        })
        if(erase && edit.tone().repairs.isNotEmpty()) Chip("Clear") {
            history.apply(edit.copy(stamps=edit.stamps.filterNot { it.tool==BrushTool.Erase }))
        } else if(!erase && editor.mask!=null) Chip("Reset") {
            history.apply(if(person) edit.copy(relight=0) else edit.copy(backdrop=0))
        }
    }
    when {
        erase -> PrecisionRuler("Brush size",editor.repairSize,8..100,40,history) { editor.repairSize=it }
        editor.mask!=null -> PrecisionRuler(key.name,if(person) edit.relight else edit.backdrop,-100..100,0,history) {
            history.update(if(person) history.value.copy(relight=it) else history.value.copy(backdrop=it))
        }
        else -> Box(Modifier.height(61.dp).fillMaxWidth(),contentAlignment=Alignment.Center) {
            if(editor.scanning) CircularProgressIndicator(Modifier.size(22.dp),color=gold,strokeWidth=2.dp)
            else Note("Try Erase or use Adjust for the whole photo")
        }
    }
    Tiles(Panel.AI) {
        for(item in SmartTool.entries) ToolTile(Symbol.valueOf(item.name),if(item==SmartTool.Backdrop)"Background" else item.name,
            item==key,when(item) {
                SmartTool.Relight -> edit.relight!=0
                SmartTool.Backdrop -> edit.backdrop!=0
                SmartTool.Erase -> edit.tone().repairs.isNotEmpty()
            }) { editor.smart=item }
    }
}
