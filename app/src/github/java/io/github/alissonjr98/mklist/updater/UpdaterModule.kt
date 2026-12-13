package io.github.alissonjr98.mklist.updater

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.alissonjr98.mklist.domain.updater.AppUpdater
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class UpdaterModule {

    @Binds
    @Singleton
    abstract fun bindAppUpdater(impl: GitHubAppUpdater): AppUpdater
}
