package com.example.starwarsgarage.ui.catalog

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.example.starwarsgarage.R
import com.example.starwarsgarage.ui.ErrorScreen
import com.example.starwarsgarage.ui.GarageTopBar
import com.example.starwarsgarage.ui.LocalImageRetryKey
import com.example.starwarsgarage.ui.viewmodel.CatalogSyncState
import com.example.starwarsgarage.ui.viewmodel.StarshipsCatalogViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StarshipsCatalogScreen(
    viewModel: StarshipsCatalogViewModel,
    onStarshipClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lazyPagingItems = viewModel.starships.collectAsLazyPagingItems()
    // Immediate, because a text field that gets its value back late scrambles fast typing.
    val search by viewModel.searchQuery.collectAsStateWithLifecycle(context = Dispatchers.Main.immediate)
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()

    // The list would otherwise stay at the starship it showed, with better matches hidden above it.
    val listState = rememberLazyListState()
    var shownQuery by rememberSaveable { mutableStateOf("") }
    val foundQuery = if (lazyPagingItems.itemCount > 0) lazyPagingItems.peek(0)?.query else null
    LaunchedEffect(foundQuery) {
        if (foundQuery != null && foundQuery != shownQuery) {
            shownQuery = foundQuery
            listState.scrollToItem(0)
        }
    }

    val pullState = rememberPullToRefreshState()
    val scope = rememberCoroutineScope()
    val isRefreshing = syncState == CatalogSyncState.Syncing
    val isListEmpty =
        lazyPagingItems.itemCount == 0 && lazyPagingItems.loadState.refresh is LoadState.NotLoading

    Column(modifier = modifier.fillMaxSize()) {
        GarageTopBar(title = stringResource(id = R.string.starship_catalog_title))

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                viewModel.refresh()
                // A refresh that fails at once never shows as refreshing, and the indicator would stay pulled down.
                scope.launch { pullState.animateToHidden() }
            },
            state = pullState
        ) {
            if (syncState == CatalogSyncState.Failed && isListEmpty && search.isEmpty()) {
                ErrorScreen(
                    onRetry = viewModel::refresh,
                    message = stringResource(id = R.string.error_fetching_starships)
                )
            } else {
                Column {
                    OutlinedTextField(
                        value = search,
                        onValueChange = viewModel::onSearchQueryChanged,
                        textStyle = TextStyle(color = Color.White),
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .fillMaxWidth(),
                        placeholder = {
                            Text(
                                text = stringResource(id = R.string.search_bar_placeholder),
                                color = Color.Gray,
                                fontFamily = FontFamily.Default,
                                fontSize = 12.sp
                            )
                        },
                        singleLine = true
                    )
                    if (syncState == CatalogSyncState.Failed) {
                        CatalogMessage(R.string.catalog_refresh_failed)
                    }
                    if (isListEmpty && !isRefreshing && search.isNotEmpty()) {
                        CatalogMessage(R.string.catalog_no_match)
                    }
                    CompositionLocalProvider(LocalImageRetryKey provides (syncState == CatalogSyncState.Synced)) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            state = listState
                        ) {
                            items(
                                count = lazyPagingItems.itemCount,
                                key = lazyPagingItems.itemKey { it.starship.id }
                            ) { index ->
                                lazyPagingItems[index]?.starship?.let { starship ->
                                    StarshipCard(
                                        starship = starship,
                                        isFavorite = starship.id in uiState.favoriteIds,
                                        onToggleFavourite = { viewModel.onFavoriteToggled(starship) },
                                        onClick = { onStarshipClick(starship.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogMessage(@StringRes textRes: Int) {
    Text(
        text = stringResource(id = textRes),
        fontFamily = FontFamily.Default,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}
