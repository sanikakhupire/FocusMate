package com.focusmate.app.core.utils

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.focusmate.app.AppContainer
import com.focusmate.app.FocusMateApplication

@Composable
fun rememberAppContainer(): AppContainer {
    val app = LocalContext.current.applicationContext as FocusMateApplication
    return app.container
}

inline fun <reified VM : ViewModel> viewModelFactory(
    crossinline creator: () -> VM
): ViewModelProvider.Factory {
    return object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return creator() as T
        }
    }
}
