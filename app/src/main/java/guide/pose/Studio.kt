package guide.pose

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*

internal class EditorSession {
    val history=EditHistory()
    var panel by mutableStateOf(Panel.Crop)
    var crop by mutableStateOf(CropTool.Rotate)
    var smart by mutableStateOf(SmartTool.Relight)
    var tune by mutableStateOf(Tune.Exposure)
    var mark by mutableStateOf(BrushTool.Pen)
    var size by mutableIntStateOf(22)
    var repairSize by mutableIntStateOf(40)
    var color by mutableIntStateOf(-1)
    var grid by mutableStateOf(false)
    var compare by mutableStateOf(false)
    var textAt by mutableStateOf<Offset?>(null)
    var stampDialog by mutableStateOf(false)
    var labels by mutableStateOf(PhotoLabels(null,null))
    var mask by mutableStateOf<Bitmap?>(null)
    var scanning by mutableStateOf(false)
    var scanError by mutableStateOf<String?>(null)
    fun brushSize()=if(panel==Panel.AI) repairSize else size
}

@Composable
private fun EditorHeader(editor:EditorSession,saveEnabled:Boolean,saving:Boolean,close:()->Unit,save:()->Unit) {
    val history=editor.history
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(horizontal=9.dp,vertical=5.dp),
        verticalAlignment=Alignment.CenterVertically) {
        StudioButton(Symbol.Back,"Back",!saving,click=close)
        StudioButton(Symbol.Undo,"Undo",!saving && history.canUndo,click=history::undo)
        StudioButton(Symbol.Redo,"Redo",!saving && history.canRedo,click=history::redo)
        Spacer(Modifier.weight(1f))
        Box(Modifier.size(46.dp).semantics {
            role=Role.Button
            contentDescription="Hold to compare with original"
            onClick { editor.compare=!editor.compare;true }
            selected=editor.compare
        }.pointerInput(Unit) {
            detectTapGestures(onPress={
                editor.compare=true
                try { tryAwaitRelease() } finally { editor.compare=false }
            })
        },contentAlignment=Alignment.Center) {
            Box(Modifier.size(41.dp).background(graphite,CircleShape),contentAlignment=Alignment.Center) {
                Sign(Symbol.Compare,if(editor.compare) gold else Color.White,21.dp)
            }
        }
        val ready=saveEnabled && !saving
        Box(Modifier.height(46.dp).widthIn(min=74.dp).bounce(ready,onClick=save).padding(vertical=2.dp)
            .background(if(ready) gold else graphite,CircleShape).padding(horizontal=12.dp),
            contentAlignment=Alignment.Center) {
            Text(if(saving) "Saving…" else "Save copy",color=if(ready) Color.Black else silver,
                fontWeight=FontWeight.SemiBold,fontSize=13.sp,letterSpacing=(-.3).sp,maxLines=1)
        }
        Box {
            StudioButton(Symbol.More,"More options",!saving) { menu=true }
            DropdownMenu(menu,{ menu=false }) {
                DropdownMenuItem({ Text(if(editor.grid) "Hide crop grid" else "Show crop grid") },
                    { menu=false;editor.grid=!editor.grid;editor.panel=Panel.Crop })
                DropdownMenuItem({ Text("Reset all edits") },{ menu=false;history.apply(Edits()) },
                    enabled=history.value!=Edits())
            }
        }
    }
}

