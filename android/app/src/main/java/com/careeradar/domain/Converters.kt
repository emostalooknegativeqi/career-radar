package com.careeradar.domain

import androidx.room.TypeConverter
import com.careeradar.model.PostSource
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/**
 * Conversores Room para campos de lista (requisitos, justificativas, fontes...).
 * Sem isto o KSP nem gera o DAO: o Room não sabe persistir List sozinho.
 * Valores ilegíveis voltam como lista vazia em vez de derrubar o app.
 */
class Converters {

    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromStringList(value: List<String>?): String? =
        value?.let { json.encodeToString(ListSerializer(String.serializer()), it) }

    @TypeConverter
    fun toStringList(value: String?): List<String> {
        if (value.isNullOrBlank()) return emptyList()
        return try {
            json.decodeFromString(ListSerializer(String.serializer()), value)
        } catch (e: Exception) {
            emptyList()
        }
    }

    @TypeConverter
    fun fromPostSourceList(value: List<PostSource>?): String? =
        value?.let { json.encodeToString(ListSerializer(PostSource.serializer()), it) }

    @TypeConverter
    fun toPostSourceList(value: String?): List<PostSource> {
        if (value.isNullOrBlank()) return emptyList()
        return try {
            json.decodeFromString(ListSerializer(PostSource.serializer()), value)
        } catch (e: Exception) {
            emptyList()
        }
    }
}
