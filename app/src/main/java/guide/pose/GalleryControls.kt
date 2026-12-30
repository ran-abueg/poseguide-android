package guide.pose

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import coil.compose.AsyncImage

private val dockColor:Color @Composable get()=colors.surface
private val highlight:Color @Composable get()=colors.primary.copy(.16f)

@Composable
private fun RowScope.DockButton(label:String,icon:ImageVector?=null,glyph:Glyph=Glyph.Photos,active:Boolean=false,action:()->Unit) {
    val tint=when {
        active -> colors.primary
        icon==Icons.Default.Delete -> colors.error
        else -> colors.onSurface
    }
    Column(Modifier.weight(1f).height(54.dp).bounce(onClick=action)
        .background(if(active) highlight else Color.Transparent,CircleShape),
        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
        if(icon!=null) Icon(icon,null,tint=tint,modifier=Modifier.size(22.dp))
        else GlyphIcon(glyph,null,tint)
        Text(label,fontWeight=FontWeight.Medium,fontSize=11.sp,lineHeight=16.sp,letterSpacing=0.sp,color=tint,maxLines=1)
    }
}

@Composable
internal fun PhotoNavigation(albums:Boolean,tab:(Boolean)->Unit,search:()->Unit) {
    Row(Modifier.widthIn(max=300.dp).fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        Row(Modifier.weight(1f).glass().background(dockColor.copy(.75f),CircleShape).padding(4.dp)) {
            DockButton("Photos",active=!albums) { tab(false) }
            DockButton("Albums",glyph=Glyph.Album,active=albums) { tab(true) }
        }
        Box(Modifier.size(62.dp).glass().background(dockColor.copy(.75f),CircleShape).bounce(onClick=search),
            contentAlignment=Alignment.Center) {
            Icon(Icons.Default.Search,"Search photos",Modifier.size(27.dp),tint=colors.onSurface)
        }
    }
}

@Composable
internal fun SelectionBar(share:()->Unit,add:()->Unit,delete:()->Unit) {
    Row(Modifier.widthIn(max=410.dp).fillMaxWidth().glass().background(dockColor.copy(.75f),CircleShape)
        .padding(horizontal=6.dp,vertical=5.dp)) {
        DockButton("Share",Icons.Default.Share,action=share)
        DockButton("Add to album",Icons.Default.Add,action=add)
        DockButton("Delete",Icons.Default.Delete,action=delete)
    }
}

@Composable
internal fun AlbumGrid(albums:Map<String,List<GalleryPhoto>>,state:LazyGridState,open:(String)->Unit) {
    if(albums.isEmpty()) {
        Column(Modifier.fillMaxSize().padding(30.dp),verticalArrangement=Arrangement.Center,
            horizontalAlignment=Alignment.CenterHorizontally) {
            GlyphIcon(Glyph.Photos,null,colors.onSurface)
            Text("No albums yet",Modifier.padding(10.dp),fontSize=20.sp,color=colors.onSurface)
            Text("Long-press a photo and tap Add to album.",fontSize=14.sp,color=colors.onSurfaceVariant)
        }
        return
    }
    LazyVerticalGrid(GridCells.Adaptive(140.dp),Modifier.fillMaxSize(),state=state,contentPadding=PaddingValues(18.dp,14.dp,18.dp,108.dp),
        verticalArrangement=Arrangement.spacedBy(16.dp),horizontalArrangement=Arrangement.spacedBy(14.dp)) {
        albums.forEach { (name,items) ->
            item(key=name) {
                Column(Modifier.fillMaxWidth().clickable(onClickLabel="Open $name") { open(name) }) {
                    AsyncImage(items.first().uri,null,Modifier.fillMaxWidth().aspectRatio(1f)
                        .clip(RoundedCornerShape(22.dp)).background(dockColor),contentScale=ContentScale.Crop)
                    Text(name,Modifier.padding(top=8.dp),fontSize=16.sp,fontWeight=FontWeight.Medium,
                        maxLines=1,overflow=TextOverflow.Ellipsis,color=colors.onSurface)
                    Text(if(items.size==1) "1 photo" else "${items.size} photos",fontSize=14.sp,color=colors.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
internal fun AlbumDialog(names:List<String>,dismiss:()->Unit,add:(String)->Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest=dismiss,containerColor=dockColor,title={Text("Add to album")},text={
        Column(Modifier.verticalScroll(rememberScrollState())) {
            OutlinedTextField(name,{ name=it.take(48) },singleLine=true,label={ Text("New album name") },
                modifier=Modifier.fillMaxWidth())
            if(names.isNotEmpty()) Text("Or choose an album",Modifier.padding(top=18.dp,bottom=6.dp),
                color=colors.onSurfaceVariant,fontSize=14.sp)
            names.forEach { album ->
                Text(album,Modifier.fillMaxWidth().clickable { add(album) }.padding(vertical=14.dp),
                    color=colors.onSurface,fontSize=16.sp)
            }
        }
    },confirmButton={ TextButton({ add(name.trim()) },enabled=name.isNotBlank()) { Text("Add") } },
        dismissButton={ TextButton(dismiss) { Text("Cancel") } })
}

@Composable
internal fun DeleteDialog(count:Int,deleting:Boolean,dismiss:()->Unit,confirm:()->Unit) {
    val label=if(count==1) "1 photo" else "$count photos"
    AlertDialog(onDismissRequest={ if(!deleting) dismiss() },containerColor=dockColor,
        title={ Text("Delete $label?") },
        text={ Text("This permanently deletes the selected originals from your device and all PoseGuide albums.") },
        confirmButton={ TextButton(confirm,enabled=!deleting) {
            Text(if(deleting) "Deleting…" else "Delete",color=colors.error)
        } },dismissButton={ TextButton(dismiss,enabled=!deleting) { Text("Cancel") } })
}
