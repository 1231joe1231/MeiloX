package com.ljyh.mei.mix

import androidx.activity.ComponentActivity
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.ljyh.mei.R
import com.ljyh.mei.source.api.Track
import com.ljyh.mei.source.api.TrackRef
import com.ljyh.mei.ui.local.LocalPlayerConnection
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MixScreenTest {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()

    @Test fun createCopyAndReopen() {
        val context = ui.activity
        check(context.packageName == "com.neoruaa.meilox.test")
        val title = "Mix " + System.nanoTime()
        val first = Track(TrackRef("netease", "42"), "First", emptyList())
        val second = Track(TrackRef("qqmusic", "42"), "Second", emptyList())
        var step by mutableIntStateOf(0)
        fun read() = runBlocking { MixStore.read(context) }.lists.singleOrNull { it.name == title }
        fun awaitText(text: String) {
            ui.waitUntil(8000) { ui.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        }
        try {
            ui.setContent {
                CompositionLocalProvider(LocalPlayerConnection provides null) {
                    key(step) {
                        when (step) {
                            0 -> MixScreen(listOf(first), onClose = { step = 1 })
                            1 -> MixScreen(listOf(first, second), onClose = { step = 2 })
                            2 -> MixScreen(onClose = { step = 3 })
                        }
                    }
                }
            }
            val create = context.getString(R.string.mix_new)
            ui.waitUntil(8000) { ui.onAllNodes(hasText(create) and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
            ui.onNodeWithText(create).performClick()
            ui.onNode(hasSetTextAction()).performTextInput(title)
            ui.onNodeWithText(context.getString(R.string.mix_ok)).performClick()
            awaitText(title)
            ui.onNodeWithText(title).performClick()
            ui.waitUntil(8000) { step == 2 }
            awaitText(title)
            ui.onNodeWithText(title).performClick()
            awaitText("Second")
            ui.onNodeWithText("First").assertIsDisplayed()
            assertEquals(listOf(first.ref, second.ref), read()!!.tracks.map { it.ref })
        } finally {
            read()?.let { fixture -> runBlocking { MixStore.edit(context) { it.replace(fixture, null) } } }
        }
    }
}
