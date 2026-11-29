package info.free.scp.view.user

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import info.free.scp.ScpApplication
import info.free.scp.data.discover.DiscoverCatalog
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

internal class DiscoverViewModel : ViewModel() {
    val catalog: StateFlow<DiscoverCatalog?> = ScpApplication.discoverRepository.catalogs()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
}
