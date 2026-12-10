package com.careeradar.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

/**
 * Sugestão de publicação para LinkedIn (rascunho, revisão, aprovada, publicada manualmente).
 * Nunca publica automaticamente.
 */
@Serializable
@Entity(tableName = "posts")
data class Post(
    @PrimaryKey val id: String,
    val title: String = "",
    @SerialName("fullText") val fullText: String = "",
    val theme: String = "",
    @SerialName("createdDate") val createdDate: String = "",
    @SerialName("centralArgument") val centralArgument: String? = null,
    @SerialName("sources") val sources: List<PostSource> = emptyList(),
    val hashtags: List<String> = emptyList(),
    val status: String = "nova_sugestao", // nova_sugestao, rascunho, revisao, aprovada, publicada_manualmente
    var saved: Boolean = false,
    @SerialName("publishedManually") var publishedManually: Boolean = false
)

@Serializable
data class PostSource(
    val title: String = "",
    val url: String = "",
    val date: String? = null
)
