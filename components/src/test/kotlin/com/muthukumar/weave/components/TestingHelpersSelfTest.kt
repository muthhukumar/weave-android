package com.muthukumar.weave.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.Popup
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.setWeaveContent
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue

/**
 * The accessibility rules of `assertWeaveA11y`, one passing and one failing composable per rule. Each failure is
 * asserted on the rule's name in the message, so a broken rule cannot pass because a different rule fired.
 */
@RunWith(RobolectricTestRunner::class)
class TestingHelpersSelfTest {
    @get:Rule val compose = createComposeRule()

    // Rule 1 — a tap action needs a role and a label.
    @Test
    fun anUnlabelledClickableFailsTheRoleOrLabelRule() {
        val message = failureOf {
            Box(Modifier.testTag("bare").size(Weave.size.touchMin).clickable {})
        }
        assertTrue(message, message.contains(ROLE_OR_LABEL))
        assertTrue(message, message.contains("bare"))
        assertTrue(message, message.contains("Fix:"))
    }

    @Test
    fun aClickableWithARoleButNoLabelFailsTheRoleOrLabelRule() {
        val message = failureOf {
            Box(Modifier.testTag("role-only").size(Weave.size.touchMin).clickable(role = Role.Button) {})
        }
        assertTrue(message, message.contains(ROLE_OR_LABEL))
        assertTrue(message, message.contains("role-only"))
    }

    @Test
    fun aDisabledControlStillNeedsALabel() {
        val message = failureOf {
            Box(Modifier.testTag("disabled").size(Weave.size.touchMin).clickable(enabled = false) {})
        }
        assertTrue(message, message.contains(ROLE_OR_LABEL))
        assertTrue(message, message.contains("disabled"))
    }

    @Test
    fun aButtonWithTextAndRolePasses() {
        passes { WeaveButton("Save", onClick = {}, modifier = Modifier.testTag("save")) }
    }

    // Rule 2 — an image is described or hidden.
    @Test
    fun anImageWithoutADescriptionFailsTheImageRule() {
        val message = failureOf {
            Box(Modifier.testTag("picture").size(Weave.size.touchMin).semantics { role = Role.Image })
        }
        assertTrue(message, message.contains(IMAGE))
        assertTrue(message, message.contains("picture"))
    }

    @Test
    fun aDescribedImageAndADecorativeImagePass() {
        passes {
            Column {
                Box(Modifier.size(Weave.size.touchMin).semantics {
                    role = Role.Image
                    contentDescription = "Monthly revenue"
                })
                WeaveImage(rememberVectorPainter(Weave.icons.photo), contentDescription = null, Modifier.size(Weave.size.touchMin))
            }
        }
    }

    @Test
    fun aHiddenImagePasses() {
        passes {
            Box(Modifier.size(Weave.size.touchMin).semantics {
                role = Role.Image
                hideFromAccessibility()
            })
        }
    }

    @Test
    @Suppress("DEPRECATION")
    fun anImageHiddenWithTheOldPropertyStillPasses() {
        // InvisibleToUser is the deprecated name for the same thing; both hide the subtree.
        passes {
            Box(Modifier.size(Weave.size.touchMin).semantics {
                role = Role.Image
                invisibleToUser()
            })
        }
    }

    @Test
    fun aHiddenSubtreeIsNotCheckedForFocusOrder() {
        // Two duplicate indexes inside a hidden panel: nothing a screen reader reads, so nothing to report.
        passes {
            Box(Modifier.size(Weave.size.touchMin).semantics { hideFromAccessibility() }) {
                Column {
                    Box(Modifier.size(Weave.size.touchMin).semantics { traversalIndex = 1f })
                    Box(Modifier.size(Weave.size.touchMin).semantics { traversalIndex = 1f })
                }
            }
        }
    }

    // Rule 3 — every touch target is at least 48dp, and extended targets must not overlap another control's bounds.
    @Test
    fun aTouchTargetAtTheTokenPasses() {
        passes {
            Box(Modifier.size(Weave.size.touchMin).semantics { contentDescription = "Open" }.clickable(role = Role.Button) {})
        }
    }

