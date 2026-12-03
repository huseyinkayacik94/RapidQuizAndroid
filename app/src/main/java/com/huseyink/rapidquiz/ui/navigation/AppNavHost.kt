package com.huseyink.rapidquiz.ui.navigation

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import com.huseyink.rapidquiz.BuildConfig
import com.huseyink.rapidquiz.R
import com.huseyink.rapidquiz.ui.categories.CategoriesScreen
import com.huseyink.rapidquiz.ui.leaderboard.LeaderboardScreen
import com.huseyink.rapidquiz.ui.quiz.QuizScreen
import com.huseyink.rapidquiz.ui.quiz.QuizViewModel
import com.huseyink.rapidquiz.ui.result.ResultScreen
import com.huseyink.rapidquiz.util.VersionStatus
import kotlinx.serialization.Serializable

// Type-safe routes (CLAUDE.md §8.4).
@Serializable
object Categories

/**
 * The quiz as a nested graph: [QuizPlay] and [Result] share one QuizViewModel scoped to this graph,
 * so the result screen sees the quiz's data. Navigating to Quiz(slug) again starts a fresh quiz.
 */
@Serializable
data class Quiz(val slug: String)

@Serializable
object QuizPlay

@Serializable
object Result

/** [category] null = "Tümü" tab; [mine] = opened right after saving a score: shows the "you" card. */
@Serializable
data class Leaderboard(val category: String? = null, val mine: Boolean = false)

@Composable
fun AppNavHost(
    versionCheck: VersionCheckViewModel = viewModel(factory = VersionCheckViewModel.Factory),
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val versionStatus by versionCheck.status.collectAsStateWithLifecycle()

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize()) {
            NavHost(navController = navController, startDestination = Categories) {
                composable<Categories> { entry ->
                    CategoriesScreen(
                        onCategoryClick = { category ->
                            if (entry.isResumed()) navController.navigate(Quiz(category.slug))
                        },
                        onLeaderboardClick = {
                            if (entry.isResumed()) navController.navigate(Leaderboard())
                        },
                    )
                }
                navigation<Quiz>(startDestination = QuizPlay) {
                    composable<QuizPlay> { entry ->
                        val quizViewModel = quizViewModel(navController, entry)
                        QuizScreen(
                            viewModel = quizViewModel,
                            onExit = { navController.popBackStack<Categories>(inclusive = false) },
                            onFinished = {
                                // Back from the result must not return to the quiz.
                                navController.navigate(Result) { popUpTo<QuizPlay> { inclusive = true } }
                            },
                        )
                    }
                    composable<Result> { entry ->
                        val quizViewModel = quizViewModel(navController, entry)
                        ResultScreen(
                            viewModel = quizViewModel,
                            onPlayAgain = {
                                if (entry.isResumed()) {
                                    val slug = quizViewModel.state.value.categorySlug
                                    navController.navigate(Quiz(slug)) { popUpTo<Quiz> { inclusive = true } }
                                }
                            },
                            onChangeCategory = {
                                if (entry.isResumed()) navController.popBackStack<Categories>(inclusive = false)
                            },
                            onOpenLeaderboard = {
                                // Back from the leaderboard returns here (the saved state is kept).
                                val slug = quizViewModel.state.value.categorySlug
                                navController.navigate(Leaderboard(category = slug, mine = true)) { launchSingleTop = true }
                            },
                        )
                    }
                }
                composable<Leaderboard> { entry ->
                    LeaderboardScreen(
                        onBack = { if (entry.isResumed()) navController.popBackStack() },
                        onPlay = {
                            if (entry.isResumed()) navController.popBackStack<Categories>(inclusive = false)
                        },
                    )
                }
            }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            )
        }
    }

    when (versionStatus) {
        VersionStatus.UpdateRequired -> UpdateRequiredDialog(onUpdate = { openPlayStore(context) })
        VersionStatus.UpdateAvailable -> {
            val message = stringResource(R.string.update_available)
            val action = stringResource(R.string.update_button)
            LaunchedEffect(Unit) {
                val result = snackbarHostState.showSnackbar(message, actionLabel = action, duration = SnackbarDuration.Long)
                if (result == SnackbarResult.ActionPerformed) openPlayStore(context)
                versionCheck.availableNoticeShown()
            }
        }
        VersionStatus.UpToDate -> Unit
    }
}

/** Ignores taps on a screen that is already leaving (prevents double navigation on fast double taps). */
private fun NavBackStackEntry.isResumed(): Boolean =
    lifecycle.currentState == Lifecycle.State.RESUMED

/** The QuizViewModel of the enclosing [Quiz] graph, shared by the quiz and result screens. */
@Composable
private fun quizViewModel(navController: NavHostController, entry: NavBackStackEntry): QuizViewModel {
    val graphEntry = remember(entry) { navController.getBackStackEntry<Quiz>() }
    return viewModel(viewModelStoreOwner = graphEntry, factory = QuizViewModel.Factory)
}

/** Cannot be dismissed: the installed version is below min_supported_version. */
@Composable
private fun UpdateRequiredDialog(onUpdate: () -> Unit) {
    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        title = { Text(stringResource(R.string.update_required_title)) },
        text = { Text(stringResource(R.string.update_required_message)) },
        confirmButton = {
            TextButton(onClick = onUpdate) { Text(stringResource(R.string.update_button)) }
        },
    )
}

private fun openPlayStore(context: Context) {
    val id = BuildConfig.APPLICATION_ID
    val market = Intent(Intent.ACTION_VIEW, "market://details?id=$id".toUri())
    try {
        context.startActivity(market)
    } catch (_: ActivityNotFoundException) {
        context.startActivity(Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/details?id=$id".toUri()))
    }
}