@Composable
internal fun Studio(uri:Uri,close:()->Unit,saved:(GalleryPhoto)->Unit) {
    val context=LocalContext.current
    val editor=remember(uri) { EditorSession() }
    val history=editor.history
    val edit=history.value
    var source by remember(uri) { mutableStateOf<Bitmap?>(null) }
    var preview by remember(uri) { mutableStateOf<Bitmap?>(null) }
    var error by remember(uri) { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var discard by remember { mutableStateOf(false) }
    val scope=rememberCoroutineScope()
    fun leave() {
        if(!saving) {
            if(history.value.changed) discard=true else close()
        }
    }
    BackHandler { leave() }
    LaunchedEffect(uri) {
        try {
            source=withContext(Dispatchers.IO) { loadPhoto(context,uri,1200) }
            editor.labels=withContext(Dispatchers.IO) { readLabels(context,uri) }
        } catch(e:CancellationException) { throw e }
        catch(_:Exception) { if(source==null) error=true }
    }
    val input=source
    // Sequential rendering drops intermediate ruler positions without queuing bitmaps.
    LaunchedEffect(input) {
        if(input!=null) snapshotFlow { history.value.tone() to editor.mask }.collect { (settings,mask) ->
            val result=withContext(Dispatchers.Default) { tonePhoto(input,settings,mask) }
            if(settings==history.value.tone()) preview=result
        }
    }
    LaunchedEffect(editor.panel,input) {
        if(editor.panel==Panel.AI && input!=null && editor.mask==null) {
            editor.scanning=true
            editor.scanError=null
            try {
                editor.mask=withContext(Dispatchers.Default) { detectPeople(context,input) }
                if(editor.mask==null) editor.scanError="No person detected"
            } catch(e:CancellationException) { throw e }
            catch(_:LinkageError) { editor.scanError="Detection unavailable" }
            catch(_:Exception) { editor.scanError="Detection unavailable" }
            finally { editor.scanning=false }
        }
    }
    fun save() {
        // Capture one immutable snapshot at the instant the save button is tapped.
        val snapshot=history.value
        if(saving || source==null || !snapshot.changed) return
        saving=true
        val mask=editor.mask
        scope.launch {
            try {
                val copy=withContext(Dispatchers.IO) { renderCopy(context,uri,snapshot,mask) }
                saved(copy)
                Toast.makeText(context,"Copy saved",Toast.LENGTH_SHORT).show()
            } catch(e:CancellationException) { throw e }
            catch(_:OutOfMemoryError) { Toast.makeText(context,"Not enough memory to save a copy",Toast.LENGTH_LONG).show() }
            catch(e:Exception) {
                android.util.Log.e("PoseGuide","Studio export failed (${e.javaClass.simpleName})")
                Toast.makeText(context,"Couldn’t save a copy. Check storage.",Toast.LENGTH_LONG).show()
            }
            finally { saving=false }
        }
    }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Column(Modifier.fillMaxSize()) {
            EditorHeader(editor,input!=null && edit.changed,saving,::leave,::save)
            if(input==null) {
                Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) {
                    if(error) Text("Photo unavailable",color=Color.White) else CircularProgressIndicator(color=gold)
                }
            } else BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                if(maxWidth>maxHeight && maxWidth>=580.dp) {
                    Row(Modifier.fillMaxSize(),verticalAlignment=Alignment.CenterVertically) {
                        StudioPreview(editor,preview ?: input,input,Modifier.weight(1f).fillMaxHeight().padding(8.dp))
                        Box(Modifier.width(minOf(this@BoxWithConstraints.maxWidth*.5f,416.dp)).verticalScroll(rememberScrollState())) {
                            StudioControls(editor,input)
                        }
                    }
                } else Column(Modifier.fillMaxSize()) {
                    StudioPreview(editor,preview ?: input,input,Modifier.weight(1f).fillMaxWidth().padding(10.dp))
                    Box(Modifier.heightIn(max=this@BoxWithConstraints.maxHeight*.57f).verticalScroll(rememberScrollState())) {
                        StudioControls(editor,input)
                    }
                }
            }
        }
        if(saving) Box(Modifier.matchParentSize().background(Color.Black.copy(.42f))
            .pointerInput(Unit) { awaitPointerEventScope { while(true) awaitPointerEvent().changes.forEach { it.consume() } } },
            contentAlignment=Alignment.Center) { CircularProgressIndicator(color=gold) }
    }
    if(discard) AlertDialog(onDismissRequest={discard=false},title={Text("Discard edits?")},
        text={Text("Your original photo will stay unchanged.")},
        confirmButton={TextButton(close) {Text("Discard")}},
        dismissButton={TextButton({discard=false}) {Text("Keep editing")}})
    if(editor.textAt!=null || editor.stampDialog) {
        val position=editor.textAt
        fun dismiss() { editor.textAt=null;editor.stampDialog=false }
        var text by remember { mutableStateOf(if(position==null) edit.watermark?.label.orEmpty() else "") }
        AlertDialog(onDismissRequest=::dismiss,title={Text(if(position==null) "Custom watermark" else "Add text")},
            text={ OutlinedTextField(text,{text=it.take(90)},singleLine=true,label={Text("Text")}) },
            confirmButton={TextButton({
                if(position==null) history.apply(edit.copy(watermark=Stamp(text.trim(),color=editor.color)))
                else history.apply(edit.copy(stamps=edit.stamps+
                    Mark(BrushTool.Text,listOf(position),editor.color,editor.size,text.trim())))
                dismiss()
            },enabled=text.isNotBlank()) {Text("Add")}},
            dismissButton={ TextButton(::dismiss) { Text("Cancel") } })
    }
}
