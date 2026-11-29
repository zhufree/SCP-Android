package info.free.scp.view.user

import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import info.free.scp.R
import info.free.scp.components.CommonTopBar
import info.free.scp.data.discover.DiscoverPortal
import info.free.scp.ui.MainTheme
import info.free.scp.util.EventUtil
import info.free.scp.util.Utils
import info.free.scp.view.base.BaseActivity

class PortalListActivity : BaseActivity() {
    private val discoverViewModel: DiscoverViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        EventUtil.onEvent(this, EventUtil.clickGameList)
        setContent {
            MainTheme {
                val catalog by discoverViewModel.catalog.collectAsStateWithLifecycle()
                PortalPage(catalog?.portals, ::openPortal, ::finish)
            }
        }
    }

    private fun openPortal(portal: DiscoverPortal) {
        val url = portal.url
        if (url == null) {
            Toast.makeText(this, R.string.discover_link_unavailable, Toast.LENGTH_SHORT).show()
        } else {
            Utils.openUrl(url)
        }
    }
}

@Composable
private fun PortalPage(
    portals: List<DiscoverPortal>?,
    onPortalClick: (DiscoverPortal) -> Unit,
    finish: () -> Unit
) {
    Scaffold(
        topBar = {
            CommonTopBar(title = stringResource(R.string.me_entry_portal)) {
                finish()
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(padding)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            if (portals == null) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                return@Column
            }
            if (portals.isEmpty()) Text(stringResource(R.string.discover_no_portals))
            portals.forEach { portal ->
                Card(
                    onClick = { onPortalClick(portal) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth()
                    ) {
                        DiscoverImage(
                            url = portal.logo,
                            modifier = Modifier.fillMaxWidth().height(150.dp)
                        )
                        Text(
                            text = portal.title,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

