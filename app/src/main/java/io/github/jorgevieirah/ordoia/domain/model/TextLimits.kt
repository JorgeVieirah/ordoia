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

/**
 * Limites de tamanho dos textos digitados. O Android lê cada linha do banco numa
 * janela de cerca de 2 MB: um texto colado maior que isso impediria o app de abrir.
 */
object TextLimits {
    const val TITLE = 500
    const val NOTES = 20_000
    const val TAG = 40

    /**
     * Aplica o limite ao que acabou de ser digitado ou colado. Corta só o trecho novo:
     * o que já estava no campo nunca se perde, mesmo se já passava do limite.
     */
    fun limit(previous: String, next: String, max: Int): String {
        if (next.length <= max || next.length <= previous.length) return next
        val start = previous.commonPrefixWith(next).length
        val end = previous.drop(start).commonSuffixWith(next.drop(start)).length
        val room = (max - start - end).coerceAtLeast(0)
        var inserted = next.substring(start, next.length - end).take(room)
        // Não deixa meio emoji no corte.
        if (inserted.lastOrNull()?.isHighSurrogate() == true) inserted = inserted.dropLast(1)
        return next.take(start) + inserted + next.takeLast(end)
    }
}
