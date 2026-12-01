package ir.niooshablue.calendarapk.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {
    @Query("SELECT * FROM events ORDER BY jy, jm, jd, hour, minute")
    fun all(): Flow<List<EventEntity>>

    @Query("SELECT * FROM events ORDER BY jy, jm, jd, hour, minute")
    suspend fun allOnce(): List<EventEntity>

    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun byId(id: Long): EventEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(e: EventEntity): Long

    @Delete
    suspend fun delete(e: EventEntity)
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY sortOrder, id")
    fun all(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY sortOrder, id")
    suspend fun allOnce(): List<TaskEntity>

    @Query("SELECT MAX(sortOrder) FROM tasks")
    suspend fun maxOrder(): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(t: TaskEntity): Long

    @Delete
    suspend fun delete(t: TaskEntity)
}
