package dev.tonatiuham.dotmark.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import dev.tonatiuham.dotmark.data.FileRepository
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.withContext

/**
 * SC-03: the active file is observed only while [lifecycle] is STARTED. Each START re-reads the file (the resume
 * hook, spec 04 section 3.7) before observation resumes; each STOP, and a cancellation of the caller, stops the
 * watcher. [FileRepository.stopObserving] is a suspend function, so it runs under [NonCancellable] in `finally`: a
 * cancelled collector must not leave the file watcher running in the background (no service, ADR-062).
 */
suspend fun observeWhileStarted(lifecycle: Lifecycle, repository: FileRepository) {
    lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
        repository.refresh()
        repository.startObserving()
        try {
            awaitCancellation()
        } finally {
            withContext(NonCancellable) { repository.stopObserving() }
        }
    }
}

/**
 * Starts the repository (it publishes `NoFile` when no active file is stored, so a first launch leaves `Loading`) and
 * then binds observation to the host lifecycle, in one coroutine: the first `refresh()` of the observer can never run
 * before the stored active file is loaded (it would publish `NoFile` for a user who has a file). [ensureStarted] is
 * idempotent per process-scoped owner (the ViewModel), so an Activity recreation does not start the repository again.
 */
@Composable
fun RepositoryLifecycleEffect(repository: FileRepository, ensureStarted: suspend () -> Unit = { repository.start() }) {
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        ensureStarted()
        observeWhileStarted(lifecycleOwner.lifecycle, repository)
    }
}
