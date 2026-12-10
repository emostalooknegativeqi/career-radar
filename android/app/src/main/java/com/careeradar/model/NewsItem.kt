package com.careeradar.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Notícia do mercado editorial, acadêmica ou cultural.
 */
@Serializable
@Entity(tableName = "news")
data class NewsItem(
    @PrimaryKey val id: String,
    val title: String,
    val source: String,
    val url: String,
    @SerialName("publishedDate") val publishedDate: String,
    @SerialName("discoveredDate") val discoveredDate: String,
    val summary: String? = null,
    @SerialName("relevance") val relevance: String = "média", // alta, média, baixa
    var saved: Boolean = false
)