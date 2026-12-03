package com.huseyink.rapidquiz.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.huseyink.rapidquiz.R
import com.huseyink.rapidquiz.data.ApiError

/**
 * Text to show for an [ApiError] (CLAUDE.md §6): the server's Turkish message when there is one,
 * otherwise our own text for the error code.
 */
@Composable
fun apiErrorMessage(error: ApiError): String {
    val base = when {
        error.code == ApiError.NETWORK_ERROR -> stringResource(R.string.error_network)
        error.message.isNotBlank() -> error.message
        error.code == ApiError.ERROR -> stringResource(R.string.error_server)
        else -> stringResource(R.string.error_generic)
    }
    val retryAfter = error.retryAfter
    return if (error.code == ApiError.RATE_LIMITED && retryAfter != null && retryAfter > 0) {
        base + " " + stringResource(R.string.error_retry_after, retryAfter)
    } else {
        base
    }
}

/** Centered error message with a "Tekrar dene" button ([onRetry] null hides it). */
@Composable
fun ErrorState(
    error: ApiError,
    onRetry: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
    ) {
        Icon(
            imageVector = if (error.code == ApiError.NETWORK_ERROR) Icons.Rounded.CloudOff else Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = apiErrorMessage(error),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        if (onRetry != null) PrimaryButton(text = stringResource(R.string.retry), onClick = onRetry)
    }
}
