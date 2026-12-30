package guide.pose

import android.content.Context
import androidx.compose.animation.core.*
import androidx.compose.animation.Crossfade
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.focus.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

class LibraryState(context:Context) {
    private val prefs=context.getSharedPreferences("library",0)
    var appearance by mutableStateOf(Appearance.entries.firstOrNull {
        it.name==prefs.getString("appearance",null)
    } ?: Appearance.System)
        private set

    fun setMode(mode:Appearance) {
        appearance=mode
        prefs.edit().putString("appearance",mode.name).apply()
    }
    var favorites by mutableStateOf(prefs.getStringSet("saved",emptySet()).orEmpty().toSet())
        private set
    fun toggle(name:String) {
        favorites=if(name in favorites) favorites-name else favorites+name
        prefs.edit().putStringSet("saved",favorites).apply()
    }
}

@Composable
fun Heart(saved:Boolean, label:String, modifier:Modifier=Modifier, onClick:()->Unit) {
    RoundButton(onClick,modifier,dark=false,diameter=32.dp) {
        Box(Modifier.size(32.dp),contentAlignment=Alignment.Center) {
            Crossfade(saved,label="Favorite") { filled ->
                Icon(if(filled) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    (if(filled)"Unsave " else "Save ")+label,Modifier.size(19.dp),tint=if(filled) Color(0xffff355c) else colors.onSurface)
            }
        }
    }
}

private val palettes=listOf(
    0xffddd5fa to 0xffb5aae6, 0xffc7e1f3 to 0xff90b6d8,
    0xffcde9df to 0xff94c3b6, 0xffffdfcc to 0xffe8ae96,
    0xffffe7b6 to 0xfff0c482, 0xffcdd7ff to 0xffa2ace4,
    0xfff6d9e7 to 0xffdcabc2, 0xffcde4ea to 0xff96bbc7
)

@Composable
fun PoseCard(pose:Pose,index:Int,saved:Boolean,toggle:()->Unit,choose:()->Unit) {
    val (a,b)=palettes[index%palettes.size]
    val shape=RoundedCornerShape(24.dp)
    val dark=isNight
    val shadow=if(dark) Color(0xff151725) else Color.White
    val start=lerp(Color(a),shadow,if(dark) .48f else .15f)
    val end=lerp(Color(b),shadow,if(dark) .73f else .05f)
    Column(Modifier.bounce(shape=RoundedCornerShape(24.dp,24.dp,10.dp,10.dp),compact=true,onClick=choose)) {
        Box(Modifier.fillMaxWidth().aspectRatio(.94f).clip(shape)
            .background(Brush.linearGradient(listOf(start,end)))
            .border(1.dp,Color.White.copy(if(dark) .16f else .54f),shape)
            .drawWithCache {
                val light=Brush.radialGradient(listOf(Color.White.copy(if(dark) .14f else .52f),Color.Transparent),
                    Offset(size.width*.30f,size.height*.15f),size.height*.78f)
                onDrawBehind { drawRect(light) }
            }) {
            if(pose.style!=Style.Portrait) Canvas(Modifier.matchParentSize()) {
                val center=Offset(size.width*.5f,size.height*.91f)
                val radius=size.width*.34f
                scale(1f,.135f,center) {
                    drawCircle(Brush.radialGradient(listOf(Color.Black.copy(.22f),Color.Transparent),center,radius),radius,center)
                }
            }
            Guide(pose,Modifier.fillMaxSize().padding(start=10.dp,end=10.dp,top=if(pose.people>1) 23.dp else 12.dp,bottom=13.dp))
            Heart(saved,pose.name,Modifier.align(Alignment.TopEnd),toggle)
        }
        Row(Modifier.fillMaxWidth().padding(start=5.dp,end=3.dp,top=7.dp,bottom=3.dp),verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(pose.name,color=colors.onSurface,fontWeight=FontWeight.SemiBold,fontSize=16.sp,lineHeight=20.sp,letterSpacing=(-.4).sp,
                    maxLines=1,overflow=TextOverflow.Ellipsis)
                Text(pose.series?.label ?: pose.angle ?: pose.style.label,color=colors.onSurfaceVariant,fontSize=13.sp,lineHeight=19.sp,letterSpacing=0.sp)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight,null,tint=colors.onSurfaceVariant.copy(.60f),modifier=Modifier.size(20.dp))
        }
    }
}

