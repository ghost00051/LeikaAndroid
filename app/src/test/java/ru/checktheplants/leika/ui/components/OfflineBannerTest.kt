package ru.checktheplants.leika.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OfflineBannerTest {

    @Test
    fun offlineWithoutPendingShowsSavedDataMessage() {
        assertEquals(
            "Нет сети — показываем сохранённые данные",
            offlineBannerMessage(isOnline = false, pending = 0, syncing = false)
        )
    }

    @Test
    fun offlineWithPendingUsesRussianPlurals() {
        assertEquals(
            "Нет сети — 1 отметка полива ждёт отправки",
            offlineBannerMessage(isOnline = false, pending = 1, syncing = false)
        )
        assertEquals(
            "Нет сети — 2 отметки полива ждут отправки",
            offlineBannerMessage(isOnline = false, pending = 2, syncing = false)
        )
        assertEquals(
            "Нет сети — 5 отметок полива ждут отправки",
            offlineBannerMessage(isOnline = false, pending = 5, syncing = false)
        )
        assertEquals(
            "Нет сети — 11 отметок полива ждут отправки",
            offlineBannerMessage(isOnline = false, pending = 11, syncing = false)
        )
        assertEquals(
            "Нет сети — 21 отметка полива ждёт отправки",
            offlineBannerMessage(isOnline = false, pending = 21, syncing = false)
        )
    }

    @Test
    fun onlinePendingAndSendingMessagesMatchWebsite() {
        assertEquals(
            "3 отметки полива ждут отправки",
            offlineBannerMessage(isOnline = true, pending = 3, syncing = false)
        )
        assertEquals(
            "Отправляем отметки полива…",
            offlineBannerMessage(isOnline = true, pending = 3, syncing = true)
        )
        assertNull(offlineBannerMessage(isOnline = true, pending = 0, syncing = false))
    }
}
