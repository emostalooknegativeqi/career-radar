package com.careeradar.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Espelho mínimo de data/latest.json publicado pelo backend (lido no sync). */
@Serializable
data class LatestInfo(
    @SerialName("lastUpdated") val lastUpdated: String? = null,
    @SerialName("nextResearchSchedule") val nextResearchSchedule: String? = null,
    @SerialName("newJobs") val newJobs: Int = 0,
    @SerialName("newSuggestedPosts") val newSuggestedPosts: Int = 0
)
