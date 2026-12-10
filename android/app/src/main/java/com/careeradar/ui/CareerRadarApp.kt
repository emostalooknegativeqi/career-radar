package com.careeradar.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.careeradar.model.*
import com.careeradar.ui.viewmodel.CareerRadarViewModel
import com.careeradar.ui.viewmodel.SyncState

/**
 * Career Radar — central pessoal de informações profissionais.
 * Navegação inferior: Início, Vagas, Publicações, Notícias, Eventos, Mais (Histórico/Favoritos/Config).
 */
@Composable
fun CareerRadarApp(vm: CareerRadarViewModel = viewModel()) {
    val uiState by vm.uiState.collectAsState()
    val navController = rememberNavController()

    // Estado local: usuário pode entrar sem configurar (botão "Configurar depois").
    var enteredWithoutConfig by remember { mutableStateOf(false) }

    // Primeira execução: tela de configuração (ainda não há NavHost composto aqui).
    // NÃO navegar neste ponto: não existe grafo de navegação definido e chamar
    // navigate() lança IllegalStateException ("Navigation graph not set") e fecha o app.
    // A troca para a tela inicial acontece sozinha quando hasCredentials vira true.
    if (!uiState.hasCredentials && !enteredWithoutConfig) {
        SetupScreen(vm = vm, onConfigured = { enteredWithoutConfig = true })
        return
    }

    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route ?: "home"

    Scaffold(
        bottomBar = {
            NavigationBar {
                BottomItem(navController, currentRoute, "home", Icons.Default.Home, "Início")
                BottomItem(navController, currentRoute, "jobs", Icons.Default.Work, "Vagas")
                BottomItem(navController, currentRoute, "posts", Icons.Default.Article, "Publicações")
                BottomItem(navController, currentRoute, "news", Icons.Default.Newspaper, "Notícias")
                BottomItem(navController, currentRoute, "events", Icons.Default.Event, "Eventos")
                BottomItem(navController, currentRoute, "more", Icons.Default.MoreHoriz, "Mais")
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(padding)
        ) {
            composable("home") { HomeScreen(vm) { navController.navigate(it) } }
            composable("jobs") { JobsScreen(vm) }
            composable("posts") { PostsScreen(vm) }
            composable("news") { NewsScreen(vm) }
            composable("events") { EventsScreen(vm) }
            composable("more") { MoreScreen(vm, onNavigate = { navController.navigate(it) }) }
            composable("history") { HistoryScreen(vm) }
            composable("favorites") { FavoritesScreen(vm) }
            composable("settings") {
                SettingsScreen(
                    vm,
                    onCleared = { navController.navigate("setup") { popUpTo(0) { inclusive = true } } },
                    onReconfigure = { navController.navigate("setup") }
                )
            }
            composable("setup") {
                SetupScreen(vm) {
                    // Dentro do NavHost o grafo existe; volta para a tela inicial
                    // sem incluir o destino inicial no popUpTo (evita grafo vazio).
                    navController.navigate("home") {
                        popUpTo(navController.graph.startDestinationId)
                        launchSingleTop = true
                    }
                }
            }
            composable(
                route = "opportunity_detail/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { backStack ->
                val id = backStack.arguments?.getString("id") ?: ""
                OpportunityDetailScreen(vm, id)
            }
            composable(
                route = "post_detail/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { backStack ->
                val id = backStack.arguments?.getString("id") ?: ""
                PostDetailScreen(vm, id)
            }
        }
    }
}

@Composable
private fun RowScope.BottomItem(
    navController: androidx.navigation.NavController,
    currentRoute: String,
    route: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String
) {
    NavigationBarItem(
        selected = currentRoute == route,
        onClick = {
            navController.navigate(route) {
                popUpTo(navController.graph.startDestinationId) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        },
        icon = { Icon(icon, contentDescription = label) },
        label = { Text(label, maxLines = 1) }
    )
}

// ---------------------------------------------------------------------------------
// Tela de configuração inicial (GitHub + token via Keystore)
// ---------------------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(vm: CareerRadarViewModel, onConfigured: () -> Unit) {
    val context = LocalContext.current
    val ui by vm.uiState.collectAsState()
    var owner by remember { mutableStateOf("") }
    var repo by remember { mutableStateOf("") }
    var branch by remember { mutableStateOf("main") }
    var workflow by remember { mutableStateOf("daily-research.yml") }
    var token by remember { mutableStateOf("") }
    var showToken by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Career Radar", style = MaterialTheme.typography.headlineLarge)
        Text(
            "Configure o acesso ao seu repositório privado no GitHub. " +
                "O token é um Fine-grained PAT restrito a este repositório " +
                "(Contents: somente leitura; Actions: leitura e escrita) e fica " +
                "protegido pelo Android Keystore neste aparelho.",
            style = MaterialTheme.typography.bodyMedium
        )

        OutlinedTextField(
            value = owner,
            onValueChange = { owner = it },
            label = { Text("Proprietário do repositório (owner)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            value = repo,
            onValueChange = { repo = it },
            label = { Text("Nome do repositório") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            value = branch,
            onValueChange = { branch = it },
            label = { Text("Branch") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            value = workflow,
            onValueChange = { workflow = it },
            label = { Text("Workflow de pesquisa") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            value = token,
            onValueChange = { token = it },
            label = { Text("Token de acesso (Fine-grained PAT)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = if (showToken) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
                IconButton(onClick = { showToken = !showToken }) {
                    Icon(if (showToken) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = "Mostrar token")
                }
            }
        )

        Text(
            "Permissões necessárias no token: Contents = Read-only; Actions = Read and write. " +
                "Não use token clássico com acesso amplo. O app nunca grava o token em arquivos do projeto nem em logs.",
            style = MaterialTheme.typography.bodySmall
        )

        ui.errorMessage?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }

        Button(
            onClick = {
                if (owner.isBlank() || repo.isBlank() || token.isBlank()) {
                    Toast.makeText(context, "Preencha owner, repositório e token.", Toast.LENGTH_LONG).show()
                    return@Button
                }
                vm.saveCredentials(
                    GitHubConfig(owner.trim(), repo.trim(), branch.trim().ifBlank { "main" }, workflow.trim().ifBlank { "daily-research.yml" }),
                    token
                ) { onConfigured() }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Salvar configuração") }

        OutlinedButton(
            onClick = { onConfigured() },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Configurar depois") }
    }
}

// ---------------------------------------------------------------------------------
// 7.1 Início
// ---------------------------------------------------------------------------------
@Composable
fun HomeScreen(vm: CareerRadarViewModel, onNavigate: (String) -> Unit) {
    val ui by vm.uiState.collectAsState()
    val opps by vm.opportunities.collectAsState()
    val posts by vm.posts.collectAsState()
    val news by vm.news.collectAsState()
    val events by vm.events.collectAsState()
    val savedOpps by vm.savedOpportunities.collectAsState()

    val newJobs = opps.count { it.status != "expirada" && it.status != "indisponível" }
    val newPosts = posts.count { it.status == "nova_sugestao" || it.status == "rascunho" }
    val top = opps.filter { it.compatibilityScore >= 3.5 && it.status != "expirada" }
        .sortedByDescending { it.compatibilityScore }.take(3)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Olá, Cauã", style = MaterialTheme.typography.headlineMedium)
            Text(
                ui.lastUpdated?.let { "Última atualização: $it" } ?: "Ainda não sincronizado hoje.",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                ui.nextResearch ?: "Próxima pesquisa programada: hoje às 08h17 (São Paulo)",
                style = MaterialTheme.typography.bodySmall
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { vm.syncNow() },
                    enabled = ui.syncState != SyncState.Syncing,
                    modifier = Modifier.weight(1f)
                ) {
                    if (ui.syncState == SyncState.Syncing) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(6.dp))
                    Text("Sincronizar")
                }
                FilledTonalButton(
                    onClick = { vm.researchNow() },
                    enabled = ui.syncState != SyncState.ResearchRequested && ui.syncState != SyncState.ResearchRunning,
                    modifier = Modifier.weight(1f)
                ) { Text("Pesquisar agora") }
            }
            if (ui.currentRunState != null) {
                Spacer(Modifier.height(8.dp))
                AssistChip(onClick = {}, label = { Text("Pesquisa: ${ui.currentRunState}") })
            }
            ui.errorMessage?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Text(
                "Sincronizar baixa os dados já gravados no GitHub. Pesquisar agora solicita uma nova execução ao GitHub Actions.",
                style = MaterialTheme.typography.bodySmall
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatCard("Novas vagas", newJobs.toString(), Modifier.weight(1f)) { onNavigate("jobs") }
                StatCard("Publicações novas", newPosts.toString(), Modifier.weight(1f)) { onNavigate("posts") }
                StatCard("Favoritos", (savedOpps.size).toString(), Modifier.weight(1f)) { onNavigate("favorites") }
            }
        }

        if (top.isNotEmpty()) {
            item { SectionTitle("Maior compatibilidade") }
            items(top) { opp -> OpportunityCard(opp, vm) }
        }

        if (news.isNotEmpty()) {
            item { SectionTitle("Notícias recentes") }
            items(news.take(3)) { n -> NewsCard(n, vm) }
        }

        if (events.isNotEmpty()) {
            item { SectionTitle("Eventos próximos") }
            items(events.take(3)) { e -> EventCard(e, vm) }
        }

        if (opps.isEmpty() && news.isEmpty() && posts.isEmpty()) {
            item { EmptyState("Nada sincronizado ainda", "Toque em Sincronizar para baixar vagas, notícias e publicações do GitHub.") }
        }
    }
}

@Composable
private fun StatCard(title: String, value: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(modifier = modifier.clickable { onClick() }) {
        Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.Start) {
            Text(value, style = MaterialTheme.typography.headlineMedium)
            Text(title, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 6.dp))
}

@Composable
fun EmptyState(title: String, subtitle: String) {
    Card {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
