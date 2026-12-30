package guide.pose

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

class LibraryState(context:Context) {
    private val prefs=context.getSharedPreferences("library",0)
    var favorites by mutableStateOf(prefs.getStringSet("saved",emptySet()).orEmpty().toSet())
        private set
    fun toggle(name:String) {
        favorites=if(name in favorites) favorites-name else favorites+name
        prefs.edit().putStringSet("saved",favorites).apply()
    }
}

@Composable
fun Heart(saved:Boolean, label:String, modifier:Modifier=Modifier, onClick:()->Unit) {
    IconButton(onClick,modifier) {
        Box(Modifier.size(32.dp).background(Color.White.copy(.88f),CircleShape),contentAlignment=Alignment.Center) {
            Icon(if(saved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                (if(saved)"Unsave " else "Save ")+label,Modifier.size(19.dp),tint=if(saved) Color(0xffff355c) else ink)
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
    val shape=RoundedCornerShape(22.dp)
    Column(Modifier.clip(shape).background(Color.White).clickable(onClick=choose)) {
        Box(Modifier.fillMaxWidth().aspectRatio(.93f).background(Brush.verticalGradient(listOf(Color(a),Color(b))))) {
            if(pose.style!=Style.Portrait) Canvas(Modifier.matchParentSize()) {
                val center=Offset(size.width*.5f,size.height*.91f)
                val radius=size.width*.34f
                scale(1f,.135f,center) {
                    drawCircle(Brush.radialGradient(listOf(Color.Black.copy(.22f),Color.Transparent),center,radius),radius,center)
                }
            }
            Guide(pose,Modifier.fillMaxSize().padding(start=12.dp,end=12.dp,top=12.dp,bottom=16.dp))
            Heart(saved,pose.name,Modifier.align(Alignment.TopEnd),toggle)
        }
        Row(Modifier.fillMaxWidth().padding(start=13.dp,end=10.dp,top=10.dp,bottom=12.dp),verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(pose.name,color=ink,fontWeight=FontWeight.SemiBold,fontSize=16.sp,letterSpacing=(-.35).sp,
                    maxLines=1,overflow=TextOverflow.Ellipsis)
                Text(pose.angle ?: pose.style.label,color=Color(0xff676a74),fontSize=13.sp,letterSpacing=0.sp)
            }
            Icon(Icons.Default.KeyboardArrowRight,null,tint=Color(0xffa1a4ac),modifier=Modifier.size(20.dp))
        }
    }
}

@Composable
private fun Collections(selected:CollectionType?, select:(CollectionType?)->Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min=39.dp).clip(RoundedCornerShape(12.dp))
        .background(Color(0xffe7e8ee)).padding(3.dp)) {
        (listOf(null)+CollectionType.entries).forEach { option ->
            val active=selected==option
            val shape=RoundedCornerShape(9.dp)
            Box(Modifier.weight(1f).then(if(active) Modifier.shadow(2.dp,shape).background(Color.White,shape) else Modifier)
                .clip(shape).clickable { select(option) }.semantics { this.selected=active }.padding(vertical=7.dp),
                contentAlignment=Alignment.Center) {
                Text(option?.name ?: "All poses",fontSize=14.sp,fontWeight=if(active)FontWeight.SemiBold else FontWeight.Medium,
                    letterSpacing=(-.2).sp,color=ink)
            }
        }
    }
}

@Composable
private fun FilterChip(label:String,active:Boolean,select:()->Unit) {
    Box(Modifier.heightIn(min=44.dp).clip(CircleShape).clickable(onClick=select).semantics { selected=active }
        .padding(vertical=5.dp).background(if(active)blue else Color.White,CircleShape)
        .padding(horizontal=15.dp,vertical=7.dp),contentAlignment=Alignment.Center) {
        Text(label,color=if(active)Color.White else ink,fontSize=14.sp,fontWeight=FontWeight.Medium)
    }
}

