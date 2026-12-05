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
 * Starts the repository once when the composition is entered (it publishes `NoFile` when no active file is stored,
 * so a first launch leaves `Loading`) and binds observation to the host lifecycle.
 */
@Composable
fun RepositoryLifecycleEffect(repository: FileRepository) {
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(Unit) { repository.start() }
    LaunchedEffect(lifecycleOwner) { observeWhileStarted(lifecycleOwner.lifecycle, repository) }
}
