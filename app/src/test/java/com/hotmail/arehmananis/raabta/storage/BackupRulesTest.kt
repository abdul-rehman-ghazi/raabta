package com.hotmail.arehmananis.raabta.storage

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.hotmail.arehmananis.raabta.R
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupRulesTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val callsFiles = setOf("calls.db", "calls.db-wal", "calls.db-shm", "calls.db-journal")

    @Test
    fun cloud_backup_excludes_calls_database() {
        val excluded = excludedDatabases(R.xml.data_extraction_rules, "cloud-backup")

        assertEquals(callsFiles, excluded)
    }

    @Test
    fun device_transfer_excludes_calls_database() {
        val excluded = excludedDatabases(R.xml.data_extraction_rules, "device-transfer")

        assertEquals(callsFiles, excluded)
    }

    @Test
    fun full_backup_excludes_calls_database() {
        val excluded = excludedDatabases(R.xml.backup_rules, "full-backup-content")

        assertEquals(callsFiles, excluded)
    }

    @Test
    fun backup_keeps_main_database() {
        val excluded = excludedDatabases(R.xml.data_extraction_rules, "cloud-backup") +
            excludedDatabases(R.xml.data_extraction_rules, "device-transfer") +
            excludedDatabases(R.xml.backup_rules, "full-backup-content")

        assertFalse(excluded.any { it.startsWith("raabta.db") }, "excluded: $excluded")
    }

    private fun excludedDatabases(xmlResource: Int, section: String): Set<String> {
        val parser = context.resources.getXml(xmlResource)
        val excluded = mutableSetOf<String>()
        var currentSection: String? = null
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType != XmlPullParser.START_TAG) continue
            if (parser.name != "exclude") currentSection = parser.name
            else if (currentSection == section && parser.getAttributeValue(null, "domain") == "database") {
                excluded += parser.getAttributeValue(null, "path")
            }
        }
        return excluded
    }
}
