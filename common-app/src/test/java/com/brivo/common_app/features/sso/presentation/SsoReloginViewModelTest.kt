package com.brivo.common_app.features.sso.presentation

import com.brivo.common_app.domain.usecases.GetSsoAuthUrlUseCase
import com.brivo.common_app.domain.usecases.GetSsoConnectionsUseCase
import com.brivo.common_app.features.home.model.BrivoOnairPassUIModel
import com.brivo.common_app.features.sso.model.SsoReloginStatus
import com.brivo.common_app.model.DomainState
import com.brivo.sdk.onair.model.BrivoSsoAuthUrlResponse
import com.brivo.sdk.onair.model.BrivoSsoConnection
import com.brivo.sdk.onair.model.BrivoSsoDetailsResult
import com.brivo.sdk.onair.model.BrivoTokens
import io.mockk.Called
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SsoReloginViewModelTest {

    private val getSsoConnectionsUseCase = mockk<GetSsoConnectionsUseCase>()
    private val getSsoAuthUrlUseCase = mockk<GetSsoAuthUrlUseCase>()

    private lateinit var viewModel: SsoReloginViewModel

    private val pass = BrivoOnairPassUIModel(
        passId = "pass-1",
        accountId = 1,
        accountName = "Acme",
        firstName = "Ada",
        lastName = "Lovelace",
        accessToken = "access-token",
        refreshToken = "refresh-token",
        hasAllegionBleCredentials = false,
        hasHidOrigoMobilePass = false,
        hidOrigoWalletPassEnabled = false,
        hasBrivoWalletPass = false,
        dormakabaMobilePassEnabled = false
    )
    private val expectedTokens = BrivoTokens("access-token", "refresh-token")

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = SsoReloginViewModel(getSsoConnectionsUseCase, getSsoAuthUrlUseCase)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `given a single connection when onReloginPressed then auto-resolves the auth url without a picker`() = runTest {
        val connection = BrivoSsoConnection("acme-corp-okta", "OKTA")
        coEvery { getSsoConnectionsUseCase.execute(expectedTokens) } returns
            DomainState.Success(BrivoSsoDetailsResult.Connections(listOf(connection)))
        coEvery { getSsoAuthUrlUseCase.execute(expectedTokens, "acme-corp-okta", "pass-1") } returns
            DomainState.Success(BrivoSsoAuthUrlResponse("https://auth0.example.com/authorize"))

        viewModel.onReloginPressed(pass)

        val state = viewModel.state.value
        assertEquals(SsoReloginStatus.Idle, state.status)
        assertEquals("https://auth0.example.com/authorize", state.launchUrl)
    }

    @Test
    fun `given multiple connections when onReloginPressed then opens the picker without fetching an auth url`() = runTest {
        val connections = listOf(
            BrivoSsoConnection("acme-corp-okta", "OKTA"),
            BrivoSsoConnection("acme-corp-entra", "entra")
        )
        coEvery { getSsoConnectionsUseCase.execute(expectedTokens) } returns
            DomainState.Success(BrivoSsoDetailsResult.Connections(connections))

        viewModel.onReloginPressed(pass)

        val status = viewModel.state.value.status
        assertTrue(status is SsoReloginStatus.Choosing)
        assertEquals(connections, (status as SsoReloginStatus.Choosing).connections)
        coVerify(exactly = 0) { getSsoAuthUrlUseCase.execute(expectedTokens, "acme-corp-okta", "pass-1") }
        coVerify(exactly = 0) { getSsoAuthUrlUseCase.execute(expectedTokens, "acme-corp-entra", "pass-1") }
    }

    @Test
    fun `given a picker choice when onConnectionSelected then resolves the auth url for that connection`() = runTest {
        val connections = listOf(
            BrivoSsoConnection("acme-corp-okta", "OKTA"),
            BrivoSsoConnection("acme-corp-entra", "entra")
        )
        coEvery { getSsoConnectionsUseCase.execute(expectedTokens) } returns
            DomainState.Success(BrivoSsoDetailsResult.Connections(connections))
        coEvery { getSsoAuthUrlUseCase.execute(expectedTokens, "acme-corp-entra", "pass-1") } returns
            DomainState.Success(BrivoSsoAuthUrlResponse("https://auth0.example.com/entra"))
        viewModel.onReloginPressed(pass)

        viewModel.onConnectionSelected(connections[1])

        val state = viewModel.state.value
        assertEquals("https://auth0.example.com/entra", state.launchUrl)
        assertEquals(SsoReloginStatus.Idle, state.status)
    }

    @Test
    fun `given no SSO connections when onReloginPressed then shows a dedicated error and never fetches an auth url`() = runTest {
        coEvery { getSsoConnectionsUseCase.execute(expectedTokens) } returns
            DomainState.Success(BrivoSsoDetailsResult.NoConnections)

        viewModel.onReloginPressed(pass)

        assertTrue(viewModel.state.value.status is SsoReloginStatus.Error)
        assertNull(viewModel.state.value.launchUrl)
        coVerify { getSsoAuthUrlUseCase wasNot Called }
    }

    @Test
    fun `given getSsoDetails fails when onReloginPressed then shows the error and never opens a browser`() = runTest {
        coEvery { getSsoConnectionsUseCase.execute(expectedTokens) } returns
            DomainState.Failed("network error", 500)

        viewModel.onReloginPressed(pass)

        val state = viewModel.state.value
        assertTrue(state.status is SsoReloginStatus.Error)
        assertEquals("network error", (state.status as SsoReloginStatus.Error).message)
        assertNull(state.launchUrl)
        coVerify { getSsoAuthUrlUseCase wasNot Called }
    }

    @Test
    fun `given getSsoAuthUrl fails when resolving then shows the error and leaves no launch url`() = runTest {
        val connection = BrivoSsoConnection("acme-corp-okta", "OKTA")
        coEvery { getSsoConnectionsUseCase.execute(expectedTokens) } returns
            DomainState.Success(BrivoSsoDetailsResult.Connections(listOf(connection)))
        coEvery { getSsoAuthUrlUseCase.execute(expectedTokens, "acme-corp-okta", "pass-1") } returns
            DomainState.Failed("invalid connection", 400)

        viewModel.onReloginPressed(pass)

        val state = viewModel.state.value
        assertTrue(state.status is SsoReloginStatus.Error)
        assertNull(state.launchUrl)
    }

    @Test
    fun `given a re-login already in flight when onReloginPressed is tapped again then it is ignored`() = runTest {
        // getSsoDetails never resolves in this test, so status stays Loading the whole time.
        coEvery { getSsoConnectionsUseCase.execute(expectedTokens) } coAnswers {
            awaitCancellation()
        }

        viewModel.onReloginPressed(pass)
        assertEquals(SsoReloginStatus.Loading, viewModel.state.value.status)

        viewModel.onReloginPressed(pass)

        coVerify(exactly = 1) { getSsoConnectionsUseCase.execute(expectedTokens) }
    }

    @Test
    fun `given a connection resolution already in flight when onConnectionSelected is tapped again then it is ignored`() = runTest {
        val connections = listOf(BrivoSsoConnection("a", "OKTA"), BrivoSsoConnection("b", "GOOGLE"))
        coEvery { getSsoConnectionsUseCase.execute(expectedTokens) } returns
            DomainState.Success(BrivoSsoDetailsResult.Connections(connections))
        // getSsoAuthUrl never resolves in this test, so status stays Loading the whole time.
        coEvery { getSsoAuthUrlUseCase.execute(expectedTokens, "a", "pass-1") } coAnswers {
            awaitCancellation()
        }
        viewModel.onReloginPressed(pass)

        viewModel.onConnectionSelected(connections[0])
        assertEquals(SsoReloginStatus.Loading, viewModel.state.value.status)
        viewModel.onConnectionSelected(connections[1])

        coVerify(exactly = 1) { getSsoAuthUrlUseCase.execute(expectedTokens, "a", "pass-1") }
        coVerify(exactly = 0) { getSsoAuthUrlUseCase.execute(expectedTokens, "b", "pass-1") }
    }

    @Test
    fun `given the picker is dismissed when onDismiss then status resets to idle with no pending call`() = runTest {
        val connections = listOf(BrivoSsoConnection("a", "OKTA"), BrivoSsoConnection("b", "GOOGLE"))
        coEvery { getSsoConnectionsUseCase.execute(expectedTokens) } returns
            DomainState.Success(BrivoSsoDetailsResult.Connections(connections))
        viewModel.onReloginPressed(pass)

        viewModel.onDismiss()

        assertEquals(SsoReloginStatus.Idle, viewModel.state.value.status)
        // No pending selection after dismiss; a stray select must not resolve a url.
        viewModel.onConnectionSelected(connections[0])
        coVerify { getSsoAuthUrlUseCase wasNot Called }
    }

    @Test
    fun `given the host could not launch a browser when onLaunchFailed then shows an error and clears the launch url`() = runTest {
        val connection = BrivoSsoConnection("acme-corp-okta", "OKTA")
        coEvery { getSsoConnectionsUseCase.execute(expectedTokens) } returns
            DomainState.Success(BrivoSsoDetailsResult.Connections(listOf(connection)))
        coEvery { getSsoAuthUrlUseCase.execute(expectedTokens, "acme-corp-okta", "pass-1") } returns
            DomainState.Success(BrivoSsoAuthUrlResponse("https://auth0.example.com/authorize"))
        viewModel.onReloginPressed(pass)
        assertEquals("https://auth0.example.com/authorize", viewModel.state.value.launchUrl)

        viewModel.onLaunchFailed()
        viewModel.onLaunchConsumed()

        val state = viewModel.state.value
        assertTrue(state.status is SsoReloginStatus.Error)
        assertNull(state.launchUrl)
    }
}
