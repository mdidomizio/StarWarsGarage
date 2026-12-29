package com.example.starwarsgarage.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.example.starwarsgarage.data.local.dao.FavoriteStarshipDao
import com.example.starwarsgarage.data.local.MIGRATIONS_TO_4
import com.example.starwarsgarage.data.local.StarWarsDatabase
import com.example.starwarsgarage.data.local.dao.StarshipDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "starship_showstopper_prefs")

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext appContext: Context): StarWarsDatabase {
        return Room.databaseBuilder(

            appContext,
            StarWarsDatabase::class.java,
            "starwars_database"
        )
            .addMigrations(*MIGRATIONS_TO_4)
            .build()
    }

    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext appContext: Context): DataStore<Preferences> = appContext.dataStore

    @Provides
    fun provideFavoriteStarshipDao(database: StarWarsDatabase): FavoriteStarshipDao {
        return database.favoriteStarshipDao()
    }

    @Provides
    fun provideStarshipDao(database: StarWarsDatabase): StarshipDao{
        return database.starshipDao()
    }
}
