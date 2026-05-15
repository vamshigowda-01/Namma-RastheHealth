package com.example.nammarasthehealth.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "roads")
data class RoadEntity(
    @PrimaryKey val roadId: Long,
    val roadName: String,
    val taluka: String,
    val contractorName: String,
    val contractorPhone: String,
    val warrantyYears: Int,
    val healthScore: Int,
    val startLatitude: Double,
    val startLongitude: Double,
    val endLatitude: Double,
    val endLongitude: Double
)
