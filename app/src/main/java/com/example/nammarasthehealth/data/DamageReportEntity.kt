package com.example.nammarasthehealth.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo

@Entity(
    tableName = "damage_reports",
    foreignKeys = [
        ForeignKey(
            entity = RoadEntity::class,
            parentColumns = ["roadId"],
            childColumns = ["roadId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("roadId")]
)
data class DamageReportEntity(
    @PrimaryKey(autoGenerate = true) val reportId: Long = 0,
    val roadId: Long,
    val imagePath: String,
    val latitude: Double,
    val longitude: Double,
    val timestamp: Long,
    @ColumnInfo(defaultValue = "Damage") val condition: String = "Damage",
    val description: String?
)
