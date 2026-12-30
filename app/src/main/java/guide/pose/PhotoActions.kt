package guide.pose

import android.content.ClipData
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.*
import java.time.Instant
import java.time.ZoneId

internal data class GalleryPhoto(val uri:Uri,val timestamp:Long) {
    val date=Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
}

// CameraX may return the primary volume, while the gallery queries all external images.
// Keep the original URI for display and file operations, normalize only the membership key.
internal fun albumId(uri:String)=uri.replaceFirst(
    "content://media/external_primary/images/media/", "content://media/external/images/media/"
)

// Album membership references the original capture. No files are moved or copied.
internal class PhotoAlbums(context:Context) {
    private val prefs=context.getSharedPreferences("photo_albums",Context.MODE_PRIVATE)
    var members by mutableStateOf(prefs.all.keys.associateWith { key ->
        prefs.getStringSet(key,null).orEmpty().map(::albumId).toSet()
    })
        private set

    fun resolve(photos:List<GalleryPhoto>):Map<String,List<GalleryPhoto>> {
        val indexed=photos.associateWith { albumId(it.uri.toString()) }
        return members.toSortedMap(String.CASE_INSENSITIVE_ORDER).mapValues { (_,ids) ->
            photos.filter { indexed[it] in ids }
        }.filterValues { it.isNotEmpty() }
    }

    fun add(title:String,photos:Collection<Uri>):String {
        val name=members.keys.firstOrNull { it.equals(title.trim(),ignoreCase=true) } ?: title.trim()
        require(name.isNotEmpty() && photos.isNotEmpty())
        val updated=members[name].orEmpty()+photos.map { albumId(it.toString()) }
        prefs.edit().putStringSet(name,updated).apply()
        members=members+(name to updated)
        return name
    }

    fun forget(deleted:Set<Uri>) {
        val ids=deleted.mapTo(mutableSetOf()) { albumId(it.toString()) }
        val edit=prefs.edit()
        members=members.mapValues { (name,old) ->
            (old-ids).also { remaining ->
                if(remaining.isEmpty()) edit.remove(name)
                else if(remaining!=old) edit.putStringSet(name,remaining)
            }
        }.filterValues { it.isNotEmpty() }
        edit.apply()
    }
}

internal fun sharePhotos(photos:List<Uri>):Intent {
    require(photos.isNotEmpty())
    return Intent().apply {
        type="image/jpeg"
        if(photos.size==1) {
            action=Intent.ACTION_SEND
            putExtra(Intent.EXTRA_STREAM,photos.first())
        } else {
            action=Intent.ACTION_SEND_MULTIPLE
            putParcelableArrayListExtra(Intent.EXTRA_STREAM,ArrayList(photos))
        }
        clipData=ClipData.newRawUri("PoseGuide",photos.first()).apply {
            photos.drop(1).forEach { addItem(ClipData.Item(it)) }
        }
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}

// Only remove successful deletions from the UI. A file may have disappeared
// or become inaccessible between reading the grid and confirming the dialog.
internal fun deletePhotos(resolver:ContentResolver,photos:Collection<Uri>):Set<Uri> =
    photos.filterTo(mutableSetOf()) { uri ->
        try { resolver.delete(uri,null,null)>0 }
        catch(_:RuntimeException) { false }
    }
