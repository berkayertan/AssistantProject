package com.careerassistant.app

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasScrollAction
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.careerassistant.app.navigation.TopLevelDestination
import com.careerassistant.app.ui.AppTestTags

typealias AppComposeRule = AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>

/** Demo AI answers after ~1 s; leave room for slow emulators. */
const val AI_TIMEOUT_MS = 15_000L
const val UI_TIMEOUT_MS = 5_000L

fun AppComposeRule.waitForTag(tag: String, timeoutMillis: Long = UI_TIMEOUT_MS) =
    waitUntil(timeoutMillis) { onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty() }

fun AppComposeRule.waitForText(text: String, timeoutMillis: Long = UI_TIMEOUT_MS) =
    waitUntil(timeoutMillis) { onAllNodes(androidx.compose.ui.test.hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty() }

fun AppComposeRule.openTab(destination: TopLevelDestination) {
    onNode(hasTestTag(AppTestTags.navItem(destination))).performClick()
    waitForIdle()
}

fun AppComposeRule.clickTag(tag: String) {
    waitForTag(tag)
    val node = onAllNodes(hasTestTag(tag)).onFirst()
    // Clicks are injected at the node's position, so it must be on screen first.
    runCatching { node.performScrollTo() }
    node.performClick()
}

/** Scrolls the first scrollable container until [matcher] is in view. */
fun AppComposeRule.scrollTo(matcher: SemanticsMatcher) {
    onAllNodes(hasScrollAction()).onFirst().performScrollToNode(matcher)
}
