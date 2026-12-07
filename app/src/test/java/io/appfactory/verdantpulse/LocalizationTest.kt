package io.appfactory.verdantpulse

import android.content.Context
import android.view.View
import androidx.test.core.app.ApplicationProvider
import io.appfactory.verdantpulse.platform.AppLocaleManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [31])
class LocalizationTest {
    private val appContext: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun supportedLocalesContainAllThirteenLanguages() {
        val tags = AppLocaleManager.supportedLocales.map { it.languageTag }
        assertEquals(
            listOf("en", "es", "pt-BR", "fr", "de", "it", "ja", "ko", "zh-CN", "hi", "id", "tr", "ar"),
            tags,
        )
    }

    @Test
    fun normalizeSupportedTagHandlesLegacyIndonesianAndRegionFallbacks() {
        assertEquals("id", AppLocaleManager.normalizeSupportedTag("in"))
        assertEquals("id", AppLocaleManager.normalizeSupportedTag("in-ID"))
        assertEquals("pt-BR", AppLocaleManager.normalizeSupportedTag("pt"))
        assertEquals("zh-CN", AppLocaleManager.normalizeSupportedTag("zh_Hans_CN"))
        assertEquals("ar", AppLocaleManager.normalizeSupportedTag("ar-SA"))
        assertEquals("", AppLocaleManager.normalizeSupportedTag("xx-UNKNOWN"))
    }

    @Test
    fun arabicLocaleEnablesRtlLayoutDirectionAndLoadsTranslatedStrings() {
        val previousDefault = Locale.getDefault()
        try {
            val enContext = AppLocaleManager.createLocalizedContext(appContext, "en")
            val arContext = AppLocaleManager.createLocalizedContext(appContext, "ar")

            assertEquals(View.LAYOUT_DIRECTION_RTL, arContext.resources.configuration.layoutDirection)
            val enSettings = enContext.getString(R.string.nav_settings)
            val arSettings = arContext.getString(R.string.nav_settings)
            assertTrue(arSettings.isNotBlank())
            assertNotEquals(enSettings, arSettings)
        } finally {
            Locale.setDefault(previousDefault)
        }
    }

    @Test
    fun allTwelveTargetLocalesResolveCoreStringsWithoutFormatErrors() {
        val previousDefault = Locale.getDefault()
        try {
            val enContext = AppLocaleManager.createLocalizedContext(appContext, "en")
            val enSettings = enContext.getString(R.string.nav_settings)
            val enStarterPlant = enContext.getString(R.string.starter_plant_monstera)
            for (locale in AppLocaleManager.supportedLocales.filter { it.languageTag != "en" }) {
                val localized = AppLocaleManager.createLocalizedContext(appContext, locale.languageTag)
                val appName = localized.getString(R.string.app_name)
                val settingsTitle = localized.getString(R.string.nav_settings)
                val langTitle = localized.getString(R.string.settings_language_title)
                val wateredBanner = localized.getString(R.string.care_banner_watered, "Monstera")
                val pdfSummary = localized.getString(R.string.export_saved_pdf_format, 24L, 4)
                val expectedSize = String.format(Locale.forLanguageTag(locale.languageTag), "%d", 24L)
                val expectedRooms = String.format(Locale.forLanguageTag(locale.languageTag), "%d", 4)
                val starterPlant = localized.getString(R.string.starter_plant_monstera)
                val starterRoom = localized.getString(R.string.starter_room_sunroom)
                assertFalse("Blank app_name for ${locale.languageTag}", appName.isBlank())
                assertFalse("Blank nav_settings for ${locale.languageTag}", settingsTitle.isBlank())
                assertFalse("Blank settings_language_title for ${locale.languageTag}", langTitle.isBlank())
                assertTrue(
                    "Missing plant arg in care_banner_watered for ${locale.languageTag}",
                    wateredBanner.contains("Monstera"),
                )
                assertTrue(
                    "Missing size or rooms in export_saved_pdf_format for ${locale.languageTag}: $pdfSummary",
                    pdfSummary.contains(expectedSize) && pdfSummary.contains(expectedRooms),
                )
                assertNotEquals("Untranslated nav_settings for ${locale.languageTag}", enSettings, settingsTitle)
                assertNotEquals(
                    "Untranslated starter_plant_monstera for ${locale.languageTag}",
                    enStarterPlant,
                    starterPlant,
                )
                assertFalse("Blank starter_room_sunroom for ${locale.languageTag}", starterRoom.isBlank())
            }
        } finally {
            Locale.setDefault(previousDefault)
        }
    }
}
