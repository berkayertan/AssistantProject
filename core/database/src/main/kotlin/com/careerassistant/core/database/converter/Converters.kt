package com.careerassistant.core.database.converter

import androidx.room.TypeConverter
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate

/**
 * Column conversions. Instants are stored as epoch millis, dates as epoch days (so they
 * sort and compare correctly in SQL) and short string lists as JSON arrays.
 */
internal class Converters {

    @TypeConverter
    fun instantToEpochMillis(value: Instant?): Long? = value?.toEpochMilli()

    @TypeConverter
    fun epochMillisToInstant(value: Long?): Instant? = value?.let(Instant::ofEpochMilli)

    @TypeConverter
    fun localDateToEpochDay(value: LocalDate?): Long? = value?.toEpochDay()

    @TypeConverter
    fun epochDayToLocalDate(value: Long?): LocalDate? = value?.let(LocalDate::ofEpochDay)

    @TypeConverter
    fun stringListToJson(value: List<String>): String = json.encodeToString(stringList, value)

    @TypeConverter
    fun jsonToStringList(value: String): List<String> =
        if (value.isBlank()) emptyList() else json.decodeFromString(stringList, value)

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
        val stringList = ListSerializer(String.serializer())
    }
}
