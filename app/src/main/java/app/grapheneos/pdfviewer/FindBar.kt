package app.grapheneos.pdfviewer

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp

@Composable
internal fun FindBar(
    query: String,
    onQuery: (String) -> Unit,
    result: PdfJsChannel.FindResult?,
    onFind: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val hasMatches = result != null && result.total > 0
    Surface(modifier = modifier) {
        Column(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(
            WindowInsetsSides.Horizontal + WindowInsetsSides.Top
        )).padding(horizontal = 8.dp, vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQuery,
                    label = { Text(stringResource(R.string.find_in_document)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).focusRequester(focus),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { if (hasMatches) onFind(1) })
                )
                IconButton(onClick = { onFind(-1) }, enabled = hasMatches) {
                    Icon(painterResource(R.drawable.ic_navigate_before_24dp), stringResource(R.string.previous_match))
                }
                IconButton(onClick = { onFind(1) }, enabled = hasMatches) {
                    Icon(painterResource(R.drawable.ic_navigate_next_24dp), stringResource(R.string.next_match))
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, stringResource(R.string.action_close))
                }
            }
            if (query.isNotBlank()) {
                Text(when {
                    result == null || result.total < 0 -> stringResource(R.string.searching)
                    result.total == 0 -> stringResource(R.string.no_matches)
                    else -> stringResource(R.string.match_count, result.current, result.total)
                })
            }
        }
    }
}
