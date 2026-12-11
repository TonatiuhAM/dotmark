package dev.tonatiuham.dotmark.ui

import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.ComposeTestRule
import org.junit.Assert.assertTrue
import org.robolectric.annotation.GraphicsMode
import org.robolectric.config.ConfigurationRegistry

/**
 * Whether TalkBack reaches [node], read where TalkBack reads it: the node Compose gives the accessibility services for it.
 * Compose gives none for a node that something in front of it covers (a scrim over the window), and it hides only the node
 * that carries `hideFromAccessibility` itself, not what is inside it. So an ancestor with that property is not enough. Only
 * with the native graphics of Robolectric.
 */
internal fun talkBackReaches(view: View, node: SemanticsNode): Boolean {
    // What covers what is worked out with android.graphics.Region, which only the native graphics compute.
    check(ConfigurationRegistry.get(GraphicsMode.Mode::class.java) == GraphicsMode.Mode.NATIVE) { "needs @GraphicsMode(NATIVE)" }
    invalidate(view)
    val info = view.accessibilityNodeProvider?.createAccessibilityNodeInfo(node.id) ?: return false
    return info.isVisibleToUser
}

/**
 * Compose keeps the nodes it gave out until it learns that something changed, and with no accessibility service on it only
 * learns of some changes. Read afresh every time.
 */
private fun invalidate(view: View) {
    val delegate = view.javaClass.getDeclaredField("composeAccessibilityDelegate").apply { isAccessible = true }.get(view)
    delegate.javaClass.getDeclaredField("currentSemanticsNodesInvalidated").apply { isAccessible = true }.setBoolean(delegate, true)
}

/** The view of [rule] that holds the composition. */
internal fun composeView(rule: ComposeTestRule): View {
    val root = (rule as AndroidComposeTestRule<*, *>).activity.window.decorView
    return checkNotNull(root.find { it.javaClass.name == "androidx.compose.ui.platform.AndroidComposeView" }) { "no composition" }
}

private fun View.find(predicate: (View) -> Boolean): View? {
    if (predicate(this)) return this
    if (this is ViewGroup) for (i in 0 until childCount) getChildAt(i).find(predicate)?.let { return it }
    return null
}

/** Matches a node that TalkBack reaches ([talkBackReaches]). */
internal fun ComposeTestRule.reachedByTalkBack(): SemanticsMatcher =
    SemanticsMatcher("is reached by TalkBack") { talkBackReaches(composeView(this), it) }

/**
 * Fails if TalkBack reaches any node that [matcher] matches, each node of the unmerged tree on its own. A node that is not in
 * the tree at all is not reached.
 */
internal fun ComposeTestRule.assertNotReachedByTalkBack(matcher: SemanticsMatcher, what: String = matcher.description) {
    val view = composeView(this)
    val reached = onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().filter { talkBackReaches(view, it) }
    assertTrue("$what: TalkBack reaches ${reached.size} node(s) ${reached.map { it.config }}", reached.isEmpty())
}
