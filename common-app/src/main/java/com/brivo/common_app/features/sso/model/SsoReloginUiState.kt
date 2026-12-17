package com.brivo.common_app.features.sso.model

import com.brivo.sdk.onair.model.BrivoSsoConnection

/**
 * State for the `sso-required` re-login CTA.
 *
 * @property launchUrl Consume-once: once non-null the host launches a Custom Tab and clears it.
 */
data class SsoReloginUiState(
    val status: SsoReloginStatus = SsoReloginStatus.Idle,
    val launchUrl: String? = null
)

sealed interface SsoReloginStatus {
    /** No re-login in flight; the CTA is enabled. */
    data object Idle : SsoReloginStatus

    /** A `getSsoDetails` or `getSsoAuthUrl` call is in flight; the CTA ignores re-entry. */
    data object Loading : SsoReloginStatus

    /** More than one SSO connection was returned (`DEC-011`); show the brand-keyed picker. */
    data class Choosing(val connections: List<BrivoSsoConnection>) : SsoReloginStatus

    /** `getSsoDetails` / `getSsoAuthUrl` failed, or no SSO connection is configured (`TC-031`). */
    data class Error(val message: String) : SsoReloginStatus
}
