package com.example.loopit.data.repository

import androidx.room.withTransaction
import com.example.loopit.data.local.LoopitDatabase
import com.example.loopit.domain.repository.ImpactData
import com.example.loopit.domain.repository.ImpactDevice
import com.example.loopit.domain.repository.ImpactRecyclingRecord
import com.example.loopit.domain.repository.ImpactRepository

class ImpactRepositoryImpl(
    private val database: LoopitDatabase
) : ImpactRepository {

    private val recyclingRecordDao =
        database.recyclingRecordDao()

    private val deviceDao =
        database.deviceDao()

    private val rewardsRepository =
        RewardsRepositoryImpl(database)

    override suspend fun getImpact(
        userId: String
    ): ImpactData = database.withTransaction {

        require(userId.isNotBlank())

        val rewards =
            rewardsRepository.getRewards(userId)

        val records =
            recyclingRecordDao.getByUser(userId)

        val devices =
            deviceDao.getAll()

        val devicesById =
            devices.associateBy { it.id }

        ImpactData(
            devicesRecycled = rewards.recycledDevicesCount,
            pointsEarned = rewards.totalPoints,

            records = records.map { record ->

                ImpactRecyclingRecord(
                    deviceId = record.deviceId,
                    deviceName =
                        devicesById[record.deviceId]?.name.orEmpty(),
                    recycledAt = record.recycledAt
                )
            },

            devices = devices.map { device ->

                ImpactDevice(
                    id = device.id,
                    name = device.name
                )
            }
        )
    }
}