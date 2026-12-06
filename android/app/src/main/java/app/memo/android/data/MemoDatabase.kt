package app.memo.android.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "entries")
data class Entry(
    @PrimaryKey val id: String,
    val text: String,
    val day: Long,
    val createdAt: Long,
)

@Dao
interface EntryDao {
    @Query("SELECT * FROM entries ORDER BY day DESC, createdAt DESC, id DESC")
    fun observeEntries(): Flow<List<Entry>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entry: Entry)
}

@Database(entities = [Entry::class], version = 1)
abstract class MemoDatabase : RoomDatabase() {
    abstract fun entries(): EntryDao
}
