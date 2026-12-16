package com.wendev.canalguard.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.wendev.canalguard.R
import com.wendev.canalguard.ui.theme.CanalGuardRadii
import com.wendev.canalguard.ui.theme.CanalGuardTextStyles
import com.wendev.canalguard.ui.theme.canalGuardColors
import io.github.wolfeleo2.solaricons.SolarIcons
import io.github.wolfeleo2.solaricons.core.SolarIcon
import io.github.wolfeleo2.solaricons.linear.Eye
import io.github.wolfeleo2.solaricons.linear.EyeOff

/**
 * Outlined text field in the CanalGuard style: 8dp radius, surface fill,
 * 1dp line border, water focus, severe error state.
 */
@Composable
fun CanalGuardTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    error: String? = null,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    val colors = MaterialTheme.canalGuardColors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.heightIn(min = 56.dp),
        enabled = enabled,
        isError = error != null,
        label = {
            CanalGuardMetaText(
                text = label,
                color = LocalContentColor.current,
            )
        },
        supportingText = error?.let { message ->
            {
                CanalGuardMetaText(
                    text = message,
                    color = colors.severe,
                )
            }
        },
        trailingIcon = trailingIcon,
        textStyle = CanalGuardTextStyles.body,
        singleLine = singleLine,
        keyboardOptions = keyboardOptions,
        shape = RoundedCornerShape(CanalGuardRadii.control),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = colors.ink,
            unfocusedTextColor = colors.ink,
            disabledTextColor = colors.inkMuted,
            errorTextColor = colors.ink,
            focusedContainerColor = colors.surface,
            unfocusedContainerColor = colors.surface,
            disabledContainerColor = colors.surface,
            errorContainerColor = colors.surface,
            cursorColor = colors.waterInk,
            errorCursorColor = colors.severe,
            focusedBorderColor = colors.water,
            unfocusedBorderColor = colors.line,
            disabledBorderColor = colors.line.copy(alpha = 0.5f),
            errorBorderColor = colors.severe,
            focusedLabelColor = colors.waterInk,
            unfocusedLabelColor = colors.inkMuted,
            disabledLabelColor = colors.inkMuted,
            errorLabelColor = colors.severe,
            errorSupportingTextColor = colors.severe,
        ),
    )
}

/**
 * Password field with a 48dp visibility toggle. The eye icon comes from
 * Solar Icons and is decorative; the toggle carries the TalkBack label.
 */
@Composable
fun CanalGuardPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    error: String? = null,
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    val colors = MaterialTheme.canalGuardColors
    val description = stringResource(
        if (visible) R.string.password_hide else R.string.password_show,
    )
    CanalGuardTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        modifier = modifier,
        enabled = enabled,
        error = error,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(
                        enabled = enabled,
                        role = Role.Button,
                        onClick = { visible = !visible },
                    )
                    .semantics { contentDescription = description },
                contentAlignment = Alignment.Center,
            ) {
                val glyphColor = if (enabled) colors.ink else colors.inkMuted
                SolarIcon(
                    icon = if (visible) SolarIcons.Linear.Eye else SolarIcons.Linear.EyeOff,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    primaryColor = glyphColor,
                )
            }
        },
    )
}
