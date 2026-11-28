@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.caderno.app.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.caderno.app.data.Note
import com.caderno.app.data.NoteKind
import com.caderno.app.data.Notebook
import com.caderno.app.ui.AppViewModel
import com.caderno.app.ui.components.ColorDots
import com.caderno.app.ui.components.formatDateTime
import com.caderno.app.ui.components.formatShortDate
import com.caderno.app.ui.theme.NoteColors
import kotlinx.coroutines.launch

private const val ALL = -1L

@Composable
fun HomeScreen(
    vm: AppViewModel,
    onOpenNote: (Long) -> Unit,
    onOpenReminders: () -> Unit,
    onOpenBackup: () -> Unit,
) {
    val notes by vm.notes.collectAsState()
    val notebooks by vm.notebooks.collectAsState()
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var selectedNotebook by rememberSaveable { mutableStateOf(ALL) }
    var kindFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var editingNotebook by remember { mutableStateOf<Notebook?>(null) }
    var fabMenu by remember { mutableStateOf(false) }

    val currentNotebook = notebooks.firstOrNull { it.id == selectedNotebook }
    if (selectedNotebook != ALL && currentNotebook == null && notebooks.isNotEmpty()) selectedNotebook = ALL

    val visible = notes
        .asSequence()
        .filter { !it.isBlank }
        .filter { selectedNotebook == ALL || it.notebookId == selectedNotebook }
        .filter { kindFilter == null || it.kind.name == kindFilter }
        .filter {
            query.isBlank() || it.title.contains(query, ignoreCase = true) ||
                it.content.contains(query, ignoreCase = true)
        }
        .sortedWith(compareByDescending<Note> { it.pinned }.thenByDescending { it.updatedAt })
        .toList()

    fun create(kind: NoteKind) {
        fabMenu = false
        vm.createNote(currentNotebook?.id ?: notebooks.firstOrNull()?.id, kind, onOpenNote)
    }

    fun delete(note: Note) {
        vm.deleteNote(note)
        scope.launch {
            val r = snackbar.showSnackbar("Anotação excluída", actionLabel = "Desfazer", withDismissAction = true)
            if (r == SnackbarResult.ActionPerformed) vm.restoreNote(note)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawer,
        drawerContent = {
            ModalDrawerSheet {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        "Caderno",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 28.dp, top = 24.dp, bottom = 4.dp),
                    )
                    Text(
                        "Suas anotações ficam salvas no aparelho",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 28.dp, bottom = 16.dp),
                    )
                    NavigationDrawerItem(
                        label = { Text("Todas as anotações") },
                        icon = { Icon(Icons.Filled.Home, null) },
                        badge = { Text(notes.count { !it.isBlank }.toString()) },
                        selected = selectedNotebook == ALL,
                        onClick = { selectedNotebook = ALL; scope.launch { drawer.close() } },
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                    Text(
                        "CADERNOS",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 28.dp, top = 16.dp, bottom = 8.dp),
                    )
                    notebooks.forEach { nb ->
                        NavigationDrawerItem(
                            label = { Text(nb.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            icon = {
                                Box(Modifier.size(14.dp).background(NoteColors.accent(nb.color), CircleShape))
                            },
                            badge = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(notes.count { it.notebookId == nb.id && !it.isBlank }.toString())
                                    IconButton(onClick = { editingNotebook = nb }) {
                                        Icon(Icons.Filled.Edit, "Editar caderno", Modifier.size(18.dp))
                                    }
                                }
                            },
                            selected = selectedNotebook == nb.id,
                            onClick = { selectedNotebook = nb.id; scope.launch { drawer.close() } },
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                    }
                    NavigationDrawerItem(
                        label = { Text("Novo caderno") },
                        icon = { Icon(Icons.Filled.Add, null) },
                        selected = false,
                        onClick = { editingNotebook = Notebook(name = "", color = (notebooks.size % 6) + 1) },
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                    HorizontalDivider(Modifier.padding(vertical = 12.dp, horizontal = 28.dp))
                    NavigationDrawerItem(
                        label = { Text("Lembretes") },
                        icon = { Icon(Icons.Filled.Notifications, null) },
                        badge = {
                            val n = notes.count { (it.reminderAt ?: 0) > System.currentTimeMillis() }
                            if (n > 0) Text(n.toString())
                        },
                        selected = false,
                        onClick = { scope.launch { drawer.close() }; onOpenReminders() },
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                    NavigationDrawerItem(
                        label = { Text("Backup e restauração") },
                        icon = { Icon(Icons.Filled.Refresh, null) },
                        selected = false,
                        onClick = { scope.launch { drawer.close() }; onOpenBackup() },
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                    Spacer(Modifier.height(24.dp))
                }
            }
        },
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbar) },
            topBar = {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawer.open() } }) {
                            Icon(Icons.Filled.Menu, "Menu")
                        }
                    },
                    title = {
                        if (searching) {
                            TextField(
                                value = query,
                                onValueChange = { query = it },
                                placeholder = { Text("Buscar nas anotações") },
                                singleLine = true,
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            Text(currentNotebook?.name ?: "Todas as anotações", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    },
                    actions = {
                        IconButton(onClick = { searching = !searching; if (!searching) query = "" }) {
                            Icon(if (searching) Icons.Filled.Close else Icons.Filled.Search, "Buscar")
                        }
                    },
                )
            },
            floatingActionButton = {
                Box {
                    ExtendedFloatingActionButton(
                        onClick = { fabMenu = true },
                        icon = { Icon(Icons.Filled.Create, null) },
                        text = { Text("Nova") },
                    )
                    DropdownMenu(expanded = fabMenu, onDismissRequest = { fabMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Anotação") },
                            leadingIcon = { Icon(Icons.Filled.Edit, null) },
                            onClick = { create(NoteKind.NOTE) },
                        )
                        DropdownMenuItem(
                            text = { Text("Texto") },
                            leadingIcon = { Icon(Icons.Filled.Create, null) },
                            onClick = { create(NoteKind.TEXT) },
                        )
                        DropdownMenuItem(
                            text = { Text("Lembrete") },
                            leadingIcon = { Icon(Icons.Filled.Notifications, null) },
                            onClick = { create(NoteKind.REMINDER) },
                        )
                    }
                }
            },
        ) { padding ->
            Column(Modifier.padding(padding).fillMaxSize()) {
                Row(
                    Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(selected = kindFilter == null, onClick = { kindFilter = null }, label = { Text("Todas") })
                    NoteKind.entries.forEach { k ->
                        FilterChip(
                            selected = kindFilter == k.name,
                            onClick = { kindFilter = if (kindFilter == k.name) null else k.name },
                            label = { Text(k.plural) },
                        )
                    }
                }
                if (visible.isEmpty()) {
                    EmptyState(searching = query.isNotBlank())
                } else {
                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Adaptive(160.dp),
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 96.dp),
                        verticalItemSpacing = 10.dp,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(visible, key = { it.id }) { note ->
                            NoteCard(
                                note = note,
                                notebook = notebooks.firstOrNull { it.id == note.notebookId }
                                    .takeIf { selectedNotebook == ALL },
                                onClick = { onOpenNote(note.id) },
                                onTogglePin = { vm.togglePin(note) },
                                onDelete = { delete(note) },
                            )
                        }
                    }
                }
            }
        }
    }

    editingNotebook?.let { nb ->
        NotebookDialog(
            notebook = nb,
            canDelete = nb.id != 0L,
            onDismiss = { editingNotebook = null },
            onSave = { vm.saveNotebook(it); editingNotebook = null },
            onDelete = {
                vm.deleteNotebook(nb.id)
                if (selectedNotebook == nb.id) selectedNotebook = ALL
                editingNotebook = null
            },
        )
    }
}

