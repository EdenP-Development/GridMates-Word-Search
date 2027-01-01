package com.playereden.gridmates.wordsearch

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Bundled music follows the Sudoku pilot's single foreground player and focus behavior. */
internal class CozyPuzzleMusic private constructor(
    private val context: Context,
    private val tracks: List<Track>
) {
    private data class Track(val id: String, val title: String, val filename: String, val main: Boolean)

    enum class Status(val label: String) {
        STOPPED("Stopped"), PREPARING("Preparing music"), PLAYING("Playing"),
        INTERRUPTED("Interrupted. Tap Play to resume."), UNAVAILABLE("Track unavailable. Tap Play to retry.")
    }

    private val prefs = context.getSharedPreferences("cozy_puzzle_music", Context.MODE_PRIVATE)
    private val audio = requireNotNull(context.getSystemService(AudioManager::class.java))
    private val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    private var foreground = false
    private var allowed = false
    private var pausedByPlayer = false
    private var player: MediaPlayer? = null
    private var focus: AudioFocusRequest? = null

    private var index by mutableIntStateOf(run {
        val savedTrack = runCatching { prefs.getString("track", null) }.getOrNull()
        tracks.indexOfFirst { it.id == savedTrack }.takeIf { it >= 0 } ?: tracks.indexOfFirst(Track::main)
    })
    var enabled by mutableStateOf(runCatching { prefs.getBoolean("enabled", true) }.getOrDefault(true))
        private set
    var volume by mutableFloatStateOf(normalizeVolume(runCatching { prefs.getFloat("volume", .5f) }
        .getOrDefault(.5f)))
        private set
    var status by mutableStateOf(Status.STOPPED)
        private set
    val title: String get() = tracks[index].title
    val isActive: Boolean get() = status == Status.PLAYING || status == Status.PREPARING

    fun setForeground(value: Boolean) {
        foreground = value
        updatePlayback()
    }

    fun setAllowed(value: Boolean) {
        allowed = value
        updatePlayback()
    }

    fun changeEnabled(value: Boolean) {
        enabled = value
        prefs.edit().putBoolean("enabled", value).apply()
        if (value) play() else stop()
    }

    fun changeVolume(value: Float) {
        volume = normalizeVolume(value)
        prefs.edit().putFloat("volume", volume).apply()
        if (status == Status.PLAYING) runCatching { player?.setVolume(volume, volume) }
        updatePlayback()
    }

    fun play() {
        pausedByPlayer = false
        if (player == null) status = Status.STOPPED
        updatePlayback()
    }

    fun stop() {
        pausedByPlayer = true
        release(Status.STOPPED)
    }

    fun changeTrack(offset: Int) {
        release(Status.STOPPED)
        index = Math.floorMod(index + offset, tracks.size)
        prefs.edit().putString("track", tracks[index].id).apply()
        updatePlayback()
    }

    private fun updatePlayback() {
        if (!foreground || !allowed || !enabled || volume == 0f) {
            if (player != null) release(Status.STOPPED)
            return
        }
        if (pausedByPlayer || status != Status.STOPPED || player != null) return
        try {
            val next = MediaPlayer()
            player = next
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(attributes)
                .setOnAudioFocusChangeListener { change ->
                    if (change < 0 && player === next) release(Status.INTERRUPTED)
                }.build()
            focus = request
            if (audio.requestAudioFocus(request) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                release(Status.INTERRUPTED)
                return
            }
            next.setAudioAttributes(attributes)
            context.assets.openFd("$DIRECTORY/${tracks[index].filename}").use {
                next.setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }
            next.setOnPreparedListener { ready ->
                if (player === ready) {
                    try {
                        ready.setVolume(volume, volume)
                        ready.start()
                        status = Status.PLAYING
                    } catch (_: Exception) {
                        release(Status.UNAVAILABLE)
                    }
                }
            }
            next.setOnCompletionListener { if (player === it) changeTrack(1) }
            next.setOnErrorListener { failed, _, _ ->
                if (player === failed) release(Status.UNAVAILABLE)
                true
            }
            status = Status.PREPARING
            next.prepareAsync()
        } catch (_: Exception) {
            release(Status.UNAVAILABLE)
        }
    }

    private fun release(nextStatus: Status) {
        val previous = player
        player = null
        runCatching { previous?.release() }
        focus?.let { runCatching { audio.abandonAudioFocusRequest(it) } }
        focus = null
        status = nextStatus
    }

    companion object {
        private const val DIRECTORY = "audio/cozy-puzzle/v0.1"
        private fun normalizeVolume(value: Float) = if (value.isFinite()) value.coerceIn(0f, 1f) else .5f

        fun load(context: Context): CozyPuzzleMusic? = runCatching {
            val tracks = context.assets.open("$DIRECTORY/cozy-puzzle-v0.1.tsv").bufferedReader().useLines {
                it.map { line ->
                    val (id, title, filename, _, role) = line.split('\t')
                    Track(id, title, filename, role == "main")
                }.toList()
            }
            require(tracks.size == 6 && tracks.count(Track::main) == 1 &&
                tracks.map(Track::id).distinct().size == tracks.size)
            CozyPuzzleMusic(context, tracks)
        }.getOrNull()
    }
}

@Composable
internal fun MusicCorner(music: CozyPuzzleMusic) {
    PaperPanel(Modifier.fillMaxWidth()) {
        Ws15SectionHeading(
            glyph = Ws15SectionGlyph.PREFERENCES,
            title = "Music Corner",
            subtitle = music.title
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Text("Background music", modifier = Modifier.weight(1f), color = Forest)
            Switch(checked = music.enabled, onCheckedChange = music::changeEnabled,
                modifier = Modifier.semantics { contentDescription = "Background music" })
        }
        if (music.enabled) {
            Text(music.status.label, color = Muted,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { music.changeTrack(-1) }, modifier = Modifier.weight(1f)
                    .heightIn(min = 48.dp)) { Text("Previous") }
                OutlinedButton(onClick = { music.changeTrack(1) }, modifier = Modifier.weight(1f)
                    .heightIn(min = 48.dp)) { Text("Next") }
            }
            OutlinedButton(onClick = { if (music.isActive) music.stop() else music.play() },
                modifier = Modifier.heightIn(min = 48.dp)) { Text(if (music.isActive) "Stop" else "Play") }
            Text("Music volume ${(100 * music.volume).roundToInt()}%", color = Forest)
            Slider(value = music.volume, onValueChange = music::changeVolume,
                modifier = Modifier.semantics { contentDescription = "Music volume" })
        }
    }
}
