package com.example.nammarasthehealth.data

import kotlinx.coroutines.flow.Flow

class RoadHealthRepository(private val dao: RoadHealthDao) {
    val roads: Flow<List<RoadEntity>> = dao.observeRoads()
    val allReports: Flow<List<DamageReportEntity>> = dao.observeAllReports()

    fun road(roadId: Long): Flow<RoadEntity?> = dao.observeRoad(roadId)

    fun reportsForRoad(roadId: Long): Flow<List<DamageReportEntity>> =
        dao.observeReportsForRoad(roadId)

    suspend fun seedIfEmpty() {
        if (dao.roadCount() > 0) return

        dao.insertRoads(seedRoads)
        seedReportCounts.forEach { (roadId, count) ->
            repeat(count) { index ->
                dao.insertDamageReport(
                    DamageReportEntity(
                        roadId = roadId,
                        imagePath = "seed://inspection-$roadId-$index",
                        latitude = seedRoads.first { it.roadId == roadId }.startLatitude + index * 0.001,
                        longitude = seedRoads.first { it.roadId == roadId }.startLongitude + index * 0.001,
                        timestamp = System.currentTimeMillis() - (index + 1) * 86_400_000L,
                        condition = seedCondition(count),
                        description = "Field inspection damage marker"
                    )
                )
            }
            recalculateHealth(roadId)
        }
    }

    suspend fun addDamageReport(report: DamageReportEntity) {
        require(report.timestamp > 0) { "Damage report timestamp is mandatory." }
        dao.insertDamageReport(report)
        recalculateHealth(report.roadId)
    }

    suspend fun addCitizenRoadDamageReport(
        roadName: String,
        taluka: String,
        contractorName: String,
        warrantyYears: Int,
        latitude: Double,
        longitude: Double,
        imagePath: String,
        condition: String,
        description: String?
    ) {
        val roadId = System.currentTimeMillis()
        dao.insertRoads(
            listOf(
                RoadEntity(
                    roadId = roadId,
                    roadName = roadName,
                    taluka = taluka,
                    contractorName = contractorName,
                    contractorPhone = "Pending verification",
                    warrantyYears = warrantyYears,
                    healthScore = 100,
                    startLatitude = latitude - 0.002,
                    startLongitude = longitude - 0.002,
                    endLatitude = latitude + 0.002,
                    endLongitude = longitude + 0.002
                )
            )
        )
        addDamageReport(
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

    private suspend fun recalculateHealth(roadId: Long) {
        val reports = dao.reportCountForRoad(roadId)
        dao.updateHealthScore(roadId, healthScoreFromReports(reports))
    }

    private fun healthScoreFromReports(reports: Int): Int =
        (100 - reports * 12).coerceIn(0, 100)

    private fun seedCondition(reportCount: Int): String = when {
        reportCount <= 2 -> "Minor damage"
        reportCount <= 5 -> "Moderate damage"
        else -> "Severe damage"
    }

    private val seedReportCounts = mapOf(
        1L to 1,
        2L to 4,
        3L to 7,
        4L to 2,
        5L to 5
    )

    private val seedRoads = listOf(
        RoadEntity(
            roadId = 1,
            roadName = "Hesaraghatta Main Road",
            taluka = "Bengaluru North",
            contractorName = "Kaveri Infra Works",
            contractorPhone = "+91 98765 21001",
            warrantyYears = 5,
            healthScore = 88,
            startLatitude = 13.1391,
            startLongitude = 77.4783,
            endLatitude = 13.1512,
            endLongitude = 77.4921
        ),
        RoadEntity(
            roadId = 2,
            roadName = "Nelamangala Rural Link",
            taluka = "Nelamangala",
            contractorName = "Sri Basaveshwara Roads",
            contractorPhone = "+91 98765 21002",
            warrantyYears = 3,
            healthScore = 52,
            startLatitude = 13.1024,
            startLongitude = 77.3897,
            endLatitude = 13.1159,
            endLongitude = 77.4108
        ),
        RoadEntity(
            roadId = 3,
            roadName = "Magadi Tank Bund Road",
            taluka = "Magadi",
            contractorName = "Vishwakarma Constructions",
            contractorPhone = "+91 98765 21003",
            warrantyYears = 4,
            healthScore = 16,
            startLatitude = 12.9567,
            startLongitude = 77.2254,
            endLatitude = 12.9693,
            endLongitude = 77.2441
        ),
        RoadEntity(
            roadId = 4,
            roadName = "Devanahalli Market Road",
            taluka = "Devanahalli",
            contractorName = "Nandi Highway Services",
            contractorPhone = "+91 98765 21004",
            warrantyYears = 5,
            healthScore = 76,
            startLatitude = 13.2468,
            startLongitude = 77.7112,
            endLatitude = 13.2576,
            endLongitude = 77.7319
        ),
        RoadEntity(
            roadId = 5,
            roadName = "Doddaballapura Goods Route",
            taluka = "Doddaballapura",
            contractorName = "Kempegowda Civil Projects",
            contractorPhone = "+91 98765 21005",
            warrantyYears = 2,
            healthScore = 40,
            startLatitude = 13.2921,
            startLongitude = 77.5376,
            endLatitude = 13.3104,
            endLongitude = 77.5582
        )
    )
}
