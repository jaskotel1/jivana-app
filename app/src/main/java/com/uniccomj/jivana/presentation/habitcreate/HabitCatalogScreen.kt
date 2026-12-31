package com.uniccomj.jivana.presentation.habitcreate

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.CardHeading
import com.uniccomj.jivana.core.ui.components.RaisedPrimaryButton
import com.uniccomj.jivana.core.ui.components.SecondaryButton
import com.uniccomj.jivana.core.ui.components.actionFocus
import com.uniccomj.jivana.core.ui.theme.JivanaSpacing

@Composable
internal fun HabitCatalogScreen(
    expandedCategory: String?,
    query: String,
    onQueryChange: (String) -> Unit,
    onCategoryClick: (String) -> Unit,
    onChoice: (HabitTemplate?) -> Unit,
    onBack: () -> Unit
) {
    val resources = LocalResources.current
    val groups = searchHabitCatalog(query) { resources.getString(it.name) }
    val searching = query.isNotBlank()
    val focus = LocalFocusManager.current
    val choose: (HabitTemplate?) -> Unit = {
        focus.clearFocus()
        onChoice(it)
    }
    HabitCreationLayout(
        scroll = rememberScrollState(),
        onBack = onBack,
        backEnabled = true,
        backModifier = Modifier.testTag("habit_catalog_cancel"),
        action = {
            RaisedPrimaryButton(
                label = stringResource(R.string.habit_catalog_custom),
                onClick = { choose(null) },
                modifier = Modifier.fillMaxWidth().testTag("habit_catalog_custom"),
                icon = R.drawable.ic_cozy_plus
            )
        }
    ) {
        Text(
            stringResource(R.string.habit_catalog_title),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineSmall
        )
        CatalogSearch(query, onQueryChange)
        if (groups.isEmpty()) {
            CatalogEmptyResults { onQueryChange("") }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(JivanaSpacing.Small)) {
                if (searching) {
                    CardHeading(stringResource(R.string.habit_catalog_results))
                    val count = groups.sumOf { it.templates.size }
                    Text(
                        pluralStringResource(R.plurals.habit_catalog_result_count, count, count),
                        Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                            .testTag("habit_catalog_result_count"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    CardHeading(stringResource(R.string.habit_catalog_categories))
                }
                groups.forEach { category ->
                    CatalogCategory(
                        category,
                        expanded = searching || expandedCategory == category.id,
                        searching = searching,
                        onToggle = { onCategoryClick(category.id) },
                        onTemplateClick = choose
                    )
                }
            }
        }
    }
}

@Composable
private fun CatalogSearch(query: String, onQueryChange: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth().testTag("habit_catalog_search"),
        label = { Text(stringResource(R.string.habit_catalog_search)) },
        leadingIcon = {
            Icon(painterResource(R.drawable.ic_catalog_search), null, tint = colors.primary)
        },
        trailingIcon = if (query.isEmpty()) {
            null
        } else {
            {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.testTag("habit_catalog_clear")
                ) {
                    Icon(
                        painterResource(R.drawable.ic_catalog_clear),
                        stringResource(R.string.habit_catalog_clear),
                        tint = colors.primary
                    )
                }
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        shape = MaterialTheme.shapes.medium,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.surfaceContainerLowest,
            unfocusedContainerColor = colors.surfaceContainerLowest
        )
    )
}

@Composable
private fun CatalogEmptyResults(onClear: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = JivanaSpacing.ExtraLarge)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(JivanaSpacing.Medium)
    ) {
        HabitIconTile(R.drawable.ic_progress_folder, MaterialTheme.colorScheme.primaryContainer)
        CardHeading(stringResource(R.string.habit_catalog_empty))
        Text(
            stringResource(R.string.habit_catalog_empty_hint),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        SecondaryButton(stringResource(R.string.habit_catalog_clear), onClear)
    }
}

@Composable
private fun CatalogCategory(
    category: HabitCategory,
    expanded: Boolean,
    searching: Boolean,
    onToggle: () -> Unit,
    onTemplateClick: (HabitTemplate) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainerLowest,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Column {
            CategoryHeader(category, expanded, searching, onToggle)
            if (expanded) {
                category.templates.forEach { template ->
                    HorizontalDivider(
                        Modifier.padding(horizontal = JivanaSpacing.Medium),
                        color = colors.outlineVariant
                    )
                    CatalogTemplate(template, searching) { onTemplateClick(template) }
                }
            }
        }
    }
}

@Composable
private fun CategoryHeader(
    category: HabitCategory,
    expanded: Boolean,
    searching: Boolean,
    onToggle: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val interactions = remember { MutableInteractionSource() }
    val status = stringResource(
        if (expanded) R.string.habit_category_expanded else R.string.habit_category_collapsed
    )
    val header = Modifier.fillMaxWidth().testTag("habit_category_${category.id}")
    val modifier = if (searching) {
        header.semantics(mergeDescendants = true) { heading() }
    } else {
        header.actionFocus(interactions).clickable(
            interactionSource = interactions,
            indication = ripple(),
            role = Role.Button,
            onClick = onToggle
        ).semantics {
            heading()
            stateDescription = status
        }
    }
    Row(
        modifier.padding(horizontal = JivanaSpacing.Medium, vertical = JivanaSpacing.Small),
        horizontalArrangement = Arrangement.spacedBy(JivanaSpacing.Medium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val tileColor = when (category.id) {
            "health" -> colors.secondaryContainer
            "growth" -> colors.tertiaryContainer
            else -> colors.primaryContainer
        }
        HabitIconTile(category.icon, tileColor)
        Column(Modifier.weight(1f)) {
            Text(stringResource(category.title), style = MaterialTheme.typography.titleMedium)
            val count = category.templates.size
            Text(
                pluralStringResource(
                    if (searching) {
                        R.plurals.habit_catalog_result_count
                    } else {
                        R.plurals.habit_catalog_suggestions
                    },
                    count,
                    count
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        }
        if (!searching) HabitChevron(if (expanded) ChevronUp else ChevronDown)
    }
}

@Composable
private fun CatalogTemplate(template: HabitTemplate, searching: Boolean, onClick: () -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    Row(
        Modifier.fillMaxWidth().testTag("habit_template_${template.id}")
            .actionFocus(interactions).clickable(
                interactionSource = interactions,
                indication = ripple(),
                role = Role.Button,
                onClick = onClick
            ).padding(horizontal = JivanaSpacing.Large, vertical = JivanaSpacing.Small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(template.name), style = MaterialTheme.typography.bodyLarge)
            if (searching) {
                val target = template.suggestedWeeklyTarget
                Text(
                    if (target == null) {
                        stringResource(R.string.habit_every_day)
                    } else {
                        pluralStringResource(R.plurals.habit_catalog_times_per_week, target, target)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        HabitChevron(ChevronForward)
    }
}

private const val ChevronUp = 90f
private const val ChevronDown = -90f
