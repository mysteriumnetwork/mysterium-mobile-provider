package network.mysterium.provider.ui.screens.nodeui

import android.content.Context
import android.content.Intent
import android.content.Intent.FLAG_ACTIVITY_NEW_TASK
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext
import network.mysterium.node.Node
import network.mysterium.node.analytics.NodeAnalytics
import network.mysterium.node.analytics.event.AnalyticsEvent
import network.mysterium.node.model.NodeIdentity
import network.mysterium.provider.Config
import network.mysterium.provider.DeeplinkPath
import network.mysterium.provider.core.CoreViewModel
import network.mysterium.provider.domain.DeeplinkRedirectionInteractor
import network.mysterium.provider.ui.navigation.params.NodeUiParam
import java.io.IOException

class NodeUIViewModel(
    private val params: NodeUiParam?,
    private val node: Node,
    private val context: Context,
    private val deeplinkRedirectionInteractor: DeeplinkRedirectionInteractor,
    private val analytics: NodeAnalytics,
) : CoreViewModel<NodeUI.Event, NodeUI.State, NodeUI.Effect>() {

    init {
        setEvent(NodeUI.Event.Load)
        observeIdentity()
    }

    override fun createInitialState(): NodeUI.State {
        return NodeUI.State(
            url = "",
            reload = {},
            isRegistered = false,
            ignoredUrls = listOf(
                Config.stripeRedirectUrl,
                Config.payPalRedirectUrl,
            ),
            resetPassword = null,
        )
    }

    override fun handleEvent(event: NodeUI.Event) {
        when (event) {
            NodeUI.Event.Load -> {
                setState {
                    copy(
                        url = when (params?.scheme) {
                            DeeplinkPath.Scheme.CLAIM -> node.nodeUIUrl + "/#/node-claim" + Config.deeplinkClaim.queryPath + params.parameter
                            DeeplinkPath.Scheme.SSO -> node.nodeUIUrl + "/#/auth-sso" + Config.deeplinkSSO.queryPath + params.parameter
                            DeeplinkPath.Scheme.CLICKBOARDING -> node.nodeUIUrl + "/#/" + Config.deepLinkOnboardingClicking.scheme.scheme + Config.deepLinkOnboardingClicking.queryPath + params.parameter
                            null -> node.nodeUIUrl
                        }
                    )
                }
            }

            is NodeUI.Event.UrlLoaded -> {
                handleUrl(event.url)
            }

            is NodeUI.Event.SetReloadCallback -> {
                setState { copy(reload = event.reload) }
            }

            is NodeUI.Event.UpdatePassword -> {
                setState { copy(resetPassword = resetPassword?.copy(password = event.value, error = null)) }
            }

            is NodeUI.Event.UpdateRepeatedPassword -> {
                setState { copy(resetPassword = resetPassword?.copy(repeated = event.value, error = null)) }
            }

            NodeUI.Event.ResetPassword -> {
                checkPassword()
            }

            NodeUI.Event.ScreenLockConfirmed -> {
                setPassword()
            }

            NodeUI.Event.CancelResetPassword -> {
                setState { copy(resetPassword = null) }
            }
        }
    }

    private fun redirectionUrlReplacement(url: String) {
        launch {
            val result = withContext(Dispatchers.IO) {
                deeplinkRedirectionInteractor.getDeeplinkRedirection(url)
            }
            context.startActivity(
                Intent(Intent.ACTION_VIEW).apply {
                    data = Uri.parse(result.link)
                    addFlags(FLAG_ACTIVITY_NEW_TASK)
                })
        }
    }

    private fun checkPassword() {
        val form = currentState.resetPassword ?: return
        val error = passwordError(form)
        if (error == null) {
            setEffect { NodeUI.Effect.ConfirmScreenLock }
        } else {
            setState { copy(resetPassword = form.copy(error = error)) }
        }
    }

    private fun passwordError(form: NodeUI.ResetPassword) = when {
        form.password.length < Config.minPasswordLength -> NodeUI.PasswordError.TOO_SHORT
        form.password.toByteArray().size > Config.maxPasswordBytes -> NodeUI.PasswordError.TOO_LONG
        form.password != form.repeated -> NodeUI.PasswordError.DO_NOT_MATCH
        else -> null
    }

    private fun setPassword() = launch {
        // The form could change while the screen lock was open
        val form = currentState.resetPassword?.takeIf { passwordError(it) == null } ?: return@launch
        setState { copy(resetPassword = null) }
        try {
            node.setPassword(form.password)
            setEffect { NodeUI.Effect.PasswordChanged }
        } catch (e: IOException) {
            Log.e("NodeUI", "Unable to change the password", e)
            setState { copy(resetPassword = form.copy(error = NodeUI.PasswordError.NOT_CHANGED)) }
        }
    }

    private fun observeIdentity() = launch {
        node.identity.collectLatest {
            setState { copy(isRegistered = it.status == NodeIdentity.Status.REGISTERED) }
        }
    }

    private fun handleUrl(url: Uri) {
        val path = url.toString()
        Log.d("NodeUI", "Url loaded: $path")
        val stringUrl = url.toString()
        when {
            stringUrl.contains(Config.redirectUriReplacement) -> redirectionUrlReplacement(stringUrl)
            path.startsWith(Config.forgotPasswordLink) -> {
                setState { copy(resetPassword = NodeUI.ResetPassword()) }
            }

            path.startsWith(Config.stripeRedirectUrl) || path.startsWith(Config.payPalRedirectUrl) -> {
                launch {
                    delay(3000)
                    currentState.reload()
                }
            }

            else -> {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW).apply {
                        data = url
                        addFlags(FLAG_ACTIVITY_NEW_TASK)
                    })
            }
        }
    }

    fun trackNodeUiOpened() {
        analytics.trackEvent(AnalyticsEvent.NodeUiOpenedEvent)
    }

}
