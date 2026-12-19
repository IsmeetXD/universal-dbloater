package com.uad.android

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uad.android.ui.MainViewModel
import com.uad.android.ui.MainViewModelFactory
import com.uad.android.ui.navigation.UadNavHost
import com.uad.android.ui.theme.UadExpressiveTheme
import rikka.shizuku.Shizuku
import java.io.File

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        val container = (application as UadApplication).container
        MainViewModelFactory(
            loadPackagesUseCase = { includeUser -> container.packageRepository.loadPackages(includeUser) },
            uadListRepository = container.uadListRepository,
            snapshotRepository = container.snapshotRepository,
            preferencesRepository = container.preferencesRepository,
            shizukuExecutor = container.shizukuExecutor,
            rootExecutor = container.rootExecutor,
            checkShizukuStatus = ::checkShizukuStatus,
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
            androidVersion = Build.VERSION.RELEASE,
            deviceBrand = Build.BRAND
        )
    }

    private val shizukuPermissionListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == SHIZUKU_PERMISSION_REQUEST_CODE &&
                grantResult == PackageManager.PERMISSION_GRANTED
            ) {
                viewModel.refreshAll()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Shizuku.addRequestPermissionResultListener(shizukuPermissionListener)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            UadExpressiveTheme(dynamicColor = state.settings.dynamicColor) {
                UadNavHost(
                    viewModel = viewModel,
                    state = state,
                    onRequestShizukuPermission = ::requestShizukuPermission,
                    onOpenShizukuApp = ::openOrInstallShizuku
                )
            }
        }
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener)
        super.onDestroy()
    }

    private fun checkShizukuStatus(): Pair<Boolean, Boolean> {
        val installed = runCatching {
            packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
            true
        }.getOrDefault(false)
        val running = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        return installed to running
    }

    private fun requestShizukuPermission() {
        runCatching {
            if (Shizuku.pingBinder()) {
                if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                    viewModel.refreshAll()
                } else {
                    Shizuku.requestPermission(SHIZUKU_PERMISSION_REQUEST_CODE)
                }
            }
        }
    }

    private fun openOrInstallShizuku() {
        val launchIntent = packageManager.getLaunchIntentForPackage(SHIZUKU_PACKAGE)
        if (launchIntent != null) {
            startActivity(launchIntent)
            return
        }

        runCatching {
            val outDir = File(cacheDir, "shizuku").apply { mkdirs() }
            val apkFile = File(outDir, "shizuku.apk")
            assets.open("shizuku.apk").use { input ->
                apkFile.outputStream().use { output -> input.copyTo(output) }
            }
            val uri = FileProvider.getUriForFile(this, "${packageName}.fileprovider", apkFile)
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(installIntent)
        }.onFailure {
            val playIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$SHIZUKU_PACKAGE")
            )
            startActivity(playIntent)
        }
    }

    companion object {
        private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
        private const val SHIZUKU_PERMISSION_REQUEST_CODE = 1001
    }
}