    @Test
    fun aLoneChipSmallerThanTheTargetPasses() {
        // Compose extends a small visual's tap target to 48dp; with no neighbour that target is unambiguous.
        passes {
            Box(Modifier.size(Weave.space.space8).semantics { contentDescription = "Filter" }.clickable(role = Role.Button) {})
        }
    }

    @Test
    fun twoChipsWithANormalGapPass() {
        passes {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                Box(Modifier.size(Weave.space.space8).semantics { contentDescription = "One" }.clickable(role = Role.Button) {})
                Box(Modifier.size(Weave.space.space8).semantics { contentDescription = "Two" }.clickable(role = Role.Button) {})
            }
        }
    }

    @Test
    fun packedCellsFailTheTouchTargetRule() {
        val message = failureOf {
            Row {
                Box(Modifier.testTag("left").size(Weave.space.space10).semantics { contentDescription = "Left" }.clickable(role = Role.Button) {})
                Box(Modifier.testTag("right").size(Weave.space.space10).semantics { contentDescription = "Right" }.clickable(role = Role.Button) {})
            }
        }
        assertTrue(message, message.contains(TOUCH_TARGET))
        assertTrue(message, message.contains("reaches into"))
    }

    @Test
    fun aRemoveButtonInsideAClickableChipIsNotAnOverlap() {
        // A removable chip: the chip is clickable and so is its ×. Each may reach into the other's bounds; the
        // containment is the point, not an ambiguous target.
        passes {
            Box(Modifier.size(Weave.space.space8).semantics { contentDescription = "Filter" }.clickable(role = Role.Button) {}) {
                Box(Modifier.size(Weave.space.space5).semantics { contentDescription = "Remove Filter" }.clickable(role = Role.Button) {})
            }
        }
    }

    @Test
    fun packedSiblingsInsideOneClickableParentStillFail() {
        val message = failureOf {
            Box(Modifier.size(Weave.space.space10).semantics { contentDescription = "Row" }.clickable(role = Role.Button) {}) {
                Row {
                    Box(Modifier.testTag("left").size(Weave.space.space5).semantics { contentDescription = "Left" }.clickable(role = Role.Button) {})
                    Box(Modifier.testTag("right").size(Weave.space.space5).semantics { contentDescription = "Right" }.clickable(role = Role.Button) {})
                }
            }
        }
        assertTrue(message, message.contains(TOUCH_TARGET))
        assertTrue(message, message.contains("reaches into"))
    }

    @Test
    fun aDialogDoesNotOverlapTheScreenBehindIt() {
        // The dialog is its own window: coordinates mean nothing across windows, so its Close button cannot
        // "overlap" the screen's action at the same position.
        passes {
            Box(Modifier.size(Weave.space.space8).semantics { contentDescription = "Screen action" }.clickable(role = Role.Button) {})
            Dialog(onDismissRequest = {}) {
                Box(Modifier.testTag("close").size(Weave.space.space8).semantics { contentDescription = "Close" }.clickable(role = Role.Button) {})
            }
        }
    }

    @Test
    fun aPopupDoesNotOverlapTheScreenBehindIt() {
        passes {
            Box(Modifier.size(Weave.space.space8).semantics { contentDescription = "Screen action" }.clickable(role = Role.Button) {})
            Popup(onDismissRequest = {}) {
                Box(Modifier.testTag("menu").size(Weave.space.space8).semantics { contentDescription = "Menu" }.clickable(role = Role.Button) {})
            }
        }
    }

    @Test
    fun anIconWhoseExtendedTargetReachesItsNeighbourFails() {
        val message = failureOf {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
                Box(Modifier.testTag("icon").size(Weave.space.space8).semantics { contentDescription = "Edit" }.clickable(role = Role.Button) {})
                Box(Modifier.size(Weave.space.space8).semantics { contentDescription = "Share" }.clickable(role = Role.Button) {})
            }
        }
        assertTrue(message, message.contains(TOUCH_TARGET))
        assertTrue(message, message.contains("icon"))
    }

    // Rule 4 — text is never cut off.
    @Test
    fun clippedTextFailsTheTextRule() {
        val message = failureOf {
            Box(Modifier.testTag("clipped").width(160.dp).height(Weave.size.iconLg)) {
                BasicText("This sentence is far too long to fit the short line it was given.", style = Weave.type.body)
            }
        }
        assertTrue(message, message.contains(TEXT_CLIPPED))
        assertTrue(message, message.contains("This sentence"))
    }

    @Test
    fun textThatGrowsAndAOneLineEllipsisPass() {
        passes {
            Column {
                Box(Modifier.width(160.dp)) {
                    BasicText("This sentence is far too long for one line, so it wraps onto more.", style = Weave.type.body)
                }
                BasicText("A long one-line label that ends in an ellipsis", style = Weave.type.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }

    // Rule 5 — no two nodes share a focus order.
    @Test
    fun duplicateTraversalIndexFailsTheFocusOrderRule() {
        val message = failureOf {
            Column(Modifier.testTag("group")) {
                Box(Modifier.size(Weave.size.touchMin).semantics { traversalIndex = 1f })
                Box(Modifier.size(Weave.size.touchMin).semantics { traversalIndex = 1f })
            }
        }
        assertTrue(message, message.contains(FOCUS_ORDER))
        assertTrue(message, message.contains("group"))
    }

    @Test
    fun distinctTraversalIndexesPass() {
        passes {
            Column(Modifier.testTag("group")) {
                Box(Modifier.size(Weave.size.touchMin).semantics { traversalIndex = 1f })
                Box(Modifier.size(Weave.size.touchMin).semantics { traversalIndex = 2f })
            }
        }
    }

    // Every problem in one error, and dialogs and popups are their own roots.
    @Test
    fun everyProblemIsReportedInOneError() {
        val message = failureOf {
            Box(Modifier.testTag("first").size(Weave.size.touchMin).clickable {})
            Box(
                Modifier.testTag("second").size(Weave.size.iconLg)
                    .semantics { contentDescription = "Tiny" }
                    .clickable(role = Role.Button) {},
            )
        }
        assertTrue(message, message.contains(ROLE_OR_LABEL))
        assertTrue(message, message.contains(TOUCH_TARGET))
        assertTrue(message, message.contains("first"))
        assertTrue(message, message.contains("second"))
    }

    @Test
    fun aProblemInsideADialogIsFound() {
        val message = failureOf {
            Dialog(onDismissRequest = {}) {
                Box(Modifier.testTag("in-dialog").size(Weave.size.touchMin).clickable {})
            }
        }
        assertTrue(message, message.contains(ROLE_OR_LABEL))
        assertTrue(message, message.contains("in-dialog"))
    }

    @Test
    fun aProblemInsideAPopupIsFound() {
        val message = failureOf {
            Popup(onDismissRequest = {}) {
                Box(Modifier.testTag("in-popup").size(Weave.size.touchMin).clickable {})
            }
        }
        assertTrue(message, message.contains(ROLE_OR_LABEL))
        assertTrue(message, message.contains("in-popup"))
    }

    /** Renders [content] and returns the one error [assertWeaveA11y] must throw for it. */
    private fun failureOf(content: @Composable () -> Unit): String {
        compose.setWeaveContent { content() }
        val error = try {
            compose.assertWeaveA11y()
            null
        } catch (e: AssertionError) {
            e
        }
        assertNotNull("assertWeaveA11y passed, but this content breaks a rule", error)
        return error?.message.orEmpty()
    }

    /** Renders [content] and asserts it has no accessibility problems at all. */
    private fun passes(content: @Composable () -> Unit) {
        compose.setWeaveContent { content() }
        compose.assertWeaveA11y()
    }

    private companion object {
        const val ROLE_OR_LABEL = "clickable without a role or label"
        const val IMAGE = "image without a description that is not hidden"
        const val TOUCH_TARGET = "touch target smaller than 48dp"
        const val TEXT_CLIPPED = "text clipped at the current font scale"
        const val FOCUS_ORDER = "duplicate focus order"
    }
}
