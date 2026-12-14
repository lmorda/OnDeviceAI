package com.lmorda.ondeviceai.di

import com.lmorda.ondeviceai.data.MlKitImageDescriptionGenerator
import com.lmorda.ondeviceai.domain.ImageDescriptionGenerator
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent

@Module
@InstallIn(ViewModelComponent::class)
abstract class AiModule {

    @Binds
    abstract fun bindImageDescriptionGenerator(
        impl: MlKitImageDescriptionGenerator
    ): ImageDescriptionGenerator
}
