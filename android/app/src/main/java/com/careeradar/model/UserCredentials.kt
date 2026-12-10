package com.careeradar.model

/**
 * Credenciais do usuário para GitHub (nunca persistidas em JSON do projeto).
 * O token deve ser um Fine-grained PAT restrito ao repositório:
 * - Contents: Read-only
 * - Actions: Read and write
 */
data class UserCredentials(
    val config: GitHubConfig,
    val token: String
)
