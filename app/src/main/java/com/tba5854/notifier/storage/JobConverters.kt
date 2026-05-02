package com.tba5854.notifier.storage

import androidx.room.TypeConverter

class JobConverters {
    @TypeConverter
    fun fromTagsJson(value: String): List<String> =
        value.split(",").filter { it.isNotEmpty() }

    @TypeConverter
    fun toTagsJson(list: List<String>): String =
        list.joinToString(",")
}
