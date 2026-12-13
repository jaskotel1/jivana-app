package com.uniccomj.jivana.presentation.habitcreate

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.PrimaryButton
import com.uniccomj.jivana.core.ui.components.SecondaryButton
import com.uniccomj.jivana.core.ui.theme.JivanaSpacing

@Composable
internal fun HabitCatalogScreen(
    expandedCategory: String?,
    onCategoryClick: (String) -> Unit,
    onTemplateClick: (HabitTemplate, String, String) -> Unit,
    onCustomClick: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().wrapContentWidth().widthIn(
            max = JivanaSpacing.ContentMaxWidth
        ).verticalScroll(
            rememberScrollState()
        ).padding(JivanaSpacing.Large),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            stringResource(R.string.habit_catalog_title),
            style = MaterialTheme.typography.headlineSmall
        )
        PrimaryButton(
            label = stringResource(R.string.habit_catalog_custom),
            onClick = onCustomClick,
            modifier = Modifier.fillMaxWidth().testTag("habit_catalog_custom")
        )
        for (category in HabitCatalog) {
            SecondaryButton(
                label = stringResource(category.title),
                onClick = { onCategoryClick(category.id) },
                modifier = Modifier.fillMaxWidth().testTag("habit_category_${category.id}")
            )
            if (expandedCategory == category.id) {
                for (template in category.templates) {
                    val name = stringResource(template.name)
                    val description = template.description?.let { stringResource(it) }.orEmpty()
                    SecondaryButton(
                        label = name,
                        textOnly = true,
                        onClick = { onTemplateClick(template, name, description) },
                        modifier = Modifier.fillMaxWidth().testTag("habit_template_${template.id}")
                    )
                }
            }
        }
        SecondaryButton(
            label = stringResource(R.string.habit_cancel),
            onClick = onBack,
            textOnly = true,
            modifier = Modifier.testTag("habit_catalog_cancel")
        )
    }
}