@Composable
fun Library(library:LibraryState, initialCollection:CollectionType?=null, initialStyle:Style?=null,
            initialProps:Boolean=false, select:(Pose,List<Pose>)->Unit) {
    var collection by rememberSaveable { mutableStateOf(initialCollection) }
    var style by rememberSaveable { mutableStateOf(initialStyle) }
    var propsOnly by rememberSaveable { mutableStateOf(initialProps) }
    var prop by rememberSaveable { mutableStateOf<Prop?>(null) }
    var savedOnly by rememberSaveable { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val focus=LocalFocusManager.current
    val saved=if(savedOnly) library.favorites else null
    val results=remember(collection,style,query,saved,propsOnly,prop) {
        filterPoses(collection,style,query,saved,propsOnly,prop)
    }
    fun chooseStyle(value:Style?) { style=value; propsOnly=false; prop=null }
    fun reset() { collection=null;chooseStyle(null);query="";search=false }
    BackHandler(search || savedOnly) {
        if(search) { query=""; search=false } else { savedOnly=false;reset() }
    }
    Column(Modifier.fillMaxSize().background(paper).imePadding()) {
        Row(Modifier.padding(start=18.dp,end=8.dp,top=8.dp,bottom=12.dp).fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            if(search) {
                val request=remember { FocusRequester() }
                BasicTextField(query,{query=it},Modifier.weight(1f).background(Color(0xffe7e8ee),RoundedCornerShape(13.dp))
                    .focusRequester(request).padding(11.dp),singleLine=true,textStyle=TextStyle(color=ink,fontSize=16.sp),
                    cursorBrush=SolidColor(blue),decorationBox={ field ->
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Icon(Icons.Default.Search,null,tint=Color.Gray,modifier=Modifier.size(20.dp))
                            Spacer(Modifier.width(5.dp))
                            Box {
                                if(query.isEmpty()) Text("Search poses",color=Color.DarkGray,fontSize=16.sp)
                                field()
                            }
                        }
                    })
                LaunchedEffect(Unit) {request.requestFocus()}
                TextButton({search=false;query=""}) {Text("Cancel",color=blue,fontSize=16.sp)}
            } else {
                Text(if(savedOnly)"Favorites" else "Pose Library",Modifier.weight(1f),color=ink,fontSize=32.sp,
                    fontWeight=FontWeight.Bold,letterSpacing=(-1.2).sp)
                IconButton({search=true}) {
                    Icon(Icons.Default.Search,"Search",Modifier.size(39.dp).background(Color.White,CircleShape).padding(8.dp),tint=ink)
                }
                IconButton({savedOnly=!savedOnly;reset()}) {
                    Icon(if(savedOnly)Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        if(savedOnly)"Show library" else "Show favorites",
                        Modifier.size(39.dp).background(Color.White,CircleShape).padding(9.dp),
                        tint=if(savedOnly)Color(0xffff355c) else ink)
                }
            }
        }
        Box(Modifier.padding(horizontal=16.dp)) { Collections(collection) { collection=it } }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal=16.dp,vertical=8.dp),
            horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            FilterChip("All",style==null && !propsOnly) { chooseStyle(null) }
            FilterChip("Props",propsOnly) { style=null; propsOnly=true }
            Style.entries.forEach { option ->
                FilterChip(option.label,style==option) { chooseStyle(option) }
            }
        }
        if(propsOnly) {
            Row(Modifier.fillMaxWidth().padding(start=12.dp,end=12.dp,bottom=8.dp),
                horizontalArrangement=Arrangement.SpaceEvenly) {
                (listOf(null)+Prop.entries).forEach { item ->
                    val active=prop==item
                    Box(Modifier.weight(1f).heightIn(min=44.dp).clip(RoundedCornerShape(12.dp))
                        .clickable { prop=item }.semantics { selected=active },contentAlignment=Alignment.Center) {
                        Text(item?.name ?: "All props",fontSize=14.sp,letterSpacing=0.sp,
                            color=if(active)blue else ink,fontWeight=if(active)FontWeight.Bold else FontWeight.Normal)
                        if(active) Box(Modifier.align(Alignment.BottomCenter).size(32.dp,3.dp).background(blue,CircleShape))
                    }
                }
            }
        }
        if(results.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(top=60.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                val empty=savedOnly && library.favorites.isEmpty()
                Text(if(empty)"No favorites yet" else "No matching poses",color=ink,fontSize=21.sp,fontWeight=FontWeight.Bold)
                if(empty) Text("Tap a heart to save a pose.",color=Color.DarkGray)
                TextButton({reset();savedOnly=false}) {Text("Browse all poses",color=blue)}
            }
        }
        key(collection,style,query,savedOnly,propsOnly,prop) {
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
