package com.lmorda.ondeviceai.di

import com.lmorda.ondeviceai.data.ContentPhotoReader
import com.lmorda.ondeviceai.data.DriveDocxExporter
import com.lmorda.ondeviceai.data.LocalCaptureRepository
import com.lmorda.ondeviceai.domain.CaptureExporter
import com.lmorda.ondeviceai.domain.CaptureRepository
import com.lmorda.ondeviceai.domain.PhotoReader
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    abstract fun bindCaptureRepository(impl: LocalCaptureRepository): CaptureRepository

    @Binds
    abstract fun bindCaptureExporter(impl: DriveDocxExporter): CaptureExporter

    @Binds
    abstract fun bindPhotoReader(impl: ContentPhotoReader): PhotoReader
}
