package com.driveview.ar.core.network

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EncryptedTokenStoreTest {
    private val tokens = Tokens("access", "refresh")
    private var keyIsGone = false

    // The real cipher needs an Android device, so this one only reverses the text.
    private val cipher = object : TextCipher {
        override fun encrypt(text: String) = text.reversed()

        override fun decrypt(text: String) = if (keyIsGone) null else text.reversed()
    }
    private val dataStore = InMemoryDataStore()
    private val store = EncryptedTokenStore(dataStore, cipher)

    @Test
    fun `tokens are stored encrypted and can be cleared`() = runTest {
        store.save(tokens)
        assertEquals(tokens, store.tokens.first())
        assertFalse("accessToken" in dataStore.data.value.toString())

        store.clear()
        assertNull(store.tokens.first())
        assertTrue(dataStore.data.value.asMap().isEmpty())
    }

    @Test
    fun `a refresh replaces the tokens it was made for`() = runTest {
        store.save(tokens)
        val new = Tokens("new", "new")
        store.replace(tokens, new)
        assertEquals(new, store.tokens.first())
    }

    @Test
    fun `a late refresh does not undo a sign-out`() = runTest {
        store.save(tokens)
        store.clear()
        store.replace(tokens, Tokens("new", "new"))
        assertNull(store.tokens.first())
    }

    @Test
    fun `a lost key means signed out`() = runTest {
        store.save(tokens)
        keyIsGone = true
        assertNull(store.tokens.first())
    }
}

private class InMemoryDataStore : DataStore<Preferences> {
    override val data = MutableStateFlow(emptyPreferences())

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
        transform(data.value).also { data.value = it }
}
