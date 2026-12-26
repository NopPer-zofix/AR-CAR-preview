package com.driveview.ar.core.network

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

@Serializable
data class Tokens(val accessToken: String, val refreshToken: String) {
    // Keeps tokens out of logs and crash reports.
    override fun toString() = "Tokens(hidden)"
}

interface TokenStore {
    val tokens: Flow<Tokens?>

    suspend fun save(tokens: Tokens)

    /** Changes the tokens only if [expected] is still stored, so that a late refresh cannot undo a sign-out. */
    suspend fun replace(expected: Tokens, new: Tokens?)

    suspend fun clear()
}
