package info.free.scp.view.user

import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import info.free.scp.R
import info.free.scp.ScpApplication
import info.free.scp.components.CommonTopBar
import info.free.scp.data.backup.AndroidAppDataBackupRepository
import info.free.scp.data.backup.AppDataBackupRepository
import info.free.scp.ui.MainTheme
import info.free.scp.ui.user.DownloadScreen
import info.free.scp.util.ScpDialogs
import info.free.scp.util.UpdateManager
import info.free.scp.view.base.BaseActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DownloadActivity : BaseActivity() {
    private val updates get() = ScpApplication.dataUpdates
    private val backupRepository: AppDataBackupRepository = AndroidAppDataBackupRepository()
    private val backupDirectoryLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            uri?.let(::backupAppData)
        }
    private val restoreDirectoryLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            uri?.let(::restoreAppData)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                val flag = WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                try {
                    updates.state.map { it.transfer != null }.distinctUntilChanged().collect { active ->
                        if (active) window.addFlags(flag) else window.clearFlags(flag)
                    }
                } finally {
                    window.clearFlags(flag)
                }
            }
        }
        setContent {
            MainTheme {
                val updateState by updates.state.collectAsState()
                var wifiOnly by remember { mutableStateOf(updates.wifiOnly) }
                Scaffold(
                    topBar = {
                        CommonTopBar(
                            title = getString(R.string.download_settings),
                            onBackPressed = { finish() }
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.background
                ) { padding ->
                    DownloadScreen(
                        updateState = updateState,
                        onCheckUpdate = ::checkUpdates,
                        wifiOnly = wifiOnly,
                        onWifiOnlyChange = {
                            wifiOnly = it
                            updates.wifiOnly = it
                        },
                        onInstallPart = { updates.installPart(it) },
                        onInstallAllParts = { updates.installAllParts() },
                        onCancelDownload = { updates.cancelDownload() },
                        onBackup = { backupDirectoryLauncher.launch(null) },
                        onRestore = { restoreDirectoryLauncher.launch(null) },
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // 每次回到前台重读本地安装状态，和旧版 repeatOnLifecycle(STARTED) 里的 refresh 一致
        updates.refresh()
    }

    private fun checkUpdates() {
        if (updates.canConfirmCachedCatalog()) {
            UpdateManager.confirmCatalogDownload(this)
        } else {
            updates.check(manual = true)
        }
    }

    private fun backupAppData(uriTree: Uri) = runFileOperation("备份完成", "备份失败") {
        backupRepository.backupAppData(uriTree)
    }

    private fun restoreAppData(uriTree: Uri) =
        runFileOperation("备份已通过校验，下次冷启动时恢复", "恢复准备失败") {
            backupRepository.restoreAppData(uriTree)
        }

    private fun runFileOperation(success: String, failure: String, operation: () -> Result<Unit>) {
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) { operation() }
            val error = result.exceptionOrNull()
            if (error == null) showToast(success)
            else ScpDialogs.showMessage(this@DownloadActivity, error.message ?: "文件读写失败", title = failure)
        }
    }

    private fun showToast(message: String) {
        ScpDialogs.snackbar(this, message)
    }
}
