package com.lcstore.app.ui.di

import com.lcstore.app.ui.viewmodel.LCStoreViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val appUiModule = module {
    viewModelOf(::LCStoreViewModel)
}
