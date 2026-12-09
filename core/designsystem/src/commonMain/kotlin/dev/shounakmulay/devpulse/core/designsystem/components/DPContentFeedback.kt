package dev.shounakmulay.devpulse.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import dev.shounakmulay.devpulse.core.designsystem.compose.DPComponentPreview
import dev.shounakmulay.devpulse.core.designsystem.compose.Preview
import dev.shounakmulay.devpulse.core.designsystem.icon.DPIcons
import dev.shounakmulay.devpulse.core.designsystem.theme.DPSize
import dev.shounakmulay.devpulse.core.designsystem.theme.DPTheme
import dev.shounakmulay.devpulse.core.designsystem.theme.LocalDPSpacing

data class DPFeedbackAction(val label: String, val onClick: () -> Unit)

@Composable
fun DPContentFeedback(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    primaryAction: DPFeedbackAction? = null,
    secondaryAction: DPFeedbackAction? = null,
) {
    val spacing = LocalDPSpacing.current
    Column(
        modifier = modifier.fillMaxWidth().padding(spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.md, Alignment.CenterVertically),
    ) {
        Icon(
            modifier = Modifier.size(spacing.hero),
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        DPTextView(
            modifier = Modifier.semantics { heading() },
            text = title,
            variant = DPTextViewVariant.HeadingSmall,
            textAlign = TextAlign.Center,
        )
        if (supportingText != null) {
            DPTextView(
                text = supportingText,
                variant = DPTextViewVariant.BodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (primaryAction != null) {
            DPButton(
                text = primaryAction.label,
                style = DPButtonStyle.Tonal,
                onClick = primaryAction.onClick,
            )
        }
        if (secondaryAction != null) {
            DPButton(
                text = secondaryAction.label,
                style = DPButtonStyle.Text,
                onClick = secondaryAction.onClick,
            )
        }
    }
}

@Composable
fun DPFeedbackRetryRow(
    message: String,
    action: DPFeedbackAction,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalDPSpacing.current
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        Icon(
            modifier = Modifier.size(DPTheme.iconSize.sm),
            imageVector = DPIcons.Failed,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
        )
        DPTextView(
            modifier = Modifier.weight(1f),
            text = message,
            variant = DPTextViewVariant.BodyMedium,
        )
        DPButton(
            text = action.label,
            style = DPButtonStyle.Text,
            size = DPSize.Small,
            onClick = action.onClick,
        )
    }
}

@DPComponentPreview
@Composable
private fun DPContentFeedbackPreview() {
    Preview {
        DPContentFeedback(
            icon = DPIcons.Search,
            title = "No matching articles",
            supportingText = "Try broadening your search.",
            primaryAction = DPFeedbackAction("Clear filters") {},
            secondaryAction = DPFeedbackAction("Clear search") {},
        )
    }
}

@DPComponentPreview
@Composable
private fun DPFeedbackRetryRowPreview() {
    Preview {
        DPFeedbackRetryRow(
            message = "Couldn't load more articles",
            action = DPFeedbackAction("Retry") {},
        )
    }
}
