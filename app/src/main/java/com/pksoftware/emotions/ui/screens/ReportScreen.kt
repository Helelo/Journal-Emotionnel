package com.pksoftware.emotions.ui.screens

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.pksoftware.emotions.data.ALL_EQUAL
import com.pksoftware.emotions.data.Analysis
import com.pksoftware.emotions.data.Emotion
import com.pksoftware.emotions.data.EmotionScore
import com.pksoftware.emotions.data.NOTE
import com.pksoftware.emotions.data.NO_YES
import com.pksoftware.emotions.data.TestRecord
import com.pksoftware.emotions.data.figures
import com.pksoftware.emotions.data.leastLabel
import com.pksoftware.emotions.data.mostLabel
import com.pksoftware.emotions.data.names
import com.pksoftware.emotions.data.pct
import com.pksoftware.emotions.data.summary
import com.pksoftware.emotions.pdf.PdfReportWriter
import com.pksoftware.emotions.ui.theme.EvaluationDesEmotionsTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

private const val TAG = "ReportScreen"
private const val PDF_MIME = "application/pdf"

@Composable
fun ReportScreen(record: TestRecord, onHome: () -> Unit) {
    BackHandler(onBack = onHome)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var sharing by remember { mutableStateOf(false) }

    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(PDF_MIME)) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                try {
                    val out = context.contentResolver.openOutputStream(uri) ?: return@withContext false
                    out.use { PdfReportWriter.write(record, it) }
                    true
                } catch (e: IOException) {
                    Log.e(TAG, "enregistrement du PDF impossible", e)
                    false
                }
            }
            snackbar.showSnackbar(if (saved) "PDF enregistré" else "Impossible d'enregistrer le PDF")
        }
    }

    fun share() {
        if (sharing) return
        sharing = true
        scope.launch {
            try {
                sharePdf(context, record)
            } catch (e: IOException) {
                Log.e(TAG, "partage du PDF impossible", e)
                snackbar.showSnackbar("Impossible de partager le PDF")
            } finally {
                sharing = false
            }
        }
    }

    Scaffold(
        topBar = {
            AppBar("Rapport", backLabel = "Menu principal", onBack = onHome) {
                IconButton(onClick = ::share) {
                    Icon(Icons.Default.Share, contentDescription = "Partager le PDF")
                }
            }
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
                Row(
                    Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                ) {
                    OutlinedButton(
                        onClick = onHome,
                        modifier = Modifier.weight(1f).widthIn(max = 300.dp).height(56.dp),
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                    ) {
                        Text("Menu principal", maxLines = 1)
                    }
                    Button(
                        onClick = { saveLauncher.launch(PdfReportWriter.fileName(record)) },
                        modifier = Modifier.weight(1.3f).widthIn(max = 340.dp).height(56.dp),
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                    ) {
                        Text("Enregistrer en PDF", maxLines = 1)
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        ScreenBody(padding) {
            LazyColumn(
                modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item { ReportHeader(record) }
                item { SummaryCards(record.analysis) }
                item {
                    SectionCard("Pourcentage par émotion") {
                        record.analysis.scores.forEach { BarRow(it) }
                    }
                }
                item {
                    SectionCard("Détail par émotion") {
                        record.analysis.scores.forEachIndexed { i, s ->
                            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            DetailRow(s)
                        }
                    }
                }
                item {
                    Text(
                        NOTE,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportHeader(record: TestRecord) {
    Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(record.patientName, style = MaterialTheme.typography.headlineSmall)
        Text(
            record.formattedDate,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (record.therapistName.isNotBlank()) {
            Text(
                "Thérapeute : ${record.therapistName}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (record.event.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                "Événement",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(record.event, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun SummaryCards(a: Analysis) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        when {
            a.dominant.isEmpty() -> StatCard("Émotion la plus présente", NO_YES)
            a.allEqual -> StatCard("Émotions", ALL_EQUAL, a.dominant.first().percent.pct())
            // même hauteur pour les 2 cartes
            else -> Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(
                    a.mostLabel(),
                    a.dominant.names(),
                    a.dominant.figures(),
                    a.dominant,
                    Modifier.weight(1f).fillMaxHeight(),
                    labelLines = 2,
                )
                StatCard(
                    a.leastLabel(),
                    a.weakest.names(),
                    a.weakest.figures(),
                    a.weakest,
                    Modifier.weight(1f).fillMaxHeight(),
                    labelLines = 2,
                )
            }
        }
        StatCard("Réponses Oui", "${a.yesCount} sur ${a.questionCount}", a.yesPercent.pct())
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    detail: String? = null,
    emotions: List<EmotionScore> = emptyList(),
    modifier: Modifier = Modifier,
    labelLines: Int = 1,
) {
    OutlinedCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minLines = labelLines,
            )
            // plusieurs émotions à égalité : les pastilles passent au-dessus des noms
            if (emotions.size > 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    emotions.forEach { EmotionDot(it.emotion, 12.dp) }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (emotions.size == 1) {
                    EmotionDot(emotions.first().emotion, 12.dp)
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    value,
                    style = if (emotions.size > 1) {
                        MaterialTheme.typography.titleMedium
                    } else {
                        MaterialTheme.typography.titleLarge
                    },
                )
            }
            if (detail != null) {
                Text(
                    detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun BarRow(s: EmotionScore) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(s.emotion.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(84.dp))
        Box(
            Modifier
                .weight(1f)
                .height(12.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            if (s.count > 0) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(s.ratio.coerceAtLeast(0.03f))
                        .clip(CircleShape)
                        .background(Color(s.emotion.color)),
                )
            }
        }
        // % alignés à droite, fractions alignées sur la barre oblique
        Text(
            s.percent.pct(),
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.width(54.dp),
        )
        Text(
            s.count.toString(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.width(30.dp),
        )
        Text(
            "/${s.total}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.width(24.dp),
        )
    }
}

@Composable
private fun DetailRow(s: EmotionScore) {
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmotionDot(s.emotion)
            Spacer(Modifier.width(8.dp))
            Text(s.emotion.label, style = MaterialTheme.typography.titleSmall)
            if (s.count == 0) {
                Spacer(Modifier.width(10.dp))
                Text(
                    NO_YES,
                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            s.summary(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 18.dp),
        )
        if (s.count > 0) {
            Text(
                s.selected.joinToString(", "),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = 18.dp, top = 4.dp),
            )
        }
    }
}

@Composable
private fun EmotionDot(emotion: Emotion, size: Dp = 10.dp) {
    Box(Modifier.size(size).background(Color(emotion.color), CircleShape))
}

private suspend fun sharePdf(context: Context, record: TestRecord) {
    val file = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "rapports").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        File(dir, PdfReportWriter.fileName(record)).also { f ->
            f.outputStream().use { PdfReportWriter.write(record, it) }
        }
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = PDF_MIME
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Évaluation des émotions de ${record.patientName}")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Partager le rapport"))
}

@Preview(showBackground = true, heightDp = 1500)
@Composable
private fun ReportScreenPreview() {
    EvaluationDesEmotionsTheme {
        ReportScreen(previewRecord(), onHome = {})
    }
}
