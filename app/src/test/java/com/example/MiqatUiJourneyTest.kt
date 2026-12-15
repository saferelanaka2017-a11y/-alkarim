package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isOff
import androidx.compose.ui.test.isOn
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class MiqatUiJourneyTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `navigate across all five Miqat screens and sub-tabs`() {
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("city_picker_chip").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()

        // 1. Prayer Times home screen shows city chip, quick header buttons, hero + 6-prayer strip, marquee, quick actions grid, calc selector, and Fajr card
        composeRule.onNodeWithTag("main_background_image").assertIsDisplayed()
        composeRule.onNodeWithTag("city_picker_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_about_button").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_alerts_button").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_settings_button").assertIsDisplayed()
        composeRule.onNodeWithText("الصلاة القادمة").assertIsDisplayed()
        composeRule.onNodeWithTag("home_cycle_mosque_bg_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("home_cycle_mosque_bg_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hero_six_prayer_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("dhikr_marquee_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("marquee_play_salawat_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_actions_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_btn_quran").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_btn_reciters").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_btn_nearby_mosques").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_btn_share_app").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_btn_muallim").assertDoesNotExist()
        composeRule.onNodeWithTag("quick_btn_hijri_calendar").assertDoesNotExist()
        composeRule.onNodeWithTag("calc_method_chip").assertDoesNotExist()
        composeRule.onNodeWithText("القاهرة").assertIsDisplayed()
        composeRule.onNodeWithText("مصر").assertIsDisplayed()
        composeRule.onNodeWithTag("prayer_card_fajr").assertIsDisplayed()

        // Test About & Copyright sheet from Home ("حول") button
        composeRule.onNodeWithTag("quick_about_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("about_copyright_sheet").assertIsDisplayed()
        composeRule.onNodeWithText("هذا العمل مجانى لوجه الله على روح والدى وولدتى ارجو الدعاء لهم بالرحمه").assertIsDisplayed()
        composeRule.onNodeWithText("اعداد She7ata").assertIsDisplayed()
        composeRule.onNodeWithTag("about_close_btn").performClick()
        composeRule.waitForIdle()

        // Test Alarm-only volume boost sheet via Alarm button (quick_alerts_button)
        composeRule.onNodeWithTag("quick_alerts_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("alarm_control_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("alarm_boost_switch").assertIsOff()
        composeRule.onNodeWithTag("alarm_boost_switch").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodes(hasTestTag("alarm_boost_switch") and isOn()).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("alarm_sheet_lower_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("alarm_sheet_raise_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("alarm_sheet_lower_btn").performClick()
        composeRule.onNodeWithTag("alarm_sheet_raise_btn").performClick()
        composeRule.onNodeWithTag("alarm_max_boost_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("alarm_sheet_close_btn").performClick()
        composeRule.waitForIdle()

        // Test Hijri Calendar with Occasions & Holidays sheet from Home hero pill
        composeRule.onNodeWithTag("home_hijri_calendar_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("home_hijri_calendar_pill").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hijri_calendar_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("hijri_filter_holidays").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hijri_calendar_close_btn").performClick()
        composeRule.waitForIdle()

        // Test Illustrated Quran, Auto-Scroll Up, Uthmani Text Mode, Fullscreen, Al-Mushaf Al-Muallim, & Reciters
        composeRule.onNodeWithTag("quick_btn_quran").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quran_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_quran_mushaf").assertIsDisplayed()
        composeRule.onNodeWithTag("quran_mushaf_pager").assertIsDisplayed()
        composeRule.onNodeWithTag("quran_surah_picker_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("quran_night_toggle").assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_fullscreen_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_auto_scroll_controls").assertIsDisplayed()
        (1..5).forEach { speed ->
            composeRule.onNodeWithTag("mushaf_speed_$speed").assertIsDisplayed()
        }
        composeRule.onNodeWithTag("mushaf_speed_3").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mushaf_continuous_list").assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_speed_5").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mushaf_auto_scroll_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mushaf_page_mode_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quran_mushaf_pager").assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_attached_mode_btn").assertDoesNotExist()
        composeRule.onNodeWithTag("mushaf_tajweed_pdf_mode_btn").assertDoesNotExist()
        composeRule.onNodeWithTag("mushaf_zoom_plus").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tab_quran_muallim").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("muallim_qiraat_card").assertIsDisplayed()
        composeRule.onNodeWithTag("riwayah_chip_warsh").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("muallim_teacher_search_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("muallim_teacher_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("muallim_studio_card").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_quran_reciters").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reciters_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("download_all_new_reciters_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("reciter_card_raad_alkurdi").assertIsDisplayed()
        composeRule.onNodeWithTag("reciters_search_input").performTextInput("الحصري")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reciter_card_husary_murattal").assertIsDisplayed()
        composeRule.onNodeWithTag("reciters_search_clear_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quran_global_search_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quran_global_search_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("global_search_input").performTextInput("قل هو الله احد")
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("global_search_verse_112_1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("global_search_verse_112_1").assertIsDisplayed()
        composeRule.onNodeWithTag("global_search_close_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quran_back_btn").performClick()
        composeRule.waitForIdle()

        // Test interactive Hadith Reader modal sheet
        composeRule.onNodeWithTag("quick_btn_hadith").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hadith_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("hadith_next_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hadith_close_btn").performClick()
        composeRule.waitForIdle()

        // Test Daily Updated Wisdom pill & bottom sheet from Home hero
        composeRule.onNodeWithTag("home_daily_wisdom_chip").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("daily_wisdom_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("daily_wisdom_visible_switch").assertIsOn()
        composeRule.onNodeWithTag("daily_wisdom_auto_renew_switch").assertIsOn()
        composeRule.onNodeWithTag("wisdom_sheet_next_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wisdom_sheet_close_btn").performClick()
        composeRule.waitForIdle()

        // Test interactive Islamic Quiz modal sheet with daily auto-renew controls
        composeRule.onNodeWithTag("quick_btn_quiz").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quiz_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("quiz_daily_status_card").assertIsDisplayed()
        composeRule.onNodeWithTag("quiz_auto_renew_switch").assertIsOn()
        composeRule.onNodeWithTag("quiz_refresh_online_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("quiz_new_round_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("quiz_option_0").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quiz_next_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("quiz_close_btn").performClick()
        composeRule.waitForIdle()

        // Open City Picker sheet, filter for Riyadh, and select it
        composeRule.onNodeWithTag("city_picker_chip").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gps_detect_button").assertIsDisplayed()
        composeRule.onNodeWithTag("city_search_input").performTextInput("الرياض")
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasText("المملكة العربية السعودية"))[0].performClick()
        composeRule.waitForIdle()

        // Toggle Fajr Adhan switch off and back on, then assign a specific local Muezzin via PrayerAlertSheet
        composeRule.onNodeWithTag("prayer_times_list").performScrollToNode(hasTestTag("prayer_card_fajr"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("prayer_adhan_switch_fajr").assertIsOn()
        composeRule.onNodeWithTag("prayer_adhan_switch_fajr").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodes(hasTestTag("prayer_adhan_switch_fajr") and isOff()).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("prayer_adhan_switch_fajr").assertIsOff()
        composeRule.onNodeWithTag("prayer_adhan_switch_fajr").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodes(hasTestTag("prayer_adhan_switch_fajr") and isOn()).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("prayer_adhan_switch_fajr").assertIsOn()

        composeRule.onNodeWithTag("prayer_times_list").performScrollToNode(hasTestTag("prayer_card_dhuhr"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("prayer_times_list").performScrollToNode(hasTestTag("daily_wisdom_card"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("daily_wisdom_card").assertIsDisplayed()
        composeRule.onNodeWithTag("prayer_times_list").performScrollToNode(hasTestTag("prayer_card_fajr"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("prayer_alert_btn_fajr").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("prayer_enable_switch").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("prayer_enable_switch").assertIsDisplayed()
        composeRule.onNodeWithTag("sheet_muezzin_builtin_takbir_chime").performScrollTo().performClick()
        composeRule.onNodeWithTag("save_prayer_alert_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // 2. Navigate to Qibla screen
        composeRule.onNodeWithTag("nav_qibla").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("اتجاه القبلة الشريفة").assertIsDisplayed()

        // 3. Navigate to Adhkar -> verify scrollable Room list, add custom Dhikr, then check Tasbih & Dhikr Timer
        composeRule.onNodeWithTag("nav_adhkar").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_tasbih_card").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_tasbih_tap_btn").performClick()
        composeRule.onNodeWithTag("quick_tasbih_tap_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodes(hasText("تسبيحات اليوم: 2")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("quick_tasbih_save_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("adhkar_lazy_list").assertIsDisplayed()
        composeRule.onNodeWithTag("add_dhikr_button").performClick()
        composeRule.waitForIdle()
        val customPhrase = "لا حول ولا قوة إلا بالله"
        composeRule.onNodeWithTag("new_dhikr_text_input").performTextInput(customPhrase)
        composeRule.onNodeWithTag("save_dhikr_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodes(hasText(customPhrase)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasText(customPhrase))[0].assertIsDisplayed()

        // Switch category to Evening Adhkar and test Card-by-Card Next/Previous navigation
        composeRule.onNodeWithTag("dhikr_cat_evening").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("adhkar_mode_pager").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("adhkar_pager_view").assertIsDisplayed()
        composeRule.onNodeWithTag("next_dhikr_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("prev_dhikr_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tab_tasbih_counter").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tasbih_tap_button").assertIsDisplayed()
        composeRule.onNodeWithTag("tasbih_speak_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("tasbih_daily_count_text").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("2 تسبيحة").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("tasbih_save_daily_btn").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("tab_dhikr_timer").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dhikr_timer_switch").assertIsDisplayed()
        composeRule.onNodeWithTag("play_salawat_voice_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("test_dhikr_notif_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("dhikr_voice_switch").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("voice_profile_builtin_salawat").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("voice_profile_egyptian_male").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("import_dhikr_audio_btn").performScrollTo().assertIsDisplayed()

        // 4. Navigate to Muezzins screen, verify Back button + per-prayer Muezzin card
        composeRule.onNodeWithTag("nav_muezzins").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("muezzins_back_btn").assertIsDisplayed()
        composeRule.onNodeWithText("أصوات المؤذنين").assertIsDisplayed()
        composeRule.onNodeWithTag("test_adhan_service_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("import_local_audio_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("per_prayer_muezzin_card").assertIsDisplayed()
        composeRule.onNodeWithTag("muezzins_post_adhan_dua_switch").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("muezzin_prayer_switch_dhuhr").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("muezzin_prayer_picker_dhuhr").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("assign_local_muezzin_builtin_takbir_chime").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("muezzins_back_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("muezzins_back_btn").assertDoesNotExist()

        // 5. Navigate to Settings / Customization screen, verify Auto DST + regional timing controls and Widget Pin card
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("التخصيص والإعدادات").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_gps_region_btn"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_gps_region_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("sync_online_button"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sync_online_button").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_calc_method_mwl"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_calc_method_mwl").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("auto_dst_switch"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("auto_dst_switch").assertIsOn()
        composeRule.onNodeWithTag("dst_chip_auto").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("offset_plus_fajr"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("offset_plus_fajr").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("widget_live_preview_card"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("widget_live_preview_card").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("pin_widget_button"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pin_widget_button").assertIsDisplayed()
        composeRule.onNodeWithTag("refresh_widget_button").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("test_workmanager_notif_btn"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("test_workmanager_notif_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("test_pre_voice_jumuah"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pre_plus_fajr").assertIsDisplayed()
        composeRule.onNodeWithTag("test_pre_voice_jumuah").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("ramadan_pre_suhoor_60_switch"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ramadan_pre_suhoor_60_switch").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("post_adhan_dua_switch"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("post_adhan_dua_switch").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("check_app_update_btn"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("auto_update_check_switch").assertIsDisplayed()
        composeRule.onNodeWithTag("update_manifest_url_input").assertIsDisplayed()
        composeRule.onNodeWithTag("check_app_update_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_daily_knowledge_card"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_daily_quiz_autorenew_switch").assertIsOn()
        composeRule.onNodeWithTag("settings_daily_wisdom_switch").assertIsOn()
        composeRule.onNodeWithTag("settings_daily_wisdom_autorenew_switch").assertIsOn()
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_about_btn"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_about_btn").assertIsDisplayed()
    }
}
