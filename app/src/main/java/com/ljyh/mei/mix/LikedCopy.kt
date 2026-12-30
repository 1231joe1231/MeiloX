package com.ljyh.mei.mix

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ljyh.mei.R
import com.ljyh.mei.source.api.Track
import kotlinx.coroutines.CancellationException

@Composable
internal fun LikedCopy(load: suspend () -> List<Track>, close: () -> Unit) {
    var rows by remember { mutableStateOf<List<Track>?>(null) }
    var error by remember { mutableStateOf(false) }
    var chosen by remember { mutableStateOf(emptySet<Int>()) }
    var copying by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        try { rows = load() }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { error = true }
    }
    val songs = rows.orEmpty()
    if (copying) {
        MixScreen(remember(chosen) { songs.filterIndexed { i, _ -> i in chosen } },
            onCopied = close, onClose = { copying = false })
        return
    }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding().padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = close) { Text(stringResource(R.string.cancel)) }
                    Spacer(Modifier.weight(1f))
                    TextButton(enabled = chosen.isNotEmpty(), onClick = { copying = true }) {
                        Text(stringResource(R.string.mix_copy) + " (" + chosen.size + ")")
                    }
                }
                when {
                    error -> Text(stringResource(R.string.load_failed))
                    rows == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
                    else -> {
                        TextButton(onClick = {
                            chosen = if (chosen.size == songs.size) emptySet() else songs.indices.toSet()
                        }) { Text(stringResource(R.string.mix_all) + " (" + songs.size + ")") }
                        LazyColumn {
                            itemsIndexed(songs) { i, song ->
                                ListItem(headlineContent = { Text(song.title) },
                                    supportingContent = { Text(song.artists.joinToString(" / ") { it.name }) },
                                    leadingContent = { Checkbox(checked = i in chosen, onCheckedChange = null) },
                                    modifier = Modifier.clickable {
                                        chosen = if (i in chosen) chosen - i else chosen + i
                                    })
                            }
                        }
                    }
                }
            }
        }
    }
}
