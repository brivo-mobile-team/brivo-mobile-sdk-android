package com.brivo.common_app.domain.usecases

import com.brivo.common_app.model.DomainState
import com.brivo.common_app.repository.BrivoMobileSDKRepository
import com.brivo.sdk.onair.model.BrivoSsoDetailsResult
import com.brivo.sdk.onair.model.BrivoTokens
import javax.inject.Inject

class GetSsoConnectionsUseCase @Inject constructor(
    private val brivoSdkMobileRepository: BrivoMobileSDKRepository
) {
    suspend fun execute(tokens: BrivoTokens): DomainState<BrivoSsoDetailsResult> =
        brivoSdkMobileRepository.getSsoDetails(tokens)
}
