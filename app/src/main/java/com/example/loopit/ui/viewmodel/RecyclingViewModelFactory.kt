package com.example.loopit.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.loopit.data.local.LoopitDatabase
import com.example.loopit.data.repository.RecyclingRepositoryImpl
/**/

class RecyclingViewModelFactory(
    context: Context
) : ViewModelProvider.Factory {

    private val appContext = context.applicationContext

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(RecyclingViewModel::class.java)) {
            val database = LoopitDatabase.getDatabase(appContext)
            val repository = RecyclingRepositoryImpl(database)
            return RecyclingViewModel(recyclingRepository = repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}