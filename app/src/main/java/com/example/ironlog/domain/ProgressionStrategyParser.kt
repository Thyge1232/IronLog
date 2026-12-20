package com.example.ironlog.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass

// Single decoder for stored strategy JSON; rows without "type" are parsed as RpeAuto.
object ProgressionStrategyParser {

    private val defaultJson = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
        serializersModule = SerializersModule {
            polymorphic(ProgressionStrategy::class) {
                subclass(ProgressionStrategy.RpeAuto::class, ProgressionStrategy.RpeAuto.serializer())
                subclass(
                    ProgressionStrategy.DoubleProgression::class,
                    ProgressionStrategy.DoubleProgression.serializer()
                )
            }
        }
    }

    fun parseOrNull(raw: String?): ProgressionStrategy? = parseOrNull(raw, defaultJson)

    // Same rule for callers that already have a Json with the polymorphic module.
    fun parseOrNull(raw: String?, jsonParser: Json): ProgressionStrategy? {
        val value = raw?.takeIf { it.isNotBlank() } ?: return null
        val obj = runCatching { jsonParser.parseToJsonElement(value) as? JsonObject }.getOrNull()
            ?: return null
        return if (obj.containsKey("type")) {
            runCatching {
                jsonParser.decodeFromJsonElement(ProgressionStrategy.serializer(), obj)
            }.getOrNull()
        } else {
            runCatching {
                jsonParser.decodeFromJsonElement(ProgressionStrategy.RpeAuto.serializer(), obj)
            }.getOrNull()
        }
    }

    fun targetRpe(strategy: ProgressionStrategy?): Float? = when (strategy) {
        is ProgressionStrategy.RpeAuto -> strategy.targetRpe
        is ProgressionStrategy.DoubleProgression -> strategy.targetRpe
        null -> null
    }

    fun smallestIncrementKg(strategy: ProgressionStrategy?): Float? = when (strategy) {
        is ProgressionStrategy.RpeAuto -> strategy.smallestIncrementKg
        is ProgressionStrategy.DoubleProgression -> strategy.smallestIncrementKg
        null -> null
    }
}
