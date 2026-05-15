package com.example.nammarasthehealth.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RoadHealthDao {
    @Query("SELECT * FROM roads ORDER BY taluka ASC, roadName ASC")
    fun observeRoads(): Flow<List<RoadEntity>>

    @Query("SELECT * FROM roads WHERE roadId = :roadId")
    fun observeRoad(roadId: Long): Flow<RoadEntity?>

    @Query("SELECT * FROM damage_reports ORDER BY timestamp DESC")
    fun observeAllReports(): Flow<List<DamageReportEntity>>

    @Query("SELECT * FROM damage_reports WHERE roadId = :roadId ORDER BY timestamp DESC")
    fun observeReportsForRoad(roadId: Long): Flow<List<DamageReportEntity>>

    @Query("SELECT COUNT(*) FROM roads")
    suspend fun roadCount(): Int

    @Query("SELECT COUNT(*) FROM damage_reports WHERE roadId = :roadId")
    suspend fun reportCountForRoad(roadId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoads(roads: List<RoadEntity>)

    @Insert
    suspend fun insertDamageReport(report: DamageReportEntity): Long

    @Query("UPDATE roads SET healthScore = :healthScore WHERE roadId = :roadId")
    suspend fun updateHealthScore(roadId: Long, healthScore: Int)
}
