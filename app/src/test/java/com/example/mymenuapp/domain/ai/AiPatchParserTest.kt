package com.example.mymenuapp.domain.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiPatchParserTest {

    @Test
    fun parse_withExplicitIronlogPatchMarkdown_succeeds() {
        val chatResponse = """
            Her er min analyse af din træningsblok:
            Du har god fremgang på træk, men dine albuer er overbelastede.
            
            ```json:ironlog-patch
            {
              "version": 1,
              "summary": "Reducer albue-fatigue og deload bænkpres",
              "actions": [
                {
                  "type": "ADJUST_TARGET",
                  "exercise": "Bench Press",
                  "targetWeightKg": 97.5,
                  "targetRpe": 8.0,
                  "reason": "Deload 2.5 kg for at bryde plateau"
                },
                {
                  "type": "ADJUST_SETS",
                  "day": "Day 1 - Upper",
                  "exercise": "JM Press Smith",
                  "targetSets": 3,
                  "reason": "Reduktion fra 4 til 3 sæt"
                }
              ]
            }
            ```
            
            Lad mig vide hvis du vil have flere detaljer.
        """.trimIndent()

        val result = AiPatchParser.parse(chatResponse)
        assertTrue(result.isSuccess)
        val patch = result.getOrThrow()
        assertEquals(1, patch.version)
        assertEquals("Reducer albue-fatigue og deload bænkpres", patch.summary)
        assertEquals(2, patch.actions.size)

        val action1 = patch.actions[0]
        assertEquals("ADJUST_TARGET", action1.type)
        assertEquals("Bench Press", action1.exercise)
        assertEquals(97.5, action1.targetWeightKg!!, 0.01)
        assertEquals(8.0f, action1.targetRpe!!, 0.01f)

        val action2 = patch.actions[1]
        assertEquals("ADJUST_SETS", action2.type)
        assertEquals("JM Press Smith", action2.exercise)
        assertEquals(3, action2.targetSets)
    }

    @Test
    fun parse_withRawJsonCodeBlock_succeeds() {
        val chatResponse = """
            ```json
            {
              "version": 1,
              "summary": "Skift til SSB Squat",
              "actions": [
                {
                  "type": "SWAP_EXERCISE",
                  "day": "Day 2",
                  "currentExercise": "Back Squat",
                  "replacementExercise": "Safety Bar Squat",
                  "reason": "Aflast skuldre"
                }
              ]
            }
            ```
        """.trimIndent()

        val result = AiPatchParser.parse(chatResponse)
        assertTrue(result.isSuccess)
        val patch = result.getOrThrow()
        assertEquals(1, patch.actions.size)
        assertEquals("SWAP_EXERCISE", patch.actions[0].type)
        assertEquals("Safety Bar Squat", patch.actions[0].replacementExercise)
    }

    @Test
    fun parse_withPureJsonString_succeeds() {
        val rawJson = """
            {
              "version": 1,
              "summary": "Direct JSON test",
              "actions": [
                {
                  "type": "ADJUST_TARGET",
                  "exercise": "Deadlift",
                  "targetWeightKg": 210.0
                }
              ]
            }
        """.trimIndent()

        val result = AiPatchParser.parse(rawJson)
        assertTrue(result.isSuccess)
        assertEquals("Deadlift", result.getOrThrow().actions[0].exercise)
    }

    @Test
    fun parse_withInvalidText_failsCleanly() {
        val nonJsonText = "Dette er blot en almindelig samtale uden JSON."
        val result = AiPatchParser.parse(nonJsonText)
        assertTrue(result.isFailure)
    }

    // K3:BUG-06
    @Test
    fun parse_withBracesInsideAString_keepsTheWholePatch() {
        val chatResponse = """
            {"summary":"Use { and } as notation","actions":[{"type":"ADJUST_TARGET","exercise":"Bench Press","targetWeightKg":100.0}]}
        """.trimIndent()

        val result = AiPatchParser.parse(chatResponse)

        assertTrue("a brace inside a string must not close the object", result.isSuccess)
        assertEquals("Bench Press", result.getOrThrow().actions.single().exercise)
    }

    // K3:BUG-06
    @Test
    fun parse_withEscapedQuoteBeforeAClosingBrace_keepsTheWholePatch() {
        val chatResponse = """
            {"summary":"S","actions":[{"type":"ADJUST_TARGET","exercise":"Bench Press","reason":"he said \"}\"","targetWeightKg":100.0}]}
        """.trimIndent()

        val result = AiPatchParser.parse(chatResponse)

        assertTrue("an escaped quote must not end the string", result.isSuccess)
        assertEquals("he said \"}\"", result.getOrThrow().actions.single().reason)
    }

    // K3:BUG-06
    @Test
    fun parse_withAnEscapedBackslashBeforeTheClosingQuote_keepsTheWholePatch() {
        val chatResponse = """
            {"summary":"ends with a backslash \\","actions":[{"type":"ADJUST_TARGET","exercise":"Bench Press","targetWeightKg":100.0}]}
        """.trimIndent()

        val result = AiPatchParser.parse(chatResponse)

        assertTrue("an escaped backslash must not escape the closing quote", result.isSuccess)
        assertEquals("ends with a backslash \\", result.getOrThrow().summary)
    }

    @Test
    fun parse_withBareIronlogPatchFence_succeeds() {
        val chatResponse = """
            ```ironlog-patch
            {"version":1,"summary":"Bare fence","actions":[{"type":"ADJUST_TARGET","exercise":"Bench Press","targetWeightKg":100.0}]}
            ```
        """.trimIndent()

        val result = AiPatchParser.parse(chatResponse)

        assertTrue(result.isSuccess)
        assertEquals("Bare fence", result.getOrThrow().summary)
    }

    @Test
    fun parse_withUnmatchedQuoteInProseAndNestedObjectBeforeActions_succeeds() {
        val chatResponse = """
            Use a 20" stance width.
            {"version":1,"meta":{"coach":"ai"},"summary":"Nested before actions","actions":[{"type":"ADJUST_TARGET","exercise":"Squat","targetWeightKg":140.0}]}
        """.trimIndent()

        val result = AiPatchParser.parse(chatResponse)

        assertTrue(result.isSuccess)
        assertEquals("Nested before actions", result.getOrThrow().summary)
        assertEquals("Squat", result.getOrThrow().actions.single().exercise)
    }
}
