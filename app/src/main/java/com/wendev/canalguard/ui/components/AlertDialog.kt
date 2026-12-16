package com.wendev.canalguard.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wendev.canalguard.ui.theme.CanalGuardRadii
import com.wendev.canalguard.ui.theme.canalGuardColors

/**
 * CanalGuard alert dialog for session and sync outcomes. Uses a 12dp sheet
 * radius, surface container, zero tonal elevation, ink title and body text,
 * and a single [CanalGuardTextButton] confirm action.
 */
@Composable
fun CanalGuardAlertDialog(
    title: String,
    message: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    confirmText: String = "OK",
) {
    val colors = MaterialTheme.canalGuardColors
    AlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        confirmButton = {
            CanalGuardTextButton(
                text = confirmText,
                onClick = onDismissRequest,
            )
        },
        title = {
            CanalGuardSectionText(
                text = title,
                color = colors.ink,
            )
        },
        text = {
            CanalGuardBodyText(
                text = message,
                color = colors.ink,
            )
        },
        shape = RoundedCornerShape(CanalGuardRadii.sheet),
        containerColor = colors.surface,
        titleContentColor = colors.ink,
        textContentColor = colors.ink,
        tonalElevation = 0.dp,
    )
}
