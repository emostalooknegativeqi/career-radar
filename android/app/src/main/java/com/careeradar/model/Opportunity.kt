package com.careeradar.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDate

/**
 * Representa uma oportunidade profissional (vaga, estágio etc.).
 * Os dados vêm de data/opportunities (JSON) no repositório e são persistidos em Room.
 * Campos que o backend pode emitir como null (ex.: organização não extraída do
 * anúncio, data de publicação não informada) são anuláveis aqui — nunca inventar valor.
 */
@Serializable
@Entity(tableName = "opportunities")
data class Opportunity(
    @PrimaryKey val id: String,
    val title: String = "",
    val organization: String? = null,
    val url: String = "",
    @SerialName("category") val category: String = "job",
    @SerialName("publishedDate") val publishedDate: String? = null,
    @SerialName("discoveredDate") val discoveredDate: String? = null,
    val location: String? = null,
    val mode: String? = null, // remoto, presencial, híbrido, freelancer
    val salary: String? = null,
    val description: String? = null,
    @SerialName("requirements") val requirements: List<String> = emptyList(),
    @SerialName("educationRequired") val educationRequired: String? = null,
    @SerialName("applicationDeadline") val deadline: String? = null,
    @SerialName("linkToApply") val linkToApply: String? = null,
    @SerialName("compatibilityScore") val compatibilityScore: Double = 0.0, // 0.0 – 5.0
    @SerialName("compatibilityJustification") val compatibilityJustification: List<String> = emptyList(),
    @SerialName("skillsToDevelop") val skillsToDevelop: List<String> = emptyList(),
    val status: String = "nova", // nova, expirada, indisponível, salva, aplicada
    var saved: Boolean = false,
    var applied: Boolean = false
) {
    /**
     * "Nova" = descoberta nos últimos 7 dias em relação à data de referência
     * (padrão: hoje), e não expirada/indisponível. Data de publicação é outra
     * coisa: é a de descoberta que marca a novidade no radar.
     */
    fun isNew(referenceDate: String? = null): Boolean {
        if (status == "expirada" || status == "indisponível") return false
        val discovered = discoveredDate?.let {
            try { LocalDate.parse(it) } catch (e: Exception) { null }
        } ?: return false
        val reference = referenceDate?.let {
            try { LocalDate.parse(it) } catch (e: Exception) { null }
        } ?: LocalDate.now()
        return !discovered.isBefore(reference.minusDays(7)) && !discovered.isAfter(reference)
    }
}

@Serializable
data class OpportunityListResponse(
    val opportunities: List<Opportunity> = emptyList()
)
