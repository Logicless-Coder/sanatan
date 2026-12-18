package org.sanatan.reader.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.sanatan.reader.AppDeps
import org.sanatan.reader.data.Progress
import org.sanatan.reader.data.Scripture
import org.sanatan.reader.data.ScriptureSummary
import org.sanatan.reader.data.translationSourceLines

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(app: AppDeps, onOpen: (String) -> Unit) {
    var books by remember { mutableStateOf<List<ScriptureSummary>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        runCatching { app.repo.library() }.onSuccess { books = it }.onFailure { error = it.message }
    }
    val progress by app.prefs.progress.collectAsState(initial = emptyMap())
    val lastRead by app.prefs.lastRead.collectAsState(initial = null)
    var infoFor by remember { mutableStateOf<Scripture?>(null) }
    var infoId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(infoId) { infoFor = infoId?.let { app.repo.scripture(it) } }
    val c = LocalReaderColors.current

    Scaffold(
        containerColor = c.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("सनातन", fontFamily = NotoSerifDeva, fontSize = 24.sp, color = c.accent)
                        Text("Scriptures in the original Sanskrit", style = MaterialTheme.typography.bodySmall, color = c.muted)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = c.background),
            )
        },
    ) { pad ->
        when {
            error != null -> Text("Could not load texts: $error", Modifier.padding(pad).padding(24.dp))
            books == null -> Unit
            else -> {
                val list = books!!
                val resume = list.firstOrNull { it.id == lastRead }?.takeIf { progress[it.id] != null }
                LazyColumn(
                    Modifier.fillMaxSize().padding(pad),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (resume != null) {
                        item {
                            ResumeCard(resume, progress[resume.id]!!) { onOpen(resume.id) }
                        }
                        item {
                            Text("Library", style = MaterialTheme.typography.titleSmall, color = c.muted, modifier = Modifier.padding(top = 8.dp))
                        }
                    }
                    items(list, key = { it.id }) { b ->
                        BookCard(b, progress[b.id], onClick = { onOpen(b.id) }, onInfo = { infoId = b.id })
                    }
                }
            }
        }
    }

    infoFor?.let { s ->
        AlertDialog(
            onDismissRequest = { infoId = null },
            confirmButton = { TextButton(onClick = { infoId = null }) { Text("Close") } },
            title = { Text(s.titleEn) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    s.source?.let { Text("Sanskrit source: $it") }
                    s.translationSourceLines().forEach { Text("Translation, $it") }
                    s.license?.let { Text("License: $it") }
                    s.note?.let { Text(it, color = c.muted) }
                    s.notes.forEach { Text("• $it", color = c.muted, style = MaterialTheme.typography.bodySmall) }
                }
            },
        )
    }
}

@Composable
private fun ResumeCard(b: ScriptureSummary, p: Progress, onClick: () -> Unit) {
    val c = LocalReaderColors.current
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = c.accent.copy(alpha = if (c.isDark) 0.22f else 0.12f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp)) {
            Text("Continue reading", style = MaterialTheme.typography.labelLarge, color = c.accent)
            Spacer(Modifier.height(6.dp))
            Text(b.title, fontFamily = NotoSerifDeva, fontSize = 22.sp, color = c.text)
            Text("${b.titleEn} · verse ${p.verseId}", color = c.muted, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(12.dp))
            ProgressLine(p)
        }
    }
}

@Composable
private fun BookCard(b: ScriptureSummary, p: Progress?, onClick: () -> Unit, onInfo: () -> Unit) {
    val c = LocalReaderColors.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = c.surface),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(start = 20.dp, top = 16.dp, bottom = 16.dp, end = 8.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(b.title, fontFamily = NotoSerifDeva, fontSize = 22.sp, color = c.text)
                Text(b.titleEn, fontWeight = FontWeight.Medium, color = c.text)
                Text("${b.chapterCount} chapters · ${b.verseCount} verses", color = c.muted, style = MaterialTheme.typography.bodySmall)
                if (p != null) {
                    Spacer(Modifier.height(10.dp))
                    ProgressLine(p)
                }
            }
            IconButton(onClick = onInfo) { Icon(Icons.Outlined.Info, contentDescription = "About this text", tint = c.muted) }
        }
    }
}

@Composable
private fun ProgressLine(p: Progress) {
    val c = LocalReaderColors.current
    val frac = if (p.totalVerses > 0) (p.verseIndex + 1f) / p.totalVerses else 0f
    Row(verticalAlignment = Alignment.CenterVertically) {
        LinearProgressIndicator(
            progress = { frac },
            modifier = Modifier.weight(1f).height(4.dp),
            color = c.accent,
            trackColor = c.divider,
            drawStopIndicator = {},
        )
        Text("  ${(frac * 100).toInt()}%", color = c.muted, style = MaterialTheme.typography.bodySmall)
    }
}
