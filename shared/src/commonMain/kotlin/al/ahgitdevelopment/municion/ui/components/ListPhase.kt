package al.ahgitdevelopment.municion.ui.components

import al.ahgitdevelopment.municion.ui.theme.MunicionTheme
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview

/** What a list screen shows for its items; `null` items means the database has not answered yet. */
enum class ListPhase { LOADING, EMPTY, CONTENT }

/**
 * An empty list is still loading while a sync runs ([isSyncing]): the first sync after signing in
 * fills the database, and "no records" meanwhile was wrong. Items on screen stay during any sync.
 */
fun listPhaseOf(
    items: List<*>?,
    isSyncing: Boolean = false,
): ListPhase =
    when {
        items == null -> ListPhase.LOADING
        items.isEmpty() -> if (isSyncing) ListPhase.LOADING else ListPhase.EMPTY
        else -> ListPhase.CONTENT
    }

/**
 * Body of a list screen by [ListPhase]. While loading it draws nothing: showing the "empty" message
 * first and the items a frame later looked like a broken empty screen at launch, on the first visit
 * to each tab and during the first sync after signing in.
 */
@Composable
fun <T> ListPhaseContent(
    items: List<T>?,
    emptyMessage: String,
    modifier: Modifier = Modifier,
    isSyncing: Boolean = false,
    content: @Composable (List<T>) -> Unit,
) {
    when (listPhaseOf(items, isSyncing)) {
        ListPhase.LOADING -> Spacer(modifier.fillMaxSize())
        ListPhase.EMPTY -> EmptyState(message = emptyMessage, modifier = modifier.fillMaxSize())
        ListPhase.CONTENT -> content(items.orEmpty())
    }
}

@Preview
@Composable
private fun PreviewListPhaseContentEmpty() {
    MunicionTheme {
        ListPhaseContent(items = emptyList<String>(), emptyMessage = "No hay licencias registradas") {}
    }
}

@Preview
@Composable
private fun PreviewListPhaseContentLoaded() {
    MunicionTheme {
        ListPhaseContent(items = listOf("E - Escopeta", "F - Tiro olímpico"), emptyMessage = "") { items ->
            Text(items.joinToString())
        }
    }
}

@Preview
@Composable
private fun PreviewListPhaseContentEmptySyncing() {
    MunicionTheme {
        ListPhaseContent(items = emptyList<String>(), emptyMessage = "No hay licencias registradas", isSyncing = true) {}
    }
}
