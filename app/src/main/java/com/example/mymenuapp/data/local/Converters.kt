package com.example.mymenuapp.data.local

import androidx.room.TypeConverter
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.MuscleGroup
import java.time.Instant
import java.time.LocalDate

class Converters {

    // --- LocalDate ↔ String ---
    @TypeConverter
    fun fromLocalDate(date: LocalDate?): String? = date?.toString()

    @TypeConverter
    fun toLocalDate(dateString: String?): LocalDate? =
        dateString?.let { LocalDate.parse(it) }

    // --- Instant ↔ Long ---
    @TypeConverter
    fun fromInstant(instant: Instant?): Long? = instant?.toEpochMilli()

    @TypeConverter
    fun toInstant(millis: Long?): Instant? =
        millis?.let { Instant.ofEpochMilli(it) }

    // --- List<String> ↔ String ---
    @TypeConverter
    fun fromStringList(list: List<String>?): String? =
        list?.joinToString(separator = "||")

    @TypeConverter
    fun toStringList(value: String?): List<String> =
        value?.split("||") ?: emptyList()

    // --- List<MuscleGroup> ↔ String ---
    @TypeConverter
    fun fromMuscleGroupList(muscles: List<MuscleGroup>): String =
        muscles.joinToString(",") { it.name }

    @TypeConverter
    fun toMuscleGroupList(value: String): List<MuscleGroup> {
        if (value.isBlank()) return emptyList()
        return value.split(",").map { MuscleGroup.valueOf(it.trim()) }
    }

    // --- EquipmentType ↔ String ---
    @TypeConverter
    fun fromEquipmentType(type: EquipmentType?): String? = type?.name

    @TypeConverter
    fun toEquipmentType(value: String?): EquipmentType? =
        value?.let { EquipmentType.valueOf(it) }
}