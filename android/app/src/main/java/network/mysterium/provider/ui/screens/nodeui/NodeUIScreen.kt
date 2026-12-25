package network.mysterium.provider.ui.screens.nodeui

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import network.mysterium.provider.R
import network.mysterium.provider.extensions.confirmScreenLockIntent
import network.mysterium.provider.ui.components.buttons.HomeButton
import network.mysterium.provider.ui.components.buttons.PrimaryTextButton
import network.mysterium.provider.ui.components.buttons.SettingsButton
import network.mysterium.provider.ui.components.content.LogoScreenContent
import network.mysterium.provider.ui.components.webview.ComposeWebView
import network.mysterium.provider.ui.navigation.NavigationDestination
import network.mysterium.provider.ui.navigation.params.NodeUiParam
import network.mysterium.provider.ui.theme.TextStyles
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun NodeUIScreen(
    params: NodeUiParam? = null,
    viewModel: NodeUIViewModel = koinViewModel { parametersOf(params) },
    onNavigate: (NavigationDestination) -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(key1 = Unit) {
        viewModel.trackNodeUiOpened()
    }

    LaunchedEffect("NodeUI") {
        viewModel.effect.collect {
            when (it) {
                is NodeUI.Effect.Navigation -> onNavigate(it.destination)
            }
        }
    }

    NodeUIScreenContent(
        state = state,
        onEvent = {
            viewModel.setEvent(it)
        },
        onNavigate = onNavigate
    )
}

@Composable
private fun NodeUIScreenContent(
    state: NodeUI.State,
    onEvent: (NodeUI.Event) -> Unit,
    onNavigate: (NavigationDestination) -> Unit
) {

    LogoScreenContent(
        navLeading = {
            if (state.isRegistered) {
                HomeButton {
                    onNavigate(NavigationDestination.Home)
                }
            }
        },
        navTrailing = {
            if (state.isRegistered) {
                SettingsButton {
                    onNavigate(NavigationDestination.Settings())
                }
            }
        }
    ) {
        ComposeWebView(
            url = state.url,
            onReload = {
                onEvent(NodeUI.Event.SetReloadCallback(it))
            },
            onLoadUrl = {
                onEvent(NodeUI.Event.UrlLoaded(it))
            },
            ignoreUrls = state.ignoredUrls
        )
    }

    if (state.showResetPasswordConfirmation) {
        ConfirmResetPassword(onEvent = onEvent)
    }
}

@Composable
private fun ConfirmResetPassword(
    onEvent: (NodeUI.Event) -> Unit
) {
    val context = LocalContext.current
    val title = stringResource(id = R.string.reset_password)
    val screenLock =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (it.resultCode == Activity.RESULT_OK) {
                onEvent(NodeUI.Event.ConfirmResetPassword)
            }
        }

    AlertDialog(
        title = {
            Text(
                text = title,
                style = TextStyles.header
            )
        },
        text = {
            Text(
                text = stringResource(id = R.string.reset_password_confirmation),
                style = TextStyles.body
            )
        },
        containerColor = Color.White,
        confirmButton = {
            PrimaryTextButton(
                text = stringResource(id = R.string.reset),
                color = Color.Red
            ) {
                val intent = context.confirmScreenLockIntent(title)
                if (intent != null) {
                    screenLock.launch(intent)
                } else {
                    onEvent(NodeUI.Event.ConfirmResetPassword)
                }
            }
        },
        dismissButton = {
            PrimaryTextButton(text = stringResource(id = R.string.cancel)) {
                onEvent(NodeUI.Event.CancelResetPassword)
            }
        },
        onDismissRequest = {
            onEvent(NodeUI.Event.CancelResetPassword)
        }
    )
}

@Preview(showBackground = true)
@Composable
private fun NodeUIScreenContentPreview() {
    NodeUIScreenContent(
        state = NodeUI.State(
            url = "http://localhost:4449",
            reload = {},
            isRegistered = false,
            ignoredUrls = emptyList(),
            showResetPasswordConfirmation = false,
        ),
        onEvent = {},
        onNavigate = {}
    )
}
