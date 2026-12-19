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

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.jorgevieirah.ordoia.data.local.OrdoDatabase
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/** Relógio de teste que dá para adiantar. */
class TestClock(
    private var instant: Instant,
    private val zoneId: ZoneId = ZoneId.of("America/Manaus"),
) : Clock() {
    override fun getZone(): ZoneId = zoneId
    override fun withZone(zone: ZoneId): Clock = TestClock(instant, zone)
    override fun instant(): Instant = instant

    fun advance(duration: Duration) {
        instant = instant.plus(duration)
    }

    companion object {
        /** Sábado, 19/12/2026, 10h em Manaus. */
        fun saturdayMorning() =
            TestClock(LocalDate.parse("2026-12-19").atTime(10, 0).toInstant(ZoneOffset.ofHours(-4)))
    }
}

fun inMemoryDatabase(): OrdoDatabase =
    Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), OrdoDatabase::class.java)
        .allowMainThreadQueries()
        .build()
