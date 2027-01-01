package com.playereden.gridmates.wordsearch

import com.playereden.gridmates.wordsearch.core.WordTheme
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.playereden.gridmates.wordsearch.core.GameMode
import com.playereden.gridmates.wordsearch.core.SoloProgressRules
import com.playereden.gridmates.wordsearch.core.WordSearchRules

private enum class Page(val label: String) {
    PLAY("Play"), PROFILE("Profile"), BOOKS_QA("Books QA"), ART_LAB("Art Lab"), RECORDS("Records"), COLLECTION("Collection"),
    SETTINGS("Settings"), HELP("Help"), NEARBY("Nearby"), PUZZLE("Puzzle"), DAILY("Daily"), DAILY_PUZZLE("Daily Puzzle"),
    MY_PUZZLES("My Puzzles"), SOLO_SETUP("New Puzzle")
}

@Composable
internal fun GridMatesShell(
    soloStore: SoloStore, nearbyRooms: NearbyRoomViewModel,
    qaBookshelf: QaBookshelfRuntime? = null,
    displayMode: DisplayMode = DisplayMode.STANDARD,
    music: CozyPuzzleMusic? = null,
    musicReady: Boolean = false,
    onDisplayModeChange: (DisplayMode) -> Unit = {}
) {
    val context = LocalContext.current
    val qa = qaBookshelf ?: remember(context) { QaBookshelfRuntime.installed(context) }
    val migration = remember(soloStore, qa) {
        if (qa.publicEdition) qa.editionMigration(soloStore) else null
    }
    var migrationComplete by remember(migration) {
        mutableStateOf(migration == null || qa.migrateEdition(migration))
    }
    if (!migrationComplete) {
        if (music != null) {
            DisposableEffect(music) {
                music.setAllowed(false)
                onDispose { music.setAllowed(false) }
            }
        }
        BackHandler { /* Preserve earlier journals until the edition upgrade completes. */ }
        Box(Modifier.fillMaxSize()) {
            GridMatesParchmentBackground(finish = GridMatesPaperFinish.QUIET)
            Column(Modifier.fillMaxSize().padding(WindowInsets.safeDrawing.asPaddingValues())
                .verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Finish upgrading Woodland", color = Forest,
                    style = MaterialTheme.typography.headlineMedium)
                Text(requireNotNull(migration).message, color = Muted)
                Button(onClick = { migrationComplete = qa.migrateEdition(requireNotNull(migration)) }) {
                    Text("Retry upgrade")
                }
            }
        }
        return
    }
    val backups = remember(soloStore, qa) {
        GameBackupManager(
            context, soloStore,
            books = {
                if (!qa.enabled) null else BookBackupStores(qa.catalog,
                    requireNotNull(qa.progressStore), requireNotNull(qa.sessionStore))
            },
            allowRestoreWithoutCatalog = !qa.enabled,
            bookJournalTransfer = if (qa.publicEdition)
                com.playereden.gridmates.wordsearch.core.BookJournalTransfer.reviewedWoodland() else null
        )
    }
    val allowMusic = musicReady && !backups.needsRecovery
    if (music != null) {
        DisposableEffect(music, allowMusic) {
            music.setAllowed(allowMusic)
            onDispose { music.setAllowed(false) }
        }
    }
    if (backups.needsRecovery) {
        BackHandler { /* Finish the multi-file restore before allowing play. */ }
        Box(Modifier.fillMaxSize()) {
            GridMatesParchmentBackground(finish = GridMatesPaperFinish.QUIET)
            Column(Modifier.fillMaxSize().padding(WindowInsets.safeDrawing.asPaddingValues())
                .verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Finish restoring progress", color = Forest,
                    style = MaterialTheme.typography.headlineMedium)
                Text(backups.message, color = Muted)
                Button(onClick = { backups.retryRestore() }) { Text("Retry restore") }
            }
        }
        return
    }
    val developerControls = qa.enabled && !qa.publicEdition
    var devOverlay by remember(context) { mutableStateOf(GridMatesDevTools.load(context)) }
    var pageName by rememberSaveable { mutableStateOf(Page.PLAY.name) }
    var homeFocusedBookId by rememberSaveable { mutableStateOf<String?>(null) }
    var homeBookIntent by rememberSaveable { mutableStateOf<String?>(null) }
    var soloSetupReturnPage by rememberSaveable { mutableStateOf(Page.PLAY.name) }
    var quickChooser by rememberSaveable { mutableStateOf(false) }
    var quickMessage by remember { mutableStateOf("") }
    // Profile-origin sections should return to Profile; Menu-origin sections to Home.
    var sectionReturnPageName by rememberSaveable { mutableStateOf(Page.PLAY.name) }
    fun openSoloSetup(origin: Page) {
        if (origin == Page.PUZZLE) soloStore.flush()
        soloSetupReturnPage = origin.name
        pageName = Page.SOLO_SETUP.name
    }
    val requestedPage = Page.entries.firstOrNull { it.name == pageName } ?: Page.PLAY
    val page = if (requestedPage == Page.ART_LAB && !developerControls) Page.PLAY else requestedPage
    val activityAlbumAvailable = remember { QuickPlayContent.mixed != null }
    val bookAlbums = if (qa.enabled && (page == Page.BOOKS_QA || page == Page.COLLECTION)) {
        val bookJournal = qa.progressStore?.progress
        val awards = soloStore.profile.bookAwards
        remember(qa, bookJournal, awards) {
            BookQaPilot.bookAlbums(qa.catalog, qa.shelf, bookJournal, awards)
        }
    } else emptyMap()
    LaunchedEffect(page) {
        if (page in setOf(Page.PLAY, Page.PROFILE, Page.COLLECTION, Page.RECORDS))
            qa.syncBookRewards(soloStore)
    }
    if (quickChooser) QuickPlayChooser(quickMessage, onPick = { board ->
        if (soloStore.startQuickPlay(board)) {
            quickChooser = false
            quickMessage = ""
            pageName = Page.PUZZLE.name
        } else quickMessage = soloStore.warning ?: "This puzzle couldn't start. Try again."
    }, onDismiss = { quickChooser = false; quickMessage = "" })
    // A new page must start from its top, not inherit the previous tab's
    // scroll offset and appear mysteriously halfway down.
    val pageScroll = remember(page) { ScrollState(0) }

    // Every nested page should honor Android's system Back gesture rather
    // than unexpectedly exiting the application. Nearby owns its own
    // confirmation dialog and remains handled by NearbyCoopScreen.
    BackHandler(enabled = page != Page.PLAY && page != Page.NEARBY) {
        if (page == Page.PUZZLE || page == Page.DAILY_PUZZLE) soloStore.flush()
        pageName = when (page) {
            Page.DAILY_PUZZLE -> Page.DAILY.name
            Page.SOLO_SETUP -> soloSetupReturnPage
            Page.COLLECTION, Page.RECORDS -> sectionReturnPageName
            else -> Page.PLAY.name
        }
    }

    // WS-16C: Profile/Menu own the secondary destinations. No duplicate footer.
    // GM_SHARED: quiet, flexible paper behind every native screen.
    BoxWithConstraints(Modifier.fillMaxSize().qaObserveTouches()) {
        // WS-16N: use spare height rather than shrinking the book. Short
        // displays and enlarged text retain natural scrolling.
        val compactHome = page == Page.PLAY &&
            displayMode == DisplayMode.FULLSCREEN &&
            maxHeight >= 690.dp && maxHeight < 960.dp &&
            LocalDensity.current.fontScale < 1.30f
        GridMatesParchmentBackground(
            finish = if (page == Page.PLAY) GridMatesPaperFinish.STORYBOOK_HOME
                     else GridMatesPaperFinish.QUIET
        )
        // WS-16I: purely decorative Home foliage, behind the transparent
        // Scaffold. Neither icons, live copy nor touch regions are obscured.
        if (page == Page.PLAY) Ws16IHomeEdgeDecor(displayMode)
        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            // Standard respects visible bars/cutout; fullscreen also reserves
            // critical system-gesture edges even when bars themselves are hidden.
            contentWindowInsets = if (displayMode == DisplayMode.FULLSCREEN)
                WindowInsets.safeGestures else WindowInsets.safeDrawing
        ) { contentPadding ->
        if (page == Page.NEARBY) {
            Box(Modifier.fillMaxSize().padding(contentPadding)) {
                NearbyCoopScreen(soloStore, nearbyRooms, onBack = {
                    nearbyRooms.leaveRoom()
                    pageName = Page.PLAY.name
                })
            }
        } else if (page == Page.BOOKS_QA && qa.enabled) {
            // Local vals are stable and avoid regenerating preview books at Home.
            val progressStore = qa.progressStore
            val sessionStore = qa.sessionStore
            if (progressStore != null && sessionStore != null) {
                Box(Modifier.fillMaxSize()) {
                    BookLibraryFlow(
                        catalog = qa.catalog,
                        progressStore = progressStore,
                        sessionStore = sessionStore,
                        boardFontId = soloStore.effectiveBoardFontId,
                        onExit = {
                            homeBookIntent = null
                            pageName = Page.PLAY.name
                        },
                        showPrototypeArt = qa.enabled,
                        safeContentPadding = contentPadding,
                        initialBookId = homeBookIntent,
                        presentation = qa.shelf,
                        bookAlbums = bookAlbums,
                        onBookProgressSaved = { qa.syncBookRewards(soloStore) }
                    )
                }
            } else {
                Text("Books are unavailable in this build.")
            }
        } else if (page == Page.ART_LAB && developerControls) {
            // Keep the Art Lab below the status bar and above system navigation.
            Box(Modifier.fillMaxSize().padding(contentPadding)) {
                QaArtLabScreen(onBack = { pageName = Page.PLAY.name })
            }
        } else if (page == Page.PUZZLE || page == Page.DAILY_PUZZLE) {
            Box(Modifier.fillMaxSize().padding(contentPadding)) {
                WordSearchScreen(
                    soloStore,
                    daily = page == Page.DAILY_PUZZLE,
                    onBack = {
                        pageName = if (page == Page.DAILY_PUZZLE)
                            Page.DAILY.name else Page.PLAY.name
                    },
                    onRecords = {
                        sectionReturnPageName = Page.PLAY.name
                        pageName = Page.RECORDS.name
                    },
                    onNewPuzzle = if (page == Page.DAILY_PUZZLE) null
                        else if (soloStore.profile.active.frozen != null) {
                            { quickChooser = true }
                        } else { { openSoloSetup(Page.PUZZLE) } },
                    onPlayAnother = if (page == Page.PUZZLE && soloStore.profile.active.frozen != null) {
                        {
                            if (!soloStore.startQuickPlay(requireNotNull(soloStore.profile.active.boardSize))) {
                                quickMessage = soloStore.warning ?: "Please try another puzzle."
                                quickChooser = true
                            }
                        }
                    } else null,
                    showBookArt = qa.enabled,
                    onActivityAlbum = if (activityAlbumAvailable) {
                        {
                            sectionReturnPageName = page.name
                            pageName = Page.COLLECTION.name
                        }
                    } else null
                )
            }
        } else if (page == Page.COLLECTION) {
            CollectionScreen(
                store = soloStore,
                onBack = { pageName = sectionReturnPageName },
                backLabel = when (sectionReturnPageName) {
                    Page.PROFILE.name -> "Back to Profile"
                    Page.PUZZLE.name, Page.DAILY_PUZZLE.name -> "Back to results"
                    else -> "Back to Home"
                },
                modifier = Modifier.padding(contentPadding).boundJournal(WordTheme.WOODLAND)
                    .padding(start = 15.dp, end = 9.dp, top = 8.dp, bottom = 6.dp),
                bookAlbums = bookAlbums,
                activityAlbumAvailable = activityAlbumAvailable,
                fromActivityResult = sectionReturnPageName == Page.PUZZLE.name ||
                    sectionReturnPageName == Page.DAILY_PUZZLE.name
            )
        } else Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .then(if (page == Page.PROFILE) Modifier.boundJournal(WordTheme.WOODLAND) else Modifier)
                .then(if (page == Page.PLAY) Modifier else Modifier.verticalScroll(pageScroll))
                .padding(horizontal = 18.dp, vertical = when {
                    page == Page.PROFILE -> 9.dp
                    compactHome -> 3.dp
                    page == Page.PLAY -> 6.dp
                    else -> 20.dp
                }),
            verticalArrangement = Arrangement.spacedBy(when {
                page == Page.PROFILE -> 10.dp
                compactHome -> 3.dp
                page == Page.PLAY -> 6.dp
                else -> 16.dp
            })
        ) {
            if (page == Page.RECORDS || page == Page.SETTINGS) {
                val target = if (page == Page.RECORDS)
                    sectionReturnPageName else Page.PLAY.name
                Ws15BackHeader(
                    title = page.label,
                    onBack = { pageName = target },
                    backLabel = if (target == Page.PROFILE.name)
                        "Back to Profile" else "Back to Home"
                )
            }
            when (page) {
                Page.PROFILE -> Ws16CProfileHub(
                    store = soloStore,
                    onHome = { pageName = Page.PLAY.name },
                    onCollection = {
                        sectionReturnPageName = Page.PROFILE.name
                        pageName = Page.COLLECTION.name
                    },
                    onRecords = {
                        sectionReturnPageName = Page.PROFILE.name
                        pageName = Page.RECORDS.name
                    },
                    onMyPuzzles = { pageName = Page.MY_PUZZLES.name }
                )
                Page.PLAY -> {
                    val booksAvailable = qa.enabled &&
                        qa.progressStore != null && qa.sessionStore != null &&
                        qa.progressStore?.blocked == false &&
                        qa.sessionStore?.blocked == false
                    val shelf = if (booksAvailable) qa.shelf else null
                    Ws16HomeScreen(
                        store = soloStore,
                        catalog = shelf?.catalog,
                        bookProgress = shelf?.let { display ->
                            qa.progressStore?.progress?.let { raw -> display.progress(raw) }
                        },
                        initialFocusedBookId = homeFocusedBookId?.let { shelf?.displayBookId(it) },
                        onFocusedBookChanged = { homeFocusedBookId = it },
                        onPlayBook = { book ->
                            if (shelf?.catalog?.book(book) != null) {
                                homeFocusedBookId = book
                                homeBookIntent = book
                                pageName = Page.BOOKS_QA.name
                            }
                        },
                        onFullShelf = {
                            if (booksAvailable) {
                                homeBookIntent = null
                                pageName = Page.BOOKS_QA.name
                            }
                        },
                        onCollection = {
                            sectionReturnPageName = Page.PLAY.name
                            pageName = Page.COLLECTION.name
                        },
                        onProfile = { pageName = Page.PROFILE.name },
                        onSettings = { pageName = Page.SETTINGS.name },
                        onRecords = {
                            sectionReturnPageName = Page.PLAY.name
                            pageName = Page.RECORDS.name
                        },
                        onHelp = { pageName = Page.HELP.name },
                        onSolo = { pageName = Page.PUZZLE.name },
                        onMyPuzzles = { pageName = Page.MY_PUZZLES.name },
                        onNewSolo = { openSoloSetup(Page.PLAY) },
                        onQuickPlay = {
                            if (QuickPlayContent.mixed != null) quickChooser = true
                            else if (soloStore.startQuickPlay(
                                    com.playereden.gridmates.wordsearch.core.PuzzleBoardSize.BOOK_SHORT))
                                pageName = Page.PUZZLE.name
                        },
                        onDaily = { pageName = Page.DAILY.name },
                        onNearby = { pageName = Page.NEARBY.name },
                        showQuickPlay = true,
                        displayMode = displayMode,
                        onDisplayModeChange = onDisplayModeChange,
                        compactHome = compactHome,
                        scrollState = pageScroll
                    )
                }
                Page.MY_PUZZLES -> SavedSoloScreen(soloStore,
                    onBack = { pageName = Page.PLAY.name },
                    onNewSolo = { openSoloSetup(Page.MY_PUZZLES) },
                    onResume = { id ->
                        if (soloStore.profile.active.puzzleId == id ||
                            soloStore.resumeSolo(id)) pageName = Page.PUZZLE.name
                    })
                Page.SOLO_SETUP -> SoloSetupScreen(soloStore,
                    onBack = { pageName = soloSetupReturnPage },
                    onStarted = { pageName = Page.PUZZLE.name })
                Page.PUZZLE, Page.DAILY_PUZZLE, Page.NEARBY, Page.BOOKS_QA,
                Page.ART_LAB, Page.COLLECTION -> Unit
                Page.DAILY -> DailyLandingScreen(soloStore,
                    onPlay = { date ->
                        soloStore.openDaily(date)
                        pageName = Page.DAILY_PUZZLE.name
                    },
                    onBack = { pageName = Page.PLAY.name })
                Page.RECORDS -> SoloRecordsScreen(soloStore.profile)
                Page.SETTINGS -> {
                    SoloSettingsScreen(
                        soloStore,
                        backups = backups,
                        onPreviewArtwork = if (developerControls) {
                            { pageName = Page.ART_LAB.name }
                        } else null,
                        displayMode = displayMode,
                        music = music,
                        onDisplayModeChange = onDisplayModeChange
                    )
                    if (developerControls && GridMatesDevTools.available) {
                        GridMatesDevTools.Controls(devOverlay) { changed ->
                            devOverlay = changed
                            GridMatesDevTools.save(context, changed)
                        }
                    }
                }
                Page.HELP -> HelpScreen(onBack = { pageName = Page.PLAY.name })
            }
        }
        }
        // Painted last, but with no pointer target or hitbox:
        // existing menu clicks, book swipes and Android Back keep working.
        if (developerControls && GridMatesDevTools.available) {
            GridMatesDevTools.Overlay(
                flags = devOverlay,
                home = page == Page.PLAY
            )
        }
    }
}