@Composable
private fun Collections(selected:CollectionType?, select:(CollectionType?)->Unit) {
    val options=listOf(null)+CollectionType.entries
    val small=LocalConfiguration.current.screenWidthDp<360
    SlidingStrip(options.size,options.indexOf(selected),Modifier.fillMaxWidth().clip(CircleShape)
        .background(colors.onSurface.copy(.075f))
        .border(1.dp,Color.White.copy(if(isNight) .13f else .76f),CircleShape).padding(4.dp).height(40.dp),
        light=true,select={ select(options[it]) }) { i,active ->
        Text(options[i]?.name ?: "All",fontSize=if(small) 12.sp else 14.sp,
            fontWeight=if(active) FontWeight.Bold else FontWeight.Medium,
            maxLines=1,letterSpacing=(-.3).sp,color=if(active)colors.primary else colors.onSurface)
    }
}

@Composable
private fun FilterChip(label:String,active:Boolean,select:()->Unit) {
    Box(Modifier.heightIn(min=46.dp).bounce(onClick=select).semantics { selected=active }
        .padding(vertical=5.dp)
        .background(if(active) colors.primary else Color.Transparent,CircleShape)
        .padding(horizontal=14.dp,vertical=6.dp),contentAlignment=Alignment.Center) {
        Text(label,color=if(active)colors.background else colors.onSurfaceVariant,fontSize=14.sp,fontWeight=FontWeight.Medium)
    }
}

