package com.ourshelf.app.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ourshelf.app.data.cloud.SharedShelfRepository
import com.ourshelf.app.data.prefs.UserPreferences
import com.ourshelf.app.data.prefs.UserPreferencesRepository
import com.ourshelf.app.data.repository.MediaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Ekranlar arası işlemler ve uygulama geneli tercihler. Activity ömrü boyunca yaşar. */
class AppViewModel(
    private val mediaRepository: MediaRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val sharedShelfRepository: SharedShelfRepository,
) : ViewModel() {

    private val sharingAccount = MutableStateFlow(false)

    /** Bu cihazda bir paylaşım hesabı var mı? (Ayarlardaki "paylaşım verilerimi sil" için.) */
    val hasSharingAccount: StateFlow<Boolean> = sharingAccount

    fun refreshSharingAccount() {
        viewModelScope.launch { sharingAccount.value = runCatching { sharedShelfRepository.hasAccount() }.getOrDefault(false) }
    }

    /** Paylaşım hesabını, kurduğum rafları ve oylarımı siler; kişisel kütüphaneye dokunmaz. */
    fun deleteSharingData() {
        viewModelScope.launch {
            runCatching { sharedShelfRepository.deleteAccount() }
            refreshSharingAccount()
        }
    }

    /** null = henüz okunmadı (onboarding'in yanlışlıkla bir an görünmesini önler). */
    val preferences: StateFlow<UserPreferences?> = preferencesRepository.preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun restoreItem(id: String) {
        viewModelScope.launch { mediaRepository.restore(id) }
    }

    fun completeOnboarding() {
        viewModelScope.launch { preferencesRepository.setOnboardingCompleted() }
    }

    fun setHapticsEnabled(value: Boolean) {
        viewModelScope.launch { preferencesRepository.setHapticsEnabled(value) }
    }

    fun setMotionEffectsEnabled(value: Boolean) {
        viewModelScope.launch { preferencesRepository.setMotionEffectsEnabled(value) }
    }
}
