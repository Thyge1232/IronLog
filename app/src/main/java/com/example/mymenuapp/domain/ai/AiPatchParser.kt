package com.example.mymenuapp.domain.ai

import kotlinx.serialization.json.Json

/** Extracts a JSON patch block from markdown, comments, or raw JSON text. */
object AiPatchParser {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val patchBlockRegex = Regex("```(?:json:ironlog-patch|ironlog-patch|json)?\\s*\\n?([\\s\\S]*?)```", RegexOption.MULTILINE)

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
        var searchFrom = 0
        while (searchFrom < input.length) {
            var depth = 0
            var inString = false
            var escaped = false
            var startIndex = -1

            for (i in searchFrom until input.length) {
                val c = input[i]
                if (depth > 0 && inString) {
                    when {
                        escaped -> escaped = false
                        c == '\\' -> escaped = true
                        c == '"' -> inString = false
                    }
                    continue
                }
                when (c) {
                    '"' -> if (depth > 0) inString = true
                    '{' -> {
                        if (depth == 0) startIndex = i
                        depth++
                    }
                    '}' -> if (depth > 0) {
                        depth--
                        if (depth == 0 && startIndex != -1) {
                            val candidate = input.substring(startIndex, i + 1).trim()
                            if (candidate.contains("\"actions\"")) {
                                return candidate
                            }
                            startIndex = -1
                        }
                    }
                }
            }
            if (depth > 0 && startIndex != -1) {
                searchFrom = startIndex + 1
            } else {
                return null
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
