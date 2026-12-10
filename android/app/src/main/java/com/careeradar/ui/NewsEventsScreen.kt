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
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.careeradar.model.Event
import com.careeradar.model.NewsItem
import com.careeradar.ui.viewmodel.CareerRadarViewModel

/**
 * 7.4 Notícias — mercado editorial, literatura, linguística, educação, tradução, cultura, universidades.
 */
@Composable
fun NewsScreen(vm: CareerRadarViewModel) {
    val news by vm.news.collectAsState()
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item { Text("Notícias", style = MaterialTheme.typography.headlineMedium) }
        if (news.isEmpty()) {
            item { EmptyState("Nenhuma notícia sincronizada", "Sincronize para baixar as notícias do repositório.") }
        } else {
            items(news) { item -> NewsCard(item, vm) }
        }
    }
}

@Composable
fun NewsCard(item: NewsItem, vm: CareerRadarViewModel) {
    val context = LocalContext.current
    Card(modifier = Modifier.fillMaxWidth().clickable {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.url)))
    }) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row {
                Column(Modifier.weight(1f)) {
                    Text(item.title, style = MaterialTheme.typography.titleMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Text("${item.source} • ${item.publishedDate}", style = MaterialTheme.typography.bodySmall)
                }
                IconButton(onClick = { vm.toggleNewsSaved(item) }) {
                    Icon(if (item.saved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, contentDescription = "Salvar notícia")
                }
            }
            item.summary?.let { Text(it, style = MaterialTheme.typography.bodyMedium, maxLines = 4, overflow = TextOverflow.Ellipsis) }
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                AssistChip(onClick = {}, label = { Text("Relevância: ${item.relevance}") })
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Abrir fonte", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/**
 * 7.5 Eventos e oportunidades acadêmicas.
 */
@Composable
fun EventsScreen(vm: CareerRadarViewModel) {
    val events by vm.events.collectAsState()
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item { Text("Eventos e academia", style = MaterialTheme.typography.headlineMedium) }
        item {
            Text(
                "Congressos, simpósios, chamadas, bolsas e pós-graduação. Confira prazos no link oficial.",
                style = MaterialTheme.typography.bodySmall
            )
        }
        if (events.isEmpty()) {
            item { EmptyState("Nenhum evento sincronizado", "Sincronize para baixar eventos do repositório.") }
        } else {
            items(events) { e -> EventCard(e, vm) }
        }
    }
}

@Composable
fun EventCard(event: Event, vm: CareerRadarViewModel) {
    val context = LocalContext.current
    Card(modifier = Modifier.fillMaxWidth().clickable {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(event.url)))
    }) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row {
                Column(Modifier.weight(1f)) {
                    Text(event.title, style = MaterialTheme.typography.titleMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Text(event.source ?: "", style = MaterialTheme.typography.bodySmall)
                }
                IconButton(onClick = { vm.toggleEventSaved(event) }) {
                    Icon(if (event.saved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, contentDescription = "Salvar evento")
                }
            }
            val dates = buildString {
                event.eventDate?.let { append("Data: $it  ") }
                event.deadline?.let { append("Prazo: $it") }
            }
            if (dates.isNotBlank()) Text(dates, style = MaterialTheme.typography.bodySmall)
            event.location?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            event.summary?.let { Text(it, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis) }
            AssistChip(onClick = {}, label = { Text("Relevância: ${event.relevance}") })
        }
    }
}
