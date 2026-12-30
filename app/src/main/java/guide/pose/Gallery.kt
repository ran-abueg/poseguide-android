package guide.pose

import android.content.ContentResolver
import android.content.ContentUris
import android.net.Uri
import android.os.Build
import android.provider.MediaStore.Images.Media
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// CameraX stores JPEGs in MediaStore. Older devices have no RELATIVE_PATH.
// Keep only our timestamped captures and never request general photo access.
private val captureName=Regex("""PoseGuide_[0-9]{13}\.jpg""")
internal fun readCaptures(resolver:ContentResolver):List<GalleryPhoto> {
    val collection=Media.EXTERNAL_CONTENT_URI
    val filter=if(Build.VERSION.SDK_INT>=29)
        "${Media.RELATIVE_PATH} = ? AND ${Media.IS_PENDING} = 0" to arrayOf("Pictures/PoseGuide/")
    else "${Media.DISPLAY_NAME} LIKE ?" to arrayOf("PoseGuide%.jpg")
    return buildList {
        resolver.query(collection,arrayOf(Media._ID,Media.DISPLAY_NAME),filter.first,filter.second,
            "${Media.DATE_ADDED} DESC, ${Media._ID} DESC")?.use { cursor ->
            while(cursor.moveToNext()) {
                val name=cursor.getString(1).orEmpty()
                if(captureName.matches(name)) {
                    val timestamp=name.substringAfter('_').substringBefore('.').toLong()
                    add(GalleryPhoto(ContentUris.withAppendedId(collection,cursor.getLong(0)),timestamp))
                }
            }
        } ?: error("Gallery unavailable")
    }
}

@Composable
internal fun PhotoDock(latest:Uri?,incoming:Uri?,aspect:Float,landscape:Boolean,
                       enabled:Boolean,open:()->Unit,finished:()->Unit) {
    val shape=RoundedCornerShape(14.dp)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val left=if(landscape) 12.dp else maxOf(18.dp,(maxWidth-460.dp)/2+18.dp)
        val bottom=if(landscape) 8.dp else 35.dp
        Box(Modifier.align(Alignment.BottomStart).padding(start=left,bottom=bottom)
            .size(48.dp).bounce(enabled,shape,onClick=open).glass(shape,dark=true)
            .semantics { contentDescription="Open PoseGuide photos" },contentAlignment=Alignment.Center) {
            if(latest==null) GlyphIcon(Glyph.Photos,null,Color.White)
            else AsyncImage(latest,null,Modifier.fillMaxSize().padding(2.dp).clip(RoundedCornerShape(12.dp)),
                contentScale=ContentScale.Crop)
        }
        if(incoming!=null) key(incoming) {
            val progress=remember { Animatable(0f) }
            var loaded by remember { mutableStateOf(false) }
            val context=LocalContext.current
            val request=remember { ImageRequest.Builder(context).data(incoming).size(900).build() }
            val done by rememberUpdatedState(finished)
            LaunchedEffect(loaded) {
                if(loaded) {
                    delay(135)
                    progress.animateTo(1f,tween(460,easing=FastOutSlowInEasing))
                } else delay(2000)
                done()
            }
            val t=progress.value
            val w=minOf(maxWidth,maxHeight*aspect)*.72f
            val h=w/aspect
            Box(Modifier.offset(lerp((maxWidth-w)/2,left,t),lerp((maxHeight-h)/2,maxHeight-bottom-48.dp,t))
                .size(lerp(w,48.dp,t),lerp(h,48.dp,t)).alpha(if(loaded) 1f else 0f)
                .shadow(12.dp,shape).background(Color.White).padding(2.dp).clip(RoundedCornerShape(12.dp))) {
                AsyncImage(request,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop,
                    onSuccess={ loaded=true },onError={ done() })
            }
        }
    }
}

@Composable
internal fun PhotoViewer(photos:List<Uri>,initial:Int,title:String="Photos",
                         created:(GalleryPhoto)->Unit={},close:()->Unit) {
    val pager=rememberPagerState(initialPage=initial) { photos.size }
    val scope=rememberCoroutineScope()
    val context=LocalContext.current
    val best=remember { BestTakes(context) }
    var editing by remember { mutableStateOf<Uri?>(null) }
    editing?.let { uri ->
        Studio(uri,{ editing=null }) { copy ->
            editing=null
            created(copy)
        }
        return
    }
    Column(Modifier.fillMaxSize().background(colors.background),horizontalAlignment=Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=4.dp),
            verticalAlignment=Alignment.CenterVertically) {
            RoundButton(close,dark=false) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft,"Back to photos",tint=colors.onSurface) }
            Text(title,Modifier.weight(1f).padding(start=8.dp),color=colors.onSurface,
                fontWeight=FontWeight.SemiBold,fontSize=18.sp,maxLines=1,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            Text("${pager.currentPage+1} / ${photos.size}",
                Modifier.padding(end=6.dp),color=colors.onSurfaceVariant,fontSize=13.sp)
            TextButton(onClick={ editing=photos.getOrNull(pager.currentPage) },
                enabled=!pager.isScrollInProgress,colors=ButtonDefaults.textButtonColors(containerColor=colors.surfaceVariant)) {
                Icon(Icons.Default.Edit,null,Modifier.size(16.dp))
                Text(" Studio",fontSize=14.sp)
            }
        }
        HorizontalPager(pager,Modifier.weight(1f),pageSpacing=12.dp,key={photos[it].toString()}) { i ->
            var unavailable by remember(photos[i]) { mutableStateOf(false) }
            Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) {
                if(unavailable) Text("Photo unavailable",color=colors.onSurface)
                else AsyncImage(photos[i],"Photo ${i+1}",Modifier.fillMaxSize(),
                    contentScale=ContentScale.Fit,onError={ unavailable=true })
                best.score(photos[i])?.let { score ->
                    Text("★  Best Take  ·  $score%",Modifier.align(Alignment.TopCenter).padding(8.dp)
                        .background(Color.Black.copy(.7f),CircleShape).padding(horizontal=14.dp,vertical=6.dp),
                        fontSize=13.sp,color=yellow)
                }
            }
        }
        val strip=rememberLazyListState(initialFirstVisibleItemIndex=initial)
        LaunchedEffect(pager.settledPage) {
            strip.animateScrollToItem(pager.settledPage)
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            LazyRow(Modifier.fillMaxWidth(),state=strip,horizontalArrangement=Arrangement.spacedBy(6.dp),
                contentPadding=PaddingValues(horizontal=maxOf(0.dp,(maxWidth-48.dp)/2),vertical=10.dp)) {
                itemsIndexed(photos,key={ _,uri -> uri.toString() }) { i,uri ->
                    val active=pager.currentPage==i
                    val shape=RoundedCornerShape(10.dp)
                    AsyncImage(uri,"Show photo ${i+1}",Modifier.size(48.dp).bounce(shape=shape) {
                        scope.launch { pager.animateScrollToPage(i) }
                    }.semantics { selected=active }.border(2.dp,if(active) colors.primary else Color.Transparent,shape)
                        .alpha(if(active) 1f else .66f),contentScale=ContentScale.Crop)
                }
            }
        }
    }
}
