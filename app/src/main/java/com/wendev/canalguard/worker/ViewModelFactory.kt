package com.wendev.canalguard.worker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory

/** Small helper for route-scoped ViewModels that take constructor arguments. */
inline fun <reified VM : ViewModel> screenViewModelFactory(
    crossinline create: () -> VM,
): ViewModelProvider.Factory = viewModelFactory {
    initializer<VM> { create() }
}
