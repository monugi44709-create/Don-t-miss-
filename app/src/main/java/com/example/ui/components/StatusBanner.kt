package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.RateSource
import com.example.domain.LocalAppStrings
import com.example.domain.NumberFormatter
import com.example.ui.theme.LocalMarketColors

@Composable
fun RateStatusBanner(
    source: RateSource,
    lastUpdatedMillis: Long,
    errorMessage: String?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val market = LocalMarketColors.current

    AnimatedVisibility(visible = source != RateSource.LIVE && (errorMessage != null || source == RateSource.CACHED)) {
        val bg = if (source == RateSource.CACHED) market.warningContainer else market.lossContainer
        val fg = if (source == RateSource.CACHED) market.warning else market.loss
        val icon = if (source == RateSource.CACHED) Icons.Rounded.CloudOff else Icons.Rounded.ErrorOutline
        val title = if (source == RateSource.CACHED) strings.cachedRate else strings.unavailableRate

        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = bg,
            border = BorderStroke(1.dp, fg.copy(alpha = 0.25f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = fg,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (source == RateSource.CACHED && lastUpdatedMillis > 0L) {
                            "$title • ${NumberFormatter.formatShortDateTime(lastUpdatedMillis)}"
                        } else title,
                        style = MaterialTheme.typography.labelLarge,
                        color = fg,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (!errorMessage.isNullOrBlank()) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = fg.copy(alpha = 0.9f),
                        )
                    }
                }
                TextButton(
                    onClick = onRetry,
                    modifier = Modifier.testTag("retry_rates_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = strings.retry,
                        tint = fg,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(strings.retry, color = fg)
                }
            }
        }
    }
}

@Composable
fun LiveBadgePill(
    source: RateSource,
    isRefreshing: Boolean,
    onDarkSurface: Boolean = false,
) {
    val strings = LocalAppStrings.current
    val market = LocalMarketColors.current
    val (label, dotColor, containerColor) = when {
        isRefreshing -> Triple(
            "Updating…",
            if (onDarkSurface) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.primary,
            if (onDarkSurface) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.primaryContainer,
        )
        source == RateSource.LIVE -> Triple(
            strings.liveRate,
            market.gain,
            if (onDarkSurface) market.gain.copy(alpha = 0.22f) else market.gainContainer,
        )
        source == RateSource.CACHED -> Triple(
            "Cached",
            market.warning,
            if (onDarkSurface) market.warning.copy(alpha = 0.22f) else market.warningContainer,
        )
        else -> Triple(
            "Offline",
            market.loss,
            if (onDarkSurface) market.loss.copy(alpha = 0.22f) else market.lossContainer,
        )
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            if (source == RateSource.LIVE && !isRefreshing) {
                Icon(
                    imageVector = Icons.Rounded.Wifi,
                    contentDescription = null,
                    tint = if (onDarkSurface) dotColor else dotColor,
                    modifier = Modifier.size(12.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (onDarkSurface && source == RateSource.LIVE) dotColor else dotColor,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
