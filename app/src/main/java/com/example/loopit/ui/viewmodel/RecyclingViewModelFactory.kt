package com.example.loopit.ui.viewmodel

/**/
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.loopit.data.UserSessionManager
import com.example.loopit.data.local.LoopitDatabase

class RecyclingViewModelFactory(
    context: Context
) : ViewModelProvider.Factory {

    private val database =
        LoopitDatabase.getDatabase(context.applicationContext)

    private val userSessionManager =
        UserSessionManager(context.applicationContext)

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {

        if (modelClass.isAssignableFrom(RecyclingViewModel::class.java)) {

            return RecyclingViewModel(
                deviceDao = database.deviceDao(),
                collectionPointDao = database.collectionPointDao(),
                collectionPointDeviceDao =
                    database.collectionPointDeviceDao(),
                recyclingRecordDao = database.recyclingRecordDao(),
                userSessionManager = userSessionManager
            ) as T
        }

        throw IllegalArgumentException("Unknown ViewModel class")
    }
}