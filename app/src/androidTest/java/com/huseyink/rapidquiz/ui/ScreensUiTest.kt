package com.huseyink.rapidquiz.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.huseyink.rapidquiz.data.ApiError
import com.huseyink.rapidquiz.data.CategoryDto
import com.huseyink.rapidquiz.data.EntryDto
import com.huseyink.rapidquiz.ui.categories.CategoriesContent
import com.huseyink.rapidquiz.ui.components.LoadState
import com.huseyink.rapidquiz.ui.leaderboard.LeaderboardContent
import com.huseyink.rapidquiz.ui.leaderboard.LeaderboardTab
import com.huseyink.rapidquiz.ui.leaderboard.LeaderboardUiState
import com.huseyink.rapidquiz.ui.theme.RapidQuizTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScreensUiTest {

    @get:Rule val compose = createComposeRule()

    private val categories = listOf(
        CategoryDto("yazilim", "Yazılım", "Diller, araçlar ve kodlama kültürü", "code", "#3B82F6", 20),
        CategoryDto("yapay-zeka", "Yapay Zeka", "Makine öğrenmesi, sinir ağları ve dil modelleri", "brain", "#8B5CF6", 20),
        CategoryDto("fizik", "Fizik", "Kuvvet, enerji, ışık ve evren", "atom", "#EC4899", 20),
    )

    @Test
    fun categories_listIsDrawn_andClickReportsCategory() {
        var clicked: CategoryDto? = null
        var leaderboardClicks = 0
        compose.setContent {
            RapidQuizTheme {
                CategoriesContent(
                    state = LoadState.Content(categories),
                    onCategoryClick = { clicked = it },
                    onLeaderboardClick = { leaderboardClicks++ },
                    onRetry = {},
                )
            }
        }

        compose.onNodeWithText("Yazılım").assertIsDisplayed()
        compose.onNodeWithText("Yapay Zeka").assertIsDisplayed()
        compose.onAllNodesWithText("20 soru · soru başına 5 sn").onFirst().assertIsDisplayed()

        compose.onNodeWithText("Fizik").performClick()
        assertEquals("fizik", clicked?.slug)

        compose.onNodeWithContentDescription("Skor tablosu").performClick()
        assertEquals(1, leaderboardClicks)
    }

    @Test
    fun categories_networkError_showsMessageAndRetry() {
        var retries = 0
        compose.setContent {
            RapidQuizTheme {
                CategoriesContent(
                    state = LoadState.Error(ApiError(ApiError.NETWORK_ERROR, "")),
                    onCategoryClick = {},
                    onLeaderboardClick = {},
                    onRetry = { retries++ },
                )
            }
        }

        compose.onNodeWithText("Bağlantı kurulamadı. İnternetini kontrol et.").assertIsDisplayed()
        compose.onNodeWithText("Tekrar dene").performClick()
        assertEquals(1, retries)
    }

    @Test
    fun leaderboard_highlightsYourRow_andShowsMedals() {
        compose.setContent {
            RapidQuizTheme {
                LeaderboardContent(
                    state = LeaderboardUiState(
                        categoryTabs = listOf(LeaderboardTab("yapay-zeka", "Yapay Zeka")),
                        selectedSlug = "yapay-zeka",
                        list = LoadState.Content(
                            listOf(
                                EntryDto(1, "Mert", 2780, 19, "2026-11-05T18:21:09Z"),
                                EntryDto(4, "Ayşe", 2410, 17, "2026-12-03T15:07:41Z", isYou = true),
                            ),
                        ),
                    ),
                    onBack = {}, onPlay = {}, onSelectTab = {}, onRetry = {}, onRefresh = {},
                )
            }
        }

        compose.onNodeWithText("Tümü").assertIsDisplayed()
        compose.onNodeWithText("Yapay Zeka").assertIsDisplayed()
        compose.onNodeWithText("Sen").assertIsDisplayed() // only the is_you row gets the badge
        compose.onNodeWithText("2.410").assertIsDisplayed()
        compose.onNodeWithText("17 doğru").assertIsDisplayed()
        compose.onNodeWithContentDescription("Birinci", useUnmergedTree = true).assertExists()
    }

    @Test
    fun leaderboard_empty_and_tabClick() {
        var selected: String? = "unset"
        compose.setContent {
            RapidQuizTheme {
                LeaderboardContent(
                    state = LeaderboardUiState(
                        categoryTabs = listOf(LeaderboardTab("fizik", "Fizik")),
                        selectedSlug = null,
                        list = LoadState.Content(emptyList()),
                    ),
                    onBack = {}, onPlay = {}, onSelectTab = { selected = it }, onRetry = {}, onRefresh = {},
                )
            }
        }

        compose.onNodeWithText("Henüz kimse yok. İlk sen ol! 🚀").assertIsDisplayed()
        compose.onNodeWithText("Fizik").performClick()
        assertEquals("fizik", selected)
    }
}
