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
package io.github.jorgevieirah.ordoia.app

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import io.github.jorgevieirah.ordoia.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

/** O backup do Android só pode ir para a nuvem criptografado. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class BackupRulesTest {

    /** Valor do atributo em cada elemento com esse nome. */
    private fun values(xml: Int, tag: String, attribute: String): List<String?> {
        val parser = ApplicationProvider.getApplicationContext<Application>().resources.getXml(xml)
        val found = mutableListOf<String?>()
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.START_TAG && parser.name == tag) {
                found += parser.getAttributeValue(null, attribute)
            }
        }
        return found
    }

    @Test
    fun android_12_ou_mais_novo_exige_criptografia() {
        assertEquals(listOf("true"), values(R.xml.regras_backup, "cloud-backup", "disableIfNoEncryptionCapabilities"))
    }

    @Test
    fun android_9_a_11_exige_criptografia_em_tudo() {
        val flags = values(R.xml.regras_backup_antigo, "include", "requireFlags")
        assertTrue(flags.isNotEmpty())
        assertTrue(flags.all { it == "clientSideEncryption" })
    }
}
