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
package io.github.jorgevieirah.ordoia.ui.format

import io.github.jorgevieirah.ordoia.domain.model.Recurrence
import io.github.jorgevieirah.ordoia.domain.model.RecurrenceType
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Textos de data e repetição das telas, em português do Brasil. */
object Labels {
    private val ptBr: Locale = Locale.forLanguageTag("pt-BR")
    private val weekDayAndDate = DateTimeFormatter.ofPattern("EEEE, d MMM", ptBr)
    private val longDate = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", ptBr)
    private val shortDate = DateTimeFormatter.ofPattern("d/MM", ptBr)

    /** "Hoje", "Amanhã", "Ontem", "Segunda-feira, 21 dez" ou "Atrasada, sexta-feira, 18 dez". */
    fun day(date: LocalDate, today: LocalDate): String {
        val diff = ChronoUnit.DAYS.between(today, date)
        return when {
            diff == 0L -> "Hoje"
            diff == 1L -> "Amanhã"
            diff == -1L -> "Ontem"
            diff < 0 -> "Atrasada, " + clean(date.format(weekDayAndDate))
            else -> capitalize(clean(date.format(weekDayAndDate)))
        }
    }

    /** Para frases: "hoje", "amanhã", "ontem" ou "sexta-feira, 18 dez". */
    fun relative(date: LocalDate, today: LocalDate): String = when (ChronoUnit.DAYS.between(today, date)) {
        0L -> "hoje"
        1L -> "amanhã"
        -1L -> "ontem"
        else -> clean(date.format(weekDayAndDate))
    }

    /** "Sábado, 19 de dezembro". */
    fun longDay(date: LocalDate): String = capitalize(date.format(longDate))

    /** "21/12". */
    fun shortDay(date: LocalDate): String = date.format(shortDate)

    /** "Todo dia", "Toda semana", "Todo mês" ou vazio. */
    fun recurrence(recurrence: Recurrence): String? = when (recurrence.type) {
        RecurrenceType.NONE -> null
        RecurrenceType.DAILY -> "Todo dia"
        RecurrenceType.WEEKLY -> "Toda semana"
        RecurrenceType.MONTHLY -> "Todo mês"
    }

    // O Java escreve "dez." em alguns aparelhos; o design usa "dez".
    private fun clean(text: String) = text.replace(".", "")

    private fun capitalize(text: String) = text.replaceFirstChar { it.titlecase(ptBr) }
}
