package network.mysterium.provider.ui.screens.nodeui

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import network.mysterium.provider.Config
import network.mysterium.provider.R
import network.mysterium.provider.extensions.confirmScreenLockIntent
import network.mysterium.provider.ui.components.buttons.HomeButton
import network.mysterium.provider.ui.components.buttons.PrimaryTextButton
import network.mysterium.provider.ui.components.buttons.SettingsButton
import network.mysterium.provider.ui.components.content.LogoScreenContent
import network.mysterium.provider.ui.components.input.InputTextField
import network.mysterium.provider.ui.components.webview.ComposeWebView
import network.mysterium.provider.ui.navigation.NavigationDestination
import network.mysterium.provider.ui.navigation.params.NodeUiParam
import network.mysterium.provider.ui.theme.Paddings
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

    val context = LocalContext.current
    val resetPasswordTitle = stringResource(id = R.string.reset_password)
    val screenLock =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (it.resultCode == Activity.RESULT_OK) {
                viewModel.setEvent(NodeUI.Event.ScreenLockConfirmed)
            }
        }

    LaunchedEffect("NodeUI") {
        viewModel.effect.collect {
            when (it) {
                NodeUI.Effect.ConfirmScreenLock -> {
                    val intent = context.confirmScreenLockIntent(resetPasswordTitle)
                    if (intent != null) {
                        screenLock.launch(intent)
                    } else {
                        viewModel.setEvent(NodeUI.Event.ScreenLockConfirmed)
                    }
                }

                NodeUI.Effect.PasswordChanged -> {
                    Toast.makeText(context, R.string.password_changed, Toast.LENGTH_LONG).show()
                }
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

    state.resetPassword?.let {
        ResetPasswordDialog(form = it, onEvent = onEvent)
    }
}

@Composable
private fun ResetPasswordDialog(
    form: NodeUI.ResetPassword,
    onEvent: (NodeUI.Event) -> Unit
) {
    AlertDialog(
        title = {
            Text(
                text = stringResource(id = R.string.reset_password),
                style = TextStyles.header
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Paddings.default)
            ) {
                Text(
                    text = stringResource(id = R.string.reset_password_info),
                    style = TextStyles.body
                )
                PasswordField(
                    title = stringResource(id = R.string.new_password),
                    value = form.password,
                    onValueChange = {
                        onEvent(NodeUI.Event.UpdatePassword(it))
                    }
                )
                PasswordField(
                    title = stringResource(id = R.string.repeat_password),
                    value = form.repeated,
                    onValueChange = {
                        onEvent(NodeUI.Event.UpdateRepeatedPassword(it))
                    },
                    error = form.error?.let { passwordErrorText(it) }
                )
            }
        },
        containerColor = Color.White,
        confirmButton = {
            PrimaryTextButton(
                text = stringResource(id = R.string.reset),
                color = Color.Red
            ) {
                onEvent(NodeUI.Event.ResetPassword)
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

private val lineBreaks = Regex("[\\r\\n]")

@Composable
private fun PasswordField(
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    error: String? = null
) {
    InputTextField(
        modifier = Modifier.fillMaxWidth(),
        title = title,
        value = value,
        // The login page of NodeUI removes line breaks too
        onValueChange = { onValueChange(it.replace(lineBreaks, "")) },
        error = error,
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
    )
}

@Composable
private fun passwordErrorText(error: NodeUI.PasswordError) = when (error) {
    NodeUI.PasswordError.TOO_SHORT ->
        stringResource(id = R.string.password_too_short, Config.minPasswordLength)

    NodeUI.PasswordError.TOO_LONG -> stringResource(id = R.string.password_too_long)
    NodeUI.PasswordError.DO_NOT_MATCH -> stringResource(id = R.string.passwords_do_not_match)
    NodeUI.PasswordError.NOT_CHANGED -> stringResource(id = R.string.password_not_changed)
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
            resetPassword = null,
        ),
        onEvent = {},
        onNavigate = {}
    )
}
