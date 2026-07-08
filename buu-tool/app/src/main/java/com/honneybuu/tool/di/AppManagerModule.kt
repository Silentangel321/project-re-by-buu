package com.honneybuu.tool.di

import android.content.Context
import android.content.pm.PackageManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.honneybuu.tool.data.manager.AppRepository
import com.honneybuu.tool.data.manager.BackgroundInstaller
import com.honneybuu.tool.data.debug.LiveLogcatService
import javax.inject.Singleton

/**
 * Hilt Module für App-Manager & Installation
 * Bereitstellung von AppRepository, BackgroundInstaller, LiveLogcatService
 */
@Module
@InstallIn(SingletonComponent::class)
object AppManagerModule {

    @Singleton
    @Provides
    fun providePackageManager(@ApplicationContext context: Context): PackageManager {
        return context.packageManager
    }

    @Singleton
    @Provides
    fun provideAppRepository(
        @ApplicationContext context: Context,
        packageManager: PackageManager
    ): AppRepository {
        return AppRepository(context, packageManager)
    }

    @Singleton
    @Provides
    fun provideBackgroundInstaller(
        @ApplicationContext context: Context
    ): BackgroundInstaller {
        return BackgroundInstaller(context)
    }

    @Singleton
    @Provides
    fun provideLiveLogcatService(): LiveLogcatService {
        return LiveLogcatService()
    }
}
