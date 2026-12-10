package com.example.loopit.ui.notifications

import android.content.Context

/** Local account guard for background reminders; cleared before sign-out navigation. */
object RecyclingSession {
    private const val PREFS = "loopit_active_session"
    private const val USER_KEY = "active_user_id"

    fun setActiveUser(context: Context, userId: String?) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(USER_KEY, userId).apply()
    }

    fun isActiveUser(context: Context, userId: String): Boolean =
        userId.isNotBlank() &&
            context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(USER_KEY, null) == userId
}
