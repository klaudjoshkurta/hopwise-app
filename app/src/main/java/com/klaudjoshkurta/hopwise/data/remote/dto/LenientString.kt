package com.klaudjoshkurta.hopwise.data.remote.dto

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonPrimitive

/**
 * OASA returns codes and numbers sometimes as strings (`"400075"`) and sometimes as numbers
 * (`400075`). This serializer accepts any JSON primitive and keeps its raw text, so DTOs can
 * declare everything as a string and the mappers parse defensively.
 */
object LenientStringSerializer : KSerializer<String> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("hopwise.LenientString", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): String {
        if (decoder !is JsonDecoder) return decoder.decodeString()
        return when (val element = decoder.decodeJsonElement()) {
            is JsonPrimitive -> element.content
            else -> element.toString()
        }
    }

    override fun serialize(encoder: Encoder, value: String) = encoder.encodeString(value)
}

/** A string field that also accepts JSON numbers and booleans. Declare it nullable in DTOs. */
typealias LenientString = @Serializable(with = LenientStringSerializer::class) String
