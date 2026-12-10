package com.careeradar.domain

import android.content.Context
import com.careeradar.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * Repositório central: sincroniza JSON do GitHub para Room.
 * SINCRONIZAR = baixar arquivos já existentes (latest, opportunities, posts, history).
 * PESQUISAR AGORA = disparar workflow_dispatch (não confundir com sincronizar).
 */
class CareerRadarRepository(
    private val context: Context,
    private val db: AppDatabase,
    private val secretManager: SecretManager
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    val opportunities: Flow<List<Opportunity>> = db.opportunityDao().getAll()
    val savedOpportunities: Flow<List<Opportunity>> = db.opportunityDao().getSaved()
    val appliedOpportunities: Flow<List<Opportunity>> = db.opportunityDao().getApplied()
    val news: Flow<List<NewsItem>> = db.newsDao().getAll()
    val events: Flow<List<Event>> = db.eventDao().getAll()
    val posts: Flow<List<Post>> = db.postDao().getAll()
    val savedPosts: Flow<List<Post>> = db.postDao().getSaved()

    private suspend fun getApi(): GitHubApiService? {
        val creds = secretManager.loadCredentials() ?: return null
        return GitHubRetrofitFactory.create(creds.token)
    }

    suspend fun syncFromGitHub(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val creds = secretManager.loadCredentials()
                ?: return@withContext Result.failure(IllegalStateException("Credenciais não configuradas"))
            val api = GitHubRetrofitFactory.create(creds.token)
            val cfg = creds.config

            // 1) latest.json
            fetchJson<List<Opportunity>>(api, cfg, "data/opportunities/opportunities.json")?.let { list ->
                // Preserva favoritos/aplicadas locais
                val existingSaved = db.opportunityDao().getSaved().first().map { it.id }.toSet()
                val existingApplied = db.opportunityDao().getApplied().first().map { it.id }.toSet()
                val merged = list.map { opp ->
                    opp.copy(saved = opp.id in existingSaved, applied = opp.id in existingApplied)
                }
                db.opportunityDao().insertAll(merged)
            }

            fetchJson<List<Post>>(api, cfg, "data/posts/posts.json")?.let { list ->
                val existingSavedIds = db.postDao().getSaved().first().map { it.id }.toSet()
                val merged = list.map { p -> p.copy(saved = p.id in existingSavedIds) }
                db.postDao().insertAll(merged)
            }

            // Notícias e eventos: opcionais — podem estar em data/latest.json
            // Se existirem arquivos separados, sincroniza aqui também.
            fetchJson<List<NewsItem>>(api, cfg, "data/news.json")?.let { list ->
                db.newsDao().insertAll(list)
            }
            fetchJson<List<Event>>(api, cfg, "data/events.json")?.let { list ->
                db.eventDao().insertAll(list)
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend inline fun <reified T> fetchJson(
        api: GitHubApiService,
        cfg: GitHubConfig,
        path: String
    ): T? {
        return try {
            val response = api.getFileContent(cfg.owner, cfg.repo, path, cfg.branch)
            val text = response.decodedContent() ?: return null
            json.decodeFromString<T>(text)
        } catch (e: Exception) {
            null // Arquivo inexistente ou erro de rede — não inventa dados
        }
    }

    /**
     * Solicita execução imediata do workflow de pesquisa.
     * Retorna runId se possível (via listagem posterior) ou null com sucesso 204.
     * A UI deve consultar o estado antes de afirmar conclusão.
     */
    suspend fun dispatchResearchNow(): Result<Long?> = withContext(Dispatchers.IO) {
        try {
            val creds = secretManager.loadCredentials()
                ?: return@withContext Result.failure(IllegalStateException("Credenciais não configuradas"))
            val api = GitHubRetrofitFactory.create(creds.token)
            val cfg = creds.config
            val workflowFile = cfg.workflowName // ex: daily-research.yml
            val response = api.dispatchWorkflow(
                owner = cfg.owner,
                repo = cfg.repo,
                workflowId = workflowFile,
                body = DispatchWorkflowRequest(ref = cfg.branch)
            )
            if (!response.isSuccessful) {
                return@withContext Result.failure(IllegalStateException("GitHub retornou ${response.code()}"))
            }
            // 204 No Content — buscar run mais recente disparado agora
            val runs = api.listWorkflowRuns(cfg.owner, cfg.repo, workflowId = workflowFile, perPage = 1)
            val runId = runs.workflowRuns.firstOrNull()?.id
            Result.success(runId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getLatestWorkflowRun(): WorkflowRun? = withContext(Dispatchers.IO) {
        try {
            val creds = secretManager.loadCredentials() ?: return@withContext null
            val api = GitHubRetrofitFactory.create(creds.token)
            val cfg = creds.config
            val runs = api.listWorkflowRuns(cfg.owner, cfg.repo, workflowId = cfg.workflowName, perPage = 1)
            runs.workflowRuns.firstOrNull()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getWorkflowRunById(runId: Long): WorkflowRun? = withContext(Dispatchers.IO) {
        try {
            val creds = secretManager.loadCredentials() ?: return@withContext null
            val api = GitHubRetrofitFactory.create(creds.token)
            val cfg = creds.config
            api.getWorkflowRun(cfg.owner, cfg.repo, runId)
        } catch (e: Exception) {
            null
        }
    }

    // --- Favoritos e status (persistem após sincronizações) ---

    suspend fun toggleOpportunitySaved(opp: Opportunity) {
        db.opportunityDao().setSaved(opp.id, !opp.saved)
    }

    suspend fun toggleOpportunityApplied(opp: Opportunity) {
        db.opportunityDao().setApplied(opp.id, !opp.applied)
    }

    suspend fun toggleNewsSaved(item: NewsItem) {
        db.newsDao().setSaved(item.id, !item.saved)
    }

    suspend fun toggleEventSaved(event: Event) {
        db.eventDao().setSaved(event.id, !event.saved)
    }

    suspend fun togglePostSaved(post: Post) {
        db.postDao().setSaved(post.id, !post.saved)
    }

    suspend fun markPostPublishedManually(post: Post) {
        db.postDao().setStatus(post.id, "publicada_manualmente", true)
    }

    suspend fun updatePostStatus(post: Post, newStatus: String) {
        db.postDao().setStatus(post.id, newStatus, post.publishedManually)
    }
}
