package com.physicaltracker.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.physicaltracker.app.ui.theme.RevoRadius
import com.physicaltracker.app.ui.theme.RevoSpacing
import com.physicaltracker.app.ui.theme.TrackerTheme

/** REVO Human signature lowercase wordmark with ember-orange period: `revo.` */
@Composable
fun RevoWordmark(
    fontSize: TextUnit = 24.sp,
    modifier: Modifier = Modifier
) {
    val c = TrackerTheme.colors
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = c.label, fontWeight = FontWeight.Bold)) {
                append("revo")
            }
            withStyle(SpanStyle(color = c.accent, fontWeight = FontWeight.Bold)) {
                append(".")
            }
        },
        fontSize = fontSize,
        letterSpacing = (-0.03).sp,
        modifier = modifier
    )
}

@Composable
fun RevoScreenHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val c = TrackerTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineLarge, color = c.label)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
            }
        }
        if (trailing != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(RevoSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                trailing()
            }
        }
    }
}

@Composable
fun RevoSectionTitle(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val c = TrackerTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = c.label
        )
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                color = c.accentText,
                modifier = Modifier
                    .clip(RoundedCornerShape(RevoRadius.sm))
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
fun RevoSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TrackerTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(RevoRadius.md))
            .background(c.surfaceSecondary)
            .border(0.75.dp, c.hairline, RoundedCornerShape(RevoRadius.md))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        options.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(RevoRadius.sm + 1.dp))
                    .background(if (selected) c.surfaceRaised else Color.Transparent)
                    .clickable(role = Role.Tab) { onSelect(idx) }
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                    color = if (selected) c.label else c.labelSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun RevoFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TrackerTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(RevoRadius.sm + 2.dp))
            .background(if (selected) c.accentSoft else c.surface)
            .border(0.75.dp, if (selected) c.accent else c.hairline, RoundedCornerShape(RevoRadius.sm + 2.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
            color = if (selected) c.accentText else c.labelSecondary,
            maxLines = 1
        )
    }
}

@Composable
fun RevoMetricBlock(
    label: String,
    value: String,
    detail: String? = null,
    accent: Color? = null,
    modifier: Modifier = Modifier
) {
    val c = TrackerTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = accent ?: c.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = c.labelSecondary,
            maxLines = 1
        )
        if (!detail.isNullOrBlank()) {
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = c.labelMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun RevoPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    val c = TrackerTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(RevoRadius.md),
        colors = ButtonDefaults.buttonColors(
            containerColor = c.accent,
            contentColor = c.onAccent
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
        modifier = modifier
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(6.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun RevoSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    val c = TrackerTheme.colors
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(RevoRadius.md),
        border = androidx.compose.foundation.BorderStroke(1.dp, c.hairline),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = c.label),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = modifier
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = c.labelSecondary, modifier = Modifier.size(17.dp))
            Spacer(Modifier.size(6.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun RevoEmptyStateCard(
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val c = TrackerTheme.colors
    CardShell(modifier = modifier, padding = RevoSpacing.lg) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = c.label)
        Spacer(Modifier.height(4.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(12.dp))
            RevoPrimaryButton(text = actionLabel, onClick = onAction)
        }
    }
}

@Composable
fun RevoProvenanceTag(
    label: String,
    color: Color? = null,
    modifier: Modifier = Modifier
) {
    val c = TrackerTheme.colors
    val tint = color ?: c.labelSecondary
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(tint.copy(alpha = 0.14f))
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = tint, maxLines = 1)
    }
}
