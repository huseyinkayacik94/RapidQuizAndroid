package com.huseyink.rapidquiz.ui.categories

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.huseyink.rapidquiz.R
import com.huseyink.rapidquiz.data.CategoryDto
import com.huseyink.rapidquiz.ui.components.ErrorState
import com.huseyink.rapidquiz.ui.components.LoadState
import com.huseyink.rapidquiz.ui.components.pressScale
import com.huseyink.rapidquiz.ui.theme.Accent
import com.huseyink.rapidquiz.ui.theme.BgGradientFrom
import com.huseyink.rapidquiz.ui.theme.BgGradientTo
import com.huseyink.rapidquiz.ui.theme.CardShape
import com.huseyink.rapidquiz.ui.theme.MaxContentWidth
import com.huseyink.rapidquiz.ui.theme.Primary
import com.huseyink.rapidquiz.ui.theme.RapidQuizTheme
import com.huseyink.rapidquiz.ui.theme.ScreenPadding
import com.huseyink.rapidquiz.util.categoryIcon
import com.huseyink.rapidquiz.util.parseHexColor

@Composable
fun CategoriesScreen(
    onCategoryClick: (CategoryDto) -> Unit,
    onLeaderboardClick: () -> Unit,
    viewModel: CategoriesViewModel = viewModel(factory = CategoriesViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CategoriesContent(
        state = state,
        onCategoryClick = onCategoryClick,
        onLeaderboardClick = onLeaderboardClick,
        onRetry = viewModel::load,
    )
}

/** Stateless screen body, used by previews and UI tests. */
@Composable
fun CategoriesContent(
    state: LoadState<List<CategoryDto>>,
    onCategoryClick: (CategoryDto) -> Unit,
    onLeaderboardClick: () -> Unit,
    onRetry: () -> Unit,
) {
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = insets.calculateBottomPadding() + ScreenPadding),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = MaxContentWidth),
        ) {
            item(key = "header") {
                Header(topInset = insets.calculateTopPadding(), onLeaderboardClick = onLeaderboardClick)
            }
            when (state) {
                LoadState.Loading -> items(5, key = { "skeleton-$it" }) { SkeletonCard() }
                is LoadState.Error -> item(key = "error") { ErrorState(error = state.error, onRetry = onRetry) }
                is LoadState.Content -> items(state.data, key = { it.slug }) { category ->
                    CategoryCard(category = category, onClick = { onCategoryClick(category) })
                }
            }
        }
    }
}

@Composable
private fun Header(topInset: androidx.compose.ui.unit.Dp, onLeaderboardClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(BgGradientFrom, BgGradientTo)))
            .padding(top = topInset + 16.dp, bottom = 24.dp, start = ScreenPadding, end = ScreenPadding),
    ) {
        Column(modifier = Modifier.padding(end = 56.dp)) {
            Text(
                text = buildAnnotatedString {
                    append(stringResource(R.string.logo_rapid))
                    append(" ")
                    withStyle(SpanStyle(color = Primary)) { append(stringResource(R.string.logo_quiz)) }
                },
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.categories_tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FilledTonalIconButton(
            onClick = onLeaderboardClick,
            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = Color.White),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(48.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = stringResource(R.string.leaderboard_button),
                tint = Accent,
            )
        }
    }
}

@Composable
private fun CategoryCard(category: CategoryDto, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val color = parseHexColor(category.color, fallback = Primary)
    Card(
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .padding(horizontal = ScreenPadding)
            .fillMaxWidth()
            .pressScale(pressed)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .heightIn(min = 72.dp)
                .padding(16.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(52.dp)
                    .background(color, CircleShape),
            ) {
                Icon(
                    imageVector = categoryIcon(category.icon),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(Modifier.size(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = category.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.category_meta, category.totalQuestions),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SkeletonCard() {
    val block = MaterialTheme.colorScheme.surfaceVariant
    Card(
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .padding(horizontal = ScreenPadding)
            .fillMaxWidth(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
            Box(Modifier.size(52.dp).background(block, CircleShape))
            Spacer(Modifier.size(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(width = 140.dp, height = 18.dp).background(block, CardShape))
                Box(Modifier.size(width = 200.dp, height = 14.dp).background(block, CardShape))
                Box(Modifier.size(width = 120.dp, height = 12.dp).background(block, CardShape))
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun CategoriesPreview() {
    RapidQuizTheme {
        CategoriesContent(
            state = LoadState.Content(
                listOf(
                    CategoryDto("yazilim", "Yazılım", "Diller, araçlar ve kodlama kültürü", "code", "#3B82F6", 20),
                    CategoryDto("fizik", "Fizik", "Kuvvet, enerji, ışık ve evren", "atom", "#EC4899", 20),
                ),
            ),
            onCategoryClick = {},
            onLeaderboardClick = {},
            onRetry = {},
        )
    }
}
