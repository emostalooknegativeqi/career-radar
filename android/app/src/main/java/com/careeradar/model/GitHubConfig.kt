package com.careeradar.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

/**
 * Configuração do repositório GitHub (sem token).
 * O token é armazenado separadamente via Android Keystore (SecretManager).
 */
@Serializable
data class GitHubConfig(
    val owner: String = "",
    val repo: String = "",
    val branch: String = "main",
    val workflowName: String = "daily-research.yml"
)
