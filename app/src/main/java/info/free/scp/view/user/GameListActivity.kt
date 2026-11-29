package info.free.scp.view.user

import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import info.free.scp.R
import info.free.scp.components.CommonTopBar
import info.free.scp.data.discover.DiscoverGame
import info.free.scp.data.discover.DiscoverGameType
import info.free.scp.ui.MainTheme
import info.free.scp.util.EventUtil
import info.free.scp.util.Utils
import info.free.scp.view.base.BaseActivity
import kotlinx.coroutines.launch

class GameListActivity : BaseActivity() {
    private val discoverViewModel: DiscoverViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        EventUtil.onEvent(this, EventUtil.clickGameList)
        setContent {
            MainTheme {
                val catalog by discoverViewModel.catalog.collectAsStateWithLifecycle()
                GamePage(catalog?.games, ::openGame, ::finish)
            }
        }
    }

    private fun openGame(game: DiscoverGame) {
        when {
            game.delisted -> Toast.makeText(this, R.string.discover_game_delisted, Toast.LENGTH_SHORT).show()
            game.link != null -> Utils.openUrl(game.link)
            else -> Toast.makeText(this, R.string.discover_link_unavailable, Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
private fun GamePage(games: List<DiscoverGame>?, onGameClick: (DiscoverGame) -> Unit, finish: () -> Unit) {
    Scaffold(topBar = {
        CommonTopBar(title = stringResource(R.string.me_entry_game)) {
            finish()
        }
    }) { padding ->
        val tabTitles = listOf("PC", "mobile")
        val tabTypes = listOf(DiscoverGameType.PC, DiscoverGameType.MOBILE)
        val tabIcons = listOf(Icons.Default.Computer, Icons.Default.PhoneAndroid)
        val pagerState = rememberPagerState { tabTitles.size }
        val scope = rememberCoroutineScope()
        Column(modifier = Modifier.padding(padding)) {
            TabRow(
                selectedTabIndex = pagerState.currentPage,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                tabTitles.forEachIndexed { index, title ->
                    Tab(
                        selected = pagerState.currentPage == index,
                        onClick = {
                            scope.launch {
                                pagerState.scrollToPage(index, 0f)
                            }
                        },
                        text = { Text(text = title) },
                        icon = { Icon(imageVector = tabIcons[index], contentDescription = title) },
                        selectedContentColor = MaterialTheme.colorScheme.primary,
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxHeight()
            ) { pagePosition ->
                GameCards(games?.filter { it.type == tabTypes[pagePosition] }, onGameClick)
            }
        }
    }
}

@Composable
private fun GameCards(games: List<DiscoverGame>?, onGameClick: (DiscoverGame) -> Unit) {
    if (games == null) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        return
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        if (games.isEmpty()) Text(stringResource(R.string.discover_no_games))
        games.forEach { game ->
            Card(
                onClick = { onGameClick(game) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    DiscoverImage(
                        url = game.cover,
                        modifier = Modifier.fillMaxWidth().height(160.dp)
                    )
                    Text(text = game.name, fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurface)
                    if (game.delisted) {
                        Text(
                            text = stringResource(R.string.discover_game_delisted),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Text(text = game.desc, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = stringResource(R.string.discover_game_platform, game.platform),
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
