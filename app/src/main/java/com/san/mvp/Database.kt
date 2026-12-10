package com.san.mvp

import android.content.Context
import androidx.room.Database
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity
data class Hike(@PrimaryKey(autoGenerate = true) val id: Long = 0, val startedAt: Long, val endedAt: Long? = null)

@Entity
data class TrackPoint(@PrimaryKey(autoGenerate = true) val id: Long = 0, val hikeId: Long, val time: Long, val latitude: Double, val longitude: Double, val altitude: Double?, val accuracy: Float)

@Dao
interface HikeDao {
    @Insert suspend fun insertHike(hike: Hike): Long
    @Insert suspend fun insertPoint(point: TrackPoint)
    @Query("UPDATE Hike SET endedAt = :time WHERE id = :id AND endedAt IS NULL") suspend fun finish(id: Long, time: Long)
    @Query("SELECT * FROM Hike WHERE endedAt IS NULL ORDER BY id DESC LIMIT 1") suspend fun active(): Hike?
    @Query("SELECT * FROM Hike ORDER BY id DESC") fun observeHikes(): Flow<List<Hike>>
}

@Database(entities = [Hike::class, TrackPoint::class], version = 1, exportSchema = false)
abstract class SanDatabase : RoomDatabase() {
    abstract fun hikes(): HikeDao
    companion object {
        @Volatile private var instance: SanDatabase? = null
        fun get(context: Context): SanDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, SanDatabase::class.java, "san.db").build().also { instance = it }
        }
    }
}
