package com.huseyink.rapidquiz.ui.leaderboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.huseyink.rapidquiz.R
import com.huseyink.rapidquiz.data.EntryDto
import com.huseyink.rapidquiz.ui.components.ErrorState
import com.huseyink.rapidquiz.ui.components.LoadState
import com.huseyink.rapidquiz.ui.components.LoadingState
import com.huseyink.rapidquiz.ui.components.PrimaryButton
import com.huseyink.rapidquiz.ui.theme.MaxContentWidth
import com.huseyink.rapidquiz.ui.theme.RapidQuizTheme
import com.huseyink.rapidquiz.ui.theme.ScreenPadding

@Composable
fun LeaderboardScreen(
    onBack: () -> Unit,
    onPlay: () -> Unit,
    viewModel: LeaderboardViewModel = viewModel(factory = LeaderboardViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LeaderboardContent(
        state = state,
        onBack = onBack,
        onPlay = onPlay,
        onSelectTab = viewModel::select,
        onRetry = viewModel::retry,
        onRefresh = viewModel::refresh,
    )
}

/** Stateless screen body, used by previews and UI tests. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaderboardContent(
    state: LeaderboardUiState,
    onBack: () -> Unit,
    onPlay: () -> Unit,
    onSelectTab: (String?) -> Unit,
    onRetry: () -> Unit,
    onRefresh: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = MaxContentWidth),
        ) {
            TopBar(onBack = onBack)
            Tabs(state = state, onSelectTab = onSelectTab)
            PullToRefreshBox(
                isRefreshing = state.refreshing,
                onRefresh = onRefresh,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    when (val list = state.list) {
                        LoadState.Loading -> item(key = "loading") { LoadingState() }
                        is LoadState.Error -> item(key = "error") { ErrorState(error = list.error, onRetry = onRetry) }
                        is LoadState.Content ->
                            if (list.data.isEmpty()) {
                                item(key = "empty") { EmptyState() }
                            } else {
                                // No item keys: rows are not guaranteed unique (ties share a rank).
                                items(list.data) { entry ->
                                    LeaderboardRow(entry = entry)
                                }
                            }
                    }
                }
            }
            PrimaryButton(
                text = stringResource(R.string.leaderboard_play),
                onClick = onPlay,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(ScreenPadding),
            )
        }
    }
}

@Composable
private fun TopBar(onBack: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 8.dp),
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
        }
        Text(
            text = stringResource(R.string.leaderboard_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
    }
}

@Composable
private fun Tabs(state: LeaderboardUiState, onSelectTab: (String?) -> Unit) {
    val all = LeaderboardTab(slug = null, name = stringResource(R.string.leaderboard_tab_all))
    val categoryTabs = state.categoryTabs.ifEmpty {
        // Categories could not be loaded: still show the selected category so the user knows what is listed.
        listOfNotNull(state.selectedSlug?.let { LeaderboardTab(it, it) })
    }
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = ScreenPadding),
        modifier = Modifier.fillMaxWidth(),
    ) {
        items(listOf(all) + categoryTabs, key = { it.slug ?: "all" }) { tab ->
            val selected = tab.slug == state.selectedSlug
            FilterChip(
                selected = selected,
                onClick = { onSelectTab(tab.slug) },
                label = { Text(tab.name.orEmpty(), style = MaterialTheme.typography.labelMedium) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = Color.White,
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
    Spacer(Modifier.size(4.dp))
}

@Composable
private fun EmptyState() {
    Text(
        text = stringResource(R.string.leaderboard_empty),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp, horizontal = 24.dp),
    )
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun LeaderboardPreview() {
    RapidQuizTheme {
        LeaderboardContent(
            state = LeaderboardUiState(
                categoryTabs = listOf(LeaderboardTab("yazilim", "Yazılım"), LeaderboardTab("fizik", "Fizik")),
                selectedSlug = null,
                list = LoadState.Content(
                    listOf(
                        EntryDto(1, "Mert", 2780, 19, "2026-11-05T18:21:09Z"),
                        EntryDto(2, "Ayşe", 2410, 17, "2026-12-03T15:07:41Z", isYou = true),
                        EntryDto(4, "Deniz", 1799, 15, "2026-11-05T21:12:05Z"),
                    ),
                ),
            ),
            onBack = {}, onPlay = {}, onSelectTab = {}, onRetry = {}, onRefresh = {},
        )
    }
}
