package com.example.nammarasthehealth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.nammarasthehealth.data.DamageReportEntity
import com.example.nammarasthehealth.data.RoadEntity
import com.example.nammarasthehealth.data.RoadHealthRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RoadWithReports(
    val road: RoadEntity,
    val reports: List<DamageReportEntity>
) {
    val reportCount: Int = reports.size
    val status: RoadStatus = RoadStatus.fromReportCount(reportCount)
}

data class DashboardUiState(
    val roads: List<RoadWithReports> = emptyList()
) {
    val totalRoads: Int = roads.size
    val averageHealth: Int = roads.map { it.road.healthScore }.average().takeIf { !it.isNaN() }?.toInt() ?: 0
    val damagedRoads: Int = roads.count { it.reportCount >= 3 }
    val successRoads: List<RoadWithReports> = roads.sortedByDescending { it.road.healthScore }
    val worstRoads: List<RoadWithReports> = roads.sortedBy { it.road.healthScore }.take(3)
    val talukas: List<String> = roads.map { it.road.taluka }.distinct().sorted()
}

enum class RoadStatus(val label: String) {
    Good("Good"),
    Moderate("Moderate"),
    Severe("Severe");

    companion object {
        fun fromReportCount(reportCount: Int): RoadStatus = when {
            reportCount <= 2 -> Good
            reportCount <= 5 -> Moderate
            else -> Severe
        }
    }
}

class RoadHealthViewModel(private val repository: RoadHealthRepository) : ViewModel() {
    val dashboardState: StateFlow<DashboardUiState> =
        combine(repository.roads, repository.allReports) { roads, reports ->
            DashboardUiState(
                roads = roads.map { road ->
                    RoadWithReports(
                        road = road,
                        reports = reports.filter { it.roadId == road.roadId }
                    )
                }
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())

    init {
        viewModelScope.launch {
            repository.seedIfEmpty()
        }
    }

    fun roadDetails(roadId: Long): StateFlow<RoadWithReports?> =
        combine(repository.road(roadId), repository.reportsForRoad(roadId)) { road, reports ->
            road?.let { RoadWithReports(it, reports) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun reportDamage(
        roadId: Long,
        imagePath: String,
        latitude: Double,
        longitude: Double,
        condition: String,
        description: String?
    ) {
        viewModelScope.launch {
            repository.addDamageReport(
                DamageReportEntity(
                    roadId = roadId,
                    imagePath = imagePath,
                    latitude = latitude,
                    longitude = longitude,
                    timestamp = System.currentTimeMillis(),
                    condition = condition,
                    description = description?.takeIf { it.isNotBlank() }
                )
            )
        }
    }

    fun reportCitizenRoadDamage(
        roadName: String,
        taluka: String,
        contractorName: String,
        warrantyYears: Int,
        imagePath: String,
        latitude: Double,
        longitude: Double,
        condition: String,
        description: String?
    ) {
        viewModelScope.launch {
            repository.addCitizenRoadDamageReport(
                roadName = roadName,
                taluka = taluka,
                contractorName = contractorName,
                warrantyYears = warrantyYears,
                latitude = latitude,
                longitude = longitude,
                imagePath = imagePath,
                condition = condition,
                description = description
            )
        }
    }
}

class RoadHealthViewModelFactory(
    private val repository: RoadHealthRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(RoadHealthViewModel::class.java)) {
            return RoadHealthViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class ${modelClass.name}")
    }
}
