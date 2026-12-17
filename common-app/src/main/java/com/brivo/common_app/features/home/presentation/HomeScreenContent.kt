package com.brivo.common_app.features.home.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.brivo.common_app.R
import com.brivo.common_app.TestTags
import com.brivo.common_app.features.home.model.BrivoOnairPassUIModel
import com.brivo.common_app.features.home.model.BrivoSiteUIModel
import com.brivo.common_app.features.home.model.PassDetailsBottomSheetUIModel
import com.brivo.sdk.onair.model.NonActivePassInfo
import com.brivo.sdk.onair.model.PassState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterialApi::class)
@Composable
fun PassesList(
    loading: Boolean,
    refreshing: Boolean,
    passes: List<BrivoOnairPassUIModel>,
    shouldShowBottomSheet: Boolean,
    passDetailsBottomSheetUIModel: PassDetailsBottomSheetUIModel,
    onSitePressed: (String, String) -> Unit,
    onRefresh: () -> Unit,
    onInfoButtonClicked: () -> Unit,
    onUpdateBottomSheetInformation: (Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onDismissBottomSheet: () -> Unit,
    // Plain callback, not a ViewModel: keeps this composable Hilt-free. Owned by each HomeScreen.
    onSsoReloginPressed: (BrivoOnairPassUIModel) -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    if (passes.isEmpty() && !loading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                textAlign = TextAlign.Center,
                text = stringResource(id = R.string.home_sites_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        val pullToRefreshState = rememberPullRefreshState(
            refreshing = refreshing,
            onRefresh = onRefresh
        )

        Box(
            contentAlignment = Alignment.BottomCenter,
            modifier = Modifier
                .clipToBounds()
                .pullRefresh(pullToRefreshState)
        ) {
            LazyColumn(
                modifier = Modifier
                    .testTag(TestTags.PASSES_LIST)
                    .windowInsetsPadding(
                        insets = WindowInsets.navigationBars
                    ),
                contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                itemsIndexed(passes) { _, pass ->
                    Column {
                        MobilePassHeader(
                            pass = pass,
                            onClick = { hasAllegionBleCredentials, hasHidOrigoMobilePass, hidOrigoWalletPassEnabled, hasBrivoWalletPass, dormakabaMobilePassEnabled ->
                                onInfoButtonClicked()
                                onUpdateBottomSheetInformation(hasAllegionBleCredentials, hasHidOrigoMobilePass, hidOrigoWalletPassEnabled, hasBrivoWalletPass, dormakabaMobilePassEnabled)
                            }
                        )
                        MobilePassChild(
                            pass = pass,
                            onSitePressed = onSitePressed,
                            onSsoReloginPressed = onSsoReloginPressed,
                            modifier = Modifier.testTag(TestTags.PASSES_LIST_ITEM)
                        )
                    }
                }
            }
            PassDetailsBottomSheet(
                shouldShowBottomSheet = shouldShowBottomSheet,
                passDetailsBottomSheetUIModel = passDetailsBottomSheetUIModel,
                sheetState = sheetState,
                onDismissRequest = onDismissBottomSheet
            )
            PullRefreshIndicator(
                refreshing = refreshing,
                state = pullToRefreshState,
                modifier = Modifier.align(Alignment.TopCenter),
                contentColor = MaterialTheme.colorScheme.primary,
                backgroundColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PassDetailsBottomSheet(
    passDetailsBottomSheetUIModel: PassDetailsBottomSheetUIModel,
    shouldShowBottomSheet: Boolean,
    sheetState: SheetState,
    onDismissRequest: () -> Unit
) {
    if (shouldShowBottomSheet) {
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            sheetState = sheetState
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Pass Info Details",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.Top
            ) {
                Text(
                    text = "Brivo Wallet Pass Status: ${passDetailsBottomSheetUIModel.hasBrivoWalletPass}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Allegion BLE Credentials Status: ${passDetailsBottomSheetUIModel.hasAllegionBleCredentials}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "HID-Origo Mobile Pass: ${passDetailsBottomSheetUIModel.hidOrigoWalletPassEnabled}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "HID-Origo Wallet Pass Status: ${passDetailsBottomSheetUIModel.hasHidOrigoMobilePass}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Dormakaba Mobile Pass Status: ${passDetailsBottomSheetUIModel.hasBrivoWalletPass}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}


@Composable
fun MobilePassHeader(
    pass: BrivoOnairPassUIModel,
    onClick: (Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = MaterialTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = stringResource(id = R.string.home_pass_id, pass.passId),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = stringResource(id = R.string.home_pass_account_id, pass.accountId),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = stringResource(id = R.string.home_pass_account_name, pass.accountName),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = stringResource(
                    id = R.string.home_pass_user_name,
                    pass.firstName,
                    pass.lastName
                ),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                style = MaterialTheme.typography.bodySmall
            )
        }

        IconButton(
            onClick = {
                onClick(
                    pass.hasAllegionBleCredentials,
                    pass.hasHidOrigoMobilePass,
                    pass.hidOrigoWalletPassEnabled,
                    pass.hasBrivoWalletPass,
                    pass.dormakabaMobilePassEnabled
                )
            },
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = "Pass details",
                tint = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
fun MobilePassChild(
    pass: BrivoOnairPassUIModel,
    onSitePressed: (String, String) -> Unit,
    modifier: Modifier = Modifier,
    onSsoReloginPressed: (BrivoOnairPassUIModel) -> Unit = {}
) {
    // Reference pattern for SDK integrators: a pass that is not ACTIVE (suspended / sso-required /
    // unknown) carries no bleCredential and no sites — the backend sends a reduced payload for
    // these states, so this pass's doors are hidden entirely (not merely disabled). We surface a
    // per-pass warning with the pass's identity, read from the dedicated NonActivePassInfo object.
    if (!pass.isPassActive) {
        PassStateWarning(
            state = pass.state,
            nonActiveInfo = pass.nonActiveInfo,
            onReloginPressed = { onSsoReloginPressed(pass) }
        )
    }

    if (pass.sites.isEmpty()) {
        Text(
            modifier = Modifier.padding(16.dp),
            text = stringResource(id = R.string.home_pass_no_sites),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            pass.sites.forEach { site ->
                // Doors are only actionable for a usable (ACTIVE) pass. In practice `pass.sites` is
                // already empty for suspended/sso-required/unknown (the backend's reduced payload
                // sends no sites at all, hiding doors entirely per DEC-015), so this branch only
                // renders for an ACTIVE pass; the isPassActive checks below are kept as a defensive
                // guard rather than relied upon to hide doors.
                val rowModifier = modifier
                    .fillMaxWidth()
                    .alpha(if (pass.isPassActive) 1f else 0.4f)
                    .shadow(1.dp, shape = MaterialTheme.shapes.small)
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small
                    )
                    .let { base ->
                        if (pass.isPassActive) {
                            base.clickable { onSitePressed(pass.passId, site.id) }
                        } else {
                            base
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 16.dp)

                Row(
                    modifier = rowModifier,
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        site.siteName,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = site.siteName,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}

/**
 * Sample-app warning shown for a non-usable pass. Demonstrates to SDK integrators how to react to
 * each [PassState]:
 *  - SUSPENDED: informational only; the pass recovers when the backend clears the suspension.
 *  - SSO_REQUIRED: shows a CTA that marks where an integrator triggers their own SSO re-login.
 *  - UNKNOWN / future: treated conservatively as not usable.
 *
 * [nonActiveInfo] is the cardholder identity carried by the backend's reduced non-active payload
 * (`BrivoOnairPass.nonActiveInfo` / [com.brivo.sdk.onair.model.NonActivePassInfo]) — shown here so
 * integrators see where to read it instead of the pass's own (unset) identity fields.
 *
 * [onReloginPressed] wires the reference [com.brivo.common_app.features.sso.presentation.SsoReloginViewModel].
 */
@Composable
fun PassStateWarning(
    state: PassState,
    nonActiveInfo: NonActivePassInfo? = null,
    onReloginPressed: () -> Unit = {}
) {
    val message = when (state) {
        PassState.SUSPENDED -> stringResource(id = R.string.home_pass_suspended_warning)
        PassState.SSO_REQUIRED -> stringResource(id = R.string.home_pass_sso_required_warning)
        else -> stringResource(id = R.string.home_pass_unavailable_warning)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.errorContainer)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onErrorContainer
        )
        if (nonActiveInfo != null) {
            val fullName = listOf(nonActiveInfo.firstName, nonActiveInfo.middleName, nonActiveInfo.lastName)
                .filter { it.isNotBlank() }
                .joinToString(" ")
            Text(
                text = stringResource(
                    id = R.string.home_pass_non_active_identity,
                    fullName,
                    nonActiveInfo.accountName
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
        if (state == PassState.SSO_REQUIRED) {
            Button(
                onClick = onReloginPressed
            ) {
                Text(text = stringResource(id = R.string.home_pass_sso_relogin_cta))
            }
        }
    }
}

// --- Previews: demonstrate how each PassState renders (no device or backend required) ---

private fun samplePass(state: PassState): BrivoOnairPassUIModel {
    val isActive = state == PassState.ACTIVE
    return BrivoOnairPassUIModel(
        passId = "pass-123",
        accountId = 42L,
        accountName = "Acme Corp",
        firstName = "Jane",
        lastName = "Doe",
        accessToken = "token",
        refreshToken = "refresh",
        // Mirrors the real backend contract (DEC-016): non-active passes carry no sites at all.
        sites = if (isActive) {
            listOf(
                BrivoSiteUIModel(id = "site-1", siteName = "Front Lobby"),
                BrivoSiteUIModel(id = "site-2", siteName = "Parking Garage")
            )
        } else {
            emptyList()
        },
        hasAllegionBleCredentials = false,
        hasHidOrigoMobilePass = false,
        hidOrigoWalletPassEnabled = false,
        hasBrivoWalletPass = false,
        dormakabaMobilePassEnabled = false,
        state = state,
        nonActiveInfo = if (isActive) {
            null
        } else {
            NonActivePassInfo(
                firstName = "Jane",
                middleName = "",
                lastName = "Doe",
                accountName = "Acme Corp"
            )
        }
    )
}

@Composable
private fun PassItemPreview(state: PassState) {
    MaterialTheme {
        Column {
            MobilePassHeader(pass = samplePass(state), onClick = { _, _, _, _, _ -> })
            MobilePassChild(pass = samplePass(state), onSitePressed = { _, _ -> })
        }
    }
}

@Preview(name = "Pass · ACTIVE (doors enabled)", showBackground = true)
@Composable
private fun ActivePassPreview() = PassItemPreview(PassState.ACTIVE)

@Preview(name = "Pass · SUSPENDED (doors disabled)", showBackground = true)
@Composable
private fun SuspendedPassPreview() = PassItemPreview(PassState.SUSPENDED)

@Preview(name = "Pass · SSO_REQUIRED (doors disabled + CTA)", showBackground = true)
@Composable
private fun SsoRequiredPassPreview() = PassItemPreview(PassState.SSO_REQUIRED)
