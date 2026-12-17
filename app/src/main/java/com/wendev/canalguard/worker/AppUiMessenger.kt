package com.wendev.canalguard.worker

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppAlert(val title: String, val message: String)

/** Activity-scoped alert channel shared by screen ViewModels and the app shell. */
class AppUiMessenger {
    private val _alert = MutableStateFlow<AppAlert?>(null)
    val alert: StateFlow<AppAlert?> = _alert.asStateFlow()

    fun showAlert(title: String, message: String) {
        _alert.value = AppAlert(title = title, message = message)
    }

    fun dismissAlert() {
        _alert.value = null
    }
}
