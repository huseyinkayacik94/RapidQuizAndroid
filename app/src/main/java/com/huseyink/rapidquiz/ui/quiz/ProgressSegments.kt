package com.huseyink.rapidquiz.ui.quiz

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.huseyink.rapidquiz.R
import com.huseyink.rapidquiz.ui.theme.Danger
import com.huseyink.rapidquiz.ui.theme.Primary
import com.huseyink.rapidquiz.ui.theme.Success

private val TimedOutGray = Color(0xFF9CA3AF)
private val FutureGray = Color(0xFFE5E1EC)
private val SegmentShape = RoundedCornerShape(50)

/**
 * One segment per question: correct = green, wrong = red, timed out / unknown = gray,
 * current = purple outline, future = light gray. "7/20" below.
 */
@Composable
fun ProgressSegments(
    total: Int,
    answers: List<AnswerRecord>,
    currentPosition: Int,
    modifier: Modifier = Modifier,
) {
    val byPosition = answers.associateBy { it.position }
    val description = stringResource(R.string.quiz_progress_description, currentPosition, total)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
            for (position in 1..total) {
                val record = byPosition[position]
                val segment = Modifier
                    .weight(1f)
                    .height(8.dp)
                val styled = when {
                    record != null -> segment.background(
                        when {
                            record.isCorrect == true -> Success
                            record.isCorrect == false && !record.timedOut -> Danger
                            else -> TimedOutGray
                        },
                        SegmentShape,
                    )
                    position == currentPosition -> segment
                        .background(Color.White, SegmentShape)
                        .border(2.dp, Primary, SegmentShape)
                    else -> segment.background(FutureGray, SegmentShape)
                }
                Box(styled)
            }
        }
        Text(
            text = stringResource(R.string.quiz_progress, currentPosition, total),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}
