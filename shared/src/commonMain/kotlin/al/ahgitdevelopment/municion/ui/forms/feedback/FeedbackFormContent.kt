package al.ahgitdevelopment.municion.ui.forms.feedback

import al.ahgitdevelopment.municion.domain.usecase.FEEDBACK_MESSAGE_MAX_LENGTH
import al.ahgitdevelopment.municion.domain.usecase.FEEDBACK_MESSAGE_MIN_LENGTH
import al.ahgitdevelopment.municion.domain.usecase.FeedbackErrors
import al.ahgitdevelopment.municion.domain.usecase.FeedbackMessageError
import al.ahgitdevelopment.municion.domain.usecase.FeedbackType
import al.ahgitdevelopment.municion.platform.AppPlatform
import al.ahgitdevelopment.municion.platform.DeviceInfo
import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.cd_feedback_counter
import al.ahgitdevelopment.municion.resources.feedback_counter
import al.ahgitdevelopment.municion.resources.feedback_error_message_too_long
import al.ahgitdevelopment.municion.resources.feedback_error_message_too_short
import al.ahgitdevelopment.municion.resources.feedback_error_type_required
import al.ahgitdevelopment.municion.resources.feedback_include_technical
import al.ahgitdevelopment.municion.resources.feedback_message_label
import al.ahgitdevelopment.municion.resources.feedback_message_placeholder
import al.ahgitdevelopment.municion.resources.feedback_sending
import al.ahgitdevelopment.municion.resources.feedback_technical_summary
import al.ahgitdevelopment.municion.resources.feedback_type_bug
import al.ahgitdevelopment.municion.resources.feedback_type_label
import al.ahgitdevelopment.municion.resources.feedback_type_other
import al.ahgitdevelopment.municion.resources.feedback_type_suggestion
import al.ahgitdevelopment.municion.ui.components.FabClearance
import al.ahgitdevelopment.municion.ui.theme.MunicionTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource

/** Stateless feedback form: message type, the message with its counter and the technical data box. */
@Composable
fun FeedbackFormContent(
    state: FeedbackFormState,
    messageState: TextFieldState,
    sending: Boolean,
    onTypeSelected: (FeedbackType) -> Unit,
    onIncludeTechnicalChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = FabClearance),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TypeSelector(
            selected = state.type,
            missing = state.errors.missingType,
            enabled = !sending,
            onTypeSelected = onTypeSelected,
        )
        MessageField(messageState = messageState, error = state.errors.message, enabled = !sending)
        TechnicalDataBox(
            deviceInfo = state.deviceInfo,
            checked = state.includeTechnical,
            enabled = !sending,
            onCheckedChange = onIncludeTechnicalChange,
        )
        if (sending) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(
                    text = stringResource(Res.string.feedback_sending),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
    }
}

@Composable
private fun TypeSelector(
    selected: FeedbackType?,
    missing: Boolean,
    enabled: Boolean,
    onTypeSelected: (FeedbackType) -> Unit,
) {
    val label = stringResource(Res.string.feedback_type_label)
    val error = stringResource(Res.string.feedback_error_type_required)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // The visible title names the group; repeating it as the group's description made it read twice.
        Text(text = label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth().semantics { if (missing) error(error) },
        ) {
            FeedbackType.entries.forEachIndexed { index, type ->
                SegmentedButton(
                    selected = type == selected,
                    onClick = { onTypeSelected(type) },
                    enabled = enabled,
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = FeedbackType.entries.size),
                    label = { Text(type.label()) },
                )
            }
        }
        if (missing) {
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 16.dp),
            )
        }
    }
}

