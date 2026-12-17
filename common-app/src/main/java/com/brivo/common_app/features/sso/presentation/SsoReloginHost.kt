package com.brivo.common_app.features.sso.presentation

// AlertMessageDialog is in the default package (no package declaration in its own file).
import AlertMessageDialog
import android.net.Uri
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brivo.common_app.R
import com.brivo.common_app.features.sso.model.SsoReloginStatus
import com.brivo.sdk.onair.model.BrivoSsoConnection

/**
 * Reference host for the `sso-required` re-login CTA: renders the connection picker, an embedded
 * WebView for the Auth0 login, or the error dialog. Hosted once per screen (see each sample's
 * `HomeScreen`), not inside the Hilt-free `PassesList`/`HomeScreenContent`.
 *
 * A WebView (not a Custom Tab) is used because `GET v1/bmp-sso/auth` has no `redirect_uri`
 * parameter - the redirect is fixed server-side to BMP's own `brivopass://connect` /
 * `https://.../brivopass/connect`, which this sample has no registered claim on. Watching
 * navigation inside an owned WebView lets it detect that same redirect without needing an
 * intent-filter. This is a sample-only trade-off (WebView-based OAuth is not acceptable in the
 * production BMP app).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SsoReloginHost(
    onLaunched: () -> Unit,
    viewModel: SsoReloginViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    state.launchUrl?.let { url ->
        SsoLoginWebViewDialog(
            url = url,
            onRedirected = {
                viewModel.onLaunchConsumed()
                onLaunched()
            },
            onError = viewModel::onLaunchFailed,
            onDismissRequest = viewModel::onLaunchConsumed
        )
    }

    when (val status = state.status) {
        is SsoReloginStatus.Choosing -> {
            SsoConnectionPicker(
                connections = status.connections,
                onConnectionSelected = viewModel::onConnectionSelected,
                onDismissRequest = viewModel::onDismiss
            )
        }

        is SsoReloginStatus.Error -> {
            AlertMessageDialog(
                message = status.message,
                onDialogClosed = viewModel::onErrorDismissed
            )
        }

        SsoReloginStatus.Idle, SsoReloginStatus.Loading -> Unit
    }
}

/** True once the WebView reaches BMP's SSO redirect (`brivopass://connect` or its https App Link). */
private fun isSsoRedirect(uri: Uri): Boolean =
    uri.scheme == "brivopass" || uri.path?.contains("/brivopass/connect") == true

@Composable
private fun SsoLoginWebViewDialog(
    url: String,
    onRedirected: () -> Unit,
    onError: () -> Unit,
    onDismissRequest: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView,
                            request: WebResourceRequest
                        ): Boolean {
                            if (isSsoRedirect(request.url)) {
                                onRedirected()
                                return true
                            }
                            return false
                        }

                        override fun onReceivedError(
                            view: WebView,
                            request: WebResourceRequest,
                            error: WebResourceError
                        ) {
                            if (request.isForMainFrame) onError()
                        }
                    }
                    loadUrl(url)
                }
            }
        )
    }
}

/** Connection picker: brand as the primary label, connectionId as the subtitle. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SsoConnectionPicker(
    connections: List<BrivoSsoConnection>,
    onConnectionSelected: (BrivoSsoConnection) -> Unit,
    onDismissRequest: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(id = R.string.sso_relogin_picker_title),
                style = MaterialTheme.typography.titleMedium
            )
            LazyColumn {
                items(connections) { connection ->
                    ListItem(
                        headlineContent = { Text(connection.brand) },
                        supportingContent = { Text(connection.connectionId) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onConnectionSelected(connection) }
                    )
                }
            }
        }
    }
}

@Preview(name = "SSO re-login · connection picker", showBackground = true)
@Composable
private fun SsoConnectionPickerPreview() {
    MaterialTheme {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.sso_relogin_picker_title),
                style = MaterialTheme.typography.titleMedium
            )
            listOf(
                BrivoSsoConnection("acme-corp-okta", "OKTA"),
                BrivoSsoConnection("acme-corp-entra", "entra"),
                BrivoSsoConnection("acme-corp-google", "GOOGLE")
            ).forEach { connection ->
                ListItem(
                    headlineContent = { Text(connection.brand) },
                    supportingContent = { Text(connection.connectionId) }
                )
            }
        }
    }
}

@Preview(name = "SSO re-login · error (e.g. no provider configured)", showBackground = true)
@Composable
private fun SsoReloginErrorPreview() {
    MaterialTheme {
        AlertMessageDialog(
            message = "No SSO provider is configured for this account. Contact your administrator.",
            onDialogClosed = {}
        )
    }
}
