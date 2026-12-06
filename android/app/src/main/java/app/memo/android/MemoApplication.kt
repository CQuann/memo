package app.memo.android

import android.app.Application
import androidx.room.Room
import app.memo.android.data.MemoDatabase

class MemoApplication : Application() {
    val database by lazy {
        Room.databaseBuilder(this, MemoDatabase::class.java, "memo.db").build()
    }
}
