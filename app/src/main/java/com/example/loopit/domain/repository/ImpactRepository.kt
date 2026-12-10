package com.example.loopit.domain.repository

data class ImpactRecyclingRecord(
    val deviceId: Int,
    val deviceName: String,
    val recycledAt: Long
)

data class ImpactDevice(
    val id: Int,
    val name: String
)

data class ImpactData(
    val devicesRecycled: Int,
    val pointsEarned: Int,
    val records: List<ImpactRecyclingRecord>,
    val devices: List<ImpactDevice>
)

interface ImpactRepository {

    suspend fun getImpact(
        userId: String
    ): ImpactData
}