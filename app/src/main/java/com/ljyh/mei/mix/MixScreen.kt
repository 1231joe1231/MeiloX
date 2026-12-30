package com.ljyh.mei.mix

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ljyh.mei.R
import com.ljyh.mei.source.api.Track
import com.ljyh.mei.ui.screen.source.rememberSourceQueuePlayer
import kotlinx.coroutines.*
import io.github.neoruaa.glasmio.ui.GlasmioListRow

internal fun mixSourceName(context: android.content.Context, source: String) = when (source) {
    "netease" -> context.getString(R.string.lyric_selection_source_netease)
    "qqmusic" -> context.getString(R.string.lyric_selection_source_qq)
    "local" -> context.getString(R.string.library_local_music)
    else -> source
}

@Composable
internal fun MixEntry() {
    var open by remember { mutableStateOf(false) }
    GlasmioListRow(title = stringResource(R.string.mix_title), systemName = "music.note.list",
        showTopSeparator = false, onClick = { open = true })
    if (open) MixScreen(onClose = { open = false })
}

@Composable
internal fun MixScreen(
    incoming: List<Track>? = null,
    onCopied: () -> Unit = {},
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var library by remember { mutableStateOf<MixLibrary?>(null) }
    var active by remember { mutableStateOf<String?>(null) }
    var naming by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf<(() -> Unit)?>(null) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val current = library?.lists?.find { it.id == active }
    val selected = remember(incoming) { incoming?.map(MixTrack::from).orEmpty() }

    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    fun runTask(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                failed = false
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                failed = true
                toast(context.getString(R.string.mix_error))
            } finally { busy = false }
        }
    }
    fun read() = runTask { library = MixStore.read(context) }
    LaunchedEffect(Unit) { read() }

    fun update(old: Mix?, next: Mix?) = runTask {
        library = MixStore.edit(context) { db ->
            if (old != null) db.replace(old, next) else db.copy(lists = db.lists + requireNotNull(next))
        }
        naming = false
        if (incoming != null) {
            val added = requireNotNull(next).tracks.size - (old?.tracks?.size ?: 0)
            toast(context.getString(R.string.mix_copied, added, selected.size - added))
            onCopied()
            onClose()
        } else active = next?.id
    }

    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runTask {
            val snapshot = MixStore.read(context)
            withContext(Dispatchers.IO) {
                requireNotNull(context.contentResolver.openOutputStream(uri, "wt")).use { it.write(snapshot.bytes()) }
            }
            toast(context.getString(R.string.mix_saved))
        }
    }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runTask {
            val backup = withContext(Dispatchers.IO) {
                requireNotNull(context.contentResolver.openInputStream(uri)).use(MixStore::decode)
            }
            confirmation = {
                runTask {
                    library = MixStore.edit(context) { it.merge(backup) }
                    toast(context.getString(R.string.mix_saved))
                }
            }
        }
    }

    fun back() { if (active == null) onClose() else active = null }
    Dialog(onDismissRequest = { if (!busy) back() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding().padding(horizontal = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { back() }, enabled = !busy) { Text(stringResource(R.string.mix_back)) }
                    Text(current?.name ?: stringResource(if (incoming == null) R.string.mix_title else R.string.mix_copy),
                        Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    TextButton(enabled = !busy && library != null, onClick = {
                        name = current?.name.orEmpty()
                        naming = true
                    }) { Text(stringResource(if (current == null) R.string.mix_new else R.string.mix_rename)) }
                }
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (failed) TextButton(onClick = { read() }) { Text(stringResource(R.string.mix_retry)) }
                val db = library
                if (current == null && db != null) {
                    if (incoming == null) Row {
                        TextButton(enabled = !busy, onClick = { export.launch("MeiloX-mixes.json") }) {
                            Text(stringResource(R.string.mix_export))
                        }
                        TextButton(enabled = !busy, onClick = { restore.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) }) {
                            Text(stringResource(R.string.mix_import))
                        }
                    }
                    Text(stringResource(if (incoming == null) R.string.mix_hint else R.string.mix_pick),
                        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                    LazyColumn {
                        items(db.lists, key = { it.id }) { mix ->
                            ListItem(headlineContent = { Text(mix.name) }, trailingContent = { Text(mix.tracks.size.toString()) },
                                modifier = Modifier.clickable(enabled = !busy) {
                                    if (incoming == null) active = mix.id else update(mix, mix.append(selected))
                                })
                        }
                    }
                } else if (current != null) key(current.id) {
                    val tracks = remember(current) { current.tracks.map { it.track() } }
                    val play = rememberSourceQueuePlayer("mix:" + current.id, current.name, shuffle = false)
                    val random = rememberSourceQueuePlayer("mix:" + current.id, current.name, shuffle = true, randomStart = true)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(enabled = tracks.isNotEmpty(), onClick = { play(tracks, 0); onClose() }) {
                            Text(stringResource(R.string.mix_play))
                        }
                        TextButton(enabled = tracks.isNotEmpty(), onClick = { random(tracks, 0); onClose() }) {
                            Text(stringResource(R.string.mix_shuffle))
                        }
                        TextButton(enabled = !busy, onClick = { confirmation = { update(current, null) } }) {
                            Text(stringResource(R.string.mix_delete), color = MaterialTheme.colorScheme.error)
                        }
                    }
                    if (tracks.isEmpty()) Text(stringResource(R.string.mix_empty), Modifier.padding(12.dp))
                    LazyColumn {
                        itemsIndexed(current.tracks, key = { _, song -> song.source.length.toString() + ":" + song.source + song.id }) { i, song ->
                            var menu by remember { mutableStateOf(false) }
                            ListItem(
                                headlineContent = { Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                leadingContent = {
                                    com.ljyh.mei.ui.component.home.PlaylistArtwork(song.artwork, Modifier.size(44.dp))
                                },
                                supportingContent = { Text(mixSourceName(context, song.source) + " · " + song.artists.joinToString(" / "),
                                    maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.clickable { play(tracks, i); onClose() },
                                trailingContent = {
                                    Box {
                                        TextButton(enabled = !busy, onClick = { menu = true }) { Text("•••") }
                                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                            for ((label, position) in listOf(R.string.mix_top to 0,
                                                R.string.mix_up to i - 1, R.string.mix_down to i + 1)) {
                                                DropdownMenuItem(text = { Text(stringResource(label)) },
                                                    enabled = position in tracks.indices && position != i,
                                                    onClick = { menu = false; update(current, current.move(i, position)) })
                                            }
                                            DropdownMenuItem(text = { Text(stringResource(R.string.mix_remove)) }, onClick = {
                                                menu = false
                                                confirmation = { update(current, current.copy(tracks = current.tracks - song)) }
                                            })
                                        }
                                    }
                                })
                        }
                    }
                }
            }
        }
    }
    if (naming) AlertDialog(onDismissRequest = { naming = false },
        title = { Text(stringResource(if (current == null) R.string.mix_new else R.string.mix_rename)) },
        text = { OutlinedTextField(value = name, onValueChange = { name = it.take(120) }, singleLine = true,
            label = { Text(stringResource(R.string.mix_name)) }) },
        confirmButton = {
            TextButton(enabled = !busy && name.isNotBlank() && library?.lists?.none {
                it.id != current?.id && it.name.equals(name.trim(), true)
            } == true, onClick = {
                update(current, current?.copy(name = name.trim()) ?: Mix(name.trim()).append(selected))
            }) { Text(stringResource(R.string.mix_ok)) }
        }, dismissButton = { TextButton(onClick = { naming = false }) { Text(stringResource(R.string.cancel)) } })
    confirmation?.let { action ->
        AlertDialog(onDismissRequest = { confirmation = null },
            text = { Text(stringResource(if (current == null) R.string.mix_merge else R.string.mix_confirm)) },
            confirmButton = { TextButton(onClick = { confirmation = null; action() }) { Text(stringResource(R.string.mix_ok)) } },
            dismissButton = { TextButton(onClick = { confirmation = null }) { Text(stringResource(R.string.cancel)) } })
    }
}
