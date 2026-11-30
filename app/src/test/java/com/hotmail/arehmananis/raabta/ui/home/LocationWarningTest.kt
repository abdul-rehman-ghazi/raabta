package com.hotmail.arehmananis.raabta.ui.home

import com.hotmail.arehmananis.raabta.namaz.Profile
import com.hotmail.arehmananis.raabta.prayer.LocationSetting
import com.hotmail.arehmananis.raabta.prayer.PrayerLocation
import com.hotmail.arehmananis.raabta.prayer.PrayerSettings
import com.hotmail.arehmananis.raabta.storage.AppSettings
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test

class LocationWarningTest {

    private fun settings(profile: Profile, location: LocationSetting) =
        AppSettings(profile = profile, prayer = PrayerSettings(location = location))

    @Test
    fun male_without_location_warns() {
        assertTrue(warnsAboutMissingLocation(settings(Profile.MALE, LocationSetting.NotSet)))
    }

    @Test
    fun female_without_location_does_not_warn() {
        assertFalse(warnsAboutMissingLocation(settings(Profile.FEMALE, LocationSetting.NotSet)))
    }

    @Test
    fun male_with_location_does_not_warn() {
        val lahore = LocationSetting.Chosen(PrayerLocation("Lahore", 31.5, 74.3))

        assertFalse(warnsAboutMissingLocation(settings(Profile.MALE, lahore)))
    }
}
