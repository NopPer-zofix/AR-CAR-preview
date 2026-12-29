package com.driveview.ar.core.network

import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.MockResponse

/** A request and response from docs/api, which the backend tests compare with the real API. */
class ApiExample(name: String) {
    private val example = Json.parseToJsonElement(File("../docs/api/$name.json").readText()).jsonObject
    private val request = example.getValue("request").jsonObject
    private val response = example.getValue("response").jsonObject

    val method = request.getValue("method").jsonPrimitive.content
    val path = request.getValue("path").jsonPrimitive.content
    val requestBody: JsonElement = request.getValue("body")

    fun toMockResponse() = MockResponse(
        code = response.getValue("status").jsonPrimitive.int,
        // An answer without content, such as 204, must not have a body at all.
        body = response.getValue("body").takeIf { it != JsonNull }?.toString().orEmpty()
    )
}
