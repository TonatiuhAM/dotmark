package dev.tonatiuham.dotmark.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout

/**
 * Cancels everything this view model runs and waits for it to end, for a test that sets `Dispatchers.Main`: what the
 * repository still publishes from its own threads resumes the collectors of the view model on Main, and while the test
 * resets Main that fails, in this test or in a later one of the same JVM.
 */
internal fun ViewModel.endAndWait() = runBlocking { withTimeout(5_000) { viewModelScope.coroutineContext.job.cancelAndJoin() } }
