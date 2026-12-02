package com.jiating.caidan.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jiating.caidan.AppContainer
import com.jiating.caidan.MealApplication

@Composable
inline fun <reified VM : ViewModel> mealViewModel(
    key: String? = null,
    crossinline factory: (AppContainer) -> VM,
): VM {
    val container = (LocalContext.current.applicationContext as MealApplication).container
    return viewModel(
        key = key,
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = factory(container) as T
        },
    )
}

@Composable
fun appContainer(): AppContainer {
    return (LocalContext.current.applicationContext as MealApplication).container
}
