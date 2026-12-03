package com.huseyink.rapidquiz.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.huseyink.rapidquiz.R
import com.huseyink.rapidquiz.ui.theme.ScreenPadding
import kotlinx.serialization.Serializable

// Type-safe routes (CLAUDE.md §8.4). Quiz, Result and Leaderboard are added in later phases.
@Serializable
object Categories

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        NavHost(navController = navController, startDestination = Categories) {
            composable<Categories> {
                // Placeholder until Faz A2 builds the categories screen.
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                        .padding(ScreenPadding),
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}
