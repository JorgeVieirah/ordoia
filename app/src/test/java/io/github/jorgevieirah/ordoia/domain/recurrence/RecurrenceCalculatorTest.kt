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
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.THURSDAY
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class RecurrenceCalculatorTest {

    private fun d(text: String) = LocalDate.parse(text)

    @Test
    fun diaria_vai_para_o_dia_seguinte_e_vira_o_ano() {
        assertEquals(d("2026-12-20"), RecurrenceCalculator.next(d("2026-12-19"), Recurrence.DAILY))
        assertEquals(d("2027-01-01"), RecurrenceCalculator.next(d("2026-12-31"), Recurrence.DAILY))
    }

    @Test
    fun semanal_vai_para_o_proximo_dia_escolhido() {
        val segEQui = Recurrence.weekly(MONDAY, THURSDAY)
        // 2026-12-21 é segunda-feira.
        assertEquals(d("2026-12-24"), RecurrenceCalculator.next(d("2026-12-21"), segEQui))
        assertEquals(d("2026-12-28"), RecurrenceCalculator.next(d("2026-12-24"), segEQui))
    }

    @Test
    fun semanal_sem_dias_repete_no_mesmo_dia_da_semana() {
        assertEquals(d("2026-12-28"), RecurrenceCalculator.next(d("2026-12-21"), Recurrence.weekly()))
    }

    @Test
    fun mensal_dia_31_usa_o_ultimo_dia_do_mes_e_volta_ao_31() {
        val dia31 = Recurrence.monthly(31)
        assertEquals(d("2027-02-28"), RecurrenceCalculator.next(d("2027-01-31"), dia31))
        assertEquals(d("2027-03-31"), RecurrenceCalculator.next(d("2027-02-28"), dia31))
        assertEquals(d("2027-04-30"), RecurrenceCalculator.next(d("2027-03-31"), dia31))
    }

    @Test
    fun mensal_em_ano_bissexto() {
        assertEquals(d("2028-02-29"), RecurrenceCalculator.next(d("2028-01-31"), Recurrence.monthly(31)))
        assertEquals(d("2028-02-29"), RecurrenceCalculator.next(d("2028-01-29"), Recurrence.monthly(29)))
    }

    @Test
    fun mensal_sem_dia_de_referencia_usa_o_dia_do_prazo() {
        assertEquals(d("2027-01-15"), RecurrenceCalculator.next(d("2026-12-15"), Recurrence.monthly()))
    }

    @Test
    fun proxima_a_partir_de_hoje_pula_datas_que_ja_passaram() {
        val semanalSegunda = Recurrence.weekly(MONDAY)
        // Prazo segunda 14/12, concluída no sábado 19/12: a próxima a partir de hoje é 21/12.
        assertEquals(
            d("2026-12-21"),
            RecurrenceCalculator.nextOnOrAfter(d("2026-12-14"), semanalSegunda, today = d("2026-12-19")),
        )
        // Hoje é dia de repetição: vale hoje.
        assertEquals(
            d("2026-12-19"),
            RecurrenceCalculator.nextOnOrAfter(d("2026-12-10"), Recurrence.DAILY, today = d("2026-12-19")),
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun sem_repeticao_nao_tem_proxima_data() {
        RecurrenceCalculator.next(d("2026-12-19"), Recurrence.NONE)
    }
}
