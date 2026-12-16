package com.wendev.canalguard.features.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.wendev.canalguard.ui.components.CanalGuardCard
import com.wendev.canalguard.ui.components.CanalGuardLogo
import com.wendev.canalguard.ui.components.CanalGuardMetaText
import com.wendev.canalguard.ui.components.CanalGuardPasswordField
import com.wendev.canalguard.ui.components.CanalGuardPrimaryButton
import com.wendev.canalguard.ui.components.CanalGuardTextField
import com.wendev.canalguard.ui.components.CanalGuardTitleText
import com.wendev.canalguard.ui.previews.PreviewSurface
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.canalGuardColors

@Composable
public fun SignInScreen(
    configured: Boolean,
    message: String?,
    onSignIn: (String, String) -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val colors = MaterialTheme.canalGuardColors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.paper),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(CanalGuardSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                CanalGuardLogo()
            }
            CanalGuardCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.md),
                ) {
                    CanalGuardTitleText(
                        text = "Sign in to continue",
                        color = colors.ink,
                    )
                    CanalGuardMetaText(
                        text = "Use the worker account provided by your supervisor.",
                        color = colors.inkMuted,
                    )
                    if (!configured) {
                        CanalGuardMetaText(
                            text = "Firebase is not configured for this build.",
                            color = colors.severe,
                        )
                    }
                    CanalGuardTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = "Email",
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isLoading,
                        singleLine = true,
                    )
                    CanalGuardPasswordField(
                        value = password,
                        onValueChange = { password = it },
                        label = "Password",
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isLoading,
                    )
                    message?.let {
                        CanalGuardMetaText(
                            text = it,
                            color = colors.severe,
                        )
                    }
                    CanalGuardPrimaryButton(
                        text = "Sign in",
                        onClick = { onSignIn(email.trim(), password) },
                        enabled = configured && email.isNotBlank() && password.isNotBlank(),
                        loading = isLoading,
                    )
                }
            }
        }
    }
}

@Preview(name = "Sign in", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun SignInScreenPreview() {
    PreviewSurface {
        SignInScreen(
            configured = true,
            message = null,
            onSignIn = { _, _ -> },
        )
    }
}

@Preview(name = "Sign in – error", showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun SignInScreenErrorPreview() {
    PreviewSurface {
        SignInScreen(
            configured = false,
            message = "Could not sign in. Check your connection and credentials.",
            onSignIn = { _, _ -> },
        )
    }
}

@Preview(name = "Sign in — loading", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun SignInScreenLoadingPreview() {
    PreviewSurface {
        SignInScreen(
            configured = true,
            message = null,
            onSignIn = { _, _ -> },
            isLoading = true,
        )
    }
}
