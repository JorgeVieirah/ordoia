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
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LabelsTest {

    private val sabado = LocalDate.parse("2026-12-19")

    @Test
    fun dias_proximos_tem_nome_curto() {
        assertEquals("Hoje", Labels.day(sabado, sabado))
        assertEquals("Amanhã", Labels.day(sabado.plusDays(1), sabado))
        assertEquals("Ontem", Labels.day(sabado.minusDays(1), sabado))
    }

    @Test
    fun dia_atrasado_comeca_com_atrasada() {
        val texto = Labels.day(sabado.minusDays(3), sabado)
        assertTrue(texto, texto.startsWith("Atrasada, quarta-feira, 16 dez"))
    }

    @Test
    fun dia_futuro_comeca_com_maiuscula_e_sem_ponto() {
        assertEquals("Segunda-feira, 21 dez", Labels.day(sabado.plusDays(2), sabado))
    }

    @Test
    fun relativo_para_frases_fica_em_minusculas() {
        assertEquals("amanhã", Labels.relative(sabado.plusDays(1), sabado))
        assertEquals("quinta-feira, 17 dez", Labels.relative(sabado.minusDays(2), sabado))
    }

    @Test
    fun data_longa_e_curta() {
        assertEquals("Sábado, 19 de dezembro", Labels.longDay(sabado))
        assertEquals("19/12", Labels.shortDay(sabado))
    }

    @Test
    fun rotulo_da_repeticao() {
        assertNull(Labels.recurrence(Recurrence.NONE))
        assertEquals("Todo dia", Labels.recurrence(Recurrence.DAILY))
        assertEquals("Todo mês", Labels.recurrence(Recurrence.monthly(5)))
    }
}
