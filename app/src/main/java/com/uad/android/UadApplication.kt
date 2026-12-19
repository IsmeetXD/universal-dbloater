package com.uad.android

import android.app.Application
import com.uad.android.data.repository.PackageRepository
import com.uad.android.data.repository.PreferencesRepository
import com.uad.android.data.repository.SnapshotRepository
import com.uad.android.data.repository.UadListRepository
import com.uad.android.data.shell.RootShellExecutor
import com.uad.android.data.shell.ShizukuShellExecutor

class AppContainer(application: Application) {
    val uadListRepository = UadListRepository(application)
    val packageRepository = PackageRepository(application, uadListRepository)
    val snapshotRepository = SnapshotRepository(application)
    val preferencesRepository = PreferencesRepository(application)
    val shizukuExecutor = ShizukuShellExecutor(application)
    val rootExecutor = RootShellExecutor()
}

class UadApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
