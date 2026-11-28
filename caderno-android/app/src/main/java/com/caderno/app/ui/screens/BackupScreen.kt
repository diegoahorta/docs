@file:OptIn(ExperimentalMaterial3Api::class)

package com.caderno.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.caderno.app.data.BackupManager
import com.caderno.app.ui.AppViewModel
import com.caderno.app.ui.components.formatDateTime
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private sealed interface RestoreSource {
    data class FromUri(val uri: Uri) : RestoreSource
    data class FromFile(val file: File) : RestoreSource
}

@Composable
fun BackupScreen(vm: AppViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val notes by vm.notes.collectAsState()
    val notebooks by vm.notebooks.collectAsState()
    var version by remember { mutableIntStateOf(0) }
    var pendingRestore by remember { mutableStateOf<RestoreSource?>(null) }
    var busy by remember { mutableStateOf(false) }

    val localBackups = remember(version) { BackupManager.localBackups(context) }
    val lastBackup = remember(version) { BackupManager.lastBackup(context) }

    fun run(success: String, block: suspend () -> Unit) {
        scope.launch {
            busy = true
            val msg = runCatching { block() }.fold({ success }, { "Erro: ${it.message ?: "falha desconhecida"}" })
            busy = false
            version++
            snackbar.showSnackbar(msg)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) run("Backup exportado com sucesso") { BackupManager.exportTo(context, uri) }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingRestore = RestoreSource.FromUri(uri)
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text("Backup e restauração") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Seus dados", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text("${notes.count { !it.isBlank }} anotações em ${notebooks.size} cadernos")
                    Text(
                        if (lastBackup > 0) "Último backup: ${formatDateTime(lastBackup)}" else "Nenhum backup feito ainda",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text("Arquivo de backup", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            Text(
                "Salve um arquivo .json em qualquer lugar (Downloads, cartão SD, pendrive ou Google Drive) e use-o para restaurar neste ou em outro celular.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(
                enabled = !busy,
                onClick = {
                    val stamp = SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.US).format(Date())
                    exportLauncher.launch("caderno-backup_$stamp.json")
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.Share, null); Spacer(Modifier.width(8.dp)); Text("Exportar backup")
            }
            OutlinedButton(
                enabled = !busy,
                onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.Refresh, null); Spacer(Modifier.width(8.dp)); Text("Restaurar de um arquivo")
            }

            HorizontalDivider(Modifier.padding(vertical = 4.dp))

            Text("Backups no aparelho", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            Text(
                "O app faz um backup automático por dia (guarda os 10 mais recentes). Funciona sem internet.",
                style = MaterialTheme.typography.bodyMedium,
            )
            FilledTonalButton(
                enabled = !busy,
                onClick = { run("Backup salvo no aparelho") { BackupManager.backupNow(context) } },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.Add, null); Spacer(Modifier.width(8.dp)); Text("Fazer backup agora")
            }
            if (localBackups.isEmpty()) {
                Text(
                    "Nenhum backup local ainda.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            localBackups.forEach { file ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Done, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(formatDateTime(file.lastModified()), fontWeight = FontWeight.Medium)
                            Text(
                                when {
                                    file.name.contains("_auto") -> "Automático"
                                    file.name.contains("antes-restauracao") -> "Segurança (antes de restaurar)"
                                    else -> "Manual"
                                } + " · ${(file.length() / 1024).coerceAtLeast(1)} KB",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(enabled = !busy, onClick = { pendingRestore = RestoreSource.FromFile(file) }) {
                            Text("Restaurar")
                        }
                    }
                }
            }

            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Filled.Info, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(8.dp))
                Text(
                    "Se o backup do Google estiver ativo no seu Android, o Caderno também é incluído nele automaticamente.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    pendingRestore?.let { source ->
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            title = { Text("Restaurar backup?") },
            text = {
                Text(
                    "As anotações atuais serão substituídas pelas do backup. " +
                        "Antes disso, um backup de segurança do estado atual será salvo no aparelho."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingRestore = null
                    run("Backup restaurado") {
                        when (source) {
                            is RestoreSource.FromUri -> BackupManager.importFrom(context, source.uri)
                            is RestoreSource.FromFile -> BackupManager.restoreFile(context, source.file)
                        }
                    }
                }) { Text("Restaurar") }
            },
            dismissButton = { TextButton(onClick = { pendingRestore = null }) { Text("Cancelar") } },
        )
    }
}
