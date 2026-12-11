package al.ahgitdevelopment.municion.ui

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/**
 * A text the UI shows, as a resource and its arguments. ViewModels expose this instead of a String, and
 * the screen turns it into text in the language of the moment.
 */
data class UiText(
    val res: StringResource,
    val args: List<Any> = emptyList(),
) {
    @Composable
    fun resolve(): String = stringResource(res, *args.toTypedArray())

    /** For effects such as a snackbar: call it where the text is shown, not in the ViewModel. */
    suspend fun load(): String = getString(res, *args.toTypedArray())
}
