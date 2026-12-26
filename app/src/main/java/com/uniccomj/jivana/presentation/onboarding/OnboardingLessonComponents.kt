package com.uniccomj.jivana.presentation.onboarding

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.CardHeading
import com.uniccomj.jivana.core.ui.components.CozyCard
import com.uniccomj.jivana.core.ui.components.StatusChip
import com.uniccomj.jivana.core.ui.theme.HomeVisualTokens

@Composable
internal fun LessonCard(
    title: String,
    body: String,
    compact: Boolean,
    illustration: @Composable () -> Unit,
    peach: Boolean = false,
    badge: String? = null
) {
    CozyCard(homePolish = true) {
        val tile: @Composable () -> Unit = {
            Box(
                Modifier.clip(MaterialTheme.shapes.medium)
                    .background(if (peach) peachGradient() else lavenderGradient())
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) { illustration() }
        }
        val copy: @Composable ColumnScope.() -> Unit = {
            CardHeading(title)
            Text(body, style = MaterialTheme.typography.bodyMedium)
            if (badge != null) StatusChip(badge, Modifier.padding(top = 2.dp))
        }
        if (compact) {
            tile()
            Column(verticalArrangement = Arrangement.spacedBy(3.dp), content = copy)
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tile()
                Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp), content = copy)
            }
        }
    }
}

@Composable
internal fun Information(text: String, highlighted: Boolean = false) {
    val surface = if (highlighted) {
        Modifier.clip(MaterialTheme.shapes.large)
            .background(lavenderGradient())
    } else {
        Modifier
    }
    Row(
        surface.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val color = MaterialTheme.colorScheme.primary
        Canvas(Modifier.size(24.dp)) {
            val stroke = 1.6.dp.toPx()
            drawCircle(color, radius = 10.dp.toPx(), style = Stroke(stroke))
            drawCircle(
                color,
                radius = 1.dp.toPx(),
                center = Offset(center.x, center.y - 4.dp.toPx())
            )
            drawLine(
                color,
                start = Offset(center.x, center.y),
                end = Offset(center.x, center.y + 5.dp.toPx()),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
        Text(
            text,
            Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
internal fun SeedlingNote(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(MaterialTheme.shapes.large).background(lavenderGradient())
            .padding(horizontal = 14.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Artwork(R.drawable.ic_onboarding_seedling, Modifier.size(48.dp))
        Text(
            text,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

@Composable
internal fun Artwork(@DrawableRes asset: Int, modifier: Modifier = Modifier) {
    Image(painterResource(asset), null, modifier, contentScale = ContentScale.Fit)
}

private fun lavenderGradient() =
    Brush.verticalGradient(listOf(HomeVisualTokens.LavenderTop, HomeVisualTokens.LavenderBottom))

private fun peachGradient() =
    Brush.verticalGradient(listOf(HomeVisualTokens.CreamTop, HomeVisualTokens.CreamBottom))
