package com.driveview.ar.core.network

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

interface TextCipher {
    fun encrypt(text: String): String

    /** Returns null when the text cannot be decrypted, for example because the key is gone. */
    fun decrypt(text: String): String?
}

@Singleton
class EncryptedTokenStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val cipher: TextCipher
) : TokenStore {
    override val tokens: Flow<Tokens?> = dataStore.data.map { it.readTokens() }.distinctUntilChanged()

    override suspend fun save(tokens: Tokens) {
        dataStore.edit { it.writeTokens(tokens) }
    }

    override suspend fun replace(expected: Tokens, new: Tokens?) {
        dataStore.edit { if (it.readTokens() == expected) it.writeTokens(new) }
    }

    override suspend fun clear() {
        dataStore.edit { it.writeTokens(null) }
    }

    private fun Preferences.readTokens(): Tokens? =
        this[TOKENS]?.let(cipher::decrypt)?.let { Json.decodeFromString<Tokens>(it) }

    private fun MutablePreferences.writeTokens(tokens: Tokens?) {
        if (tokens == null) {
            remove(TOKENS)
        } else {
            this[TOKENS] = cipher.encrypt(Json.encodeToString(Tokens.serializer(), tokens))
        }
    }

    private companion object {
        val TOKENS = stringPreferencesKey("tokens")
    }
}
