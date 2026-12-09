package com.example.loopit.navigation

object Routes {
    const val LOGIN = "login"
    const val CREATE_ACCOUNT = "create_account"
    const val FORGOT_PASSWORD = "forgot_password"

    const val HOME = "home/{userName}/{recycledCount}"
    fun homeRoute(userName: String, recycledCount: Int): String {
        val safeName = userName.ifBlank { "User" }
        return "home/$safeName/$recycledCount"
    }


  /*  const val HOME = "home"*/
    const val YOUR_IMPACT = "your_impact"
    const val PROFILE = "profile"

    const val EDIT_PROFILE = "edit_profile"
    const val ACCOUNT_SETTINGS = "account_settings"
    const val NOTIFICATIONS = "notifications"

    const val IDENTIFY_DEVICE = "identify_device"
    const val DISPOSAL_GUIDANCE = "disposal_guidance"
    const val PRE_DISPOSAL_CHECKLIST = "pre_disposal_checklist"

    const val COLLECTION_POINTS = "collection_points"
    const val COLLECTION_POINT_DETAILS = "collection_point_details"

    const val RECORD_RECYCLING = "record_recycling"
    fun recordRecyclingRoute(
        collectionPointId: Int,
        deviceId: Int
    ): String {
        return "$RECORD_RECYCLING/$collectionPointId/$deviceId"
    }
    const val RECYCLING_CONFIRMATION = "recycling_confirmation"
    const val RECYCLING_HISTORY = "recycling_history"
    const val REWARDS = "rewards"
}