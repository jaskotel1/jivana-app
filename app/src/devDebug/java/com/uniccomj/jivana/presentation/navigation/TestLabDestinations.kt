package com.uniccomj.jivana.presentation.navigation

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.dialog
import com.uniccomj.jivana.R
import com.uniccomj.jivana.devtestlab.LabPanel
import com.uniccomj.jivana.devtestlab.LabViewModel

private const val TestLabRoute = "dev/test-lab"

internal fun NavGraphBuilder.variantDevelopmentDestinations(
    navController: NavHostController,
    factory: ViewModelProvider.Factory?
) {
    dialog(
        TestLabRoute,
        dialogProperties = DialogProperties(
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) { entry ->
        val model: LabViewModel = viewModel(viewModelStoreOwner = entry, factory = factory)
        LabPanel(model, onClose = { navController.popBackStack() })
    }
}

@Composable
internal fun VariantDevelopmentHomeAction(navController: NavHostController, modifier: Modifier) {
    TextButton(
        onClick = { navController.navigate(TestLabRoute) { launchSingleTop = true } },
        modifier = modifier.testTag("test_lab_open")
    ) {
        Text(stringResource(R.string.lab_title))
    }
}
