
package com.example.loopit.data.repository

import com.example.loopit.data.local.dao.DeviceDao
import com.example.loopit.data.local.entity.Device
import com.example.loopit.domain.repository.DeviceRepository

class DeviceRepositoryImpl(
    private val deviceDao: DeviceDao
) : DeviceRepository {

    override suspend fun getAllDevices(): List<Device> {
        return deviceDao.getAll()
    }

    override suspend fun getDeviceById(id: Int): Device? {
        return deviceDao.getById(id)
    }
}
