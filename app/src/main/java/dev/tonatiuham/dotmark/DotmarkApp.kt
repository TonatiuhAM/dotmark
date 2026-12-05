package dev.tonatiuham.dotmark

import android.app.Application
import dev.tonatiuham.dotmark.di.AppContainer

/**
 * The single owner of the [AppContainer] for the process (ARCH-02): the repository, preferences, clock and use cases
 * are built once, on first use, and survive Activity recreation. Nothing else calls [AppContainer.create].
 */
class DotmarkApp : Application() {
    val container: AppContainer by lazy { AppContainer.create(this) }
}
