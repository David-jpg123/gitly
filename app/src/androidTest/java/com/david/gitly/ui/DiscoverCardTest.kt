package com.david.gitly.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.david.gitly.core.PersonMatch
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** La tarjeta de Descubrir enseña el porqué y sus botones responden. Con -e hold <ms> se queda en pantalla. */
@RunWith(AndroidJUnit4::class)
class DiscoverCardTest {
    @get:Rule val rule = createComposeRule()
    private val ctx = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun cardShowsReasonsAndActions() {
        var followed = 0
        rule.setContent {
            MaterialTheme {
                Column(Modifier.background(MaterialTheme.colorScheme.surface)) {
                    PersonCard(PersonMatch("octocat", "", 0.42, 65, listOf("android", "kotlin"), 4,
                        listOf("o/compose-ui", "o/ktor-app", "o/room-db"), 2, followsMe = true, iFollow = false),
                        onOpen = {}, onFollow = { followed++ }, onMessage = {})
                    PersonCard(PersonMatch("defunkt", "", 0.2, 39, listOf("rust"), 0, emptyList(), 0, followsMe = true, iFollow = true),
                        onOpen = {}, onFollow = {}, onMessage = {})
                }
            }
        }
        rule.onNodeWithText("octocat").assertExists()
        rule.onNodeWithText("65", substring = true).assertExists()
        rule.onNodeWithText("android, kotlin", substring = true).assertExists()
        rule.onNodeWithText("compose-ui", substring = true).assertExists()
        rule.onNodeWithText(ctx.getString(com.david.gitly.R.string.discover_follow_back)).performClick()
        assertEquals(1, followed)
        rule.onNodeWithText(ctx.getString(com.david.gitly.R.string.discover_message)).assertExists()
        val hold = androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("hold")?.toLongOrNull() ?: 0
        if (hold > 0) Thread.sleep(hold)
    }

    @Test fun supportSectionShowsQr() {
        rule.setContent {
            MaterialTheme {
                Column(Modifier.background(MaterialTheme.colorScheme.surface)) {
                    SupportSection(cryptoMethods("gitly@example.com",
                        "48A1bCdEfGhJkLmNpQrStUvWxYz23456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz1234567890AbCdEfGh"))
                }
            }
        }
        rule.onNodeWithText("gitly@example.com").assertExists()
        rule.onNodeWithText("48A1bCdEfG…90AbCdEfGh").assertExists()
        rule.onAllNodesWithContentDescription(ctx.getString(com.david.gitly.R.string.support_qr))[1].performClick()
        rule.onNodeWithText("ɱ Monero").assertExists()
        val hold = androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("hold")?.toLongOrNull() ?: 0
        if (hold > 0) Thread.sleep(hold)
    }
}
