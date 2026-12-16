package com.wendev.canalguard.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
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
            Text(
                text = label,
                style = CanalGuardTextStyles.meta,
            )
        },
        supportingText = error?.let { message ->
            {
                Text(
                    text = message,
                    style = CanalGuardTextStyles.meta,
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
 * Password field with a 48dp visibility toggle. The eye glyph is Canvas-drawn
 * so the app carries no icon dependency.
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
                Canvas(
                    modifier = Modifier
                        .size(24.dp)
                        .clearAndSetSemantics {},
                ) {
                    val stroke = 1.75.dp.toPx()
                    val eyeWidth = size.width * 0.88f
                    val eyeHeight = size.height * 0.52f
                    drawOval(
                        color = glyphColor,
                        topLeft = Offset(
                            (size.width - eyeWidth) / 2f,
                            (size.height - eyeHeight) / 2f,
                        ),
                        size = Size(eyeWidth, eyeHeight),
                        style = Stroke(width = stroke),
                    )
                    drawCircle(
                        color = glyphColor,
                        radius = size.minDimension * 0.14f,
                    )
                    if (!visible) {
                        drawLine(
                            color = glyphColor,
                            start = Offset(size.width * 0.14f, size.height * 0.86f),
                            end = Offset(size.width * 0.86f, size.height * 0.14f),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }
        },
    )
}
