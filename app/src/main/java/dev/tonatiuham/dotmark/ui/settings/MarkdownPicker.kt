package dev.tonatiuham.dotmark.ui.settings

import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

/**
 * The types the system document picker is asked for. Markdown has no single registered type and several providers
 * report `.md` as plain text or as generic bytes, so all four are offered; the name is gated afterwards by
 * `FilePathResolver` (D-14, ADR-143).
 */
internal val MARKDOWN_MIME_TYPES = arrayOf("text/markdown", "text/x-markdown", "text/plain", "application/octet-stream")

/**
 * The system document picker for a `.md` file. Returns the function that opens it. The result reaches [onResult] as the
 * authority and the document id of the chosen URI: both null when the user cancels; the authority and a null id when the
 * URI is not a document URI (it then cannot be a real path). The URI itself never leaves this function, so nothing
 * downstream can read or keep it (D-13).
 */
@Composable
fun rememberMarkdownPicker(onResult: (authority: String?, documentId: String?) -> Unit): () -> Unit {
    val latest by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) {
            latest(null, null)
        } else {
            val documentId = try {
                DocumentsContract.getDocumentId(uri)
            } catch (_: IllegalArgumentException) {
                null
            }
            // A URI without an authority is not a cancel: the empty authority is refused as not local.
            latest(uri.authority ?: "", documentId)
        }
    }
    return remember(launcher) { { launcher.launch(MARKDOWN_MIME_TYPES) } }
}
