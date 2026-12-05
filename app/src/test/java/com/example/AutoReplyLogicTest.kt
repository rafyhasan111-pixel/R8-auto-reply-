package com.example

import com.example.data.AutoReplyRepository
import com.example.data.KeywordRule
import com.example.data.SupportedPackages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AutoReplyLogicTest {

    @Test
    fun `resolveReplyText returns default reply when no keyword rules exist`() {
        val reply = AutoReplyRepository.resolveReplyText(
            incomingMessage = "Hello bhai",
            enabledRules = emptyList(),
            defaultReplyMessage = "I am busy right now."
        )
        assertEquals("I am busy right now.", reply)
    }

    @Test
    fun `resolveReplyText matches contains keyword rule case insensitively`() {
        val rules = listOf(
            KeywordRule(
                id = 1,
                keyword = "price",
                replyMessage = "Price is 500 BDT.",
                exactMatch = false,
                isEnabled = true
            )
        )
        val reply = AutoReplyRepository.resolveReplyText(
            incomingMessage = "Bhai ei product er PRICE koto?",
            enabledRules = rules,
            defaultReplyMessage = "Default reply"
        )
        assertEquals("Price is 500 BDT.", reply)
    }

    @Test
    fun `resolveReplyText skips exactMatch rule on partial match and falls back to default`() {
        val rules = listOf(
            KeywordRule(
                id = 1,
                keyword = "hi",
                replyMessage = "Hey there!",
                exactMatch = true,
                isEnabled = true
            )
        )
        val reply = AutoReplyRepository.resolveReplyText(
            incomingMessage = "hi kemon acho",
            enabledRules = rules,
            defaultReplyMessage = "Default reply"
        )
        assertEquals("Default reply", reply)
    }

    @Test
    fun `resolveReplyText matches exactMatch rule when trimmed equals ignoring case`() {
        val rules = listOf(
            KeywordRule(
                id = 1,
                keyword = "Hi",
                replyMessage = "Hey there!",
                exactMatch = true,
                isEnabled = true
            )
        )
        val reply = AutoReplyRepository.resolveReplyText(
            incomingMessage = "  hi  ",
            enabledRules = rules,
            defaultReplyMessage = "Default reply"
        )
        assertEquals("Hey there!", reply)
    }

    @Test
    fun `resolveReplyText ignores disabled rule and blank default`() {
        val rules = listOf(
            KeywordRule(
                id = 1,
                keyword = "hello",
                replyMessage = "Hi!",
                exactMatch = false,
                isEnabled = false
            )
        )
        val reply = AutoReplyRepository.resolveReplyText(
            incomingMessage = "hello",
            enabledRules = rules,
            defaultReplyMessage = "   "
        )
        assertNull(reply)
    }

    @Test
    fun `displayNameFor resolves Messenger and Facebook packages`() {
        assertEquals("Messenger", SupportedPackages.displayNameFor(SupportedPackages.MESSENGER, "com.test"))
        assertEquals("Messenger Lite", SupportedPackages.displayNameFor(SupportedPackages.MESSENGER_LITE, "com.test"))
        assertEquals("Facebook", SupportedPackages.displayNameFor(SupportedPackages.FACEBOOK, "com.test"))
        assertEquals("Facebook Page API", SupportedPackages.displayNameFor(SupportedPackages.PAGE_API, "com.test"))
        assertEquals("Test Simulator", SupportedPackages.displayNameFor("com.test", "com.test"))
    }
}
