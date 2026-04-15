package com.example.mymenuapp.domain

enum class BlockType(val displayName: String, val targetRpe: String) {
    ACCUMULATION("Accumulation", "8-9"),
    INTENSIFICATION("Intensification", "9-10"),
    PEAK("Peak", "9-10"),
    DELOAD("Deload", "6-7");

    companion object {
        fun fromString(value: String?): BlockType {
            return entries.find { it.name.equals(value, ignoreCase = true) }
                ?: INTENSIFICATION
        }
    }
}