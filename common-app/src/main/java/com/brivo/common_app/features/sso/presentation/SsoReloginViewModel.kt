package com.brivo.common_app.features.sso.presentation

import com.brivo.common_app.domain.usecases.GetSsoAuthUrlUseCase
import com.brivo.common_app.domain.usecases.GetSsoConnectionsUseCase
import com.brivo.common_app.features.home.model.BrivoOnairPassUIModel
import com.brivo.common_app.features.sso.model.SsoReloginStatus
import com.brivo.common_app.features.sso.model.SsoReloginUiState
import com.brivo.common_app.model.DomainState
import com.brivo.sdk.onair.model.BrivoSsoConnection
import com.brivo.sdk.onair.model.BrivoSsoDetailsResult
import com.brivo.sdk.onair.model.BrivoTokens
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

/**
 * Reference implementation for the `sso-required` re-login CTA.
 *
 * Resolves the user's SSO connections; one auto-launches its Auth0 URL, more than one opens a
 * picker for [onConnectionSelected]. Failures leave the pass untouched and open no browser.
 */
@HiltViewModel
class SsoReloginViewModel @Inject constructor(
    private val getSsoConnectionsUseCase: GetSsoConnectionsUseCase,
    private val getSsoAuthUrlUseCase: GetSsoAuthUrlUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(SsoReloginUiState())
    val state: StateFlow<SsoReloginUiState> = _state

    /** The tokens of the pass currently being re-logged in, kept for [onConnectionSelected]. */
    private var pendingTokens: BrivoTokens? = null

    /** The passId of the pass currently being re-logged in, kept for [onConnectionSelected]. */
    private var pendingPassId: String? = null

    fun onReloginPressed(pass: BrivoOnairPassUIModel) {
        // Re-entrancy guard: ignore a second tap while a call is already in flight.
        if (_state.value.status is SsoReloginStatus.Loading) return

        val tokens = BrivoTokens(pass.accessToken, pass.refreshToken)
        pendingTokens = tokens
        pendingPassId = pass.passId
        _state.update { it.copy(status = SsoReloginStatus.Loading) }

        viewModelScope.launch {
            when (val result = getSsoConnectionsUseCase.execute(tokens)) {
                is DomainState.Success -> onConnectionsResolved(result.data)
                is DomainState.Failed -> _state.update {
                    it.copy(status = SsoReloginStatus.Error(result.error))
                }
            }
        }
    }

    private fun onConnectionsResolved(result: BrivoSsoDetailsResult) {
        when (result) {
            is BrivoSsoDetailsResult.NoConnections -> _state.update {
                it.copy(status = SsoReloginStatus.Error(NO_CONNECTIONS_MESSAGE))
            }

            is BrivoSsoDetailsResult.Connections -> {
                val connections = result.connections
                if (connections.size == 1) {
                    resolveAuthUrl(connections.first())
                } else {
                    _state.update { it.copy(status = SsoReloginStatus.Choosing(connections)) }
                }
            }
        }
    }

    fun onConnectionSelected(connection: BrivoSsoConnection) {
        if (_state.value.status is SsoReloginStatus.Loading) return
        resolveAuthUrl(connection)
    }

    private fun resolveAuthUrl(connection: BrivoSsoConnection) {
        val tokens = pendingTokens ?: return
        val passId = pendingPassId ?: return
        _state.update { it.copy(status = SsoReloginStatus.Loading) }

        viewModelScope.launch {
            when (val result = getSsoAuthUrlUseCase.execute(tokens, connection.connectionId, passId)) {
                is DomainState.Success -> _state.update {
                    it.copy(status = SsoReloginStatus.Idle, launchUrl = result.data.url)
                }

                is DomainState.Failed -> _state.update {
                    it.copy(status = SsoReloginStatus.Error(result.error))
                }
            }
        }
    }

    /** The picker/error sheet was dismissed without completing; no call was in flight (`TC-039`). */
    fun onDismiss() {
        pendingTokens = null
        pendingPassId = null
        _state.update { it.copy(status = SsoReloginStatus.Idle) }
    }

    fun onErrorDismissed() {
        _state.update { it.copy(status = SsoReloginStatus.Idle) }
    }

    /** The host has launched the Custom Tab for [SsoReloginUiState.launchUrl]; clear it. */
    fun onLaunchConsumed() {
        _state.update { it.copy(launchUrl = null) }
    }

    /** The host had no browser/Custom Tab handler available to open [SsoReloginUiState.launchUrl]. */
    fun onLaunchFailed() {
        _state.update { it.copy(status = SsoReloginStatus.Error(NO_BROWSER_MESSAGE)) }
    }

    private companion object {
        const val NO_CONNECTIONS_MESSAGE =
            "No SSO provider is configured for this account. Contact your administrator."
        const val NO_BROWSER_MESSAGE =
            "No browser is available on this device to complete SSO login."
    }
}
