package com.honneybuu.tool.di

import android.content.Context
import com.honneybuu.tool.data.generator.BaukastenEngine
import com.honneybuu.tool.data.generator.BaukastenFeatureInjector
import com.honneybuu.tool.data.generator.BaukastenManifestPatcher
import com.honneybuu.tool.data.generator.BaukastenTemplateExtractor
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt Dependency Injection Module für Baukasten-System
 * Stellt alle Komponenten als @Singleton bereit
 */
@Module
@InstallIn(SingletonComponent::class)
object BaukastenModule {

    @Singleton
    @Provides
    fun provideTemplateExtractor(): BaukastenTemplateExtractor {
        return BaukastenTemplateExtractor()
    }

    @Singleton
    @Provides
    fun provideManifestPatcher(): BaukastenManifestPatcher {
        return BaukastenManifestPatcher()
    }

    @Singleton
    @Provides
    fun provideFeatureInjector(): BaukastenFeatureInjector {
        return BaukastenFeatureInjector()
    }

    @Singleton
    @Provides
    fun provideBaukastenEngine(
        @ApplicationContext context: Context,
        manifestPatcher: BaukastenManifestPatcher,
        featureInjector: BaukastenFeatureInjector,
        templateExtractor: BaukastenTemplateExtractor
    ): BaukastenEngine {
        return BaukastenEngine(
            context = context,
            manifestPatcher = manifestPatcher,
            featureInjector = featureInjector,
            templateExtractor = templateExtractor
        )
    }
}
