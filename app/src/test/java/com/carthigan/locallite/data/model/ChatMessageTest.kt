package com.carthigan.locallite.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatMessageTest {

    private fun msg(content: String) = ChatMessage(
        conversationId = "test",
        role = Role.ASSISTANT,
        content = content
    )

    @Test
    fun `parsedContent with no think tags returns null thinking and full content`() {
        val m = msg("Hello world")
        val (thinking, visible) = m.parsedContent()
        assertNull(thinking)
        assertEquals("Hello world", visible)
        assertFalse(m.isThinking)
    }

    @Test
    fun `parsedContent with complete think block extracts thinking and visible`() {
        val m = msg("<think>reasoning here</think>The answer is 42.")
        val (thinking, visible) = m.parsedContent()
        assertEquals("reasoning here", thinking)
        assertEquals("The answer is 42.", visible)
        assertFalse(m.isThinking)
    }

    @Test
    fun `parsedContent with open think block returns thinking and empty visible`() {
        val m = msg("<think>still reasoning...")
        val (thinking, visible) = m.parsedContent()
        assertEquals("still reasoning...", thinking)
        assertEquals("", visible)
        assertTrue(m.isThinking)
    }

    @Test
    fun `parsedContent with empty think block returns null thinking`() {
        val m = msg("<think></think>Just the answer.")
        val (thinking, visible) = m.parsedContent()
        assertNull(thinking)
        assertEquals("Just the answer.", visible)
    }

    @Test
    fun `parsedContent with text before and after think block`() {
        val m = msg("Before <think>middle</think> After")
        val (thinking, visible) = m.parsedContent()
        assertEquals("middle", thinking)
        assertEquals("Before  After", visible)
    }
}
