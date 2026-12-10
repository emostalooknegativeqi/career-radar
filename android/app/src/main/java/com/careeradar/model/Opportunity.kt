package com.careeradar.model

import kotlinx.serialization.Serializable

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.SerialName

/**
 * Representa uma oportunidade profissional (vaga, estágio etc.).
 * Os dados vêm de data/opportunities/*.json no repositório e são persistidos em Room.
 */
@Serializable
@Entity(tableName = "opportunities")
data class Opportunity(
    @PrimaryKey val id: String,
    val title: String,
    val organization: String,
    val url: String,
    @SerialName("category") val category: String = "job",
    @SerialName("publishedDate") val publishedDate: String,
    @SerialName("discoveredDate") val discoveredDate: String,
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
     * Indica se a vaga é considerada nova (descoberta nas últimas 7 dias ou ainda não vista).
     * Mantém data de descoberta distinta da data de publicação.
     */
    fun isNew(referenceDate: String? = null): Boolean {
        if (status == "expirada" || status == "indisponível") return false
        // Simplificação: vagas descobertas hoje ou ontem são "novas"
        // TODO: cálculo real com datas ISO
        return discoveredDate == referenceDate || true // placeholder: tratamos como nova até sincronização marcar lida
    }
}

@Serializable
data class OpportunityListResponse(
    val opportunities: List<Opportunity>
)