@Composable
private fun Heading(eyebrow: String, heading: String) {
    Text(
        eyebrow.uppercase(),
        style = MaterialTheme.typography.labelLarge,
        color = Gold
    )
    Text(
        heading,
        style = MaterialTheme.typography.headlineLarge,
        color = Forest,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun HomeScreen(store: SoloStore, onHelp: () -> Unit, onSolo: () -> Unit,
    onMyPuzzles: () -> Unit, onNewSolo: () -> Unit,
    onDaily: () -> Unit, onNearby: () -> Unit,
    onQaBooks: (() -> Unit)? = null) {
    val run = store.profile.active
    val puzzle = remember(run.puzzleId) { SoloProgressRules.puzzle(run) }
    val finished = WordSearchRules.complete(puzzle, run.foundIds)
    val challengeLabel = run.challenge?.label ?: run.difficulty.label
    val boardSize = run.boardSize?.cells ?: run.difficulty.gridSize
    val name = store.profile.identity.displayName.trim().ifBlank { "Player" }

    // The Home page should be an immediately usable launcher, not a long
    // stack of oversized explanation cards. Keep the paperback colors and
    // hierarchy while making Solo, Daily, and Nearby visible at first glance.
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        StorybookHeading(
            eyebrow = "GridMates · Puzzle Library",
            title = "Word Search",
            subtitle = "Good puzzles. Good company."
        )
        Text("Welcome, " + name, color = Ink,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    store.warning?.let { message ->
        PaperPanel(Modifier.fillMaxWidth()) {
            Text(message, color = Gold, style = MaterialTheme.typography.bodyMedium)
        }
    }

    PaperPanel(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Ws15ModeEmblem(Ws15ModeGlyph.SOLO,
                    Modifier.testTag("ws15-solo-mode-icon"))
                PaperEyebrow("01 · Solo")
            }
            if (!finished) TextButton(onClick = onNewSolo) {
                Text("New puzzle")
            }
        }
        Text(if (finished) "Ready for another?" else "Pick up where you left off",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold, color = Forest, maxLines = 2)
        Text((run.frozen?.puzzle?.displayTitle ?: run.theme.label) + " · " + boardSize + "×" + boardSize +
            " · " + challengeLabel +
            (if (finished) " · Complete" else
                " · " + run.foundIds.size + "/" + puzzle.targets.size + " found"),
            color = Muted, style = MaterialTheme.typography.bodySmall,
            maxLines = 2)
        PaperProgress(run.foundIds.size, puzzle.targets.size)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = if (finished) onNewSolo else onSolo,
                modifier = Modifier.weight(1f).height(48.dp)) {
                Text(if (finished) "New Solo" else "Continue Solo", maxLines = 1)
            }
            OutlinedButton(onClick = onMyPuzzles, modifier = Modifier.height(48.dp)) {
                Text("My Puzzles", maxLines = 1)
            }
        }
    }

    StorybookQuickEntry(
        eyebrow = "02 · Daily",
        title = "Daily puzzle",
        actionLabel = "Open Daily",
        onAction = onDaily,
        modeGlyph = Ws15ModeGlyph.DAILY
    )

    StorybookQuickEntry(
        eyebrow = "03 · Together",
        title = "Same Wi-Fi",
        actionLabel = "Play Together",
        actionDescription = "Open Nearby co-op",
        onAction = onNearby,
        modeGlyph = Ws15ModeGlyph.TOGETHER
    )

    if (onQaBooks != null) {
        StorybookQuickEntry(
            eyebrow = "04 · Books",
            title = "Puzzle Books",
            actionLabel = "Explore books",
            onAction = onQaBooks,
            modeGlyph = Ws15ModeGlyph.BOOKS
        )
    }

    TextButton(onClick = onHelp, modifier = Modifier.fillMaxWidth()) {
        Text("How to play")
    }
}

