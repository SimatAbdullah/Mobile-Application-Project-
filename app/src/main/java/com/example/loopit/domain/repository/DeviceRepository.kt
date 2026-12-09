
package com.example.loopit.domain.repository

import com.example.loopit.data.local.entity.Device

interface DeviceRepository {

    suspend fun getAllDevices(): List<Device>

    suspend fun getDeviceById(id: Int): Device?
}
