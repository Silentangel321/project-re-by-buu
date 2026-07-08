package com.honneybuu.tool.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.honneybuu.tool.data.local.BuuDatabase
import javax.inject.Singleton

/**
 * Hilt Module für App-Singleton Instances
 * Bereitstellung von Context, Database, etc.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Singleton
    @Provides
    fun provideApplicationContext(@ApplicationContext context: Context): Context = context

    @Singleton
    @Provides
    fun provideBuuDatabase(@ApplicationContext context: Context): BuuDatabase {
        return Room.databaseBuilder(
            context,
            BuuDatabase::class.java,
            "buu_tool.db"
        ).build()
    }
}
