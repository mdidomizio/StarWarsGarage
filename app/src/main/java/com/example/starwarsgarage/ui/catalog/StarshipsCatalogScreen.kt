package com.example.starwarsgarage.ui.catalog

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.example.starwarsgarage.R
import com.example.starwarsgarage.domain.model.STARSHIP_ID_MAP
import com.example.starwarsgarage.navigation.AppDestinations.PDP_SCREEN_ROUTE
import com.example.starwarsgarage.ui.ErrorScreen
import com.example.starwarsgarage.ui.viewmodel.CatalogSyncState
import com.example.starwarsgarage.ui.viewmodel.SharedViewModel
import com.example.starwarsgarage.ui.viewmodel.StarshipsCatalogViewModel
import com.example.starwarsgarage.ui.TopAppBarState
import kotlinx.coroutines.Dispatchers

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterialApi::class)
@Composable
fun StarshipsCatalogScreen(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    viewModel: StarshipsCatalogViewModel,
    sharedViewModel: SharedViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val lazyPagingItems = viewModel.starships.collectAsLazyPagingItems()
    val screenTitle = stringResource(id = R.string.starship_catalog_title)
    // Immediate, because a text field that gets its value back late scrambles fast typing.
    val search by viewModel.searchQuery.collectAsState(Dispatchers.Main.immediate)
    val syncState by viewModel.syncState.collectAsState()

    LaunchedEffect(Unit) {
        sharedViewModel.updateTopAppBar(
            TopAppBarState(
                title = screenTitle
            )
        )
    }

    val isRefreshing = syncState == CatalogSyncState.Syncing
    val pullRefreshState = rememberPullRefreshState(
        isRefreshing,
        onRefresh = viewModel::refresh
    )

    val isListEmpty =
        lazyPagingItems.itemCount == 0 && lazyPagingItems.loadState.refresh is LoadState.NotLoading

    Box(
        modifier = modifier
            .pullRefresh(pullRefreshState)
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

                LazyColumn(
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        count = lazyPagingItems.itemCount,
                        key = lazyPagingItems.itemKey { it.id }
                    ) { index ->
                        val starship = lazyPagingItems[index]
                        if (starship != null) {
                            //stale data from Starship Object (starship.isFavorite)-> bad
                            // latest set of favorite ids (uiState.isFavorite) -> good for recomposition
                            val isFavorite = uiState.favoriteIds.contains(starship.id)
                            val hasExtendedDetails =
                                starship.name != null && STARSHIP_ID_MAP.contains(starship.name)

                            if (hasExtendedDetails) {
                                StarshipExtendedCard(
                                    starship = starship,
                                    isFavorite = isFavorite,
                                    onToggleFavourite = { viewModel.onFavoriteToggled(starship) },
                                    onClick = {
                                        navController.navigate("${PDP_SCREEN_ROUTE}/${starship.id}")
                                    }
                                )
                            } else {
                                StarshipBasicCard(
                                    starship = starship,
                                    isFavorite = isFavorite,
                                    onToggleFavourite = { viewModel.onFavoriteToggled(starship) },
                                    onClick = {
                                        navController.navigate("${PDP_SCREEN_ROUTE}/${starship.id}")
                                    }
                                )
                            }
                        }
                    }
                }
            }

        }

        PullRefreshIndicator(
            refreshing = isRefreshing,
            state = pullRefreshState,
            modifier = Modifier.align(Alignment.TopCenter)
        )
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
