package info.free.scp.view.random

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import info.free.scp.ui.MainTheme
import info.free.scp.ui.random.RandomScreen
import info.free.scp.view.base.BaseActivity
import info.free.scp.view.category.GroupViewModel
import info.free.scp.view.detail.DetailActivity

class RandomActivity : BaseActivity() {
    private val vm: GroupViewModel by lazy {
        ViewModelProvider(this)[GroupViewModel::class.java]
    }
    private var randomType = 0 // 0 所有，1仅scp，2 故事，3 joke
    private val randomRange: String
        get() = when (randomType) {
            1 -> "1,2"
            2 -> "7,8"
            3 -> "3,4"
            else -> ""
        }

    private companion object {
        const val DETAIL_WINDOW = 500
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        randomType = intent.getIntExtra("random_type", 0)
        val title = intent.getStringExtra("random_title") ?: "随机"
        setContent {
            val randomState by vm.randomList.state.collectAsState()
            val randomList = randomState.documents
            LaunchedEffect(randomRange) {
                vm.randomList.start(randomRange)
            }
            MainTheme {
                RandomScreen(
                    title = title,
                    randomList = randomList,
                    onBackPressed = { finish() },
                    onLoadMore = vm.randomList::loadMore,
                    onOpenRandom = { scp, index ->
                        // 列表会一直增长：完整列表走进程内队列，Intent 只带附近一段兜底，避免超出传输上限
                        RandomReadingQueue.links = randomList.map { it.link }
                        val start = (index - DETAIL_WINDOW).coerceAtLeast(0)
                        val window = randomList.subList(start, minOf(index + DETAIL_WINDOW, randomList.size))
                        val randomLinkList = ArrayList(window.map { it.link })
                        val randomTitleList = ArrayList(window.map { it.title })
                        startActivity(
                            Intent(this, DetailActivity::class.java)
                                .putExtra("link", scp.link)
                                .putExtra("title", scp.title)
                                .putExtra("read_type", 1)
                                .putExtra("random_index", index - start)
                                .putExtra("random_queue_index", index)
                                .putStringArrayListExtra("random_link_list", randomLinkList)
                                .putStringArrayListExtra("random_title_list", randomTitleList)
                        )
                    }
                )
            }
        }
    }
}
