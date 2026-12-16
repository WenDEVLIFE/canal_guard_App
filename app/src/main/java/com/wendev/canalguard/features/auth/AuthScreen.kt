package com.wendev.canalguard.features.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.wendev.canalguard.ui.components.CanalGuardLogo
import com.wendev.canalguard.ui.components.CanalGuardPasswordField
import com.wendev.canalguard.ui.components.CanalGuardPrimaryButton
import com.wendev.canalguard.ui.components.CanalGuardTextField
import com.wendev.canalguard.ui.previews.PreviewSurface
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.CanalGuardTextStyles
import com.wendev.canalguard.ui.theme.canalGuardColors

@Composable
public fun SignInScreen(
    configured: Boolean,
    message: String?,
    onSignIn: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val colors = MaterialTheme.canalGuardColors
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(CanalGuardSpacing.md),
        verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.md),
    ) {
        CanalGuardLogo()
        Text(
            text = "Worker sign in",
            style = CanalGuardTextStyles.title,
            color = colors.ink,
        )
        if (!configured) {
            Text(
                text = "Firebase is not configured for this build.",
                style = CanalGuardTextStyles.meta,
                color = colors.severe,
            )
        }
        CanalGuardTextField(
            value = email,
            onValueChange = { email = it },
            label = "Email",
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        CanalGuardPasswordField(
            value = password,
            onValueChange = { password = it },
            label = "Password",
            modifier = Modifier.fillMaxWidth(),
        )
        message?.let {
            Text(
                text = it,
                style = CanalGuardTextStyles.meta,
                color = colors.severe,
            )
        }
        CanalGuardPrimaryButton(
            text = "Sign in",
            onClick = { onSignIn(email.trim(), password) },
            enabled = configured && email.isNotBlank() && password.isNotBlank(),
        )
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
