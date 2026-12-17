package com.brivo.common_app.features.home.model

import com.brivo.sdk.onair.model.BrivoOnairPass
import com.brivo.sdk.onair.model.NonActivePassInfo
import com.brivo.sdk.onair.model.PassState

data class BrivoOnairPassUIModel(
    val passId: String,
    val accountId: Long,
    val accountName: String,
    val firstName: String,
    val lastName: String,
    val accessToken: String?,
    val refreshToken: String,
    val sites: List<BrivoSiteUIModel> = emptyList(),
    val hasAllegionBleCredentials: Boolean,
    val hasHidOrigoMobilePass: Boolean,
    val hidOrigoWalletPassEnabled: Boolean,
    val hasBrivoWalletPass: Boolean,
    val dormakabaMobilePassEnabled: Boolean,
    val state: PassState = PassState.ACTIVE,
    /** Mirrors [BrivoOnairPass.nonActiveInfo] — non-null for a suspended/sso-required/unknown pass. */
    val nonActiveInfo: NonActivePassInfo? = null
) {
    /** Derived from [state] to mirror [BrivoOnairPass.isPassActive]. */
    val isPassActive: Boolean = state == PassState.ACTIVE
}

fun BrivoOnairPass.toBrivoOnairPassUIModel() =
    BrivoOnairPassUIModel(
        passId = this.pass,
        accountId = this.accountId,
        accountName = this.accountName,
        firstName = this.firstName,
        lastName = this.lastName,
        accessToken = this.brivoOnairPassCredentials.tokens.accessToken,
        refreshToken = this.brivoOnairPassCredentials.tokens.refreshToken ?: "",
        sites = this.sites.map { site -> site.toBrivoSiteUIModel() },
        hasAllegionBleCredentials = this.hasAllegionBleCredentials,
        hasHidOrigoMobilePass = this.hasHidOrigoMobilePass,
        hidOrigoWalletPassEnabled = this.hidOrigoWalletPassEnabled,
        hasBrivoWalletPass = this.hasBrivoWalletPass,
        dormakabaMobilePassEnabled = this.dormakabaMobilePassEnabled,
        state = this.state,
        nonActiveInfo = this.nonActiveInfo
    )
