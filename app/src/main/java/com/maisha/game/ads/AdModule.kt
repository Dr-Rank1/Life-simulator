package com.maisha.game.ads

import com.maisha.game.domain.AdClock
import com.maisha.game.domain.SystemAdClock
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object AdModule {
    @Provides
    fun provideAdClock(): AdClock = SystemAdClock
}
