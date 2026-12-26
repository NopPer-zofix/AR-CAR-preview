package com.driveview.ar.core.network

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class InMemoryTokenStore(initial: Tokens? = null) : TokenStore {
    override val tokens = MutableStateFlow(initial)

    override suspend fun save(tokens: Tokens) {
        this.tokens.value = tokens
    }

    override suspend fun replace(expected: Tokens, new: Tokens?) = tokens.update { if (it == expected) new else it }

    override suspend fun clear() {
        tokens.value = null
    }
}
