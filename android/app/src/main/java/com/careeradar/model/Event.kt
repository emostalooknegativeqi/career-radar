package com.careeradar.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

/**
 * Evento acadêmico, congresso, chamada, bolsa, etc.
 */
@Serializable
@Entity(tableName = "events")
data class Event(
    @PrimaryKey val id: String,
    val title: String,
    val source: String? = null,
    val url: String,
    @SerialName("publishedDate") val publishedDate: String,
    @SerialName("discoveredDate") val discoveredDate: String,
    @SerialName("eventDate") val eventDate: String? = null,
    @SerialName("deadline") val deadline: String? = null,
    val location: String? = null,
    val summary: String? = null,
    @SerialName("relevance") val relevance: String = "média",
    var saved: Boolean = false
)