@Composable
private fun MessageField(
    messageState: TextFieldState,
    error: FeedbackMessageError?,
    enabled: Boolean,
) {
    val length = messageState.text.length
    val counterDescription = stringResource(Res.string.cd_feedback_counter, length, FEEDBACK_MESSAGE_MAX_LENGTH)
    OutlinedTextField(
        state = messageState,
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        label = { Text(stringResource(Res.string.feedback_message_label)) },
        placeholder = { Text(stringResource(Res.string.feedback_message_placeholder)) },
        isError = error != null,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 5, maxHeightInLines = 12),
        supportingText = {
            Row(verticalAlignment = Alignment.Top) {
                Text(text = error?.text().orEmpty(), modifier = Modifier.weight(1f))
                Text(
                    text = stringResource(Res.string.feedback_counter, length, FEEDBACK_MESSAGE_MAX_LENGTH),
                    textAlign = TextAlign.End,
                    modifier = Modifier.clearAndSetSemantics { contentDescription = counterDescription },
                )
            }
        },
    )
}

@Composable
private fun TechnicalDataBox(
    deviceInfo: DeviceInfo,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .toggleable(value = checked, enabled = enabled, role = Role.Checkbox, onValueChange = onCheckedChange),
    ) {
        // The row handles the toggle, so the box and its texts are announced as one control.
        Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
        Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = stringResource(Res.string.feedback_include_technical), style = MaterialTheme.typography.bodyLarge)
            Text(
                text =
                    stringResource(
                        Res.string.feedback_technical_summary,
                        deviceInfo.appVersion,
                        deviceInfo.appBuild,
                        deviceInfo.platform.displayName(),
                        deviceInfo.osVersion,
                        deviceInfo.deviceModel,
                    ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FeedbackType.label(): String =
    when (this) {
        FeedbackType.SUGGESTION -> stringResource(Res.string.feedback_type_suggestion)
        FeedbackType.BUG -> stringResource(Res.string.feedback_type_bug)
        FeedbackType.OTHER -> stringResource(Res.string.feedback_type_other)
    }

@Composable
private fun FeedbackMessageError.text(): String =
    when (this) {
        FeedbackMessageError.TOO_SHORT ->
            stringResource(Res.string.feedback_error_message_too_short, FEEDBACK_MESSAGE_MIN_LENGTH)
        FeedbackMessageError.TOO_LONG ->
            stringResource(Res.string.feedback_error_message_too_long, FEEDBACK_MESSAGE_MAX_LENGTH)
    }

// Brand names: the same in every language.
private fun AppPlatform.displayName(): String =
    when (this) {
        AppPlatform.ANDROID -> "Android" // i18n-ignore: brand
        AppPlatform.IOS -> "iOS" // i18n-ignore: brand
    }

private val previewDevice = DeviceInfo(AppPlatform.ANDROID, "4.2.0", "48", "15", "Google Pixel 8") // i18n-ignore: preview data

@Preview
@Composable
private fun PreviewFeedbackFormContent() {
    MunicionTheme {
        Surface {
            FeedbackFormContent(
                state = FeedbackFormState(deviceInfo = previewDevice),
                messageState = rememberTextFieldState(),
                sending = false,
                onTypeSelected = {},
                onIncludeTechnicalChange = {},
            )
        }
    }
}

@Preview
@Composable
private fun PreviewFeedbackFormContentErrors() {
    MunicionTheme {
        Surface {
            FeedbackFormContent(
                state =
                    FeedbackFormState(
                        deviceInfo = previewDevice.copy(platform = AppPlatform.IOS, osVersion = "26.1", deviceModel = "iPhone16,1"),
                        includeTechnical = false,
                        errors = FeedbackErrors(missingType = true, message = FeedbackMessageError.TOO_SHORT),
                    ),
                messageState = rememberTextFieldState("No va"),
                sending = false,
                onTypeSelected = {},
                onIncludeTechnicalChange = {},
            )
        }
    }
}

@Preview
@Composable
private fun PreviewFeedbackFormContentSending() {
    MunicionTheme {
        Surface {
            FeedbackFormContent(
                state = FeedbackFormState(deviceInfo = previewDevice, type = FeedbackType.SUGGESTION),
                messageState =
                    rememberTextFieldState(
                        "Me gustaría poder exportar las compras de munición a una hoja de cálculo para llevar el cupo.",
                    ),
                sending = true,
                onTypeSelected = {},
                onIncludeTechnicalChange = {},
            )
        }
    }
}
