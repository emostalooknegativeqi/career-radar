package com.careeradar.domain

import android.content.Context
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.careeradar.model.GitHubConfig
import com.careeradar.model.UserCredentials
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Gerencia credenciais com Android Keystore via EncryptedSharedPreferences.
 * O token nunca é registrado em logs ou arquivos JSON do projeto.
 * Permite substituir ou apagar a credencial.
 */
class SecretManager(context: Context) {
    private val appContext = context.applicationContext

    private val masterKey = MasterKey.Builder(appContext)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs = EncryptedSharedPreferences.create(
        appContext,
        "career_radar_secure_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    suspend fun saveCredentials(creds: UserCredentials) = withContext(Dispatchers.IO) {
        // Nunca logar o token
        prefs.edit()
            .putString(KEY_OWNER, creds.config.owner)
            .putString(KEY_REPO, creds.config.repo)
            .putString(KEY_BRANCH, creds.config.branch)
            .putString(KEY_WORKFLOW, creds.config.workflowName)
            .putString(KEY_TOKEN, creds.token)
            .apply()
    }

    suspend fun loadCredentials(): UserCredentials? = withContext(Dispatchers.IO) {
        val token = prefs.getString(KEY_TOKEN, null) ?: return@withContext null
        val config = GitHubConfig(
            owner = prefs.getString(KEY_OWNER, "") ?: "",
            repo = prefs.getString(KEY_REPO, "") ?: "",
            branch = prefs.getString(KEY_BRANCH, "main") ?: "main",
            workflowName = prefs.getString(KEY_WORKFLOW, "daily-research.yml") ?: "daily-research.yml"
        )
        UserCredentials(config = config, token = token)
    }

    suspend fun clearCredentials() = withContext(Dispatchers.IO) {
        prefs.edit().clear().apply()
    }

    fun hasToken(): Boolean = prefs.contains(KEY_TOKEN)

    companion object {
        private const val KEY_OWNER = "gh_owner"
        private const val KEY_REPO = "gh_repo"
        private const val KEY_BRANCH = "gh_branch"
        private const val KEY_WORKFLOW = "gh_workflow"
        private const val KEY_TOKEN = "gh_token"

        // Helper para codificar para uso em Authorization header (sem log)
        fun authHeader(token: String): String = "Bearer $token"
    }
}
