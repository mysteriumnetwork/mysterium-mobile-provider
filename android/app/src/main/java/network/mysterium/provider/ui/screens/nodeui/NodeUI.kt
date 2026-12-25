package network.mysterium.provider.ui.screens.nodeui

import android.net.Uri
import network.mysterium.provider.core.UIEffect
import network.mysterium.provider.core.UIEvent
import network.mysterium.provider.core.UIState
import network.mysterium.provider.ui.navigation.NavigationDestination

sealed class NodeUI {
    sealed class Event : UIEvent {
        object Load : Event()
        data class SetReloadCallback(val reload: () -> Unit) : Event()
        data class UrlLoaded(val url: Uri) : Event()
        object ConfirmResetPassword : Event()
        object CancelResetPassword : Event()
    }

    data class State(
        val url: String,
        val reload: () -> Unit,
        val isRegistered: Boolean,
        val ignoredUrls: List<String>,
        val showResetPasswordConfirmation: Boolean,
    ) : UIState

    sealed class Effect : UIEffect {
        data class Navigation(val destination: NavigationDestination) : Effect()
    }
}
