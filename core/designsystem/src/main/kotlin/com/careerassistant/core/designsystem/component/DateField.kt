package com.careerassistant.core.designsystem.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import com.careerassistant.core.designsystem.R
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.designsystem.util.formatMediumDate
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Read-only field that opens a Material date picker. Shows a clear button while a
 * date is set, so optional dates can be removed again.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CareerDateField(
    value: LocalDate?,
    onValueChange: (LocalDate?) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    isError: Boolean = false,
    enabled: Boolean = true,
    format: (LocalDate) -> String = ::formatMediumDate,
) {
    var showPicker by rememberSaveable { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    LaunchedEffect(interactionSource, enabled) {
        interactionSource.interactions.collect { interaction ->
            if (enabled && interaction is PressInteraction.Release) showPicker = true
        }
    }
    val openLabel = stringResource(R.string.core_designsystem_select_date)

    OutlinedTextField(
        value = value?.let(format).orEmpty(),
        onValueChange = {},
        readOnly = true,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .semantics { onClick(label = openLabel) { showPicker = true; true } },
        label = { Text(label) },
        leadingIcon = { Icon(imageVector = CareerIcons.Calendar, contentDescription = null) },
        trailingIcon = if (value != null && enabled) {
            {
                IconButton(onClick = { onValueChange(null) }) {
                    Icon(
                        imageVector = CareerIcons.Close,
                        contentDescription = stringResource(R.string.core_designsystem_clear_date, label),
                    )
                }
            }
        } else {
            null
        },
        supportingText = supportingText?.let { { Text(it) } },
        isError = isError,
        singleLine = true,
        interactionSource = interactionSource,
        shape = MaterialTheme.shapes.medium,
        colors = careerTextFieldColors(),
    )

    if (showPicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = value?.toUtcMillis())
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { onValueChange(it.utcMillisToLocalDate()) }
                        showPicker = false
                    },
                ) { Text(stringResource(R.string.core_designsystem_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text(stringResource(R.string.core_designsystem_cancel))
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

// The Material date picker works in UTC midnight milliseconds, independent of time zone.
private fun LocalDate.toUtcMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.utcMillisToLocalDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
