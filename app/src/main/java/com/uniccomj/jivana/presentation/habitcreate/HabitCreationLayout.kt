package com.uniccomj.jivana.presentation.habitcreate

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.theme.JivanaSpacing

@Composable
internal fun HabitCreationLayout(
    scroll: ScrollState,
    onBack: () -> Unit,
    backEnabled: Boolean,
    backModifier: Modifier,
    action: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    BoxWithConstraints(
        Modifier.fillMaxSize().imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val inlineAction = maxHeight < 360.dp
        Column(Modifier.widthIn(max = JivanaSpacing.ContentMaxWidth).fillMaxSize()) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll),
                verticalArrangement = Arrangement.spacedBy(JivanaSpacing.Large)
            ) {
                HabitCreationHeader(onBack, backEnabled, backModifier)
                Column(
                    Modifier.padding(horizontal = JivanaSpacing.Large),
                    verticalArrangement = Arrangement.spacedBy(JivanaSpacing.Large),
                    content = content
                )
                if (inlineAction) HabitCreationActions(action)
            }
            if (!inlineAction) HabitCreationActions(action)
        }
    }
}

@Composable
private fun HabitCreationHeader(onBack: () -> Unit, enabled: Boolean, modifier: Modifier) {
    Box(
        Modifier.fillMaxWidth().padding(horizontal = JivanaSpacing.Large)
            .padding(top = JivanaSpacing.Small).heightIn(min = JivanaSpacing.TouchTarget),
        contentAlignment = Alignment.Center
    ) {
        Text(
            stringResource(R.string.habit_create_title),
            Modifier.padding(horizontal = 56.dp).semantics { heading() },
            style = MaterialTheme.typography.titleLarge
        )
        Surface(
            onClick = onBack,
            enabled = enabled,
            modifier = modifier.align(Alignment.CenterStart).size(JivanaSpacing.TouchTarget),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painterResource(R.drawable.ic_nav_back),
                    stringResource(R.string.habit_creation_back),
                    modifier = Modifier.size(24.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun HabitCreationActions(action: @Composable () -> Unit) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Box(
        Modifier.fillMaxWidth().padding(
            horizontal = JivanaSpacing.Large,
            vertical = JivanaSpacing.Small
        )
    ) {
        action()
    }
}

@Composable
internal fun HabitIconTile(
    @DrawableRes icon: Int,
    background: Color,
    modifier: Modifier = Modifier
) {
    Surface(modifier.size(44.dp), RoundedCornerShape(14.dp), color = background) {
        Box(contentAlignment = Alignment.Center) {
            Image(painterResource(icon), null, Modifier.size(32.dp))
        }
    }
}

@Composable
internal fun HabitChevron(rotation: Float) {
    Icon(
        painterResource(R.drawable.ic_nav_back),
        null,
        Modifier.size(24.dp).rotate(rotation),
        tint = MaterialTheme.colorScheme.primary
    )
}

internal const val ChevronForward = 180f