@Composable
fun Library(library:LibraryState, initialCollection:CollectionType?=null, initialStyle:Style?=null,
            initialProps:Boolean=false, photos:()->Unit={}, select:(Pose,List<Pose>)->Unit) {
    var collection by rememberSaveable { mutableStateOf(initialCollection) }
    var style by rememberSaveable { mutableStateOf(initialStyle) }
    var propsOnly by rememberSaveable { mutableStateOf(initialProps) }
    var prop by rememberSaveable { mutableStateOf<Prop?>(null) }
    var series by rememberSaveable { mutableStateOf<Series?>(null) }
    var savedOnly by rememberSaveable { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val focus=LocalFocusManager.current
    val saved=if(savedOnly) library.favorites else null
    val results=remember(collection,style,query,saved,propsOnly,prop,series) {
        filterPoses(collection,style,query,saved,propsOnly,prop,series)
    }
    fun chooseStyle(value:Style?) { style=value; propsOnly=false; prop=null; series=null }
    fun reset() { collection=null;chooseStyle(null);query="";search=false }
    BackHandler(search || savedOnly) {
        if(search) { query=""; search=false } else { savedOnly=false;reset() }
    }
    val dark=isNight
    val compact=LocalConfiguration.current.screenHeightDp<490
    val narrow=LocalConfiguration.current.screenWidthDp<350 || LocalDensity.current.fontScale>1.15f
    Column(Modifier.fillMaxSize().background(colors.background).drawWithCache {
        val haze=Brush.radialGradient(listOf(if(dark) Color(0x503e3b8c) else Color(0x80d6d1ff),Color.Transparent),
            Offset(size.width*.89f,0f),minOf(size.width*.92f,460.dp.toPx()))
        val sky=Brush.radialGradient(listOf(if(dark) Color(0x28215783) else Color(0x56b8eaff),Color.Transparent),
            Offset(0f,100.dp.toPx()),360.dp.toPx())
        onDrawBehind { drawRect(haze);drawRect(sky) }
    }.imePadding()) {
        Row(Modifier.padding(horizontal=16.dp,vertical=if(compact) 4.dp else 13.dp).fillMaxWidth(),
            verticalAlignment=Alignment.CenterVertically) {
            if(search) {
                val request=remember { FocusRequester() }
                BasicTextField(query,{query=it},Modifier.weight(1f).glass()
                    .focusRequester(request).padding(11.dp),singleLine=true,textStyle=MaterialTheme.typography.bodyLarge.copy(color=colors.onSurface,fontSize=16.sp),
                    cursorBrush=SolidColor(colors.primary),decorationBox={ field ->
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Icon(Icons.Default.Search,null,tint=Color.Gray,modifier=Modifier.size(20.dp))
                            Spacer(Modifier.width(5.dp))
                            Box {
                                if(query.isEmpty()) Text("Search poses",color=colors.onSurfaceVariant,fontSize=16.sp)
                                field()
                            }
                        }
                    })
                LaunchedEffect(Unit) {request.requestFocus()}
                TextButton({search=false;query=""}) {Text("Cancel",color=colors.primary,fontSize=16.sp)}
            } else {
                Column(Modifier.weight(1f).padding(start=3.dp)) {
                    Text(if(savedOnly)"Saved" else "Library",color=colors.onSurface,
                        fontSize=when {
                            LocalConfiguration.current.screenWidthDp<350 -> 23.sp
                            compact || LocalConfiguration.current.screenWidthDp<365 -> 28.sp
                            else -> 34.sp
                        },maxLines=1,
                        fontWeight=FontWeight.Bold,letterSpacing=(-1.4).sp)
                    if(!compact) Text(if(results.size==1) "1 pose" else "${results.size} poses",
                        fontSize=13.sp,lineHeight=17.sp,color=colors.onSurfaceVariant,letterSpacing=0.sp)
                }
                Row(Modifier.glass().padding(horizontal=if(narrow) 0.dp else 2.dp),verticalAlignment=Alignment.CenterVertically) {
                    IconButton({search=true},Modifier.width(if(narrow) 42.dp else 48.dp)) {
                        Icon(Icons.Default.Search,"Search",Modifier.size(23.dp),tint=colors.onSurface)
                    }
                    IconButton({savedOnly=!savedOnly;reset()},Modifier.width(if(narrow) 42.dp else 48.dp)) {
                        Icon(if(savedOnly)Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            if(savedOnly)"Show library" else "Show favorites",Modifier.size(21.dp),
                            tint=if(savedOnly)Color(0xffff355c) else colors.onSurface)
                    }
                    IconButton(photos,Modifier.width(if(narrow) 42.dp else 48.dp)) { GlyphIcon(Glyph.Photos,"Open photos",colors.onSurface) }
                    Box(Modifier.size(1.dp,18.dp).background(colors.onSurface.copy(.14f)))
                    AppearanceMenu(library)
                }
            }
        }
        Box(Modifier.padding(horizontal=14.dp)) {
            Collections(collection) {
                if(it!=collection && (it?.multi==true || collection?.multi==true)) chooseStyle(null)
                collection=it
            }
        }
        key(collection?.takeIf { it.multi }) {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal=16.dp,vertical=if(compact) 1.dp else 6.dp),
                horizontalArrangement=Arrangement.spacedBy(2.dp)) {
                FilterChip("All",style==null && !propsOnly && series==null) { chooseStyle(null) }
                if(collection?.multi==true) {
                    Series.entries.filter { it.collection==collection }.forEach { item ->
                        FilterChip(item.label,series==item) { series=item }
                    }
                } else {
                    FilterChip("Props",propsOnly) { style=null; propsOnly=true }
                    Style.entries.forEach { option ->
                        FilterChip(option.label,style==option) { chooseStyle(option) }
                    }
                }
            }
        }
        if(propsOnly) {
            Row(Modifier.fillMaxWidth().padding(start=12.dp,end=12.dp,bottom=8.dp),
                horizontalArrangement=Arrangement.SpaceEvenly) {
                (listOf(null)+Prop.entries).forEach { item ->
                    val active=prop==item
                    Box(Modifier.weight(1f).heightIn(min=44.dp).bounce { prop=item }.semantics { selected=active },contentAlignment=Alignment.Center) {
                        Text(item?.name ?: "All props",fontSize=14.sp,letterSpacing=0.sp,
                            color=if(active)colors.primary else colors.onSurface,fontWeight=if(active)FontWeight.Bold else FontWeight.Normal)
                        if(active) Box(Modifier.align(Alignment.BottomCenter).size(32.dp,3.dp).background(colors.primary,CircleShape))
                    }
                }
            }
        }
        if(results.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(top=60.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                val empty=savedOnly && library.favorites.isEmpty()
                Text(if(empty)"No favorites yet" else "No matching poses",color=colors.onSurface,fontSize=21.sp,fontWeight=FontWeight.Bold)
                if(empty) Text("Tap a heart to save a pose.",color=colors.onSurfaceVariant)
                TextButton({reset();savedOnly=false}) {Text("Browse all poses",color=colors.primary)}
            }
        }
        key(collection,style,query,savedOnly,propsOnly,prop,series) {
            val columns=(LocalConfiguration.current.screenWidthDp / 200).coerceAtLeast(2)
            LazyVerticalGrid(GridCells.Fixed(columns),contentPadding=PaddingValues(start=16.dp,end=16.dp,bottom=18.dp),
                horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
                itemsIndexed(results,key={_,p->p.name}) { i,p ->
                    PoseCard(p,i,p.name in library.favorites,{library.toggle(p.name)}) {
                        focus.clearFocus()
                        select(p,results)
                    }
                }
            }
        }
    }
}
