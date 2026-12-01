package info.free.scp.view.tag

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import info.free.scp.ui.MainTheme
import info.free.scp.ui.tag.AllTagsScreen
import info.free.scp.view.base.BaseActivity

class TagCloudActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tagViewModel = TagViewModel()
        tagViewModel.getTags()

        setContent {
            val tagMap by tagViewModel.tagMap.observeAsState()
            MainTheme {
                AllTagsScreen(
                    tagMap = tagMap.orEmpty(),
                    onOpenTag = {
                        startActivity(Intent(this, TagDetailActivity::class.java).putExtra("tag", it))
                    },
                    onBackPressed = { finish() }
                )
            }
        }
    }
}
