package com.brivo.common_app.domain.usecases

import com.brivo.common_app.model.DomainState
import com.brivo.common_app.repository.BrivoMobileSDKRepository
import com.brivo.sdk.onair.model.BrivoSsoAuthUrlResponse
import com.brivo.sdk.onair.model.BrivoTokens
import javax.inject.Inject

class GetSsoAuthUrlUseCase @Inject constructor(
    private val brivoSdkMobileRepository: BrivoMobileSDKRepository
) {
    suspend fun execute(
        tokens: BrivoTokens,
        connectionId: String,
        passId: String
    ): DomainState<BrivoSsoAuthUrlResponse> =
        brivoSdkMobileRepository.getSsoAuthUrl(tokens, connectionId, passId)
}
