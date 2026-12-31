package com.example.starwarsgarage.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.request.ImageRequest
import com.example.starwarsgarage.R

/** A change of this value loads failed images again. */
val LocalImageRetryKey = compositionLocalOf<Any?> { null }

/** The picture of [name]: a spinner while it loads, and a placeholder if it is missing or fails. */
@Composable
fun GarageImage(
    name: String?,
    imageUrl: String?,
    modifier: Modifier = Modifier
) {
    var state by remember(imageUrl) { mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty) }

    // Also runs when the app comes back to the front, possibly with a connection now.
    LifecycleStartEffect(imageUrl, LocalImageRetryKey.current) {
        if (state is AsyncImagePainter.State.Error) state = AsyncImagePainter.State.Empty
        onStopOrDispose {}
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        if (state is AsyncImagePainter.State.Error) {
            Icon(
                painter = painterResource(id = R.drawable.rocket_launch_64dp),
                contentDescription = stringResource(id = R.string.image_unavailable_description, name.orEmpty()),
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            val context = LocalContext.current
            AsyncImage(
                model = remember(imageUrl) {
                    ImageRequest.Builder(context)
                        .data(imageUrl)
                        .size(500, 500)
                        .crossfade(enable = true)
                        .build()
                },
                contentDescription = stringResource(id = R.string.starship_image_description, name.orEmpty()),
                onState = { state = it },
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop
            )
        }
        if (state is AsyncImagePainter.State.Loading) CircularProgressIndicator()
    }
}
