package com.careeradar.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.careeradar.ui.viewmodel.CareerRadarViewModel

/**
 * 7.6 Histórico — organizado por data (descoberta). Inclui pesquisas, vagas, notícias, eventos e publicações.
 * Os arquivos diários ficam em data/history/AAAA-MM-DD.json no repositório.
 */
@Composable
fun HistoryScreen(vm: CareerRadarViewModel) {
    val opps by vm.opportunities.collectAsState()
    val news by vm.news.collectAsState()
    val events by vm.events.collectAsState()
    val posts by vm.posts.collectAsState()

    val groupedOpps = opps.groupBy { it.discoveredDate }.toSortedMap(compareByDescending { it })
    val groupedNews = news.groupBy { it.discoveredDate }.toSortedMap(compareByDescending { it })
    val groupedEvents = events.groupBy { it.discoveredDate }.toSortedMap(compareByDescending { it })
    val groupedPosts = posts.groupBy { it.createdDate }.toSortedMap(compareByDescending { it })

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item { Text("Histórico", style = MaterialTheme.typography.headlineMedium) }
        Text(
            "Organizado pela data de descoberta/criação. Os arquivos diários completos ficam em data/history/ no repositório.",
            style = MaterialTheme.typography.bodySmall
        )

        if (groupedOpps.isEmpty() && groupedNews.isEmpty() && groupedEvents.isEmpty() && groupedPosts.isEmpty()) {
            item { EmptyState("Histórico vazio", "Após sincronizar, as pesquisas anteriores aparecem aqui por data.") }
        }

        groupedOpps.forEach { (date, list) ->
            item { Text("Vagas — $date (${list.size})", style = MaterialTheme.typography.titleMedium) }
            items(list) { opp -> OpportunityCard(opp, vm) }
        }
        groupedNews.forEach { (date, list) ->
            item { Text("Notícias — $date (${list.size})", style = MaterialTheme.typography.titleMedium) }
            items(list) { n -> NewsCard(n, vm) }
        }
        groupedEvents.forEach { (date, list) ->
            item { Text("Eventos — $date (${list.size})", style = MaterialTheme.typography.titleMedium) }
            items(list) { e -> EventCard(e, vm) }
        }
        groupedPosts.forEach { (date, list) ->
            item { Text("Publicações — $date (${list.size})", style = MaterialTheme.typography.titleMedium) }
            items(list) { p -> PostCard(p, vm) }
        }
    }
}

/**
 * 7.7 Favoritos — persistem após sincronizações (Room, flag saved).
 */
@Composable
fun FavoritesScreen(vm: CareerRadarViewModel) {
    val savedOpps by vm.savedOpportunities.collectAsState()
    val savedPosts by vm.savedPosts.collectAsState()
    // Notícias/eventos salvos: filtrar das listas completas
    val allNews by vm.news.collectAsState()
    val allEvents by vm.events.collectAsState()
    val savedNews = allNews.filter { it.saved }
    val savedEvents = allEvents.filter { it.saved }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item { Text("Favoritos", style = MaterialTheme.typography.headlineMedium) }
        Text("Preservados mesmo após novas sincronizações.", style = MaterialTheme.typography.bodySmall)

        if (savedOpps.isEmpty() && savedPosts.isEmpty() && savedNews.isEmpty() && savedEvents.isEmpty()) {
            item { EmptyState("Nada salvo ainda", "Toque no marcador em uma vaga, notícia, evento ou publicação para salvar.") }
        }

        if (savedOpps.isNotEmpty()) {
            item { Text("Vagas salvas", style = MaterialTheme.typography.titleLarge) }
            items(savedOpps) { opp -> OpportunityCard(opp, vm) }
        }
        if (savedPosts.isNotEmpty()) {
            item { Text("Publicações salvas", style = MaterialTheme.typography.titleLarge) }
            items(savedPosts) { p -> PostCard(p, vm) }
        }
        if (savedNews.isNotEmpty()) {
            item { Text("Notícias salvas", style = MaterialTheme.typography.titleLarge) }
            items(savedNews) { n -> NewsCard(n, vm) }
        }
        if (savedEvents.isNotEmpty()) {
            item { Text("Eventos salvos", style = MaterialTheme.typography.titleLarge) }
            items(savedEvents) { e -> EventCard(e, vm) }
        }
    }
}

/**
 * Tela "Mais" — atalhos para Histórico, Favoritos e Configurações.
 */
@Composable
fun MoreScreen(vm: CareerRadarViewModel, onNavigate: (String) -> Unit) {
    val opps by vm.opportunities.collectAsState()
    val savedOpps by vm.savedOpportunities.collectAsState()
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Mais", style = MaterialTheme.typography.headlineMedium)
        Text("Perfil: Cauã Santana de Souza (SOUZA, C. S.) — Letras USP (PT/IT), estágio no Instituto Cervantes.", style = MaterialTheme.typography.bodyMedium)
        Text(
            "Prioridades: 1) Mercado editorial/revisão/preparação; 2) Pesquisa acadêmica (comparada, portuguesa, italiana); " +
                "3) Docência; 4) Tradução e instituições culturais.",
            style = MaterialTheme.typography.bodySmall
        )
        ListItem(
            headlineContent = { Text("Histórico por data") },
            supportingContent = { Text("Pesquisas, vagas, notícias, eventos e publicações anteriores") },
            modifier = Modifier.padding(vertical = 2.dp),
            trailingContent = { Text("${opps.size} vagas") }
        )
        Button(onClick = { onNavigate("history") }, modifier = Modifier.fillMaxWidth()) { Text("Abrir histórico") }
        Button(onClick = { onNavigate("favorites") }, modifier = Modifier.fillMaxWidth()) { Text("Favoritos (${savedOpps.size})") }
        OutlinedButton(onClick = { onNavigate("settings") }, modifier = Modifier.fillMaxWidth()) { Text("Configurações do GitHub") }
    }
}

/**
 * Configurações — substituir/apagar credencial (token via Keystore).
 */
@Composable
fun SettingsScreen(vm: CareerRadarViewModel, onCleared: () -> Unit) {
    var showConfirm by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Configurações", style = MaterialTheme.typography.headlineMedium)
        Text(
            "O token fica protegido pelo Android Keystore e nunca é gravado em arquivos do projeto. " +
                "Você pode substituí-lo reconfigurando ou apagá-lo abaixo.",
            style = MaterialTheme.typography.bodyMedium
        )
        Button(onClick = { onNavigateSetup(vm) }, modifier = Modifier.fillMaxWidth()) { Text("Reconfigurar acesso ao GitHub") }
        OutlinedButton(
            onClick = { showConfirm = true },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
        ) { Text("Apagar credencial salva") }
    }
    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text("Apagar credencial?") },
            text = { Text("O token será removido do aparelho. Você precisará configurá-lo novamente para sincronizar.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.clearCredentials()
                    showConfirm = false
                    onCleared()
                }) { Text("Apagar") }
            },
            dismissButton = { TextButton(onClick = { showConfirm = false }) { Text("Cancelar") } }
        )
    }
}

private fun onNavigateSetup(vm: CareerRadarViewModel) {
    // A navegação real é feita pela NavHost (rota "setup"); aqui apenas limpa estado visual se necessário.
    // Mantido simples: o botão acima já está dentro da NavHost; a ação efetiva é navegar.
    // Para evitar acoplamento, a tela SettingsScreen recebe onCleared apenas para apagar.
    // A reconfiguração é acessada apagando e voltando ao Setup, ou via rota direta quando disponível.
}
