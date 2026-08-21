package com.example.mymenuapp.domain.ai

import kotlinx.serialization.json.Json

/**
 * Robust extractor and parser for AI-generated program patches.
 * Extracts JSON blocks from markdown responses, comments, or raw JSON text.
 */
object AiPatchParser {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val patchBlockRegex = Regex("```(?:json:ironlog-patch|json)?\\s*\\n?([\\s\\S]*?)```", RegexOption.MULTILINE)

    /**
     * Extracts the JSON patch string from full conversational AI responses.
     */
    fun extractJson(text: String): String? {
        val trimmed = text.trim()

        // 1. Try explicit markdown code block
        for (match in patchBlockRegex.findAll(trimmed)) {
            val content = match.groupValues[1].trim()
            val extracted = extractJsonFromBraces(content)
            if (extracted != null && extracted.contains("\"actions\"")) {
                return extracted
            }
        }

        // 2. Try pure JSON or embedded JSON via balanced brace matching
        return extractJsonFromBraces(trimmed)
    }

    private fun extractJsonFromBraces(input: String): String? {
        val actionsIndex = input.indexOf("\"actions\"")
        if (actionsIndex == -1) return null

        val startIndex = input.lastIndexOf('{', actionsIndex)
        if (startIndex == -1) return null

        var depth = 0
        for (i in startIndex until input.length) {
            when (input[i]) {
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) {
                        return input.substring(startIndex, i + 1).trim()
                    }
                }
            }
        }
        return null
    }

    /**
     * Parses the raw conversational or markdown response into strongly-typed AiPatchRaw.
     */
    fun parse(text: String): Result<AiPatchRaw> = runCatching {
        val jsonStr = extractJson(text)
            ?: throw IllegalArgumentException("No valid ironlog-patch block found in text.")

        json.decodeFromString<AiPatchRaw>(jsonStr)
    }
}
