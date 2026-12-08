package dev.tonatiuham.dotmark.data

import dev.tonatiuham.dotmark.core.action.Actions
import dev.tonatiuham.dotmark.core.dates.SpanishDates
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExecutorCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.nio.file.Files
import java.time.LocalDate
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class WriteSerializationTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val dispatcher: ExecutorCoroutineDispatcher = Executors.newFixedThreadPool(4).asCoroutineDispatcher()

    @After
    fun tearDown() {
        dispatcher.close()
    }

    private val day = LocalDate.of(2026, 12, 1)

    private fun heading(): String = SpanishDates.formatDayHeading(day)

    private fun utf8(text: String) = text.toByteArray(Charsets.UTF_8)

    private fun create(text: String) = Actions.createEntry(day, NewEntryKind.TASK, text, emptyList())

    @Test
    fun concurrentWritesNeverOverlap() = runBlocking {
        val dir = folder.root.toPath()
        val file = dir.resolve("bujo.md")
        Files.write(file, utf8("# 2026\n\n${heading()}\n- [ ] a\n"))
        val ops = FaultyFileOps()
        val active = AtomicInteger()
        val maxActive = AtomicInteger()
        ops.beforeWriteNew = {
            val now = active.incrementAndGet()
            maxActive.updateAndGet { maxOf(it, now) }
            Thread.sleep(10)
        }
        ops.beforeReplace = { _, _ -> active.decrementAndGet() }
        val repo = testRepository(ops = ops, dispatcher = dispatcher)
        repo.setActiveFile(file.toString())

        val outcomes = (1..20).map { n -> async(Dispatchers.Default) { repo.write(create("t$n"), file.toString()) } }.awaitAll()

        assertTrue(outcomes.all { it is WriteOutcome.Written })
        assertEquals(1, maxActive.get())
        val lines = String(Files.readAllBytes(file), Charsets.UTF_8).lines()
        for (n in 1..20) assertEquals("t$n", 1, lines.count { it == "- [ ] t$n" })
        assertEquals(listOf("bujo.md"), NioFileOps().list(dir))
    }

    @Test
    fun cancelledCallerDoesNotAbandonWrite() = runBlocking {
        val dir = folder.root.toPath()
        val file = dir.resolve("bujo.md")
        Files.write(file, utf8("# 2026\n\n${heading()}\n- [ ] a\n"))
        val ops = FaultyFileOps()
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        ops.beforeWriteNew = {
            entered.countDown()
            release.await(10, TimeUnit.SECONDS)
        }
        val repo = testRepository(ops = ops, dispatcher = dispatcher)
        repo.setActiveFile(file.toString())

        val caller = launch(Dispatchers.Default) { repo.write(create("b"), file.toString()) }
        assertTrue("write must reach the temp write", entered.await(10, TimeUnit.SECONDS))
        caller.cancelAndJoin()
        release.countDown()
        repo.refresh()

        assertEquals(
            "# 2026\n\n${heading()}\n- [ ] a\n- [ ] b\n",
            String(Files.readAllBytes(file), Charsets.UTF_8),
        )
        assertEquals(listOf("bujo.md"), NioFileOps().list(dir))
    }

    @Test
    fun eachWriteRereads() = runBlocking {
        val file = folder.root.toPath().resolve("bujo.md")
        Files.write(file, utf8("# 2026\n\n${heading()}\n- [ ] a\n"))
        val repo = testRepository(dispatcher = dispatcher)
        repo.setActiveFile(file.toString())

        assertTrue(repo.write(create("b"), file.toString()) is WriteOutcome.Written)
        Files.write(file, utf8("# 2026\n\n${heading()}\n- [ ] a\n- [ ] b\n- [ ] externa\n"))
        assertTrue(repo.write(create("c"), file.toString()) is WriteOutcome.Written)

        assertEquals(
            "# 2026\n\n${heading()}\n- [ ] a\n- [ ] b\n- [ ] externa\n- [ ] c\n",
            String(Files.readAllBytes(file), Charsets.UTF_8),
        )
    }
}
