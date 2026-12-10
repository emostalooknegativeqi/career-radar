package com.careeradar.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.careeradar.model.Post
import com.careeradar.ui.viewmodel.CareerRadarViewModel

/**
 * 7.3 Publicações — sugestões para LinkedIn, sem publicação automática.
 * Preserva voz em primeira pessoa definida no projeto original.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostsScreen(vm: CareerRadarViewModel) {
    val posts by vm.posts.collectAsState()
    var showDetail by remember { mutableStateOf<Post?>(null) }
    var statusFilter by remember { mutableStateOf("Todas") }
    val statuses = listOf("Todas", "Nova sugestão", "Rascunho", "Revisão", "Aprovada", "Publicada manualmente")

    val filtered = posts.filter { p ->
        when (statusFilter) {
            "Nova sugestão" -> p.status == "nova_sugestao"
            "Rascunho" -> p.status == "rascunho"
            "Revisão" -> p.status == "revisao"
            "Aprovada" -> p.status == "aprovada"
            "Publicada manualmente" -> p.status == "publicada_manualmente"
            else -> true
        }
    }

    Column(Modifier.fillMaxSize()) {
        Text("Publicações sugeridas", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(16.dp))
        Text(
            "Nada é publicado automaticamente. Copie o texto e publique manualmente no LinkedIn.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(10.dp))
        androidx.compose.foundation.lazy.LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp)
        ) {
            items(statuses) { s ->
                FilterChip(selected = statusFilter == s, onClick = { statusFilter = s }, label = { Text(s) })
            }
        }
        Spacer(Modifier.height(10.dp))

        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                EmptyState("Nenhuma publicação neste status", "Sincronize para baixar sugestões do repositório.")
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered) { post ->
                    PostCard(post, vm, onClick = { showDetail = post })
                }
            }
        }
    }

    showDetail?.let { post ->
        PostDetailDialog(post, vm) { showDetail = null }
    }
}

@Composable
fun PostCard(post: Post, vm: CareerRadarViewModel, onClick: () -> Unit = {}) {
    val context = LocalContext.current
    Card(modifier = Modifier.fillMaxWidth().clickable { onClick() }) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(post.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text("${post.theme} • ${post.createdDate}", style = MaterialTheme.typography.bodySmall)
                }
                AssistChip(onClick = {}, label = { Text(postStatusLabel(post.status)) })
            }
            post.centralArgument?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            if (post.hashtags.isNotEmpty()) {
                Text(post.hashtags.joinToString(" "), style = MaterialTheme.typography.bodySmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { vm.togglePostSaved(post) }) {
                    Icon(if (post.saved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, contentDescription = "Salvar")
                }
                IconButton(onClick = { copyPostText(context, post) }) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Copiar texto")
                }
                IconButton(onClick = { sharePostText(context, post) }) {
                    Icon(Icons.Default.Share, contentDescription = "Compartilhar")
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { vm.markPostPublished(post) }) { Text("Marcar publicada") }
            }
        }
    }
}

@Composable
fun PostDetailDialog(post: Post, vm: CareerRadarViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fechar") } },
        title = { Text(post.title) },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("${post.theme} • Criada em ${post.createdDate} • ${postStatusLabel(post.status)}", style = MaterialTheme.typography.bodySmall)
                post.centralArgument?.let { Text("Argumento central: $it", style = MaterialTheme.typography.bodyMedium) }
                HorizontalDivider()
                Text(post.fullText, style = MaterialTheme.typography.bodyMedium)
                if (post.sources.isNotEmpty()) {
                    HorizontalDivider()
                    Text("Fontes", fontWeight = FontWeight.SemiBold)
                    post.sources.forEach { s ->
                        Text("• ${s.title} (${s.date ?: ""}) — ${s.url}", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (post.hashtags.isNotEmpty()) {
                    Text(post.hashtags.joinToString(" "), style = MaterialTheme.typography.bodySmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { copyPostText(context, post) }) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp)); Text("Copiar")
                    }
                    OutlinedButton(onClick = { sharePostText(context, post) }) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp)); Text("Compartilhar")
                    }
                }
                // Mudança de status (manual) — nunca publica sozinho
                Text("Status", fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("rascunho" to "Rascunho", "revisao" to "Revisão", "aprovada" to "Aprovada").forEach { (key, label) ->
                        FilterChip(
                            selected = post.status == key,
                            onClick = { vm.updatePostStatus(post, key) },
                            label = { Text(label) }
                        )
                    }
                }
                OutlinedButton(onClick = { vm.markPostPublished(post) }) {
                    Text("Marcar como publicada manualmente")
                }
            }
        }
    )
}

@Composable
fun PostDetailScreen(vm: CareerRadarViewModel, id: String) {
    val posts by vm.posts.collectAsState()
    val post = posts.find { it.id == id }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        if (post == null) {
            EmptyState("Publicação não encontrada", "Sincronize novamente.")
        } else {
            PostCard(post, vm)
        }
    }
}

fun postStatusLabel(status: String): String = when (status) {
    "nova_sugestao" -> "Nova sugestão"
    "rascunho" -> "Rascunho"
    "revisao" -> "Revisão"
    "aprovada" -> "Aprovada"
    "publicada_manualmente" -> "Publicada manualmente"
    else -> status
}

fun copyPostText(context: Context, post: Post) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val full = buildString {
        append(post.fullText)
        if (post.hashtags.isNotEmpty()) {
            append("\n\n")
            append(post.hashtags.joinToString(" "))
        }
    }
    clipboard.setPrimaryClip(ClipData.newPlainText("post-linkedin", full))
    Toast.makeText(context, "Texto copiado", Toast.LENGTH_SHORT).show()
}

fun sharePostText(context: Context, post: Post) {
    val full = buildString {
        append(post.fullText)
        if (post.hashtags.isNotEmpty()) {
            append("\n\n")
            append(post.hashtags.joinToString(" "))
        }
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, full)
        putExtra(Intent.EXTRA_SUBJECT, post.title)
    }
    context.startActivity(Intent.createChooser(intent, "Compartilhar publicação"))
}
