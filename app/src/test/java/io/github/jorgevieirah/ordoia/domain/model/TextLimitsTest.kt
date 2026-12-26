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
package io.github.jorgevieirah.ordoia.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class TextLimitsTest {

    @Test
    fun texto_dentro_do_limite_nao_muda() {
        assertEquals("abcde", TextLimits.limit("abcd", "abcde", max = 5))
    }

    @Test
    fun texto_colado_e_cortado_no_limite() {
        assertEquals("abcde", TextLimits.limit("", "abcdefgh", max = 5))
    }

    @Test
    fun colar_no_meio_nao_apaga_o_fim() {
        assertEquals("ab12cd", TextLimits.limit("abcd", "ab123456cd", max = 6))
    }

    @Test
    fun texto_antigo_acima_do_limite_nao_e_cortado() {
        val antigo = "abcdefgh"
        assertEquals(antigo, TextLimits.limit(antigo, "abcdXefgh", max = 5))
        // Apagar continua funcionando.
        assertEquals("abcdefg", TextLimits.limit(antigo, "abcdefg", max = 5))
    }

    @Test
    fun corte_nao_deixa_meio_emoji() {
        assertEquals("abcd", TextLimits.limit("", "abcd😀", max = 5))
    }
}
