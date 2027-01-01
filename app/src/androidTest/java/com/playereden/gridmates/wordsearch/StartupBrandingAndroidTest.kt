package com.playereden.gridmates.wordsearch

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StartupBrandingAndroidTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun mount(show: Boolean = true, animate: Boolean = true) {
        val lifecycle = compose.activity.lifecycle
        compose.mainClock.autoAdvance = false
        compose.setContent {
            StartupBranding(showInitially = show, lifecycle = lifecycle, animationsEnabled = { animate }) {
                Text("Game ready", Modifier.testTag("startupTestHome"))
            }
        }
        compose.mainClock.advanceTimeByFrame()
    }

    private fun waitForArtwork(label: String) {
        compose.waitUntil(timeoutMillis = 8000) {
            compose.mainClock.advanceTimeBy(64)
            compose.onAllNodesWithContentDescription(label).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun assertHome() {
        compose.mainClock.advanceTimeBy(64)
        compose.onNodeWithTag("startup_branding").assertDoesNotExist()
        compose.onNodeWithTag("startupTestHome").assertExists()
    }

    @Test fun tapSkipsFromTheFirstLogo() {
        mount()
        waitForArtwork("Spudacus")
        compose.onNodeWithTag("startupTestHome").assertDoesNotExist()
        compose.onNodeWithTag("startup_branding").performClick()
        assertHome()
    }

    @Test fun gridMatesFollowsSpudacusAndBackSkips() {
        mount()
        waitForArtwork("Spudacus")
        waitForArtwork("GridMates")
        compose.onNodeWithContentDescription("Spudacus").assertDoesNotExist()
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        assertHome()
    }

    @Test fun reducedMotionShowsGameImmediately() {
        mount(animate = false)
        assertHome()
    }

    @Test fun restoredActivityDoesNotReplay() {
        mount(show = false)
        assertHome()
    }

    @Test fun stopAndResumeDoesNotReplay() {
        mount()
        waitForArtwork("Spudacus")
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        assertHome()
    }
}
