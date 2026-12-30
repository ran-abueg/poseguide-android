package guide.pose

import android.content.*
import android.database.MatrixCursor
import android.net.Uri
import android.provider.MediaStore.Images.Media
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowContentResolver

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
class GalleryTest {
    @Test fun onlyTimestampedShotsFromTheCaptureDirectory() {
        val collection=Media.EXTERNAL_CONTENT_URI
        val provider=object:ContentProvider() {
            override fun onCreate()=true
            override fun insert(uri:Uri,values:ContentValues?):Uri?=null
            override fun update(uri:Uri,values:ContentValues?,where:String?,args:Array<out String>?)=0
            override fun delete(uri:Uri,where:String?,args:Array<out String>?)=0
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
        assertEquals(listOf(4L,1L),photos.map { ContentUris.parseId(it) })
    }
}
