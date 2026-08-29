package com.linkecosystem.linkviewer.ui.browser

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class BrowserViewModel : ViewModel() {
    private val _url = MutableStateFlow("")
    val url: StateFlow<String> = _url.asStateFlow()
}
