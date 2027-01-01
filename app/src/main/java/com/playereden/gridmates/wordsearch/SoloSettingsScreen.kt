package com.playereden.gridmates.wordsearch

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.playereden.gridmates.wordsearch.core.WoodlandCollection

/**
 * Small QA-friendly backup screen. Uses Android's document picker rather than
 * broad storage permissions; the player explicitly chooses where data goes.
 */
@Composable
internal fun SoloSettingsScreen(
    store: SoloStore,
    backups: GameBackupManager? = null,
    onPreviewArtwork: (() -> Unit)? = null,
    displayMode: DisplayMode = DisplayMode.STANDARD,
    music: CozyPuzzleMusic? = null,
    onDisplayModeChange: (DisplayMode) -> Unit = {}
) {
    val context = LocalContext.current
    var message by rememberSaveable { mutableStateOf("") }
    // Shell supplies the whole-game coordinator and startup recovery gate.
    val backupManager = remember(backups, store, context) {
        backups ?: GameBackupManager(context, store, books = { null })
    }
    var pendingImport by remember { mutableStateOf<GameBackupPreview?>(null) }

    val export = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                val stream = requireNotNull(context.contentResolver.openOutputStream(uri))
                stream.use { it.write(backupManager.exportBackup().toByteArray(Charsets.UTF_8)) }
                message = "Backup exported to your chosen location."
            } catch (ex: Exception) {
                message = "Could not export backup. Please try another folder."
            }
        }
    }
    val import = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val raw = BackupDocumentReader.readUtf8(
                    requireNotNull(context.contentResolver.openInputStream(uri)))
                pendingImport = backupManager.previewBackup(raw)
                message = ""
            } catch (ex: Exception) {
                message = "This is not a supported GridMates: Word Search backup."
            }
        }
    }

    if (pendingImport != null) {
        val backup = requireNotNull(pendingImport)
        val preview = backup.profile
        val portrait = WoodlandCollection.portraits.firstOrNull {
            it.id == preview.identity.portraitId
        }?.label ?: "Woodland portrait"
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("Replace saved progress?") },
            text = {
                Column(
                    Modifier.heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Text("This backup contains:",
                        fontWeight = FontWeight.SemiBold, color = Forest)
                    Text("Profile: " + preview.identity.displayName + " · " + portrait)
                    Text(preview.completions.toString() + " Solo puzzles · " +
                        preview.dailyCompletions + " Daily puzzles",
                        color = Muted)
                    Text(preview.active.foundIds.size.toString() +
                        " words saved in the current Solo puzzle.",
                        color = Muted)
                    Text(preview.raceResults.size.toString() +
                        " completed Shared Board Race results.",
                        color = Muted)
                    Text(preview.duelResults.size.toString() +
                        " completed Speed Duel results.",
                        color = Muted)
                    Text(when {
                        backup.includesBooks -> "${backup.completedPages} completed book pages · " +
                            "${backup.savedPages} saved book pages. Bookmarks, words, hints and time are included."
                        backup.portableRestoreJournal != null ->
                            "Earned rewards carry over. Preview book saves stay in the QA app."
                        else -> "This backup has no book pages. Your current book progress will be kept."
                    }, color = Muted)
                    Text("Restoring replaces your current Word Search profile, " +
                        "puzzle and records on this phone. Export the current " +
                        "progress first if you want a copy.",
                        color = Gold, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    music?.setAllowed(false)
                    val restored = backupManager.restoreBackup(backup.raw)
                    music?.setAllowed(!backupManager.needsRecovery)
                    message = if (restored)
                        "Backup restored. Your saved progress is ready."
                    else backupManager.message
                    pendingImport = null
                }) { Text("Restore backup") }
            },
            dismissButton = {
                TextButton(onClick = { pendingImport = null }) { Text("Keep current") }
            }
        )
    }

    StorybookHeading(
        eyebrow = "GridMates · Settings",
        title = "Settings & backup",
        subtitle = "Your progress stays on this device"
    )

    PaperPanel(Modifier.fillMaxWidth()) {
        Ws15SectionHeading(
            glyph = Ws15SectionGlyph.BACKUP,
            title = "Backup & restore",
            subtitle = "Keep your progress"
        )
        Text("Puzzles save automatically. Export a backup before uninstalling, " +
            "clearing app storage, or switching phones. Uninstalling removes " +
            "your locally saved progress.",
            color = Muted, style = MaterialTheme.typography.bodyMedium)
        Text(store.profile.completions.toString() + " Solo · " +
            store.profile.dailyCompletions + " Daily · " +
            store.profile.raceResults.size + " Races · " +
            store.profile.duelResults.size + " Duels",
            color = Forest, style = MaterialTheme.typography.labelLarge)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val stacked = maxWidth < 350.dp ||
                LocalDensity.current.fontScale >= 1.3f
            if (stacked) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        export.launch("GridMates-WordSearch-Backup.json")
                    }, modifier = Modifier.fillMaxWidth()) { Text("Export backup") }
                    OutlinedButton(onClick = {
                        import.launch(arrayOf("application/json", "text/plain",
                            "application/octet-stream"))
                    }, modifier = Modifier.fillMaxWidth()) { Text("Restore backup") }
                }
            } else {
                Row(Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        export.launch("GridMates-WordSearch-Backup.json")
                    }, modifier = Modifier.weight(1f)) { Text("Export backup") }
                    OutlinedButton(onClick = {
                        import.launch(arrayOf("application/json", "text/plain",
                            "application/octet-stream"))
                    }, modifier = Modifier.weight(1f)) { Text("Restore backup") }
                }
            }
        }
        if (message.isNotBlank()) {
            Column(Modifier.fillMaxWidth().semantics {
                liveRegion = LiveRegionMode.Polite
            }) {
                Text(message, color = Forest, style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = { message = "" }) { Text("Dismiss") }
            }
        }
        Text("Export includes Solo and Quick Play, Daily, completed Race and Duel results, " +
            "your profile and collections, plus available book progress and unfinished pages. " +
            "Restore asks before replacing progress. Older Solo backups keep your current books.",
            color = Muted, style = MaterialTheme.typography.bodySmall)
        Text("Before reinstalling, export a backup and verify the file. " +
            "If Android reports a signing conflict, uninstalling removes " +
            "the local save. Restore your backup after reinstalling.",
            color = Muted, style = MaterialTheme.typography.bodySmall)
    }

    PaperPanel(Modifier.fillMaxWidth()) {
        Ws15SectionHeading(
            glyph = Ws15SectionGlyph.PREFERENCES,
            title = "Display mode",
            subtitle = "Choose how Android system bars appear"
        )
        Text("Current mode: " + displayMode.label,
            color = Forest, style = MaterialTheme.typography.labelLarge)
        Row(Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (displayMode == DisplayMode.STANDARD) {
                Button(onClick = { onDisplayModeChange(DisplayMode.STANDARD) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text("Standard")
                }
                OutlinedButton(onClick = { onDisplayModeChange(DisplayMode.FULLSCREEN) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text("Fullscreen")
                }
            } else {
                OutlinedButton(onClick = { onDisplayModeChange(DisplayMode.STANDARD) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text("Standard")
                }
                Button(onClick = { onDisplayModeChange(DisplayMode.FULLSCREEN) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text("Fullscreen")
                }
            }
        }
        Text("Standard keeps Android's controls visible over parchment. " +
            "Fullscreen hides the status and navigation bars; swipe in from " +
            "a screen edge to reveal them temporarily. This device remembers " +
            "your choice, and you can switch back at any time.",
            color = Muted, style = MaterialTheme.typography.bodySmall)
    }

    PaperPanel(Modifier.fillMaxWidth()) {
        Ws15SectionHeading(
            glyph = Ws15SectionGlyph.PREFERENCES,
            title = "Gameplay preferences",
            subtitle = "Puzzle feel"
        )
        Text("Adjust sound and gentle vibrations while playing: " +
            "open a puzzle, choose Options, then Feedback settings. " +
            "Your preferences remain on this device.",
            color = Muted, style = MaterialTheme.typography.bodyMedium)
    }

    if (music != null) MusicCorner(music)

    PaperPanel(Modifier.fillMaxWidth()) {
        Ws15SectionHeading(
            glyph = Ws15SectionGlyph.JOURNAL,
            title = "About Word Search"
        )
        Text("Good puzzles. Good company.", color = Muted)
        Text("Play Solo or Daily without a connection. Nearby games use the " +
            "same Wi-Fi and share your display name with a partner. " +
            "There is no online account or cloud backup.",
            style = MaterialTheme.typography.bodySmall, color = Muted)
        Text("Version " + runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0)
                .versionName
        }.getOrNull().orEmpty().ifEmpty { "Unknown" },
            color = Muted, style = MaterialTheme.typography.labelMedium)
    }
    if (onPreviewArtwork != null) {
        // Keep developer art review accessible without occupying the Play menu.
        // QA-only app builds provide this route; regular builds do not.
        PaperPanel(Modifier.fillMaxWidth()) {
            Ws15SectionHeading(
                glyph = Ws15SectionGlyph.ARTWORK,
                title = "Artwork comparison",
                subtitle = "Preview tools"
            )
            Text("Review candidate book artwork in this test build.",
                color = Muted, style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = onPreviewArtwork,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("View artwork previews")
            }
        }
    }
    store.warning?.let {
        Text(it, color = Gold, style = MaterialTheme.typography.bodyMedium)
    }
}
