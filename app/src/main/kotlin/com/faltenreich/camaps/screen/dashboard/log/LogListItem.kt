package com.faltenreich.camaps.screen.dashboard.log

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.faltenreich.camaps.R
import com.faltenreich.camaps.core.ui.Dimensions
import com.faltenreich.camaps.core.ui.Label

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LogListItem(
    entry: LogEntry,
    onInstallApp: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) = with(entry) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Label {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Dimensions.Padding.P_4),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = source,
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    text = dateTime,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = Dimensions.Padding.P_16,
                    vertical = Dimensions.Padding.P_8,
                ),
            horizontalArrangement = Arrangement.spacedBy(Dimensions.Padding.P_4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = message,
                modifier = Modifier.weight(1f),
            )
            when (entry.issue) {
                LogEntry.Issue.MISSING_APP -> ElevatedButton(onClick = onInstallApp) {
                    Text(stringResource(R.string.cam_aps_fx_app_install))
                }
                LogEntry.Issue.MISSING_PERMISSION -> ElevatedButton(onClick = onOpenSettings) {
                    Text(stringResource(R.string.settings_open))
                }
                null -> Unit
            }
        }
        if (images.isNotEmpty()) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimensions.Padding.P_16),
                horizontalArrangement = Arrangement.spacedBy(Dimensions.Padding.P_8),
                verticalArrangement = Arrangement.spacedBy(Dimensions.Padding.P_8),
            ) {
                images.forEach { image ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .background(Color.Gray),
                            contentAlignment = Alignment.Center,
                        ) {
                            val bitmap = image.bitmap
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = image.label,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Text(text = "?")
                            }
                        }
                        Text(
                            text = image.label,
                            modifier = Modifier.widthIn(max = 160.dp),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }
        if (details.isNotEmpty()) {
            SelectionContainer {
                Text(
                    text = details.joinToString("\n"),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = Dimensions.Padding.P_16,
                            vertical = Dimensions.Padding.P_8,
                        ),
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}