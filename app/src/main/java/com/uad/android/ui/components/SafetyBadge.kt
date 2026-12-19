package com.uad.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.uad.android.data.model.SafetyTier
import com.uad.android.ui.theme.SafetyColors

data class SafetyVisualStyle(
    val accent: Color,
    val container: Color,
    val onContainer: Color,
    val icon: ImageVector
)

@Composable
fun rememberSafetyVisualStyle(
    tier: SafetyTier,
    darkTheme: Boolean = true
): SafetyVisualStyle = when (tier) {
    SafetyTier.RECOMMENDED -> SafetyVisualStyle(
        accent = if (darkTheme) SafetyColors.safeAccentDark else SafetyColors.safeAccentLight,
        container = if (darkTheme) SafetyColors.safeContainerDark else SafetyColors.safeContainerLight,
        onContainer = if (darkTheme) SafetyColors.safeOnContainerDark else SafetyColors.safeOnContainerLight,
        icon = Icons.Rounded.CheckCircle
    )
    SafetyTier.ADVANCED -> SafetyVisualStyle(
        accent = if (darkTheme) SafetyColors.cautionAccentDark else SafetyColors.cautionAccentLight,
        container = if (darkTheme) SafetyColors.cautionContainerDark else SafetyColors.cautionContainerLight,
        onContainer = if (darkTheme) SafetyColors.cautionOnContainerDark else SafetyColors.cautionOnContainerLight,
        icon = Icons.Rounded.WarningAmber
    )
    SafetyTier.EXPERT -> SafetyVisualStyle(
        accent = if (darkTheme) SafetyColors.riskyAccentDark else SafetyColors.riskyAccentLight,
        container = if (darkTheme) SafetyColors.riskyContainerDark else SafetyColors.riskyContainerLight,
        onContainer = if (darkTheme) SafetyColors.riskyOnContainerDark else SafetyColors.riskyOnContainerLight,
        icon = Icons.Rounded.ReportProblem
    )
    SafetyTier.UNSAFE -> SafetyVisualStyle(
        accent = if (darkTheme) SafetyColors.unsafeAccentDark else SafetyColors.unsafeAccentLight,
        container = if (darkTheme) SafetyColors.unsafeContainerDark else SafetyColors.unsafeContainerLight,
        onContainer = if (darkTheme) SafetyColors.unsafeOnContainerDark else SafetyColors.unsafeOnContainerLight,
        icon = Icons.Rounded.Block
    )
    SafetyTier.UNLISTED -> SafetyVisualStyle(
        accent = if (darkTheme) SafetyColors.unknownAccentDark else SafetyColors.unknownAccentLight,
        container = if (darkTheme) SafetyColors.unknownContainerDark else SafetyColors.unknownContainerLight,
        onContainer = if (darkTheme) SafetyColors.unknownOnContainerDark else SafetyColors.unknownOnContainerLight,
        icon = Icons.AutoMirrored.Rounded.HelpOutline
    )
}

@Composable
fun SafetyBadge(
    tier: SafetyTier,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val style = rememberSafetyVisualStyle(tier)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = style.container,
        contentColor = style.onContainer
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 10.dp,
                vertical = if (compact) 3.dp else 4.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = style.icon,
                contentDescription = null,
                tint = style.accent,
                modifier = Modifier.size(if (compact) 13.dp else 15.dp)
            )
            Text(
                text = if (compact) tier.shortLabel else tier.badgeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = style.onContainer
            )
        }
    }
}
