package com.careeradar.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.careeradar.domain.AppDatabase
import com.careeradar.domain.CareerRadarRepository
import com.careeradar.domain.SecretManager
import com.careeradar.domain.WorkflowRun
import com.careeradar.model.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class SyncState { Idle, Syncing, ResearchRequested, ResearchRunning, ResearchCompleted, Error }

data class UiState(
    val isLoading: Boolean = false,
    val syncState: SyncState = SyncState.Idle,
    val errorMessage: String? = null,
    val lastUpdated: String? = null,
    val nextResearch: String? = null,
    val currentRunState: String? = null, // "queued", "in_progress", "completed:success" etc.
    val hasCredentials: Boolean = false
)

class CareerRadarViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val secretManager = SecretManager(application)
    val repository = CareerRadarRepository(application, db, secretManager)

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    val opportunities: StateFlow<List<Opportunity>> = repository.opportunities
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val news: StateFlow<List<NewsItem>> = repository.news
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val events: StateFlow<List<Event>> = repository.events
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val posts: StateFlow<List<Post>> = repository.posts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val savedOpportunities: StateFlow<List<Opportunity>> = repository.savedOpportunities
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val appliedOpportunities: StateFlow<List<Opportunity>> = repository.appliedOpportunities
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val savedPosts: StateFlow<List<Post>> = repository.savedPosts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            try {
                val creds = secretManager.loadCredentials()
                _uiState.update { it.copy(hasCredentials = creds != null) }
            } catch (e: Exception) {
                // Keystore indisponível/corrompido não deve fechar o app na abertura.
                _uiState.update {
                    it.copy(
                        hasCredentials = false,
                        errorMessage = "Não foi possível ler a credencial salva (${e.javaClass.simpleName}). Reconfigure o acesso."
                    )
                }
            }
            // Não sincroniza automaticamente aqui para não gastar rede sem ação do usuário;
            // a tela inicial chama sync() no primeiro uso.
        }
    }

    fun saveCredentials(config: GitHubConfig, token: String, onDone: () -> Unit) {
        viewModelScope.launch {
            try {
                secretManager.saveCredentials(UserCredentials(config, token.trim()))
            } catch (e: Exception) {
                // Falha do Keystore: permanece na tela de configuração com o erro visível.
                _uiState.update {
                    it.copy(errorMessage = "Não foi possível salvar a credencial (${e.javaClass.simpleName}). Tente de novo.")
                }
                return@launch
            }
            _uiState.update { it.copy(hasCredentials = true, errorMessage = null) }
            onDone()
        }
    }

    fun clearCredentials() {
        viewModelScope.launch {
            secretManager.clearCredentials()
            _uiState.update { it.copy(hasCredentials = false) }
        }
    }

    /** SINCRONIZAR: baixa dados já existentes no GitHub. */
    fun syncNow() {
        if (_uiState.value.syncState == SyncState.Syncing) return
        viewModelScope.launch {
            _uiState.update { it.copy(syncState = SyncState.Syncing, isLoading = true, errorMessage = null) }
            val result = repository.syncFromGitHub()
            result.fold(
                onSuccess = {
                    // Metadados reais de data/latest.json (quando o sync os baixou).
                    val info = repository.latestInfo.value
                    _uiState.update {
                        it.copy(
                            syncState = SyncState.Idle,
                            isLoading = false,
                            lastUpdated = info?.lastUpdated?.let { iso -> formatIsoDateTime(iso) } ?: "Agora há pouco",
                            nextResearch = info?.nextResearchSchedule?.let { iso ->
                                "Próxima pesquisa programada: ${formatIsoDateTime(iso)} (São Paulo)"
                            } ?: nextResearchText()
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            syncState = SyncState.Error,
                            isLoading = false,
                            errorMessage = "Falha ao sincronizar: ${friendlyError(e)}"
                        )
                    }
                }
            )
        }
    }

    /** PESQUISAR AGORA: dispara workflow_dispatch e acompanha estado. */
    fun researchNow() {
        val st = _uiState.value.syncState
        if (st == SyncState.ResearchRequested || st == SyncState.ResearchRunning) return
        viewModelScope.launch {
            _uiState.update { it.copy(syncState = SyncState.ResearchRequested, isLoading = true, errorMessage = null, currentRunState = "Solicitando…") }
            val result = repository.dispatchResearchNow()
            result.fold(
                onSuccess = { runId ->
                    _uiState.update { it.copy(syncState = SyncState.ResearchRunning, currentRunState = "Aguardando…") }
                    pollRun(runId)
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            syncState = SyncState.Error,
                            isLoading = false,
                            errorMessage = "Não foi possível solicitar a pesquisa: ${friendlyError(e)}",
                            currentRunState = null
                        )
                    }
                }
            )
        }
    }

    private suspend fun pollRun(initialRunId: Long?) {
        // Polling curto: consulta estado até concluir (máx ~3 min). Não afirma conclusão antes da confirmação.
        var runId = initialRunId
        var attempts = 0
        while (attempts < 36) {
            attempts++
            kotlinx.coroutines.delay(5000)
            val run: WorkflowRun? = if (runId != null) repository.getWorkflowRunById(runId) else repository.getLatestWorkflowRun()
            if (run == null) {
                _uiState.update { it.copy(currentRunState = "Aguardando início…") }
                continue
            }
            runId = run.id
            val status = run.status ?: "queued"
            val conclusion = run.conclusion
            _uiState.update { it.copy(currentRunState = stateLabel(status, conclusion), syncState = SyncState.ResearchRunning) }
            if (status == "completed") {
                if (conclusion == "success") {
                    _uiState.update { it.copy(syncState = SyncState.ResearchCompleted, isLoading = false, currentRunState = "Concluída") }
                    // Busca novos dados após confirmação
                    val syncResult = repository.syncFromGitHub()
                    syncResult.onSuccess {
                        val info = repository.latestInfo.value
                        _uiState.update {
                            it.copy(
                                lastUpdated = info?.lastUpdated?.let { iso -> formatIsoDateTime(iso) } ?: "Agora há pouco",
                                nextResearch = info?.nextResearchSchedule?.let { iso ->
                                    "Próxima pesquisa programada: ${formatIsoDateTime(iso)} (São Paulo)"
                                } ?: nextResearchText()
                            )
                        }
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            syncState = SyncState.Error,
                            isLoading = false,
                            currentRunState = "Com erro",
                            errorMessage = "A pesquisa terminou com erro (${conclusion ?: "desconhecido"}). Verifique no GitHub Actions."
                        )
                    }
                }
                return
            }
        }
        _uiState.update {
            it.copy(
                syncState = SyncState.Error,
                isLoading = false,
                currentRunState = "Tempo esgotado",
                errorMessage = "A pesquisa ainda não concluiu. Abra o app novamente e sincronize para ver o resultado."
            )
        }
    }

    private fun stateLabel(status: String, conclusion: String?): String = when {
        status == "queued" -> "Aguardando"
        status == "in_progress" -> "Em execução"
        status == "completed" && conclusion == "success" -> "Concluída"
        status == "completed" -> "Com erro"
        else -> status
    }

    private fun nextResearchText(): String {
        // Regra do workflow: diário 08h17 America/Sao_Paulo.
        // Exibição informativa; o valor autoritativo vem de data/latest.json quando sincronizado.
        return "Próxima pesquisa programada: hoje às 08h17 (horário de São Paulo)"
    }

    /** "2026-12-10T08:17:00-03:00" -> "10/12/2026 às 08:17". Entrada inesperada volta como está. */
    private fun formatIsoDateTime(iso: String): String {
        if (iso.length < 16 || iso[4] != '-' || iso[10] != 'T') return iso
        return "${iso.substring(8, 10)}/${iso.substring(5, 7)}/${iso.substring(0, 4)} às ${iso.substring(11, 16)}"
    }

    private fun friendlyError(e: Throwable): String {
        val msg = e.message ?: "erro desconhecido"
        return when {
            msg.contains("401") || msg.contains("403") -> "Token inválido ou sem permissão. Confira owner/repo e permissões (Contents: Read-only, Actions: Read and write)."
            msg.contains("404") -> "Repositório ou arquivo não encontrado. Confira owner, repo e branch."
            msg.contains("Unable to resolve") || msg.contains("timeout", true) -> "Sem conexão. Tente sincronizar novamente quando a rede voltar."
            else -> msg
        }
    }

    // --- Ações locais ---

    fun toggleOpportunitySaved(opp: Opportunity) = viewModelScope.launch { repository.toggleOpportunitySaved(opp) }
    fun toggleOpportunityApplied(opp: Opportunity) = viewModelScope.launch { repository.toggleOpportunityApplied(opp) }
    fun toggleNewsSaved(item: NewsItem) = viewModelScope.launch { repository.toggleNewsSaved(item) }
    fun toggleEventSaved(event: Event) = viewModelScope.launch { repository.toggleEventSaved(event) }
    fun togglePostSaved(post: Post) = viewModelScope.launch { repository.togglePostSaved(post) }
    fun markPostPublished(post: Post) = viewModelScope.launch { repository.markPostPublishedManually(post) }
    fun updatePostStatus(post: Post, status: String) = viewModelScope.launch { repository.updatePostStatus(post, status) }
}
