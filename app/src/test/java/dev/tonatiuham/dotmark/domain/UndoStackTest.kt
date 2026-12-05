package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.core.action.ActionKind
import dev.tonatiuham.dotmark.core.action.AttemptedAction
import dev.tonatiuham.dotmark.core.action.EditAction
import dev.tonatiuham.dotmark.core.edit.Edit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class UndoStackTest {
    private val model = modelOf("# 2026\n\n- [ ] a\n")

    private fun entry(n: Int, kind: UndoKind = UndoKind.COMPLETED): UndoEntry =
        UndoEntry(kind, EditAction(AttemptedAction(ActionKind.UNDO, "entry $n"), model, Edit.NONE))

    private fun UndoEntry.id(): String = action.attempted.targetLine!!

    @Test
    fun nineteenPushesKeepAll() {
        val stack = UndoStack()
        repeat(19) { stack.push(entry(it)) }
        assertEquals(19, stack.size)
    }

    @Test
    fun twentiethPushKeepsTwenty() {
        val stack = UndoStack()
        repeat(20) { stack.push(entry(it)) }
        assertEquals(20, stack.size)
        assertEquals("entry 0", drain(stack).last())
    }

    @Test
    fun twentyFirstPushDropsTheOldest() {
        val stack = UndoStack()
        repeat(21) { stack.push(entry(it)) }
        assertEquals(20, stack.size)
        val order = drain(stack)
        assertEquals("entry 20", order.first())
        assertEquals("entry 1", order.last())
        assertFalse(order.contains("entry 0"))
    }

    @Test
    fun popReturnsReversePushOrderAndNullWhenEmpty() {
        val stack = UndoStack()
        assertNull(stack.pop())
        stack.push(entry(1))
        stack.push(entry(2))
        stack.push(entry(3))
        assertEquals(listOf("entry 3", "entry 2", "entry 1"), drain(stack))
        assertNull(stack.pop())
        assertEquals(0, stack.size)
    }

    @Test
    fun peekDoesNotChangeSize() {
        val stack = UndoStack()
        assertNull(stack.peek())
        stack.push(entry(1))
        stack.push(entry(2))
        assertEquals("entry 2", stack.peek()!!.id())
        assertEquals("entry 2", stack.peek()!!.id())
        assertEquals(2, stack.size)
    }

    @Test
    fun orderIsPushOrderWithNoTimestamps() {
        val stack = UndoStack()
        val first = entry(1, UndoKind.MIGRATED)
        val second = entry(2, UndoKind.CANCELLED)
        // Both pushed back to back, well inside one millisecond: order must still be the push order.
        stack.push(first)
        stack.push(second)
        assertSame(second, stack.pop())
        assertSame(first, stack.pop())
    }

    @Test
    fun clearEmptiesAndIncrementsGeneration() {
        val stack = UndoStack()
        stack.push(entry(1))
        val before = stack.generation
        stack.clear()
        assertEquals(0, stack.size)
        assertNull(stack.peek())
        assertEquals(before + 1, stack.generation)
    }

    @Test
    fun pushIfGenerationAfterClearPushesNothing() {
        val stack = UndoStack()
        val seen = stack.generation
        assertTrue(stack.pushIfGeneration(entry(1), seen))
        stack.clear()
        assertFalse(stack.pushIfGeneration(entry(2), seen))
        assertEquals(0, stack.size)
        assertTrue(stack.pushIfGeneration(entry(3), stack.generation))
        assertEquals(1, stack.size)
    }

    @Test
    fun popWithGenerationReturnsTheEntryAndItsGenerationAndNullWhenEmpty() {
        val stack = UndoStack()
        assertNull(stack.popWithGeneration())
        val pushed = entry(1)
        stack.push(pushed)
        val popped = stack.popWithGeneration()!!
        assertSame(pushed, popped.entry)
        assertEquals(stack.generation, popped.generation)
        assertEquals(0, stack.size)
        assertNull(stack.top.value)
        stack.clear()
        assertFalse(stack.pushIfGeneration(popped.entry, popped.generation))
        assertEquals(0, stack.size)
    }

    @Test
    fun topFollowsEveryMutation() {
        val stack = UndoStack()
        assertNull(stack.top.value)
        stack.push(entry(1))
        assertEquals("entry 1", stack.top.value!!.id())
        stack.push(entry(2))
        assertEquals("entry 2", stack.top.value!!.id())
        stack.pop()
        assertEquals("entry 1", stack.top.value!!.id())
        stack.pop()
        assertNull(stack.top.value)
        stack.push(entry(3))
        stack.clear()
        assertNull(stack.top.value)
    }

    private fun drain(stack: UndoStack): List<String> {
        val out = ArrayList<String>()
        while (true) out += (stack.pop() ?: break).id()
        return out
    }
}
