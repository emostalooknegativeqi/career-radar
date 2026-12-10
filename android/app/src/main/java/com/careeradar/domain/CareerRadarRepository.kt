package com.careeradar.domain

import android.content.Context
import com.careeradar.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import retrofit2.HttpException

/**
 * Repositório central: sincroniza JSON do GitHub para Room.
 * SINCRONIZAR = baixar arquivos já existentes (latest, opportunities, posts, news, events).
 * PESQUISAR AGORA = disparar workflow_dispatch (não confundir com sincronizar).
 *
 * Erros são propagados: arquivo obrigatório ausente/ilegível ou erro de rede
 * faz o sync falhar com a causa real. Arquivos opcionais (news/events/posts/
 * latest) só são ignorados quando o GitHub responde 404.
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

    private val _latestInfo = MutableStateFlow<LatestInfo?>(null)
    val latestInfo: StateFlow<LatestInfo?> = _latestInfo.asStateFlow()

    suspend fun syncFromGitHub(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val creds = secretManager.loadCredentials()
                ?: return@withContext Result.failure(IllegalStateException("Credenciais não configuradas"))
            val api = GitHubRetrofitFactory.create(creds.token)
            val cfg = creds.config

            // 1) Oportunidades (obrigatório): falha aqui = sync falha, sem fingir sucesso.
            val oppList = fetchJsonRequired<List<Opportunity>>(api, cfg, "data/opportunities/opportunities.json")
            val existingSaved = db.opportunityDao().getSaved().first().map { it.id }.toSet()
            val existingApplied = db.opportunityDao().getApplied().first().map { it.id }.toSet()
            db.opportunityDao().insertAll(
                oppList.map { opp ->
                    opp.copy(saved = opp.id in existingSaved, applied = opp.id in existingApplied)
                }
            )

            // 2) Publicações sugeridas (opcional): preserva status/saved locais.
            fetchJsonOptional<List<Post>>(api, cfg, "data/posts/posts.json")?.let { list ->
                val existingById = db.postDao().getAll().first().associateBy { it.id }
                db.postDao().insertAll(
                    list.map { post ->
                        val local = existingById[post.id]
                        if (local != null) {
                            post.copy(
                                saved = local.saved,
                                status = local.status,
                                publishedManually = local.publishedManually
                            )
                        } else {
                            post
                        }
                    }
                )
            }

            // 3) Notícias e eventos (opcionais): preservam favoritos locais.
            fetchJsonOptional<List<NewsItem>>(api, cfg, "data/news.json")?.let { list ->
                val savedIds = db.newsDao().getAll().first().filter { it.saved }.map { it.id }.toSet()
                db.newsDao().insertAll(list.map { it.copy(saved = it.id in savedIds) })
            }
            fetchJsonOptional<List<Event>>(api, cfg, "data/events.json")?.let { list ->
                val savedIds = db.eventDao().getAll().first().filter { it.saved }.map { it.id }.toSet()
                db.eventDao().insertAll(list.map { it.copy(saved = it.id in savedIds) })
            }

            // 4) latest.json (opcional): metadados de exibição da tela inicial.
            fetchJsonOptional<LatestInfo>(api, cfg, "data/latest.json")?.let { _latestInfo.value = it }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend inline fun <reified T> fetchJsonRequired(
        api: GitHubApiService,
        cfg: GitHubConfig,
        path: String
    ): T {
        val response = api.getFileContent(cfg.owner, cfg.repo, path, cfg.branch)
        val text = response.decodedContent()
            ?: throw IllegalStateException("Arquivo sem conteúdo decodificável: $path")
        return json.decodeFromString<T>(text)
    }

    private suspend inline fun <reified T> fetchJsonOptional(
        api: GitHubApiService,
        cfg: GitHubConfig,
        path: String
    ): T? {
        return try {
            val response = api.getFileContent(cfg.owner, cfg.repo, path, cfg.branch)
            val text = response.decodedContent() ?: return null
            json.decodeFromString<T>(text)
        } catch (e: HttpException) {
            if (e.code() == 404) null else throw e
        }
    }

    /**
     * Solicita execução imediata do workflow de pesquisa.
     * Antes do dispatch, registra o run mais recente; depois, aguarda (até ~30s)
     * um run com id diferente — sem isso, o polling pode acompanhar um run antigo
     * já concluído e afirmar conclusão antes da hora. Retorna o id do NOVO run.
     */
    suspend fun dispatchResearchNow(): Result<Long?> = withContext(Dispatchers.IO) {
        try {
            val creds = secretManager.loadCredentials()
                ?: return@withContext Result.failure(IllegalStateException("Credenciais não configuradas"))
            val api = GitHubRetrofitFactory.create(creds.token)
            val cfg = creds.config
            val workflowFile = cfg.workflowName // ex: daily-research.yml

            val previousRunId = try {
                api.listWorkflowRuns(cfg.owner, cfg.repo, workflowId = workflowFile, perPage = 1)
                    .workflowRuns.firstOrNull()?.id
            } catch (e: Exception) {
                null
            }

            val response = api.dispatchWorkflow(
                owner = cfg.owner,
                repo = cfg.repo,
                workflowId = workflowFile,
                body = DispatchWorkflowRequest(ref = cfg.branch)
            )
            if (!response.isSuccessful) {
                return@withContext Result.failure(
                    IllegalStateException("GitHub retornou HTTP ${response.code()} ao disparar o workflow")
                )
            }

            // 204 No Content: o run novo pode levar alguns segundos para aparecer na lista.
            var newRunId: Long? = null
            repeat(10) {
                delay(3000)
                val latest = api.listWorkflowRuns(cfg.owner, cfg.repo, workflowId = workflowFile, perPage = 1)
                    .workflowRuns.firstOrNull()
                if (latest != null && latest.id != previousRunId) {
                    newRunId = latest.id
                    return@repeat
                }
            }
            if (newRunId == null) {
                return@withContext Result.failure(
                    IllegalStateException(
                        "Workflow disparado (HTTP 204), mas a nova execução não apareceu no GitHub em 30s. " +
                            "Confira em Actions antes de tentar de novo."
                    )
                )
            }
            Result.success(newRunId)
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
