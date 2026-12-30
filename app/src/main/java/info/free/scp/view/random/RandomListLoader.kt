package info.free.scp.view.random

import info.free.scp.bean.ScpItemModel
import info.free.scp.data.random.RandomRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class RandomListUiState(
    val documents: List<ScpItemModel> = emptyList(),
    val range: String? = null,
    val loading: Boolean = false,
    val endReached: Boolean = false
)

/** 随机页的分批加载。查询在 [ioDispatcher] 上跑，状态只在 [scope] 里改。 */
class RandomListLoader(
    private val repository: RandomRepository,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val _state = MutableStateFlow(RandomListUiState())
    val state: StateFlow<RandomListUiState> = _state.asStateFlow()
    private var job: Job? = null

    /** 范围没变时保留已经加载的列表，变了就重新开始。 */
    fun start(range: String) {
        if (_state.value.range == range) return
        _state.value = RandomListUiState(range = range)
        load()
    }

    fun loadMore() {
        val current = _state.value
        if (current.range == null || current.loading || current.endReached) return
        load()
    }

    private fun load() {
        // 取消后 withContext 不会再返回，旧范围的结果自然丢弃
        job?.cancel()
        val current = _state.value
        val range = current.range ?: return
        _state.value = current.copy(loading = true)
        job = scope.launch {
            val documents = withContext(ioDispatcher) {
                repository.getRandomList(range, current.documents, append = true, exhaustive = true)
            }
            _state.value = current.copy(
                documents = documents,
                loading = false,
                // exhaustive 模式下凑不满一批，说明符合条件的文章已经全部取完
                endReached = documents.size - current.documents.size < repository.batchSize
            )
        }
    }
}
