package com.huseyink.rapidquiz.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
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
import com.huseyink.rapidquiz.data.FinishDto
import com.huseyink.rapidquiz.data.SummaryDto
import com.huseyink.rapidquiz.ui.quiz.QuizPhase
import com.huseyink.rapidquiz.ui.quiz.QuizUiState
import com.huseyink.rapidquiz.ui.result.ResultContent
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

    @Test
    fun leaderboard_mine_showsCard_andSelectedTabInView() {
        val me = EntryDto(4, "Ayşe", 2410, 17, "2026-12-03T15:07:41Z", isYou = true)
        compose.setContent {
            RapidQuizTheme {
                LeaderboardContent(
                    state = LeaderboardUiState(
                        categoryTabs = categories.map { LeaderboardTab(it.slug, it.name) } +
                            listOf(LeaderboardTab("bilgisayar-muhendisligi", "Bilgisayar Mühendisliği"), LeaderboardTab("ulkeler", "Ülkeler")),
                        selectedSlug = "ulkeler",
                        list = LoadState.Content(listOf(me)),
                        mine = FinishDto(rank = 4, inTop10 = true, totalScore = 2410, playerName = "Ayşe", category = "ulkeler"),
                    ),
                    onBack = {}, onPlay = {}, onSelectTab = {}, onRetry = {}, onRefresh = {},
                    reducedMotion = true,
                )
            }
        }

        compose.onNodeWithText("Top 10'dasın! 🎉").assertIsDisplayed()
        compose.onNodeWithText("Ayşe, sıran #4 · 2.410 puan").assertIsDisplayed()
        compose.waitForIdle()
        compose.onNodeWithText("Ülkeler").assertIsDisplayed() // last tab, scrolled into view
    }

    private val finishedState = QuizUiState(
        phase = QuizPhase.Finished,
        categorySlug = "fizik",
        summary = SummaryDto(totalScore = 1799, correctCount = 15, totalQuestions = 20, averageElapsedMs = null),
    )

    @Test
    fun result_showsSummary_serverNameError_andSave() {
        val typed = mutableListOf<String>()
        var saves = 0
        compose.setContent {
            RapidQuizTheme {
                ResultContent(
                    state = finishedState.copy(playerName = "Kötü", nameServerError = "Bu isim kullanılamaz."),
                    reducedMotion = true,
                    onNameChange = { typed += it }, onSave = { saves++ }, onShowLeaderboard = {},
                    onPlayAgain = {}, onChangeCategory = {},
                )
            }
        }

        compose.onNodeWithContentDescription("1.799 puan").assertIsDisplayed()
        compose.onNodeWithText("20'de 15 doğru").assertIsDisplayed()
        compose.onNodeWithText("Ortalama —").assertIsDisplayed()
        compose.onNodeWithText("Bu isim kullanılamaz.").performScrollTo().assertIsDisplayed()

        compose.onNodeWithText("Kötü").performTextInput("x")
        assertEquals(1, typed.size)
        compose.onNodeWithText("Skor tablosuna kaydet").performScrollTo().performClick()
        assertEquals(1, saves)
    }

    @Test
    fun result_afterSave_showsRank_andLeaderboardButton() {
        var opened = 0
        compose.setContent {
            RapidQuizTheme {
                ResultContent(
                    state = finishedState.copy(
                        finishResult = FinishDto(rank = 4, inTop10 = true, totalScore = 1799, playerName = "Ayşe", category = "fizik"),
                    ),
                    reducedMotion = true,
                    onNameChange = {}, onSave = {}, onShowLeaderboard = { opened++ },
                    onPlayAgain = {}, onChangeCategory = {},
                )
            }
        }

        compose.onNodeWithText("Kaydedildi ✓ Ayşe, sıran #4").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Skor tablosunu gör").performScrollTo().performClick()
        assertEquals(1, opened)
    }
}