@Composable
private fun EmptyState(searching: Boolean) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            if (searching) Icons.Filled.Search else Icons.Filled.Create, null,
            modifier = Modifier.size(56.dp),
            tint = MaterialTheme.colorScheme.outline,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            if (searching) "Nada encontrado" else "Página em branco",
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            if (searching) "Tente outra palavra." else "Toque em \"Nova\" para escrever uma anotação, um texto ou um lembrete.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun NoteCard(
    note: Note,
    notebook: Notebook?,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Box {
        Card(
            colors = CardDefaults.cardColors(containerColor = NoteColors.of(note.color)),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = { menu = true }),
        ) {
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    if (note.title.isNotBlank()) {
                        Text(
                            note.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    if (note.pinned) {
                        Icon(Icons.Filled.Star, "Fixada", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                    }
                }
                if (note.content.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        note.content,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = if (note.kind == NoteKind.TEXT) 12 else 8,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                note.reminderAt?.let { at ->
                    Spacer(Modifier.height(8.dp))
                    val past = at < System.currentTimeMillis()
                    Row(
                        Modifier
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f), CircleShape)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Notifications, null, Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            formatDateTime(at),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (past) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        buildString {
                            append(note.kind.label)
                            if (notebook != null) append(" · ").append(notebook.name)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        formatShortDate(note.updatedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text(if (note.pinned) "Desafixar" else "Fixar no topo") },
                leadingIcon = { Icon(Icons.Filled.Star, null) },
                onClick = { menu = false; onTogglePin() },
            )
            DropdownMenuItem(
                text = { Text("Excluir") },
                leadingIcon = { Icon(Icons.Filled.Delete, null) },
                onClick = { menu = false; onDelete() },
            )
        }
    }
}

@Composable
private fun NotebookDialog(
    notebook: Notebook,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onSave: (Notebook) -> Unit,
    onDelete: () -> Unit,
) {
    var name by remember { mutableStateOf(notebook.name) }
    var color by remember { mutableStateOf(notebook.color) }
    var confirmDelete by remember { mutableStateOf(false) }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Excluir caderno?") },
            text = { Text("O caderno \"${notebook.name}\" será removido. As anotações dele não serão apagadas: continuam em \"Todas as anotações\".") },
            confirmButton = { TextButton(onClick = onDelete) { Text("Excluir") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (notebook.id == 0L) "Novo caderno" else "Editar caderno") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(16.dp))
                Text("Cor", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                ColorDots(
                    colors = NoteColors.accents.drop(1),
                    selected = color - 1,
                    onSelect = { color = it + 1 },
                    dotSize = 28.dp,
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                )
                if (canDelete) {
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Filled.Delete, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Excluir caderno")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = { onSave(notebook.copy(name = name.trim(), color = color)) },
            ) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
