package com.playereden.gridmates.wordsearch

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.playereden.gridmates.wordsearch.core.WordTheme
import com.playereden.gridmates.wordsearch.core.WoodlandCollection
import com.playereden.gridmates.wordsearch.core.WordSearchAchievements

/** The landscape stays decorative. The portrait always follows the local selection. */
@Composable
internal fun CompanionPlate(id: String, label: String, compact: Boolean = false) {
    val scene = rememberBookScene(WordTheme.WOODLAND)
    val frame = RoundedCornerShape(50.dp, 50.dp, 10.dp, 10.dp)
    val gold = Color(0xFFE7B962)
    Box(Modifier.size(if (compact) 58.dp else 94.dp, if (compact) 64.dp else 108.dp)
        .clip(frame).background(Forest).border(2.dp, gold, frame),
        contentAlignment = Alignment.BottomCenter) {
        if (scene != null) Image(scene, null, Modifier.matchParentSize(),
            contentScale = ContentScale.Crop)
        Box(Modifier.padding(bottom = if (compact) 4.dp else 8.dp)
            .background(Forest, CircleShape).border(2.dp, gold, CircleShape).padding(4.dp)) {
            PortraitBadge(id, label, if (compact) 36 else 62)
        }
    }
}

/** A local-first profile hub, reached from the Home avatar.
 * Existing Collection/Records remain separate working destinations.
 */
@Composable
internal fun Ws16CProfileHub(
    store: SoloStore,
    onHome: () -> Unit,
    onCollection: () -> Unit,
    onRecords: () -> Unit,
    onMyPuzzles: () -> Unit
) {
    val profile = store.profile
    val unlockedCompanions = remember(profile) {
        WoodlandCollection.progress(profile).count { it.unlocked }
    }
    val earnedAchievements = remember(profile) {
        WordSearchAchievements.progress(profile).count { it.unlocked }
    }
    val displayName = profile.identity.displayName.trim().ifBlank { "Player" }
    val portrait = WoodlandCollection.progress(profile).firstOrNull { it.equipped }?.portrait

    Ws15BackHeader(
        title = "Player profile",
        subtitle = "Puzzle journal",
        onBack = onHome,
        backLabel = "Back to Home"
    )
    GridMatesIllustratedFrame(
        modifier = Modifier.fillMaxWidth().testTag("ws16c-profile-summary"),
        variant = GridMatesFrameVariant.FEATURE
    ) {
        Column(Modifier.fillMaxWidth().testTag("ws28-profile-layout"),
            verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth().padding(12.dp).testTag("ws28-profile-identity-row"),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            CompanionPlate(portrait?.id ?: "woodland_owl", portrait?.label ?: "Owl")
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(displayName, color = Forest, fontFamily = GridMatesStoryTypeface,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold)
                Text((portrait?.label ?: "Owl") + " companion", color = Muted,
                    style = MaterialTheme.typography.bodyMedium)
                // Two stable metric lines avoid orphaning "found" on small phones.
                Text(if (profile.allCompletions.toLong() == 1L) "1 puzzle completed"
                    else "${profile.allCompletions} puzzles completed", color = Ink,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.testTag("ws16bu-profile-completed"))
                Text(if (profile.allWords.toLong() == 1L) "1 word found"
                    else "${profile.allWords} words found", color = Ink,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.testTag("ws16bu-profile-words"))
            }
        }
        // The existing local portrait and achievement progression becomes
        // visible in the dossier without copying or changing saved data.
        Column(Modifier.fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
            .testTag("ws28-profile-progress-section"),
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text("Companions collected", modifier = Modifier.weight(1f), color = Forest,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.labelLarge)
                Text("$unlockedCompanions / ${WoodlandCollection.portraits.size}",
                    color = Muted, style = MaterialTheme.typography.labelMedium)
            }
            PaperProgress(unlockedCompanions, WoodlandCollection.portraits.size,
                Modifier.testTag("ws26-profile-collection-progress"))
            Text("$earnedAchievements of ${WordSearchAchievements.definitions.size} achievements earned",
                color = Muted, style = MaterialTheme.typography.bodySmall)
        }
        }
    }

    Text("Explore", color = Forest,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GridMatesIllustratedFrame(
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                .testTag("ws16c-profile-collection"),
            variant = GridMatesFrameVariant.MEDIUM,
            onClick = onCollection
        ) {
            Box(Modifier.fillMaxWidth().heightIn(min = 65.dp)
                .padding(horizontal = 13.dp, vertical = 9.dp),
                contentAlignment = Alignment.CenterStart) {
                Ws15SectionHeading(
                    glyph = Ws15SectionGlyph.PORTRAIT,
                    title = "Your Collection",
                    subtitle = "Edit your name, portraits and fonts"
                )
            }
        }
        GridMatesIllustratedFrame(
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                .testTag("ws16c-profile-records"),
            variant = GridMatesFrameVariant.MEDIUM,
            onClick = onRecords
        ) {
            Box(Modifier.fillMaxWidth().heightIn(min = 65.dp)
                .padding(horizontal = 13.dp, vertical = 9.dp),
                contentAlignment = Alignment.CenterStart) {
                Ws15SectionHeading(
                    glyph = Ws15SectionGlyph.AWARD,
                    title = "Records & statistics",
                    subtitle = "Review your completed puzzles and results"
                )
            }
        }
        GridMatesIllustratedFrame(
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                .testTag("ws16c-profile-my-puzzles"),
            variant = GridMatesFrameVariant.MEDIUM,
            onClick = onMyPuzzles
        ) {
            Box(Modifier.fillMaxWidth().heightIn(min = 65.dp)
                .padding(horizontal = 13.dp, vertical = 9.dp),
                contentAlignment = Alignment.CenterStart) {
                Ws15SectionHeading(
                    glyph = Ws15SectionGlyph.JOURNAL,
                    title = "My Puzzles",
                    subtitle = "Continue or manage saved word searches"
                )
            }
        }
    }
    Text("Your profile and progress stay on this device unless you choose to export a backup.",
        color = Muted, style = MaterialTheme.typography.bodySmall)
}
