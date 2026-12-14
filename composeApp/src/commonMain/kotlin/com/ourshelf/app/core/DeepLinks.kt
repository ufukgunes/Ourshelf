package com.ourshelf.app.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Uygulamaya dışarıdan gelen bağlantılar. Şimdilik yalnızca raf davetleri:
 * `ourshelf://j/<kod>` ya da `https://…/j/<kod>`.
 * Android'de MainActivity, iOS'ta SwiftUI `onOpenURL` buraya iletir; arayüz bekleyen daveti izleyip katılma
 * penceresini açar.
 */
object DeepLinks {
    private val inviteLink = Regex("/j/([A-Za-z0-9]{16,40})")
    private val pending = MutableStateFlow<String?>(null)

    val pendingInvite: StateFlow<String?> = pending

    /** Bağlantı bir davet içeriyorsa kodu bekletir ve true döner. */
    fun handle(url: String): Boolean {
        val token = parseInvite(url) ?: return false
        pending.value = token
        return true
    }

    fun consume() {
        pending.value = null
    }

    fun parseInvite(url: String): String? = inviteLink.find(url)?.groupValues?.get(1)
}
