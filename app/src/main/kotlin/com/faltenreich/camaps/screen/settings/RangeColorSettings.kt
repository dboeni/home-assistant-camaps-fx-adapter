package com.faltenreich.camaps.screen.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.faltenreich.camaps.R
import com.faltenreich.camaps.core.data.GlucoseRange
import com.faltenreich.camaps.core.data.GlucoseUnit
import com.faltenreich.camaps.core.data.TargetRange
import com.faltenreich.camaps.core.ui.Dimensions
import com.faltenreich.camaps.widget.WidgetColor
import com.faltenreich.camaps.widget.WidgetSettings

/** Target range and the colors of the widget's value below, in and above it */
@Composable
fun RangeColorSettings(
    settings: WidgetSettings,
    unit: GlucoseUnit,
    onTargetRangeChange: (TargetRange) -> Unit,
    onColorChange: (GlucoseRange, WidgetColor) -> Unit,
    modifier: Modifier = Modifier,
) {
    val low = "${unit.format(settings.targetRange.low(unit))} ${unit.label}"
    val high = "${unit.format(settings.targetRange.high(unit))} ${unit.label}"
    Column(modifier = modifier.fillMaxWidth()) {
        TargetRangeInput(
            targetRange = settings.targetRange,
            unit = unit,
            onChange = onTargetRangeChange,
        )
        RangeColorItem(
            title = stringResource(R.string.settings_widget_color_below),
            description = stringResource(R.string.settings_widget_color_below_description, low),
            selected = settings.belowRangeColor,
            onSelect = { color -> onColorChange(GlucoseRange.BELOW, color) },
        )
        RangeColorItem(
            title = stringResource(R.string.settings_widget_color_in_range),
            description = stringResource(R.string.settings_widget_color_in_range_description, low, high),
            selected = settings.inRangeColor,
            onSelect = { color -> onColorChange(GlucoseRange.IN_RANGE, color) },
        )
        RangeColorItem(
            title = stringResource(R.string.settings_widget_color_above),
            description = stringResource(R.string.settings_widget_color_above_description, high),
            selected = settings.aboveRangeColor,
            onSelect = { color -> onColorChange(GlucoseRange.ABOVE, color) },
        )
    }
}

/** Limits of the target range in the unit of CamAPS FX, saved as soon as they are valid */
@Composable
private fun TargetRangeInput(
    targetRange: TargetRange,
    unit: GlucoseUnit,
    onChange: (TargetRange) -> Unit,
) {
    var lowText by rememberSaveable(unit) { mutableStateOf(unit.format(targetRange.low(unit))) }
    var highText by rememberSaveable(unit) { mutableStateOf(unit.format(targetRange.high(unit))) }
    val low = unit.parse(lowText)
    val high = unit.parse(highText)
    val isValid = low != null && high != null && TargetRange.of(low, high, unit) != null

    fun onTextChange(newLowText: String, newHighText: String) {
        lowText = newLowText
        highText = newHighText
        val newLow = unit.parse(newLowText) ?: return
        val newHigh = unit.parse(newHighText) ?: return
        TargetRange.of(newLow, newHigh, unit)?.let(onChange)
    }

    val keyboardOptions = KeyboardOptions(
        keyboardType = if (unit == GlucoseUnit.MG_DL) KeyboardType.Number else KeyboardType.Decimal,
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimensions.Padding.P_16, vertical = Dimensions.Padding.P_8),
        verticalArrangement = Arrangement.spacedBy(Dimensions.Padding.P_8),
    ) {
        Text(
            text = stringResource(R.string.settings_widget_target_range),
            style = MaterialTheme.typography.bodyLarge,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Dimensions.Padding.P_16)) {
            OutlinedTextField(
                value = lowText,
                onValueChange = { text -> onTextChange(text, highText) },
                modifier = Modifier.weight(1f),
                label = { Text(stringResource(R.string.settings_widget_target_range_low)) },
                suffix = { Text(unit.label) },
                isError = !isValid,
                keyboardOptions = keyboardOptions,
                singleLine = true,
            )
            OutlinedTextField(
                value = highText,
                onValueChange = { text -> onTextChange(lowText, text) },
                modifier = Modifier.weight(1f),
                label = { Text(stringResource(R.string.settings_widget_target_range_high)) },
                suffix = { Text(unit.label) },
                isError = !isValid,
                keyboardOptions = keyboardOptions,
                singleLine = true,
            )
        }
        if (!isValid) {
            Text(
                text = stringResource(R.string.settings_widget_target_range_invalid),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun RangeColorItem(
    title: String,
    description: String,
    selected: WidgetColor,
    onSelect: (WidgetColor) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimensions.Padding.P_16, vertical = Dimensions.Padding.P_8),
        verticalArrangement = Arrangement.spacedBy(Dimensions.Padding.P_8),
    ) {
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(Dimensions.Padding.P_8),
        ) {
            WidgetColor.entries.forEach { color ->
                ColorOption(
                    color = color,
                    isSelected = color == selected,
                    onClick = { onSelect(color) },
                )
            }
        }
    }
}

@Composable
private fun ColorOption(
    color: WidgetColor,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val name = stringResource(color.labelRes)
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(Color(color.argb))
            .border(
                width = if (isSelected) 3.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                shape = CircleShape,
            )
            .selectable(selected = isSelected, onClick = onClick, role = Role.RadioButton)
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        if (isSelected) {
            // All colors are bright, so a dark check mark is visible on each of them
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = Color.Black.copy(alpha = 0.7f),
            )
        }
    }
}
