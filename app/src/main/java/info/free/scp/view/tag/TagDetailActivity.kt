package info.free.scp.view.tag

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import info.free.scp.ui.MainTheme
import info.free.scp.view.base.BaseActivity
import info.free.scp.view.detail.DetailActivity

class TagDetailActivity : BaseActivity() {
    private val tagViewModel by viewModels<TagViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tag = intent.getStringExtra("tag") ?: ""
        setContent {
            LaunchedEffect(tag) {
                tagViewModel.getScpByTag(tag)
            }
            MainTheme {
                TagResultScreen(tagViewModel, tag, {
                    startActivity(Intent(this, DetailActivity::class.java).putExtra("link", it))
                }) {
                    finish()
                }
            }
        }
    }
}
