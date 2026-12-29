package fr.cabas.courses.ui.settings

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.cabas.courses.R
import fr.cabas.courses.data.Backup
import fr.cabas.courses.data.BackupReading
import fr.cabas.courses.data.BackupRepository
import fr.cabas.courses.data.StoreRepository
import fr.cabas.courses.ui.common.CardShape
import fr.cabas.courses.ui.common.ConfirmDialog
import fr.cabas.courses.ui.common.LocalMessenger
import fr.cabas.courses.ui.common.card
import fr.cabas.courses.ui.theme.CabasTheme
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Un fichier lisible, en attente de confirmation. */
private class ReadyToImport(val backup: Backup, val fileName: String)

/** US-16 et US-17. [appScope] : un export ou un import commencé va au bout, même si l'on quitte la page. */
@Composable
fun BackupSection(stores: StoreRepository, backups: BackupRepository, appScope: CoroutineScope) {
    val messenger = LocalMessenger.current
    val list by stores.stores.collectAsStateWithLifecycle(initialValue = emptyList())
    var chosen by rememberSaveable { mutableStateOf<Uri?>(null) }
    var ready by remember { mutableStateOf<ReadyToImport?>(null) }
    val exporting = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            appScope.launch {
                if (backups.export(uri)) {
                    messenger.show(R.string.export_done, backups.fileName(uri))
                } else {
                    messenger.show(R.string.export_failed)
                }
            }
        }
    }
    val importing = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { chosen = it }

    // Le fichier est lu en entier avant la question : un fichier illisible ne la pose même pas.
    LaunchedEffect(chosen) {
        val uri = chosen ?: return@LaunchedEffect
        when (val reading = backups.read(uri)) {
            is BackupReading.Valid -> ready = ReadyToImport(reading.backup, backups.fileName(uri))
            BackupReading.TooRecent -> {
                messenger.show(R.string.import_too_recent)
                chosen = null
            }
            BackupReading.Unreadable -> {
                messenger.show(R.string.import_unreadable)
                chosen = null
            }
        }
    }

    fun open(launch: () -> Unit) = try {
        launch()
    } catch (_: ActivityNotFoundException) {
        messenger.show(R.string.no_file_app)
    }

    val fileName = stringResource(R.string.export_file, LocalDate.now().toString())
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.backup), Modifier.semantics { heading() }, fontWeight = FontWeight.Bold)
        Column(Modifier.fillMaxWidth().card().clip(CardShape)) {
            Action(stringResource(R.string.export), stringResource(R.string.export_note)) {
                open { exporting.launch(fileName) }
            }
            HorizontalDivider(color = CabasTheme.colors.chip)
            Action(stringResource(R.string.import_file), stringResource(R.string.import_note)) {
                // Tous les types : certaines apps ne reconnaissent pas un fichier .json et le griseraient.
                open { importing.launch(arrayOf("*/*")) }
            }
        }
    }

    ready?.let { file ->
        fun close() {
            ready = null
            chosen = null
        }
        ConfirmDialog(
            title = stringResource(R.string.import_title),
            body = if (list.isEmpty()) {
                stringResource(R.string.import_body_empty, file.fileName)
            } else {
                pluralStringResource(R.plurals.import_body, list.size, list.size, file.fileName)
            },
            confirm = stringResource(R.string.import_confirm),
            cancel = stringResource(R.string.import_cancel),
            onConfirm = {
                close()
                appScope.launch {
                    val done = backups.restore(file.backup)
                    messenger.show(if (done) R.string.import_done else R.string.import_unreadable)
                }
            },
            onCancel = ::close,
        )
    }
}

@Composable
private fun Action(title: String, note: String, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start,
    ) {
        Text(title, fontWeight = FontWeight.Medium)
        Text(note, fontSize = 14.sp, lineHeight = 19.sp, color = CabasTheme.colors.secondary)
    }
}
