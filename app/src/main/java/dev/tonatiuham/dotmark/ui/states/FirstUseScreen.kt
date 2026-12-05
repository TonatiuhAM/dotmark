package dev.tonatiuham.dotmark.ui.states

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import dev.tonatiuham.dotmark.ui.permissions.allFilesAccessIntent
import dev.tonatiuham.dotmark.ui.permissions.startSystemSettings
import dev.tonatiuham.dotmark.ui.settings.ACTION_GRANT_STORAGE

/** Copy of the first-use screen (UI-SPEC "Copywriting Contract", spec 04 section 3.1). */
internal const val FIRST_USE_HEADING = "Antes de empezar"
internal const val FIRST_USE_BODY =
    "dotmark necesita acceso a todos los archivos para guardar tus cambios de forma segura, con un archivo temporal " +
        "y un rename, en la carpeta de Syncthing. Sin este permiso no puede escribir en tu archivo."
internal const val ACTION_PICK_MARKDOWN = "Elegir archivo .md"

/**
 * Returns the function that opens the system "Acceso a todos los archivos" screen of this package. The intent targets
 * only this package's URI and adds no exported component (T-04-34); a phone without that screen opens nothing.
 */
@Composable
fun rememberGrantAccess(): () -> Unit {
    val context = LocalContext.current
    return remember(context) { { context.startSystemSettings(allFilesAccessIntent(context.packageName)) } }
}

/**
 * The first-use screen, when no active file is stored (STATE-01, spec 04 section 3.1): step 1 "Conceder acceso" above
 * step 2 "Elegir archivo .md". Step 1 is available while the access is not [granted]; step 2 only once it is, so the
 * picker is never offered before the app can write next to the chosen file.
 */
@Composable
fun FirstUseScreen(
    granted: Boolean,
    onGrant: () -> Unit,
    onPick: () -> Unit,
    overlays: @Composable BoxScope.() -> Unit = {},
) {
    StateCard(
        heading = FIRST_USE_HEADING,
        body = FIRST_USE_BODY,
        primary = StateAction(ACTION_GRANT_STORAGE, onGrant, enabled = !granted),
        secondary = StateAction(ACTION_PICK_MARKDOWN, onPick, enabled = granted),
        overlays = overlays,
    )
}
