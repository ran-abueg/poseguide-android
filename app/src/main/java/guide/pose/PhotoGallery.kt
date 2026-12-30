package guide.pose

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
internal fun PhotoGallery(photos:List<GalleryPhoto>?,failed:Boolean,
                          removed:(Set<Uri>)->Unit={},close:()->Unit) {
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    val store=remember { PhotoAlbums(context) }
    val albums=remember(photos,store.members) {
        store.members.toSortedMap(String.CASE_INSENSITIVE_ORDER).mapValues { (_,ids) ->
            photos.orEmpty().filter { it.uri.toString() in ids }
        }.filterValues { it.isNotEmpty() }
    }
    var albumTab by rememberSaveable { mutableStateOf(false) }
    var album by rememberSaveable { mutableStateOf<String?>(null) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var oldest by rememberSaveable { mutableStateOf(false) }
    var columns by rememberSaveable { mutableIntStateOf(4) }
    var opened by remember { mutableStateOf<Uri?>(null) }
    var selected by remember { mutableStateOf(emptySet<Uri>()) }
    var adding by remember { mutableStateOf(false) }
    var confirming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    val showAlbums=albumTab && album==null && !searching
    val visible=remember(photos,albums,album,query,oldest) {
        val base=if(album==null) photos.orEmpty() else albums[album].orEmpty()
        val term=query.trim()
        val matches=if(term.isBlank()) base else {
            val today=LocalDate.now()
            val formatter=DateTimeFormatter.ofPattern("EEEE MMMM d yyyy")
            val albumIds=albums.filterKeys { it.contains(term,true) }.values.flatten().toSet()
            base.filter {
                it in albumIds || dayTitle(it.date,today).contains(term,true) ||
                    it.date.toString().contains(term) || it.date.format(formatter).contains(term,true)
            }
        }
        if(oldest) matches.reversed() else matches
    }
    val uris=remember(visible) { visible.map { it.uri } }
    val grid=key(album,query,oldest) { rememberLazyGridState() }
    LaunchedEffect(uris) {
        selected=selected.intersect(uris.toSet())
        if(selected.isEmpty() && !deleting) { adding=false; confirming=false }
        if(opened !in uris) opened=null
        if(album!=null && photos!=null && album !in albums) album=null
    }
    val choosing=selected.isNotEmpty()
    fun toast(message:String)=Toast.makeText(context,message,Toast.LENGTH_SHORT).show()
    fun exit() {
        when {
            deleting -> Unit
            opened!=null -> opened=null
            choosing -> selected=emptySet()
            searching -> { searching=false; query="" }
            album!=null -> album=null
            albumTab -> albumTab=false
            else -> close()
        }
    }
    BackHandler { exit() }
    val index=if(opened==null) -1 else uris.indexOf(opened)
    if(index>=0) {
        PhotoViewer(uris,index) { opened=null }
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        val maximum=columnLimit(maxWidth)
        val count=columns.coerceIn(2,maximum)
        val compact=maxHeight<500.dp
        val title=when {
            choosing -> if(selected.size==1) "1 item selected" else "${selected.size} items selected"
            showAlbums -> "Albums"
            else -> album ?: "Photos"
        }
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal=10.dp,vertical=3.dp),
                verticalAlignment=Alignment.CenterVertically) {
                IconButton(::exit) {
                    Icon(Icons.Default.Close,if(choosing) "Cancel selection" else "Back",tint=Color.White)
                }
                if(searching && !choosing) {
                    val focus=remember { FocusRequester() }
                    OutlinedTextField(query,{query=it},singleLine=true,placeholder={Text("Date or album")},
                        shape=CircleShape,modifier=Modifier.weight(1f).focusRequester(focus))
                    LaunchedEffect(Unit) { focus.requestFocus() }
                } else if(compact) {
                    Text(title,Modifier.weight(1f),fontSize=21.sp,maxLines=1,
                        overflow=TextOverflow.Ellipsis,color=Color.White)
                } else Spacer(Modifier.weight(1f))
                if(choosing) {
                    TextButton({ selected=if(selected.size==uris.size) emptySet() else uris.toSet() },
                        colors=ButtonDefaults.textButtonColors(containerColor=Color(0xff29292d))) {
                        Text(if(selected.size==uris.size) "Deselect all" else "Select all",color=Color.White)
                    }
                } else if(!showAlbums) {
                    var menu by remember { mutableStateOf(false) }
                    Box {
                        IconButton({ menu=true }) { GlyphIcon(Glyph.Adjust,"Grid size and sort",Color.White) }
                        DropdownMenu(menu,{menu=false}) {
                            DropdownMenuItem({Text("Smaller photos")},{columns=count+1;menu=false},enabled=count<maximum)
                            DropdownMenuItem({Text("Larger photos")},{columns=count-1;menu=false},enabled=count>2)
                            DropdownMenuItem({Text("Reset to 4 columns")},{columns=4;menu=false})
                            HorizontalDivider()
                            DropdownMenuItem({Text(if(oldest)"Newest first" else "Oldest first")},{oldest=!oldest;menu=false})
                        }
                    }
                }
            }
            if(!compact && (!searching || choosing)) Text(title,Modifier.padding(start=22.dp,end=16.dp,top=6.dp,bottom=10.dp),
                color=Color.White,fontWeight=FontWeight.Normal,fontSize=31.sp,lineHeight=38.sp,
                letterSpacing=(-.8).sp,maxLines=1,overflow=TextOverflow.Ellipsis)
            Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center) {
                when {
                    failed && photos.isNullOrEmpty() -> Text("Couldn't load photos. Reopen to retry.",color=Color.White)
                    photos==null -> CircularProgressIndicator(color=Color.White)
                    showAlbums -> AlbumGrid(albums) { album=it }
                    searching && visible.isEmpty() -> Text("No matching photos",color=Color.White)
                    visible.isEmpty() -> Column(horizontalAlignment=Alignment.CenterHorizontally) {
                        GlyphIcon(Glyph.Photos,null,Color.White)
                        Text("No photos yet",Modifier.padding(10.dp),fontSize=20.sp,color=Color.White)
                        TextButton(close) { Text("Take a photo") }
                    }
                    else -> PhotoGrid(visible,count,maximum,grid,selected,{ columns=it },
                        toggle={ selected=if(it in selected) selected-it else selected+it },
                        open={ opened=it })
                }
            }
        }
        if(choosing || !searching) {
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent,Color.Black.copy(.72f))))
                .padding(start=14.dp,end=14.dp,top=16.dp,bottom=if(compact) 8.dp else 18.dp),
                contentAlignment=Alignment.Center) {
                if(choosing) SelectionBar(share={
                    try {
                        context.startActivity(Intent.createChooser(sharePhotos(selected.toList()),"Share photos"))
                    } catch(_:ActivityNotFoundException) { toast("No sharing app available") }
                    catch(_:SecurityException) { toast("Couldn't share these photos") }
                },add={ adding=true },delete={ confirming=true })
                else PhotoNavigation(albumTab,tab={ albumTab=it; album=null },search={ searching=true })
            }
        }
    }
    if(adding && choosing) AlbumDialog(albums.keys.toList(),{ adding=false }) { title ->
        val name=store.add(title,selected)
        toast("Added to $name")
        adding=false
        selected=emptySet()
    }
    if(confirming && choosing) DeleteDialog(selected.size,deleting,{ confirming=false }) {
        if(!deleting) {
            deleting=true
            val targets=selected
            scope.launch {
                val deleted=withContext(Dispatchers.IO) { deletePhotos(context.contentResolver,targets) }
                store.forget(deleted)
                selected=targets-deleted
                if(selected.isNotEmpty()) toast("Couldn't delete ${selected.size} selected")
                removed(deleted)
                confirming=false
                deleting=false
            }
        }
    }
}
