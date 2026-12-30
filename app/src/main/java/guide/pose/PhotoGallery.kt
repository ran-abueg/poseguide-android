package guide.pose

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
internal fun LibraryGallery(activity:MainActivity,close:()->Unit) {
    var photos by remember { mutableStateOf<List<GalleryPhoto>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    DisposableEffect(activity) {
        val observer=LifecycleEventObserver { _,event -> if(event==Lifecycle.Event.ON_RESUME) refresh++ }
        activity.lifecycle.addObserver(observer)
        onDispose { activity.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(refresh) {
        try {
            photos=withContext(Dispatchers.IO) { readCaptures(activity.contentResolver) }
            failed=false
        } catch(e:RuntimeException) {
            if(e is CancellationException) throw e
            failed=true
        }
    }
    PhotoGallery(photos,failed,created={ photos=listOf(it)+photos.orEmpty() },removed={ removed ->
        photos=photos?.filterNot { it.uri in removed }
        refresh++
    },close=close)
}

@Composable
internal fun PhotoGallery(photos:List<GalleryPhoto>?,failed:Boolean,
                          removed:(Set<Uri>)->Unit={},created:(GalleryPhoto)->Unit={},close:()->Unit) {
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    val store=remember { PhotoAlbums(context) }
    val albums=remember(photos,store.members) {
        store.resolve(photos.orEmpty())
    }
    var albumTab by rememberSaveable { mutableStateOf(false) }
    var album by rememberSaveable { mutableStateOf<String?>(null) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var oldest by rememberSaveable { mutableStateOf(false) }
    var columns by rememberSaveable { mutableIntStateOf(4) }
    val albumGrid=rememberLazyGridState()
    var showingPhoto by remember { mutableStateOf(false) }
    var origin by remember { mutableStateOf(TransformOrigin.Center) }
    var opened by remember { mutableStateOf<Uri?>(null) }
    var selected by remember { mutableStateOf(emptySet<Uri>()) }
    var adding by remember { mutableStateOf(false) }
    var confirming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    val currentAlbum=album
    val showAlbums=albumTab && currentAlbum==null && !searching
    val visible=remember(photos,albums,album,query,oldest) {
        val base=if(currentAlbum==null) photos.orEmpty() else albums[currentAlbum].orEmpty()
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
    val timeline=key(query,oldest) { rememberLazyGridState() }
    val grid=if(currentAlbum==null) timeline else key(currentAlbum,query,oldest) { rememberLazyGridState() }
    fun openAlbum(name:String) {
        albumTab=true
        album=name
        searching=false
        query=""
        selected=emptySet()
        adding=false
    }
    LaunchedEffect(uris,album,albums,photos!=null) {
        selected=selected.intersect(uris.toSet())
        if(selected.isEmpty() && !deleting) { adding=false; confirming=false }
        if(opened !in uris) { opened=null;showingPhoto=false }
        if(album!=null && photos!=null && album !in albums) album=null
    }
    val choosing=selected.isNotEmpty()
    fun toast(message:String)=Toast.makeText(context,message,Toast.LENGTH_SHORT).show()
    fun exit() {
        when {
            deleting -> Unit
            showingPhoto -> showingPhoto=false
            choosing -> selected=emptySet()
            searching -> { searching=false; query="" }
            album!=null -> album=null
            albumTab -> albumTab=false
            else -> close()
        }
    }
    BackHandler { exit() }
    val index=if(opened==null) -1 else uris.indexOf(opened)
    // Give the album list and each album their own grid and composition.
    key(albumTab,currentAlbum) {
        BoxWithConstraints(Modifier.fillMaxSize().background(colors.background)) {
            val maximum=columnLimit(maxWidth)
            val count=columns.coerceIn(2,maximum)
            val compact=maxHeight<500.dp
            val viewportHeight=with(LocalDensity.current) { maxHeight.toPx() }
            val title=when {
                choosing -> if(selected.size==1) "1 item selected" else "${selected.size} items selected"
                showAlbums -> "Albums"
                else -> currentAlbum ?: "Photos"
            }
            val entrance=remember { Animatable(if(albumTab) 0f else 1f) }
            LaunchedEffect(Unit) { entrance.animateTo(1f,tween(300,easing=LinearOutSlowInEasing)) }
            val behind=if(showingPhoto) Modifier.clearAndSetSemantics {} else Modifier
            Column(Modifier.fillMaxSize().then(behind).graphicsLayer {
                val progress=entrance.value
                alpha=progress
                translationY=(1f-progress)*18.dp.toPx()
                scaleX=.96f+.04f*progress
                scaleY=scaleX
            }) {
                Row(Modifier.fillMaxWidth().padding(horizontal=10.dp,vertical=3.dp),
                    verticalAlignment=Alignment.CenterVertically) {
                    IconButton(::exit) {
                        val up=!choosing && !searching && currentAlbum!=null
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            if(up) "Back to albums" else if(choosing) "Cancel selection" else "Back",tint=colors.onSurface)
                    }
                    if(searching && !choosing) {
                        val focus=remember { FocusRequester() }
                        OutlinedTextField(query,{query=it},singleLine=true,placeholder={Text("Date or album")},
                            shape=CircleShape,modifier=Modifier.weight(1f).focusRequester(focus))
                        LaunchedEffect(Unit) { focus.requestFocus() }
                    } else if(compact) {
                        Text(title,Modifier.weight(1f),fontSize=21.sp,maxLines=1,
                            overflow=TextOverflow.Ellipsis,color=colors.onSurface)
                    } else Spacer(Modifier.weight(1f))
                    if(choosing) {
                        TextButton({ selected=if(selected.size==uris.size) emptySet() else uris.toSet() },
                            colors=ButtonDefaults.textButtonColors(containerColor=colors.surfaceVariant)) {
                            Text(if(selected.size==uris.size) "Deselect all" else "Select all",color=colors.onSurface)
                        }
                    } else if(!showAlbums) {
                        var menu by remember { mutableStateOf(false) }
                        Box {
                            IconButton({ menu=true }) { GlyphIcon(Glyph.Adjust,"Grid size and sort",colors.onSurface) }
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
                    color=colors.onSurface,fontWeight=FontWeight.Bold,fontSize=32.sp,lineHeight=38.sp,
                    letterSpacing=(-1.2).sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center) {
                    when {
                        failed && photos.isNullOrEmpty() -> Text("Couldn't load photos. Reopen to retry.",color=colors.onSurface)
                        photos==null -> CircularProgressIndicator(color=colors.onSurface)
                        showAlbums -> AlbumGrid(albums,albumGrid,::openAlbum)
                        searching && visible.isEmpty() -> Text("No matching photos",color=colors.onSurface)
                        visible.isEmpty() -> Column(horizontalAlignment=Alignment.CenterHorizontally) {
                            GlyphIcon(Glyph.Photos,null,colors.onSurface)
                            Text("No photos yet",Modifier.padding(10.dp),fontSize=20.sp,color=colors.onSurface)
                            TextButton(close) { Text("Go back") }
                        }
                        else -> PhotoGrid(visible,count,maximum,grid,selected,{ columns=it },
                            toggle={ selected=if(it in selected) selected-it else selected+it },
                            open={ uri ->
                                val info=grid.layoutInfo
                                val tile=info.visibleItemsInfo.firstOrNull { it.key==uri.toString() }
                                origin=if(tile==null) TransformOrigin.Center else TransformOrigin(
                                    ((tile.offset.x+tile.size.width/2f)/info.viewportSize.width).coerceIn(0f,1f),
                                    (1f-(info.viewportSize.height-tile.offset.y-tile.size.height/2f)/viewportHeight)
                                        .coerceIn(0f,1f))
                                opened=uri
                                showingPhoto=true
                            })
                    }
                }
            }
            if(choosing || !searching) {
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().then(behind)
                    .background(Brush.verticalGradient(listOf(Color.Transparent,colors.background.copy(.75f))))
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
            AnimatedVisibility(showingPhoto && index>=0,
                enter=fadeIn(tween(150))+scaleIn(tween(315,easing=LinearOutSlowInEasing),
                    initialScale=1f/count,transformOrigin=origin),
                exit=fadeOut(tween(155))+scaleOut(tween(180),targetScale=.87f,transformOrigin=origin)) {
                // Keep the grid mounted so Back returns to the same photo and scroll position.
                Box(Modifier.fillMaxSize().pointerInput(Unit) { awaitPointerEventScope {
                    while(true) awaitPointerEvent()
                } }) {
                    if(index>=0) key(opened) {
                        PhotoViewer(uris,index,currentAlbum ?: "Photos",created={ copy ->
                            currentAlbum?.let { store.add(it,listOf(copy.uri)) }
                            query=""
                            searching=false
                            created(copy)
                            opened=copy.uri
                        }) { showingPhoto=false }
                    }
                }
            }
        }
    }
    if(adding && choosing) AlbumDialog(albums.keys.toList(),{ adding=false }) { title ->
        val name=store.add(title,selected)
        toast("Added to $name")
        openAlbum(name)
    }
    if(confirming && choosing) DeleteDialog(selected.size,deleting,{ confirming=false }) {
        if(!deleting) {
            deleting=true
            val targets=selected
            scope.launch {
                val deleted=withContext(Dispatchers.IO) { deletePhotos(context.contentResolver,targets) }
                store.forget(deleted)
                BestTakes(context).forget(deleted)
                selected=targets-deleted
                if(selected.isNotEmpty()) toast("Couldn't delete ${selected.size} selected")
                removed(deleted)
                confirming=false
                deleting=false
            }
        }
    }
}
