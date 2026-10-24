package com.example.mymenuapp.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressionStrategySerializationTest {

    private val json = Json {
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

    @Test
    fun `double progression survives a JSON round trip`() {
        val strategy: ProgressionStrategy = ProgressionStrategy.DoubleProgression(
            minReps = 6,
            maxReps = 10,
            targetRpe = 7.5f,
            smallestIncrementKg = 1.25f
        )

        val encoded = json.encodeToString(ProgressionStrategy.serializer(), strategy)
        val decoded = json.decodeFromString(ProgressionStrategy.serializer(), encoded)

        assertEquals(strategy, decoded)
        assertTrue(encoded.contains("\"type\":\"DoubleProgression\""))
    }
}
