package com.example.loopit.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.loopit.data.local.LoopitDatabase
import com.example.loopit.data.repository.UserRepository

class AuthViewModelFactory(
    context: Context
) : ViewModelProvider.Factory {

    private val appContext = context.applicationContext

    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {

        if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {

            val database = LoopitDatabase.getDatabase(appContext)

            val userRepository = UserRepository(
                database.userDao()
            )

            @Suppress("UNCHECKED_CAST")
            return AuthViewModel(userRepository) as T
        }

        throw IllegalArgumentException(
            "Unknown ViewModel class: ${modelClass.name}"
        )
    }
}