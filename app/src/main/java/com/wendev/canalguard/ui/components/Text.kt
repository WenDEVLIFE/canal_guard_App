package com.wendev.canalguard.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import com.wendev.canalguard.ui.theme.CanalGuardTextStyles
import com.wendev.canalguard.ui.theme.canalGuardColors

/**
 * Shared [Text] delegate for the CanalGuard type scale. Applies role style,
 * default colours, optional typography overrides, and heading semantics only
 * when [isHeading] is true.
 */
@Composable
private fun CanalGuardRoleText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign? = null,
    softWrap: Boolean = true,
    fontWeight: FontWeight? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    isHeading: Boolean = false,
) {
    val appliedModifier = if (isHeading) {
        modifier.semantics { heading() }
    } else {
        modifier
    }
    Text(
        text = text,
        modifier = appliedModifier,
        style = style,
        color = color,
        fontWeight = fontWeight,
        letterSpacing = letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
    )
}

/** 32sp SemiBold `display` text on `ink`; exposed as a heading. */
@Composable
fun CanalGuardDisplayText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.canalGuardColors.ink,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign? = null,
    softWrap: Boolean = true,
) {
    CanalGuardRoleText(
        text = text,
        style = CanalGuardTextStyles.display,
        color = color,
        modifier = modifier,
        maxLines = maxLines,
        overflow = overflow,
        textAlign = textAlign,
        softWrap = softWrap,
        isHeading = true,
    )
}

/** 24sp SemiBold `title` text on `ink`; exposed as a heading. */
@Composable
fun CanalGuardTitleText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.canalGuardColors.ink,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign? = null,
    softWrap: Boolean = true,
) {
    CanalGuardRoleText(
        text = text,
        style = CanalGuardTextStyles.title,
        color = color,
        modifier = modifier,
        maxLines = maxLines,
        overflow = overflow,
        textAlign = textAlign,
        softWrap = softWrap,
        isHeading = true,
    )
}

/** 20sp SemiBold `section` text on `ink`; exposed as a heading. */
@Composable
fun CanalGuardSectionText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.canalGuardColors.ink,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign? = null,
    softWrap: Boolean = true,
) {
    CanalGuardRoleText(
        text = text,
        style = CanalGuardTextStyles.section,
        color = color,
        modifier = modifier,
        maxLines = maxLines,
        overflow = overflow,
        textAlign = textAlign,
        softWrap = softWrap,
        isHeading = true,
    )
}

/**
 * 16sp Normal `body` text on `ink`; optional [textDecoration]
 * for underlined inline actions.
 */
@Composable
fun CanalGuardBodyText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.canalGuardColors.ink,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign? = null,
    softWrap: Boolean = true,
    textDecoration: TextDecoration? = null,
) {
    CanalGuardRoleText(
        text = text,
        style = CanalGuardTextStyles.body,
        color = color,
        modifier = modifier,
        maxLines = maxLines,
        overflow = overflow,
        textAlign = textAlign,
        softWrap = softWrap,
        textDecoration = textDecoration,
    )
}

/**
 * 14sp Normal `meta` text on `inkMuted`; optional weight and
 * letter-spacing overrides for special labels such as the camera mode banner.
 */
@Composable
fun CanalGuardMetaText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.canalGuardColors.inkMuted,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign? = null,
    softWrap: Boolean = true,
    fontWeight: FontWeight? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
) {
    CanalGuardRoleText(
        text = text,
        style = CanalGuardTextStyles.meta,
        color = color,
        modifier = modifier,
        maxLines = maxLines,
        overflow = overflow,
        textAlign = textAlign,
        softWrap = softWrap,
        fontWeight = fontWeight,
        letterSpacing = letterSpacing,
    )
}

/** 12sp Normal `caption` text on `inkMuted`. */
@Composable
fun CanalGuardCaptionText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.canalGuardColors.inkMuted,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign? = null,
    softWrap: Boolean = true,
) {
    CanalGuardRoleText(
        text = text,
        style = CanalGuardTextStyles.caption,
        color = color,
        modifier = modifier,
        maxLines = maxLines,
        overflow = overflow,
        textAlign = textAlign,
        softWrap = softWrap,
    )
}

/**
 * 32sp SemiBold mono `numericLarge` text (tabular figures) on
 * `ink`; single-line and non-wrapping by default.
 */
@Composable
fun CanalGuardNumericLargeText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.canalGuardColors.ink,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign? = null,
    softWrap: Boolean = false,
) {
    CanalGuardRoleText(
        text = text,
        style = CanalGuardTextStyles.numericLarge,
        color = color,
        modifier = modifier,
        maxLines = maxLines,
        overflow = overflow,
        textAlign = textAlign,
        softWrap = softWrap,
    )
}

/**
 * 14sp Normal mono `numericMeta` text (tabular figures) on
 * `ink`; single-line and non-wrapping by default.
 */
@Composable
fun CanalGuardNumericMetaText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.canalGuardColors.ink,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign? = null,
    softWrap: Boolean = false,
) {
    CanalGuardRoleText(
        text = text,
        style = CanalGuardTextStyles.numericMeta,
        color = color,
        modifier = modifier,
        maxLines = maxLines,
        overflow = overflow,
        textAlign = textAlign,
        softWrap = softWrap,
    )
}
