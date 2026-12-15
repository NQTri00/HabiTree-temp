package com.mamxanh.app

import com.mamxanh.shared.data.GameDatabase
import com.mamxanh.shared.data.GameStorage
import com.mamxanh.shared.localization.AppLanguage
import com.mamxanh.shared.localization.AppText
import com.mamxanh.shared.localization.TextKey
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import java.lang.reflect.Proxy

class LanguageRefreshTaskListTest {
    private val originalLanguage = AppText.language

    @After
    fun restoreLanguage() {
        AppText.language = originalLanguage
    }

    @Test
    fun notifyLocaleChangedBumpsStorageChangesRevision() {
        val stubDb =
            Proxy.newProxyInstance(
                GameDatabase::class.java.classLoader,
                arrayOf(GameDatabase::class.java),
            ) { _, _, _ -> throw UnsupportedOperationException() } as GameDatabase
        val storage = GameStorage(stubDb)

        val initial = storage.changes.value
        storage.notifyLocaleChanged()
        assertEquals(initial + 1, storage.changes.value)

        storage.notifyLocaleChanged()
        assertEquals(initial + 2, storage.changes.value)
    }

    @Test
    fun templateTaskTitlesTranslateBidirectionallyWhileCustomTitlesStayUnchanged() {
        val templateKeys =
            listOf(
                TextKey.CopyDoc10TrangSachA3c873,
                TextKey.CopyUongDuNuoc081b30,
            )

        for (key in templateKeys) {
            val viTitle = AppText.forLanguage(key, AppLanguage.Vietnamese)
            val enTitle = AppText.forLanguage(key, AppLanguage.English)

            // Saved in Vietnamese -> viewed in English
            AppText.language = AppLanguage.English
            assertEquals(enTitle, AppText.taskTitle(viTitle))

            // Saved in English -> viewed in Vietnamese
            AppText.language = AppLanguage.Vietnamese
            assertEquals(viTitle, AppText.taskTitle(enTitle))
        }

        // User-authored custom task title is preserved in both languages
        val custom = "Practice piano 15 mins"
        AppText.language = AppLanguage.Vietnamese
        assertEquals(custom, AppText.taskTitle(custom))
        AppText.language = AppLanguage.English
        assertEquals(custom, AppText.taskTitle(custom))
    }
}
