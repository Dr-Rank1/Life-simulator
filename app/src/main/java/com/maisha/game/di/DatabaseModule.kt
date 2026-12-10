package com.maisha.game.di

import com.maisha.game.data.local.DatabaseHealth
import com.maisha.game.data.local.GameDatabaseAccess
import com.maisha.game.data.remote.CloudSaveGateway
import com.maisha.game.data.remote.PlayGamesService
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DatabaseModule {

    @Binds
    @Singleton
    abstract fun bindGameDatabaseAccess(health: DatabaseHealth): GameDatabaseAccess

    @Binds
    @Singleton
    abstract fun bindCloudSaveGateway(impl: PlayGamesService): CloudSaveGateway
}
