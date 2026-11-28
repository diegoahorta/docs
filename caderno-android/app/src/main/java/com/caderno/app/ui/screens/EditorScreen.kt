@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.caderno.app.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.caderno.app.data.Note
import com.caderno.app.data.NoteKind
import com.caderno.app.ui.AppViewModel
import com.caderno.app.ui.components.ColorDots
import com.caderno.app.ui.components.LinedTextField
import com.caderno.app.ui.components.formatDateTime
import com.caderno.app.ui.components.pickDateTime
import com.caderno.app.ui.components.wordCount
import com.caderno.app.ui.theme.LocalPaper
import com.caderno.app.ui.theme.NoteColors
import kotlinx.coroutines.delay

@Composable
fun EditorScreen(vm: AppViewModel, noteId: Long, onBack: () -> Unit) {
    val context = LocalContext.current
    val notes by vm.notes.collectAsState()
    val notebooks by vm.notebooks.collectAsState()
    val loaded by vm.loaded.collectAsState()
    val original = notes.firstOrNull { it.id == noteId }

    var initialized by rememberSaveable { mutableStateOf(false) }
    var title by rememberSaveable { mutableStateOf("") }
    var content by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableStateOf(NoteKind.NOTE.name) }
    var color by rememberSaveable { mutableStateOf(0) }
    var notebookId by rememberSaveable { mutableStateOf<Long?>(null) }
    var reminderAt by rememberSaveable { mutableStateOf<Long?>(null) }
    var pinned by rememberSaveable { mutableStateOf(false) }
    var deleted by remember { mutableStateOf(false) }

    var showColors by remember { mutableStateOf(false) }
    var kindMenu by remember { mutableStateOf(false) }
    var notebookMenu by remember { mutableStateOf(false) }
    var moreMenu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(original, loaded) {
        if (!initialized && original != null) {
            title = original.title
            content = original.content
            kind = original.kind.name
            color = original.color
            notebookId = original.notebookId
            reminderAt = original.reminderAt
            pinned = original.pinned
            initialized = true
        } else if (loaded && original == null && !initialized) {
            onBack() // anotação não existe mais
        }
    }

    fun current(): Note? = original?.copy(
        title = title, content = content, kind = NoteKind.from(kind), color = color,
        notebookId = notebookId, reminderAt = reminderAt, pinned = pinned,
    )

    fun changed(n: Note, base: Note) = n.copy(updatedAt = base.updatedAt) != base

    // salvamento automático (pequena espera após parar de digitar)
    LaunchedEffect(title, content, kind, color, notebookId, reminderAt, pinned) {
        if (!initialized || deleted) return@LaunchedEffect
        val base = original ?: return@LaunchedEffect
        val n = current() ?: return@LaunchedEffect
        if (!changed(n, base)) return@LaunchedEffect
        delay(600)
        vm.saveNote(n.copy(updatedAt = System.currentTimeMillis()))
    }

    val latest by rememberUpdatedState(current())
    val latestOriginal by rememberUpdatedState(original)

    fun flush(finishing: Boolean) {
        if (!initialized || deleted) return
        val base = latestOriginal ?: return
        val n = latest ?: return
        val toSave = if (changed(n, base)) n.copy(updatedAt = System.currentTimeMillis()) else base
        if (finishing) vm.finishEditing(toSave) else if (toSave !== base) vm.saveNote(toSave)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { flush(finishing = false) }

    DisposableEffect(Unit) {
        onDispose {
            val rotating = (context as? Activity)?.isChangingConfigurations == true
            flush(finishing = !rotating)
        }
    }

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    fun chooseReminder() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        pickDateTime(context, reminderAt) { reminderAt = it }
    }

    fun share() {
        val text = listOf(title, content).filter { it.isNotBlank() }.joinToString("\n\n")
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        if (title.isNotBlank()) send.putExtra(Intent.EXTRA_SUBJECT, title)
        context.startActivity(Intent.createChooser(send, "Compartilhar"))
    }

    val bg = NoteColors.of(color)
    val noteKind = NoteKind.from(kind)

    Scaffold(
        containerColor = bg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = bg),
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") }
                },
                title = {},
                actions = {
                    IconButton(onClick = { pinned = !pinned }) {
                        Icon(
                            Icons.Filled.Star, if (pinned) "Desafixar" else "Fixar",
                            tint = if (pinned) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        )
                    }
                    IconButton(onClick = { chooseReminder() }) {
                        Icon(Icons.Filled.Notifications, "Lembrete")
                    }
                    IconButton(onClick = { share() }) { Icon(Icons.Filled.Share, "Compartilhar") }
                    Box {
                        IconButton(onClick = { moreMenu = true }) { Icon(Icons.Filled.MoreVert, "Mais") }
                        DropdownMenu(expanded = moreMenu, onDismissRequest = { moreMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Cor da folha") },
                                leadingIcon = { Icon(Icons.Filled.Create, null) },
                                onClick = { moreMenu = false; showColors = !showColors },
                            )
                            DropdownMenuItem(
                                text = { Text("Excluir") },
                                leadingIcon = { Icon(Icons.Filled.Delete, null) },
                                onClick = { moreMenu = false; confirmDelete = true },
                            )
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            FlowRow(
                Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box {
                    AssistChip(
                        onClick = { kindMenu = true },
                        label = { Text(noteKind.label) },
                        trailingIcon = { Icon(Icons.Filled.ArrowDropDown, null, Modifier.size(18.dp)) },
                    )
                    DropdownMenu(expanded = kindMenu, onDismissRequest = { kindMenu = false }) {
                        NoteKind.entries.forEach { k ->
                            DropdownMenuItem(text = { Text(k.label) }, onClick = {
                                kind = k.name; kindMenu = false
                                if (k == NoteKind.REMINDER && reminderAt == null) chooseReminder()
                            })
                        }
                    }
                }
                Box {
                    AssistChip(
                        onClick = { notebookMenu = true },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.List, null, Modifier.size(18.dp)) },
                        label = { Text(notebooks.firstOrNull { it.id == notebookId }?.name ?: "Sem caderno") },
                        trailingIcon = { Icon(Icons.Filled.ArrowDropDown, null, Modifier.size(18.dp)) },
                    )
                    DropdownMenu(expanded = notebookMenu, onDismissRequest = { notebookMenu = false }) {
                        notebooks.forEach { nb ->
                            DropdownMenuItem(text = { Text(nb.name) }, onClick = { notebookId = nb.id; notebookMenu = false })
                        }
                        DropdownMenuItem(text = { Text("Sem caderno") }, onClick = { notebookId = null; notebookMenu = false })
                    }
                }
                reminderAt?.let { at ->
                    AssistChip(
                        onClick = { chooseReminder() },
                        leadingIcon = { Icon(Icons.Filled.Notifications, null, Modifier.size(18.dp)) },
                        label = { Text(formatDateTime(at)) },
                        trailingIcon = {
                            IconButton(onClick = { reminderAt = null }, modifier = Modifier.size(20.dp)) {
                                Icon(Icons.Filled.Close, "Remover lembrete", Modifier.size(16.dp))
                            }
                        },
                        colors = if (at < System.currentTimeMillis())
                            AssistChipDefaults.assistChipColors(labelColor = MaterialTheme.colorScheme.outline)
                        else AssistChipDefaults.assistChipColors(),
                    )
                }
            }

            if (showColors) {
                ColorDots(
                    colors = (0 until NoteColors.count).map { NoteColors.of(it) },
                    selected = color,
                    onSelect = { color = it },
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }

            val titleStyle = TextStyle(
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            BasicTextField(
                value = title,
                onValueChange = { title = it },
                textStyle = titleStyle,
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 36.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
                decorationBox = { inner ->
                    Box {
                        if (title.isEmpty()) Text("Título", style = titleStyle.copy(color = LocalPaper.current.hint))
                        inner()
                    }
                },
            )

            LinedTextField(
                value = content,
                onValueChange = { content = it },
                placeholder = when (noteKind) {
                    NoteKind.REMINDER -> "Do que você precisa lembrar?"
                    NoteKind.TEXT -> "Escreva seu texto…"
                    NoteKind.NOTE -> "Comece a anotar…"
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 520.dp),
            )

            Text(
                buildString {
                    original?.let { append("Editado ").append(formatDateTime(it.updatedAt)).append(" · ") }
                    append(wordCount(content)).append(" palavras · ")
                    append(content.length).append(" caracteres")
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 36.dp, end = 16.dp, bottom = 24.dp),
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Excluir anotação?") },
            text = { Text("Esta ação não pode ser desfeita.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    original?.let { deleted = true; vm.deleteNote(it) }
                    onBack()
                }) { Text("Excluir", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
        )
    }
}

