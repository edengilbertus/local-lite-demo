package com.carthigan.locallite.data.local

import androidx.room.TypeConverter
import com.carthigan.locallite.data.model.Role

class Converters {
    @TypeConverter
    fun fromRole(role: Role): String = role.name

    @TypeConverter
    fun toRole(value: String): Role = Role.valueOf(value)
}
