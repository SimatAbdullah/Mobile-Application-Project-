package com.example.loopit.domain.model
/**/

data class RecyclingHistoryItem(
    val id: String,
    val deviceName: String,
    val collectionPoint: String,
    val pointsEarned: Int,
    val recycledAt: Long,
    val iconName: String
)