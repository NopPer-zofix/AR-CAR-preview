package com.driveview.ar.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object Login : NavKey

@Serializable
data object Search : NavKey

@Serializable
data object Listings : NavKey

@Serializable
data class CarDetail(val id: String) : NavKey

@Serializable
data class ArPreview(val id: String) : NavKey

@Serializable
data object Recognition : NavKey