/**
 * WS-09B first usable paused-game library. The current session remains in the
 * historic 'active' field; other sessions live in schema-5's pausedSolo list.
 * Nothing is removed except through the explicit confirmation below.
 */
@Composable
private fun SavedSoloScreen(
    store: SoloStore,
    onBack: () -> Unit,
    onNewSolo: () -> Unit,
    onResume: (String) -> Unit
) {
    val active = store.profile.active
    val paused = store.profile.pausedSolo
    var removeId by rememberSaveable { mutableStateOf<String?>(null) }
    val removeRun = paused.firstOrNull { it.puzzleId == removeId }
    if (removeRun != null) {
        AlertDialog(
            onDismissRequest = { removeId = null },
            title = { Text("Remove saved puzzle?") },
            text = { Text("This removes only this unfinished Solo puzzle. " +
                "Other games, Daily puzzles and completed records stay saved. " +
                "This cannot be undone unless you have a backup.") },
            confirmButton = {
                TextButton(onClick = {
                    if (store.discardPausedSolo(removeRun.puzzleId)) removeId = null
                }) { Text("Remove puzzle") }
            },
            dismissButton = {
                TextButton(onClick = { removeId = null }) { Text("Keep puzzle") }
            }
        )
    }
    Ws15SectionHeading(
        glyph = Ws15SectionGlyph.JOURNAL,
        title = "My Puzzles"
    )
    Text(
        "Unfinished Solo puzzles keep your found words, hints and time.",
        color = Muted, style = MaterialTheme.typography.bodyMedium
    )
    store.warning?.let {
        Text(it, color = Gold, style = MaterialTheme.typography.bodySmall)
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        TextButton(onClick = onBack,
            modifier = Modifier.heightIn(min = 48.dp)) { Text("Back to Play") }
        Spacer(Modifier.weight(1f))
        GridMatesIllustratedPill(
            label = "New Solo", onClick = onNewSolo,
            modifier = Modifier.testTag("ws31-new-solo"))
    }

    @Composable
    fun PuzzleSummary(run: com.playereden.gridmates.wordsearch.core.SoloRun) {
        val puzzle = remember(run.puzzleId) { SoloProgressRules.puzzle(run) }
        val dimension = run.boardSize?.cells ?: run.difficulty.gridSize
        val challenge = run.challenge?.label ?: run.difficulty.label
        Text("${puzzle.displayTitle} · ${dimension}×${dimension} · $challenge",
            color = Forest, style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold)
        Text("${run.foundIds.size} of ${puzzle.targets.size} found · ${run.elapsedSeconds / 60}m",
            color = Muted, style = MaterialTheme.typography.bodySmall)
        PaperProgress(run.foundIds.size, puzzle.targets.size)
    }

    // Illustrated frames are BoxScope-based: nest *all* content in one Column
    // to avoid the profile-card overlap that was corrected in WS28.
    GridMatesIllustratedFrame(
        modifier = Modifier.fillMaxWidth().testTag("ws31-current-solo-card"),
        variant = GridMatesFrameVariant.FEATURE
    ) {
        Column(Modifier.fillMaxWidth().padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Ws15SectionHeading(
                glyph = Ws15SectionGlyph.JOURNAL,
                title = "Currently playing"
            )
            PuzzleSummary(active)
            GridMatesIllustratedPill(
                label = if (com.playereden.gridmates.wordsearch.core.SoloSessionLibrary.finished(active))
                    "Review current puzzle" else "Continue current puzzle",
                onClick = { onResume(active.puzzleId) },
                modifier = Modifier.fillMaxWidth().testTag("ws31-current-resume")
            )
        }
    }

    PaperEyebrow("Paused · ${paused.size} / ${com.playereden.gridmates.wordsearch.core.SoloSessionLibrary.MAX_PAUSED}")
    if (paused.isEmpty()) {
        GridMatesIllustratedFrame(
            modifier = Modifier.fillMaxWidth().testTag("ws31-empty-paused"),
            variant = GridMatesFrameVariant.MEDIUM
        ) {
            Column(Modifier.fillMaxWidth().padding(15.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Ws15SectionHeading(
                    glyph = Ws15SectionGlyph.JOURNAL,
                    title = "No paused puzzles yet"
                )
                Text("Starting another Solo puzzle saves your current unfinished board here.",
                    color = Muted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    paused.forEach { run ->
        GridMatesIllustratedFrame(
            modifier = Modifier.fillMaxWidth()
                .testTag("ws31-paused-solo-" + run.puzzleId),
            variant = GridMatesFrameVariant.MEDIUM
        ) {
            Column(Modifier.fillMaxWidth().padding(15.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PuzzleSummary(run)
                Row(Modifier.fillMaxWidth(),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GridMatesIllustratedPill(
                        label = "Resume", onClick = { onResume(run.puzzleId) },
                        modifier = Modifier.weight(1f)
                            .testTag("ws31-paused-resume-" + run.puzzleId)
                    )
                    TextButton(onClick = { removeId = run.puzzleId },
                        modifier = Modifier.heightIn(min = 48.dp)
                            .testTag("ws31-paused-remove-" + run.puzzleId)) {
                        Text("Remove")
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaceholderScreen(title: String, details: String) {
    Heading("GridMates: Word Search", title)
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Text(details, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(Modifier.height(12.dp))
            Text(
                "This section is a navigation preview, not yet a playable or saved feature.",
                style = MaterialTheme.typography.bodySmall,
                color = Muted
            )
        }
    }
}

@Composable
private fun HelpScreen(onBack: () -> Unit) {
    Heading("Getting started", "How to Play")
    Text(
        "In classic Word Search, trace a straight line across the letters to find each listed word. " +
            "Words can run across, down, or diagonally, sometimes backward. " +
            "Found words are crossed off and highlighted.",
        style = MaterialTheme.typography.bodyLarge
    )
    Text(
        "For nearby co-op, both phones use the same Wi-Fi. One hosts, and the other joins to find words together.",
        color = Muted
    )
    Button(onClick = onBack) {
        Text("Back to Play")
    }
}
