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

private val dockColor=Color(0xff242427)
private val highlight=Color(0xff444448)

@Composable
private fun RowScope.DockButton(label:String,icon:ImageVector?=null,glyph:Glyph=Glyph.Photos,active:Boolean=false,action:()->Unit) {
    Column(Modifier.weight(1f).height(54.dp).bounce(onClick=action)
        .background(if(active) highlight else Color.Transparent,CircleShape),
        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
        if(icon!=null) Icon(icon,null,tint=Color.White,modifier=Modifier.size(22.dp))
        else GlyphIcon(glyph,null,Color.White)
        Text(label,fontSize=12.sp,lineHeight=16.sp,letterSpacing=0.sp,color=Color.White,maxLines=1)
    }
}

@Composable
internal fun PhotoNavigation(albums:Boolean,tab:(Boolean)->Unit,search:()->Unit) {
    Row(Modifier.widthIn(max=300.dp).fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        Row(Modifier.weight(1f).background(dockColor,CircleShape).padding(4.dp)) {
            DockButton("Photos",active=!albums) { tab(false) }
            DockButton("Albums",glyph=Glyph.Album,active=albums) { tab(true) }
        }
        Box(Modifier.size(62.dp).background(dockColor,CircleShape).bounce(onClick=search),
            contentAlignment=Alignment.Center) {
            Icon(Icons.Default.Search,"Search photos",Modifier.size(27.dp),tint=Color.White)
        }
    }
}

@Composable
internal fun SelectionBar(share:()->Unit,add:()->Unit,delete:()->Unit) {
    Row(Modifier.widthIn(max=410.dp).fillMaxWidth().background(dockColor,CircleShape)
        .padding(horizontal=6.dp,vertical=5.dp)) {
        DockButton("Share",Icons.Default.Share,action=share)
        DockButton("Add to album",Icons.Default.Add,action=add)
        DockButton("Delete",Icons.Default.Delete,action=delete)
    }
}

@Composable
internal fun AlbumGrid(albums:Map<String,List<GalleryPhoto>>,open:(String)->Unit) {
    if(albums.isEmpty()) {
        Column(Modifier.fillMaxSize().padding(30.dp),verticalArrangement=Arrangement.Center,
            horizontalAlignment=Alignment.CenterHorizontally) {
            GlyphIcon(Glyph.Photos,null,Color.White)
            Text("No albums yet",Modifier.padding(10.dp),fontSize=20.sp,color=Color.White)
            Text("Long-press a photo and tap Add to album.",fontSize=14.sp,color=Color.LightGray)
        }
        return
    }
    LazyVerticalGrid(GridCells.Adaptive(140.dp),contentPadding=PaddingValues(18.dp,14.dp,18.dp,108.dp),
        verticalArrangement=Arrangement.spacedBy(16.dp),horizontalArrangement=Arrangement.spacedBy(14.dp)) {
        albums.forEach { (name,items) ->
            item(key=name) {
                Column(Modifier.bounce(shape=RoundedCornerShape(14.dp),compact=true) { open(name) }) {
                    AsyncImage(items.first().uri,null,Modifier.fillMaxWidth().aspectRatio(1f)
                        .clip(RoundedCornerShape(16.dp)).background(dockColor),contentScale=ContentScale.Crop)
                    Text(name,Modifier.padding(top=8.dp),fontSize=16.sp,fontWeight=FontWeight.Medium,
                        maxLines=1,overflow=TextOverflow.Ellipsis,color=Color.White)
                    Text(items.size.toString(),fontSize=14.sp,color=Color.LightGray)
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
                color=Color.LightGray,fontSize=14.sp)
            names.forEach { album ->
                Text(album,Modifier.fillMaxWidth().clickable { add(album) }.padding(vertical=14.dp),
                    color=Color.White,fontSize=16.sp)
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
            Text(if(deleting) "Deleting…" else "Delete",color=Color(0xffff7474))
        } },dismissButton={ TextButton(dismiss,enabled=!deleting) { Text("Cancel") } })
}
