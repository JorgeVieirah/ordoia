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
package io.github.jorgevieirah.ordoia.data.repository

/** Listas criadas no primeiro uso (H02), com as cores do tema da frente A2. */
object DefaultLists {
    data class Seed(val name: String, val color: Int)

    val all = listOf(
        Seed("Trabalho", 0xFF005CBD.toInt()),
        Seed("Faculdade (IC)", 0xFF994700.toInt()),
        Seed("Outros projetos", 0xFF8622D9.toInt()),
    )
}
