package guide.pose

import android.content.*
import android.database.MatrixCursor
import android.net.Uri
import android.provider.MediaStore.Images.Media
import org.junit.Assert.*
import androidx.compose.ui.unit.dp
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowContentResolver

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
class GalleryTest {
    private val first=ContentUris.withAppendedId(Media.EXTERNAL_CONTENT_URI,4L)
    private val second=ContentUris.withAppendedId(Media.EXTERNAL_CONTENT_URI,1L)

    @Test fun sharingGrantsReadAccessToOnlySelectedPhotos() {
        val single=sharePhotos(listOf(first))
        assertEquals(Intent.ACTION_SEND,single.action)
        assertEquals(first,single.clipData!!.getItemAt(0).uri)
        val multiple=sharePhotos(listOf(first,second))
        assertEquals(Intent.ACTION_SEND_MULTIPLE,multiple.action)
        assertEquals(Intent.FLAG_GRANT_READ_URI_PERMISSION,multiple.flags)
        assertEquals(2,multiple.clipData!!.itemCount)
        assertEquals(second,multiple.clipData!!.getItemAt(1).uri)
    }

    @Test fun albumsPersistWithoutDuplicatesAndForgetDeletedFiles() {
        val app=RuntimeEnvironment.getApplication()
        val store=PhotoAlbums(app)
        store.add(" Weekend ",listOf(first,second))
        store.add("weekend",listOf(first))
        store.add("Portraits",listOf(first))
        assertEquals(setOf(first.toString(),second.toString()),PhotoAlbums(app).members["Weekend"])
        store.forget(setOf(first))
        assertEquals(mapOf("Weekend" to setOf(second.toString())),PhotoAlbums(app).members)
    }

    @Test fun savedPrimaryVolumeOpensFromTheGallery() {
        val app=RuntimeEnvironment.getApplication()
        val capture=Uri.parse("content://media/external_primary/images/media/4")
        app.getSharedPreferences("photo_albums",0).edit()
            .putStringSet("Evening",setOf(capture.toString())).commit()
        val album=PhotoAlbums(app)
        val shot=GalleryPhoto(first,1700000000000L)
        assertEquals(listOf(shot),album.resolve(listOf(shot))["Evening"])
        album.forget(setOf(first))
        assertFalse(PhotoAlbums(app).members.containsKey("Evening"))
    }

    @Test fun themeSurvivesReopeningTheApp() {
        val app=RuntimeEnvironment.getApplication()
        assertEquals(Appearance.System,LibraryState(app).appearance)
        for(mode in Appearance.entries) {
            LibraryState(app).setMode(mode)
            assertEquals(mode,LibraryState(app).appearance)
        }
    }

    @Test fun gridSizeIsLimitedByWindowWidth() {
        assertEquals(6,columnLimit(320.dp))
        assertEquals(8,columnLimit(412.dp))
        assertEquals(12,columnLimit(1200.dp))
    }

    @Test fun onlyTimestampedShotsFromTheCaptureDirectory() {
        val collection=Media.EXTERNAL_CONTENT_URI
        val provider=object:ContentProvider() {
            override fun onCreate()=true
            override fun insert(uri:Uri,values:ContentValues?):Uri?=null
            override fun update(uri:Uri,values:ContentValues?,where:String?,args:Array<out String>?)=0
            override fun delete(uri:Uri,where:String?,args:Array<out String>?):Int {
                if(uri==first) return 1
                throw SecurityException("Read-only")
            }
            override fun getType(uri:Uri)="image/jpeg"
            override fun query(uri:Uri,projection:Array<out String>?,selection:String?,
                               args:Array<out String>?,order:String?):MatrixCursor {
                assertEquals(collection,uri)
                assertEquals("Pictures/PoseGuide/",args?.single())
                assertTrue(selection!!.contains(Media.IS_PENDING))
                assertTrue(order!!.contains("${Media.DATE_ADDED} DESC"))
                return MatrixCursor(arrayOf(Media._ID,Media.DISPLAY_NAME)).apply {
                    addRow(arrayOf<Any>(4L,"PoseGuide_1700000000002.jpg"))
                    addRow(arrayOf<Any>(3L,"other.jpg"))
                    addRow(arrayOf<Any>(2L,"PoseGuide_notes.jpg"))
                    addRow(arrayOf<Any>(1L,"PoseGuide_1700000000001.jpg"))
                }
            }
        }
        ShadowContentResolver.registerProviderInternal(collection.authority!!,provider)
        val photos=readCaptures(RuntimeEnvironment.getApplication().contentResolver)
        assertEquals(listOf(4L,1L),photos.map { ContentUris.parseId(it.uri) })
        assertEquals(1700000000002L,photos.first().timestamp)
        val deleted=deletePhotos(RuntimeEnvironment.getApplication().contentResolver,photos.map { it.uri })
        assertEquals(setOf(first),deleted)
    }
}
