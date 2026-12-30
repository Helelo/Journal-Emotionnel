package com.pksoftware.emotions.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.pksoftware.emotions.ui.theme.EvaluationDesEmotionsTheme

@Composable
fun TestScreen(
    words: List<String>,
    index: Int,
    event: String,
    undoneAnswer: Boolean?,
    onAnswer: (Boolean) -> Unit,
    onUndo: () -> Unit,
    onQuit: () -> Unit,
) {
    var confirmQuit by rememberSaveable { mutableStateOf(false) }
    BackHandler { confirmQuit = true }
    val word = words.getOrNull(index) ?: return

    Scaffold { padding ->
        ScreenBody(padding) {
            Column(
                Modifier.widthIn(max = ContentMaxWidth).fillMaxSize().padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { confirmQuit = true }) {
                        Icon(Icons.Default.Close, contentDescription = "Interrompre le test")
                    }
                    Text(
                        "${index + 1} / ${words.size}",
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    // même largeur que le bouton fermer, pour centrer le compteur
                    Spacer(Modifier.size(48.dp))
                }
                LinearProgressIndicator(
                    progress = { index.toFloat() / words.size },
                    modifier = Modifier.fillMaxWidth().height(6.dp).padding(horizontal = 4.dp),
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                )
                if (event.isNotBlank()) {
                    Text(
                        "Événement : $event",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 12.dp, start = 8.dp, end = 8.dp),
                    )
                }

                Column(
                    Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        "Vous êtes-vous senti(e)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(16.dp))
                    AnimatedContent(
                        targetState = word,
                        transitionSpec = { fadeIn(tween(90)) togetherWith fadeOut(tween(60)) },
                        label = "word",
                    ) { w ->
                        Text(
                            w,
                            style = MaterialTheme.typography.displayMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        when (undoneAnswer) {
                            true -> "Vous aviez répondu Oui"
                            false -> "Vous aviez répondu Non"
                            null -> ""
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = { onAnswer(false) },
                        modifier = Modifier.weight(1f).height(84.dp),
                        shape = MaterialTheme.shapes.large,
                    ) {
                        Text("Non", style = MaterialTheme.typography.headlineSmall)
                    }
                    Button(
                        onClick = { onAnswer(true) },
                        modifier = Modifier.weight(1f).height(84.dp),
                        shape = MaterialTheme.shapes.large,
                    ) {
                        Text("Oui", style = MaterialTheme.typography.headlineSmall)
                    }
                }
                TextButton(
                    onClick = onUndo,
                    enabled = index > 0,
                    modifier = Modifier.padding(vertical = 8.dp).height(48.dp),
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.size(8.dp))
                    Text("Précédent")
                }
            }
        }
    }

    if (confirmQuit) {
        AlertDialog(
            onDismissRequest = { confirmQuit = false },
            title = { Text("Interrompre le test ?") },
            text = { Text("Les réponses déjà données ne seront pas enregistrées.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmQuit = false
                        onQuit()
                    },
                ) {
                    Text("Interrompre", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmQuit = false }) { Text("Continuer le test") } },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TestScreenPreview() {
    EvaluationDesEmotionsTheme {
        TestScreen(
            words = listOf("serein", "agacé"),
            index = 1,
            event = "Dispute avec un collègue au travail",
            undoneAnswer = true,
            onAnswer = {},
            onUndo = {},
            onQuit = {},
        )
    }
}
