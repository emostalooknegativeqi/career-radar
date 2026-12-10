package com.careeradar.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.careeradar.model.Opportunity
import com.careeradar.ui.viewmodel.CareerRadarViewModel

/**
 * 7.2 Vagas — lista completa com filtros e compatibilidade explícita.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobsScreen(vm: CareerRadarViewModel) {
    val opps by vm.opportunities.collectAsState()
    var filter by remember { mutableStateOf("Todas") }
    var showDetail by remember { mutableStateOf<Opportunity?>(null) }

    val filters = listOf(
        "Todas", "Novas", "Alta compatibilidade", "Média compatibilidade",
        "Remotas", "Presenciais", "Híbridas", "Estágios", "Empregos", "Salvas", "Já me candidatei"
    )

    val filtered = opps.filter { opp ->
        when (filter) {
            "Novas" -> opp.status == "nova" && opp.status != "expirada"
            "Alta compatibilidade" -> opp.compatibilityScore >= 4.0
            "Média compatibilidade" -> opp.compatibilityScore in 3.0..3.9
            "Remotas" -> opp.mode.equals("remoto", ignoreCase = true) || opp.mode.equals("freelancer", ignoreCase = true)
            "Presenciais" -> opp.mode.equals("presencial", ignoreCase = true)
            "Híbridas" -> opp.mode.equals("hibrido", ignoreCase = true) || opp.mode.equals("híbrido", ignoreCase = true)
            "Estágios" -> opp.title.contains("Estágio", ignoreCase = true) || opp.title.contains("Estagio", ignoreCase = true)
            "Empregos" -> !opp.title.contains("Estágio", ignoreCase = true)
            "Salvas" -> opp.saved
            "Já me candidatei" -> opp.applied
            else -> true
        }
    }.sortedByDescending { it.compatibilityScore }

    Column(Modifier.fillMaxSize()) {
        Text("Vagas e estágios", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(16.dp))

        // Chips de filtro roláveis
        androidx.compose.foundation.lazy.LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp)
        ) {
            items(filters) { f ->
                FilterChip(
                    selected = filter == f,
                    onClick = { filter = f },
                    label = { Text(f) }
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                EmptyState("Nenhuma vaga neste filtro", "Ajuste o filtro ou sincronize para baixar os dados mais recentes.")
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered) { opp ->
                    OpportunityCard(opp, vm, onClick = { showDetail = opp })
                }
            }
        }
    }

    showDetail?.let { opp ->
        AlertDialog(
            onDismissRequest = { showDetail = null },
            confirmButton = {
                TextButton(onClick = { showDetail = null }) { Text("Fechar") }
            },
            title = { Text(opp.title) },
            text = {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${opp.organization ?: "Organização não informada"} • ${opp.location ?: "Local não informado"} • ${opp.mode ?: ""}")
                    Text("Publicada em ${opp.publishedDate} • Descoberta em ${opp.discoveredDate}", style = MaterialTheme.typography.bodySmall)
                    opp.salary?.let { Text("Remuneração: $it") }
                    opp.description?.let { Text(it) }
                    if (opp.requirements.isNotEmpty()) {
                        Text("Requisitos", fontWeight = FontWeight.SemiBold)
                        opp.requirements.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                    }
                    opp.educationRequired?.let { Text("Formação: $it") }
                    opp.deadline?.let { Text("Prazo: $it") }
                    if (opp.compatibilityJustification.isNotEmpty()) {
                        Text("Compatibilidade (${opp.compatibilityScore}):", fontWeight = FontWeight.SemiBold)
                        opp.compatibilityJustification.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                    }
                    if (opp.skillsToDevelop.isNotEmpty()) {
                        Text("Competências a desenvolver:", fontWeight = FontWeight.SemiBold)
                        opp.skillsToDevelop.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                    }
                    if (opp.status == "expirada" || opp.status == "indisponível") {
                        Text("Vaga expirada/indisponível — não aparece como nova.", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        )
    }
}

@Composable
fun OpportunityCard(opp: Opportunity, vm: CareerRadarViewModel, onClick: () -> Unit = {}) {
    val context = LocalContext.current
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(opp.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(opp.organization ?: "Organização não informada", style = MaterialTheme.typography.bodyMedium)
                }
                // Compatibilidade como selo textual explícito
                val label = when {
                    opp.status == "expirada" -> "Expirada"
                    opp.compatibilityScore >= 4.0 -> "Alta ${opp.compatibilityScore}"
                    opp.compatibilityScore >= 3.0 -> "Média ${opp.compatibilityScore}"
                    else -> "Baixa ${opp.compatibilityScore}"
                }
                AssistChip(onClick = {}, label = { Text(label) })
            }
            Text(
                "${opp.mode ?: ""} • ${opp.location ?: ""} • ${opp.salary ?: "Remuneração não informada"}",
                style = MaterialTheme.typography.bodySmall
            )
            Text("Publicada ${opp.publishedDate}", style = MaterialTheme.typography.bodySmall)
            opp.description?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { vm.toggleOpportunitySaved(opp) }) {
                    Icon(if (opp.saved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, contentDescription = if (opp.saved) "Remover dos favoritos" else "Salvar")
                }
                IconButton(onClick = { vm.toggleOpportunityApplied(opp) }) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Marcar como candidata(o)", tint = if (opp.applied) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = {
                    val url = opp.linkToApply ?: opp.url
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }) {
                    Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Candidatar")
                }
            }
        }
    }
}

@Composable
fun OpportunityDetailScreen(vm: CareerRadarViewModel, id: String) {
    val opps by vm.opportunities.collectAsState()
    val opp = opps.find { it.id == id }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        if (opp == null) {
            EmptyState("Oportunidade não encontrada", "Sincronize novamente para atualizar a lista.")
        } else {
            OpportunityCard(opp, vm)
        }
    }
}
