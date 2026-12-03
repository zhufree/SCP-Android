package info.free.scp.view.user

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import info.free.scp.BuildConfig
import info.free.scp.R
import info.free.scp.data.settings.HomePreferencesStore
import info.free.scp.data.settings.PreferenceSettingsStore
import info.free.scp.ui.MainTheme
import info.free.scp.ui.user.AboutAppScreen
import info.free.scp.util.CrashLogStore
import info.free.scp.util.ScpDialogs
import info.free.scp.util.Utils
import info.free.scp.view.base.BaseActivity
import info.free.scp.view.home.PrivacyActivity

class AboutAppActivity : BaseActivity() {
    private val homePreferences: HomePreferencesStore = PreferenceSettingsStore()
    private val crashLogs by lazy { CrashLogStore.forContext(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val hasCrashLog = crashLogs.hasCrash()
        setContent {
            MainTheme {
                AboutAppScreen(
                    notice = homePreferences.notice,
                    versionName = BuildConfig.VERSION_NAME,
                    onBackPressed = { finish() },
                    onOpenSite = { Utils.openUrl("http://scp-wiki-cn.wikidot.com/") },
                    onOpenQqGroup = { Utils.openUrl("https://jq.qq.com/?_wv=1027&k=7wWIlcxZ") },
                    onOpenQqChannel = { Utils.openUrl("https://pd.qq.com/s/4tqu31") },
                    onOpenPrivacy = { startActivity(Intent(this, PrivacyActivity::class.java)) },
                    onOpenCopyrightLink = { url -> startActivity(Utils.getUrlIntent(url)) },
                    hasCrashLog = hasCrashLog,
                    onCopyCrashLog = { copyCrashLog() },
                    onShareCrashLog = { shareCrashLog() }
                )
            }
        }
    }

    private fun copyCrashLog() {
        val copied = try {
            val log = crashLogs.readLatest()
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            if (log == null || clipboard == null) {
                false
            } else {
                clipboard.setPrimaryClip(ClipData.newPlainText("crash-log", log))
                true
            }
        } catch (_: Throwable) {
            false
        }
        ScpDialogs.snackbar(this, getString(if (copied) R.string.about_crash_copied else R.string.about_crash_copy_failed))
    }

    private fun shareCrashLog() {
        try {
            val log = crashLogs.readLatest() ?: throw IllegalStateException("no crash log")
            val send = Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_SUBJECT, getString(R.string.about_crash_share_title))
                .putExtra(Intent.EXTRA_TEXT, log)
            startActivity(Intent.createChooser(send, getString(R.string.about_crash_share_title)))
        } catch (_: Throwable) {
            ScpDialogs.snackbar(this, getString(R.string.about_crash_share_failed))
        }
    }
}
