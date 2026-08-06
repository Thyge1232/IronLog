package com.example.mymenuapp.data.local

import androidx.room.TypeConverter
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.MuscleGroup
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import java.time.Instant
import java.time.LocalDate

class Converters {
    @TypeConverter
    fun fromLocalDate(date: LocalDate?): String? = date?.toString()
    @TypeConverter
    fun toLocalDate(dateString: String?): LocalDate? = dateString?.let { LocalDate.parse(it) }

    @TypeConverter
    fun fromInstant(instant: Instant?): Long? = instant?.toEpochMilli()
    @TypeConverter
    fun toInstant(millis: Long?): Instant? = millis?.let { Instant.ofEpochMilli(it) }

    @TypeConverter
    fun fromStringList(list: List<String>?): String? = list?.joinToString(separator = "||")
    @TypeConverter
    fun toStringList(value: String?): List<String> = value?.split("||") ?: emptyList()

    @TypeConverter
    fun fromMuscleGroupList(muscles: List<MuscleGroup>): String = muscles.joinToString(",") { it.name }
    @TypeConverter
    fun toMuscleGroupList(value: String): List<MuscleGroup> {
        if (value.isBlank()) return emptyList()
        return value.split(",").mapNotNull {
            runCatching { MuscleGroup.valueOf(it.trim()) }.getOrNull()
        }
    }

    @TypeConverter
    fun fromEquipmentType(type: EquipmentType?): String? = type?.name
    @TypeConverter
    fun toEquipmentType(value: String?): EquipmentType? =
        value?.let { runCatching { EquipmentType.valueOf(it) }.getOrNull() }

    @TypeConverter
    fun fromImmutableStringList(list: ImmutableList<String>?): String? = list?.joinToString(separator = "||")
    @TypeConverter
    fun toImmutableStringList(value: String?): ImmutableList<String> = value?.split("||")?.toImmutableList() ?: persistentListOf()

    @TypeConverter
    fun fromImmutableMuscleGroupList(muscles: ImmutableList<MuscleGroup>): String = muscles.joinToString(",") { it.name }
    @TypeConverter
    fun toImmutableMuscleGroupList(value: String): ImmutableList<MuscleGroup> {
        if (value.isBlank()) return persistentListOf()
        return value.split(",").mapNotNull {
            runCatching { MuscleGroup.valueOf(it.trim()) }.getOrNull()
        }.toImmutableList()
    }
}