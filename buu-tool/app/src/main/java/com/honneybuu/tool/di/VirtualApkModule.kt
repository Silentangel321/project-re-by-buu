package com.honneybuu.tool.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.honneybuu.tool.data.repositories.VirtualApkRepositoryImpl
import com.honneybuu.tool.data.repositories.VirtualApkRepackRepositoryImpl
import com.honneybuu.tool.data.repositories.VirtualApkPatchRepositoryImpl
import com.honneybuu.tool.domain.repositories.VirtualApkRepository
import com.honneybuu.tool.domain.repositories.VirtualApkRepackRepository
import com.honneybuu.tool.domain.repositories.VirtualApkPatchRepository
import javax.inject.Singleton

/**
 * Hilt Module für Virtual APK File System Services
 * Bereitstellung der Repositories für In-Memory APK Editing
 */
@Module
@InstallIn(SingletonComponent::class)
object VirtualApkModule {

    @Singleton
    @Provides
    fun provideVirtualApkRepository(
        @ApplicationContext context: Context
    ): VirtualApkRepository = VirtualApkRepositoryImpl(context)

    @Singleton
    @Provides
    fun provideVirtualApkRepackRepository(
        @ApplicationContext context: Context
    ): VirtualApkRepackRepository = VirtualApkRepackRepositoryImpl(context)

    @Singleton
    @Provides
    fun provideVirtualApkPatchRepository(
        @ApplicationContext context: Context
    ): VirtualApkPatchRepository = VirtualApkPatchRepositoryImpl(context)
}
