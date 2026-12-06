package app.memo.android.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MemoDatabaseTest {
    @Test
    fun recordsSurviveReopeningAndRepeatSaveDoesNotDuplicate() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "memo-test-${UUID.randomUUID()}.db"
        val older = Entry(id = "older", text = "Вчерашняя запись", day = 20_000, createdAt = 1)
        val newer = Entry(id = "newer", text = "Новая запись", day = 20_001, createdAt = 2)

        try {
            val writer = Room.databaseBuilder(context, MemoDatabase::class.java, databaseName).build()
            try {
                writer.entries().insert(newer)
                writer.entries().insert(older)
                writer.entries().insert(newer)
            } finally {
                writer.close()
            }

            val reader = Room.databaseBuilder(context, MemoDatabase::class.java, databaseName).build()
            try {
                assertEquals(listOf(newer, older), reader.entries().observeEntries().first())
            } finally {
                reader.close()
            }
        } finally {
            context.deleteDatabase(databaseName)
        }
    }
}
