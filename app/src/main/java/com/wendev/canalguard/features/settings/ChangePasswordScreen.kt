package com.wendev.canalguard.features.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.wendev.canalguard.ui.components.CanalGuardMetaText
import com.wendev.canalguard.ui.components.CanalGuardPasswordField
import com.wendev.canalguard.ui.components.CanalGuardPrimaryButton
import com.wendev.canalguard.ui.components.CanalGuardTopAppBar
import com.wendev.canalguard.ui.previews.PreviewSurface
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.canalGuardColors

@Composable
fun ChangePasswordScreen(
    isLoading: Boolean,
    error: String?,
    onChangePassword: (current: String, new: String, confirm: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    var currentPassword by rememberSaveable { mutableStateOf("") }
    var newPassword by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    Column(modifier.fillMaxSize()) {
        CanalGuardTopAppBar(
            title = "Change password",
            onBack = onBack,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(CanalGuardSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.md),
        ) {
            CanalGuardMetaText(
                text = "Use at least 12 characters.",
                color = colors.inkMuted,
            )
            CanalGuardPasswordField(
                value = currentPassword,
                onValueChange = { currentPassword = it },
                label = "Current password",
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading,
            )
            CanalGuardPasswordField(
                value = newPassword,
                onValueChange = { newPassword = it },
                label = "New password",
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading,
            )
            CanalGuardPasswordField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it },
                label = "Confirm new password",
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading,
            )
            if (error != null) {
                CanalGuardMetaText(
                    text = error,
                    color = colors.severe,
                )
            }
            CanalGuardPrimaryButton(
                text = "Update password",
                onClick = { onChangePassword(currentPassword, newPassword, confirmPassword) },
                enabled = currentPassword.isNotBlank() &&
                    newPassword.isNotBlank() &&
                    confirmPassword.isNotBlank(),
                loading = isLoading,
            )
        }
    }
}

@Preview(name = "Change password", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun ChangePasswordScreenPreview() {
    PreviewSurface {
        ChangePasswordScreen(
            isLoading = false,
            error = null,
            onChangePassword = { _, _, _ -> },
            onBack = {},
        )
    }
}

@Preview(name = "Change password – loading", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun ChangePasswordScreenLoadingPreview() {
    PreviewSurface {
        ChangePasswordScreen(
            isLoading = true,
            error = null,
            onChangePassword = { _, _, _ -> },
            onBack = {},
        )
    }
}

@Preview(name = "Change password – error", showBackground = true, widthDp = 360, heightDp = 700)
@Composable
private fun ChangePasswordScreenErrorPreview() {
    PreviewSurface {
        ChangePasswordScreen(
            isLoading = false,
            error = "Current password is incorrect.",
            onChangePassword = { _, _, _ -> },
            onBack = {},
        )
    }
}
