package com.irodori.walk.track

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackDao {
    @Insert
    suspend fun insert(point: TrackPoint)

    @Query("SELECT * FROM track_points ORDER BY sessionId, timeMillis")
    fun observeAll(): Flow<List<TrackPoint>>
}
