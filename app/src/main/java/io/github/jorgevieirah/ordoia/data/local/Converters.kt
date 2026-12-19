/*
 * Copyright 2026 The OrdoIA Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.github.jorgevieirah.ordoia.data.local

import androidx.room.TypeConverter
import io.github.jorgevieirah.ordoia.domain.model.Priority
import io.github.jorgevieirah.ordoia.domain.model.RecurrenceType
import java.time.DayOfWeek
import java.time.LocalDate

class Converters {
    @TypeConverter
    fun localDateToEpochDay(date: LocalDate?): Long? = date?.toEpochDay()

    @TypeConverter
    fun epochDayToLocalDate(epochDay: Long?): LocalDate? = epochDay?.let(LocalDate::ofEpochDay)

    @TypeConverter
    fun priorityToLevel(priority: Priority): Int = priority.level

    @TypeConverter
    fun levelToPriority(level: Int): Priority = Priority.fromLevel(level)

    @TypeConverter
    fun recurrenceTypeToName(type: RecurrenceType): String = type.name

    @TypeConverter
    fun nameToRecurrenceType(name: String): RecurrenceType =
        RecurrenceType.entries.firstOrNull { it.name == name } ?: RecurrenceType.NONE
}

/** Dias da semana em bits: segunda = bit 0 ... domingo = bit 6. */
object WeekDaysMask {
    fun toMask(days: Set<DayOfWeek>): Int = days.fold(0) { mask, day -> mask or (1 shl (day.value - 1)) }

    fun fromMask(mask: Int): Set<DayOfWeek> =
        DayOfWeek.entries.filter { mask and (1 shl (it.value - 1)) != 0 }.toSet()
}
