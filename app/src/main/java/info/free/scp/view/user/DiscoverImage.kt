package info.free.scp.view.user

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.SubcomposeAsyncImage
import info.free.scp.ScpApplication
import info.free.scp.data.discover.discoverHttpClient

private val discoverImageLoader by lazy {
    ImageLoader.Builder(ScpApplication.context)
        .callFactory { discoverHttpClient }
        .build()
}

@Composable
internal fun DiscoverImage(url: String?, modifier: Modifier) {
    SubcomposeAsyncImage(
        model = url,
        contentDescription = null,
        imageLoader = discoverImageLoader,
        modifier = modifier,
        contentScale = ContentScale.Fit,
        loading = { DiscoverImagePlaceholder() },
        error = { DiscoverImagePlaceholder() }
    )
}

@Composable
private fun DiscoverImagePlaceholder() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.Image,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(32.dp)
        )
    }
}
