package dev.tonatiuham.dotmark.data

import android.os.Environment
import androidx.test.platform.app.InstrumentationRegistry
import dev.tonatiuham.dotmark.core.dates.SpanishDates
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertTrue
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDate
import java.util.UUID

/**
 * Support for the instrumented tests on the Z Fold (plan 03-09). Every file-touching test works in its own
 * `dotmark-instrumented-<UUID>` directory on shared storage and deletes it afterwards; nothing here ever touches
 * the user's journal or the user's Syncthing folder (T-03-26).
 */
object InstrumentedFiles {
    /**
     * Creates a new unique directory in `/storage/emulated/0`. It fails (never skips) when All files access is not
     * granted, so a run without the grant cannot pass vacuously (RESEARCH Pitfall 8).
     */
    fun newDir(): Path {
        assertTrue(
            "All files access is not granted: run `adb shell appops set --uid dev.tonatiuham.dotmark MANAGE_EXTERNAL_STORAGE allow`",
            Environment.isExternalStorageManager(),
        )
        val dir = Environment.getExternalStorageDirectory().toPath().resolve("dotmark-instrumented-" + UUID.randomUUID())
        Files.createDirectories(dir)
        return dir
    }

    /** Deletes [dir] and everything in it; tolerates a directory that is already gone. */
    fun deleteDir(dir: Path) {
        if (!Files.exists(dir)) return
        dir.toFile().deleteRecursively()
    }

    /** A repository over the real adapters; [scope] also hosts the preferences store (a unique cache file). */
    fun repository(
        scope: CoroutineScope,
        ops: FileOps = NioFileOps(),
        watcher: FileWatcher = AndroidFileWatcher(),
        permission: PermissionChecker = AndroidPermissionChecker(),
    ): FileRepository {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = DataStorePreferencesStore.create(
            File(context.cacheDir, "prefs-" + UUID.randomUUID() + ".preferences_pb"),
            scope,
        )
        return FileRepository(ops, prefs, permission, watcher, Dispatchers.IO, scope)
    }

    /**
     * Copy of `SyntheticJournal.text` in `app/src/test/java/dev/tonatiuham/dotmark/data/SyntheticJournal.kt` (same
     * algorithm), so the JVM smoke test and the device timing use the same file: exactly [lines] lines, LF
     * separators, final newline.
     */
    fun syntheticJournal(lines: Int): String {
        val out = ArrayList<String>(lines + 8)
        var year = 2026
        var date = LocalDate.of(year, 12, 31)
        out += "# $year"
        out += ""
        var n = 0
        while (out.size < lines) {
            if (date.year != year) {
                year = date.year
                out += "# $year"
                out += ""
            }
            n++
            out += SpanishDates.formatDayHeading(date)
            out += "- [ ] Tarea pendiente $n"
            out += "- [x] Tarea hecha $n"
            out += "\t- [ ] Subtarea pendiente $n"
            out += "- Nota $n"
            out += ""
            date = date.minusDays(1)
        }
        val sb = StringBuilder()
        for (i in 0 until lines) sb.append(out[i]).append('\n')
        return sb.toString()
    }
}
