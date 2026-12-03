package com.huseyink.rapidquiz.data

/**
 * Hands the latest successful /finish/ response from the result screen to the leaderboard screen,
 * which lives outside the quiz's navigation graph. In memory only: after process death the leaderboard
 * simply opens without the "you" card.
 */
class LastFinishStore {
    @Volatile
    var value: FinishDto? = null
}
