package com.uniccomj.jivana.presentation.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.HomeCozyControl
import com.uniccomj.jivana.core.ui.components.HomeCozyTone
import com.uniccomj.jivana.core.ui.theme.HomeVisualTokens

@Composable
internal fun HomeActionTile(
    title: String,
    @DrawableRes icon: Int,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    detailDescription: String? = detail
) {
    val pause = icon == R.drawable.ic_home_pause
    val illustratedIcon = when (icon) {
        R.drawable.ic_home_pause -> R.drawable.ic_cozy_pause
        R.drawable.ic_home_skip -> R.drawable.ic_cozy_skip
        else -> R.drawable.ic_cozy_edit
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stacked = maxWidth >= 200.dp
        HomeCozyControl(
            tone = if (pause) HomeCozyTone.Lavender else HomeCozyTone.Cream,
            enabled = enabled,
            onClick = onClick,
            modifier = modifier.fillMaxWidth().heightIn(min = if (stacked) 68.dp else 80.dp),
            contentAlignment = if (stacked) Alignment.Center else Alignment.TopCenter
        ) {
            val iconContent: @Composable () -> Unit = {
                Icon(
                    painterResource(illustratedIcon),
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = when {
                        enabled -> Color.Unspecified
                        pause -> HomeVisualTokens.MutedPurpleIcon
                        else -> HomeVisualTokens.MutedOrangeIcon
                    }
                )
            }
            if (stacked) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    iconContent()
                    TileLabels(
                        title,
                        detail,
                        detailDescription,
                        Modifier.weight(1f),
                        stacked = true
                    )
                }
            } else {
                Column(
                    Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    iconContent()
                    TileLabels(title, detail, detailDescription, Modifier, stacked = false)
                }
            }
        }
    }
}

@Composable
private fun TileLabels(
    title: String,
    detail: String?,
    detailDescription: String?,
    modifier: Modifier,
    stacked: Boolean
) {
    val textAlign = if (stacked) TextAlign.Start else TextAlign.Center
    Column(
        modifier,
        horizontalAlignment = if (stacked) Alignment.Start else Alignment.CenterHorizontally
    ) {
        Text(title, style = MaterialTheme.typography.labelLarge, textAlign = textAlign)
        if (detail != null) {
            Text(
                detail,
                Modifier.clearAndSetSemantics {
                    contentDescription = detailDescription ?: detail
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = textAlign
            )
        }
    }
}
