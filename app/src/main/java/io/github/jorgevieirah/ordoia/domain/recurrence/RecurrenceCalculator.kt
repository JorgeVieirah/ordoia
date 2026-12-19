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
package io.github.jorgevieirah.ordoia.domain.recurrence

import io.github.jorgevieirah.ordoia.domain.model.Recurrence
import io.github.jorgevieirah.ordoia.domain.model.RecurrenceType
import java.time.LocalDate

/** Calcula a próxima data de uma tarefa que se repete (H10). Sem Android, testável na JVM. */
object RecurrenceCalculator {

    /** Próxima data depois de [from], seguindo [recurrence]. */
    fun next(from: LocalDate, recurrence: Recurrence): LocalDate = when (recurrence.type) {
        RecurrenceType.NONE -> throw IllegalArgumentException("Tarefa sem repetição não tem próxima data")
        RecurrenceType.DAILY -> from.plusDays(1)
        RecurrenceType.WEEKLY -> {
            val days = recurrence.weekDays.ifEmpty { setOf(from.dayOfWeek) }
            (1L..7L).map { from.plusDays(it) }.first { it.dayOfWeek in days }
        }
        RecurrenceType.MONTHLY -> {
            val anchor = recurrence.monthDay ?: from.dayOfMonth
            val nextMonth = from.withDayOfMonth(1).plusMonths(1)
            nextMonth.withDayOfMonth(minOf(anchor, nextMonth.lengthOfMonth()))
        }
    }

    /** Primeira data da regra que cai em [today] ou depois, partindo de [from]. */
    fun nextOnOrAfter(from: LocalDate, recurrence: Recurrence, today: LocalDate): LocalDate {
        var date = next(from, recurrence)
        while (date.isBefore(today)) date = next(date, recurrence)
        return date
    }
}
