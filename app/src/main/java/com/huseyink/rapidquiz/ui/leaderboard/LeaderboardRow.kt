package com.huseyink.rapidquiz.ui.leaderboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.huseyink.rapidquiz.R
import com.huseyink.rapidquiz.data.EntryDto
import com.huseyink.rapidquiz.ui.theme.CardShape
import com.huseyink.rapidquiz.ui.theme.Primary
import com.huseyink.rapidquiz.util.formatScore

/** One leaderboard line: rank (medal for top 3), name, correct count, score. "is_you" rows are highlighted. */
@Composable
fun LeaderboardRow(entry: EntryDto, modifier: Modifier = Modifier) {
    val rankDescription = when (entry.rank) {
        1 -> stringResource(R.string.rank_first)
        2 -> stringResource(R.string.rank_second)
        3 -> stringResource(R.string.rank_third)
        else -> stringResource(R.string.rank_n, entry.rank)
    }
    Card(
        shape = CardShape,
        colors = CardDefaults.cardColors(
            containerColor = if (entry.isYou) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        ),
        border = if (entry.isYou) BorderStroke(2.dp, Primary) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = if (entry.isYou) 0.dp else 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .heightIn(min = 64.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text(
                text = medal(entry.rank) ?: "#${entry.rank}",
                style = if (entry.rank <= 3) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .widthIn(min = 40.dp)
                    .semantics { contentDescription = rankDescription },
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = entry.playerName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (entry.isYou) YouBadge()
                }
                Text(
                    text = stringResource(R.string.leaderboard_correct, entry.correctCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = formatScore(entry.score),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun YouBadge() {
    Box(
        modifier = Modifier
            .background(Primary, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            text = stringResource(R.string.leaderboard_you),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimary,
        )
    }
}

private fun medal(rank: Int): String? = when (rank) {
    1 -> "🥇"
    2 -> "🥈"
    3 -> "🥉"
    else -> null
}
