package network.mysterium.provider.ui.screens.nodeui

import android.net.Uri
import network.mysterium.provider.core.UIEffect
import network.mysterium.provider.core.UIEvent
import network.mysterium.provider.core.UIState

sealed class NodeUI {
    sealed class Event : UIEvent {
        object Load : Event()
        data class SetReloadCallback(val reload: () -> Unit) : Event()
        data class UrlLoaded(val url: Uri) : Event()
        data class UpdatePassword(val value: String) : Event()
        data class UpdateRepeatedPassword(val value: String) : Event()
        object ResetPassword : Event()
        object ScreenLockConfirmed : Event()
        object CancelResetPassword : Event()
    }

    data class State(
        val url: String,
        val reload: () -> Unit,
        val isRegistered: Boolean,
        val ignoredUrls: List<String>,
        val resetPassword: ResetPassword?,
    ) : UIState

    data class ResetPassword(
        val password: String = "",
        val repeated: String = "",
        val error: PasswordError? = null,
    )

    enum class PasswordError { TOO_SHORT, TOO_LONG, DO_NOT_MATCH, NOT_CHANGED }

    sealed class Effect : UIEffect {
        object ConfirmScreenLock : Effect()
        object PasswordChanged : Effect()
    }
}
