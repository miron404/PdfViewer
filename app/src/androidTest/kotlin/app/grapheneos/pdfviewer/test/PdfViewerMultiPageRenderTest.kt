package app.grapheneos.pdfviewer.test

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import app.grapheneos.pdfviewer.R
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import app.grapheneos.pdfviewer.testrules.RetryRules
import app.grapheneos.pdfviewer.RetryableComposeRule
import app.grapheneos.pdfviewer.currentPage
import app.grapheneos.pdfviewer.outlineStatus
import app.grapheneos.pdfviewer.testrules.OrientationRules
import app.grapheneos.pdfviewer.totalPages
import app.grapheneos.pdfviewer.util.PdfViewerLauncher
import app.grapheneos.pdfviewer.util.PdfViewerRobot
import app.grapheneos.pdfviewer.util.PdfViewerRobot.AppMenuItem
import app.grapheneos.pdfviewer.util.PdfViewerTestUtils
import app.grapheneos.pdfviewer.viewModel.PdfViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

/**
 * Tests multipage PDF with navigation rendering, page count, and outline.
 */
@RunWith(AndroidJUnit4::class)
class PdfViewerMultiPageRenderTest {

    private val composeRule = RetryableComposeRule()

    @get:Rule
    val rules: RuleChain = RuleChain
        .outerRule(RetryRules())
        .around(OrientationRules())
        .around(composeRule)

    private val robot = PdfViewerRobot(composeRule)

    @Before
    fun setup() {
        PdfViewerTestUtils.init(composeRule)
    }

    // Activity state

    @Test
    fun documentLoad_setsCorrectPageCount() {
        PdfViewerLauncher.launchWithTestAsset("test-multipage.pdf").use { scenario ->
            PdfViewerTestUtils.waitForDocumentFullyLoaded(scenario)

            scenario.onActivity {
                assertEquals(4, it.totalPages)
            }
        }
    }

    // Navigation rendering

    @Test
    fun navigateToNextPage_rendersNewContent() {
        PdfViewerLauncher.launchWithTestAsset("test-multipage.pdf").use { scenario ->
            PdfViewerTestUtils.waitForDocumentFullyLoaded(scenario)
            PdfViewerTestUtils.waitForCanvasRendered(scenario)
            PdfViewerTestUtils.assertTextLayerContent(scenario, "Page One Content")

            robot.clickNext()

            PdfViewerTestUtils.assertTextLayerContent(scenario, "Page Two Content")
            robot.assertBridgePage(scenario, 2)
        }
    }

    @Test
    fun navigateBackToPreviousPage_rendersOriginalContent() {
        PdfViewerLauncher.launchWithTestAsset("test-multipage.pdf").use { scenario ->
            PdfViewerTestUtils.waitForDocumentFullyLoaded(scenario)
            PdfViewerTestUtils.waitForCanvasRendered(scenario)
            PdfViewerTestUtils.assertTextLayerContent(scenario, "Page One Content")

            robot.clickNext()
            PdfViewerTestUtils.assertTextLayerContent(scenario, "Page Two Content")

            robot.clickPrevious()
            PdfViewerTestUtils.assertTextLayerContent(scenario, "Page One Content")
            robot.assertBridgePage(scenario, 1)
        }
    }

    @Test
    fun navigateFirstAndLast_rendersCorrectContent() {
        PdfViewerLauncher.launchWithTestAsset("test-multipage.pdf").use { scenario ->
            PdfViewerTestUtils.waitForDocumentFullyLoaded(scenario)
            PdfViewerTestUtils.waitForCanvasRendered(scenario)
            PdfViewerTestUtils.assertTextLayerContent(scenario, "Page One Content")

            robot.click(AppMenuItem.Last)
            PdfViewerTestUtils.assertTextLayerContent(scenario, "Page Four Content")
            robot.assertBridgePage(scenario, 4)

            robot.click(AppMenuItem.First)
            PdfViewerTestUtils.assertTextLayerContent(scenario, "Page One Content")
            robot.assertBridgePage(scenario, 1)
        }
    }

    @Test
    fun navigationButtonStates_updateAfterRenderedNavigation() {
        PdfViewerLauncher.launchWithTestAsset("test-multipage.pdf").use { scenario ->
            PdfViewerTestUtils.waitForDocumentFullyLoaded(scenario)
            PdfViewerTestUtils.waitForCanvasRendered(scenario)

            robot.assertNavigationState(previousEnabled = false, nextEnabled = true)

            robot.click(AppMenuItem.Last)
            PdfViewerTestUtils.assertTextLayerContent(scenario, "Page Four Content")

            robot.assertNavigationState(previousEnabled = true, nextEnabled = false)
        }
    }

    @Test
    fun searchAndScroll_preserveTheSelectedPage() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        PdfViewerLauncher.launchWithTestAsset("test-multipage.pdf").use { scenario ->
            PdfViewerTestUtils.waitForCanvasRendered(scenario)
            robot.click(AppMenuItem.Find)
            composeRule.onNode(hasSetTextAction()).performTextInput("content")
            fun waitForMatch(page: Int) = PdfViewerTestUtils.pollUntil {
                PdfViewerTestUtils.evaluateJs(scenario,
                    """document.querySelector('#reading .page[data-page-number="$page"] .highlight.selected')?.textContent?.toLowerCase()"""
                ) == "\"content\""
            }
            waitForMatch(1)
            composeRule.onNodeWithContentDescription(context.getString(R.string.next_match)).performClick()
            waitForMatch(2)
            composeRule.onNodeWithContentDescription(context.getString(R.string.action_close)).performClick()
            PdfViewerTestUtils.assertTextLayerContent(scenario, "Page Two Content")

            robot.click(AppMenuItem.VerticalScrolling)
            PdfViewerTestUtils.pollUntil {
                PdfViewerTestUtils.evaluateJs(scenario, "document.querySelectorAll('#reading .page').length") == "4"
            }
            PdfViewerTestUtils.evaluateJs(scenario, "document.querySelector('#reading .page:last-of-type').scrollIntoView()")
            PdfViewerTestUtils.pollUntil { PdfViewerTestUtils.evaluateJs(scenario, "channel.getPage()") == "4" }
            robot.click(AppMenuItem.VerticalScrolling)
            PdfViewerTestUtils.assertTextLayerContent(scenario, "Page Four Content")
        }
    }

    @Test
    fun highlightedWordsFollowThePrintedTextInsideMarkedContent() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        PdfViewerLauncher.launchWithTestAsset("test-marked-text.pdf").use { scenario ->
            PdfViewerTestUtils.waitForCanvasRendered(scenario)
            composeRule.onNodeWithContentDescription(context.getString(R.string.find_in_document)).performClick()
            composeRule.onNode(hasSetTextAction()).performTextInput("Needle")
            // The test PDF is 400 × 600 pt. Its two words start at x=96 and x=182,
            // with baselines 210 and 460 pt from the top of the printed page.
            PdfViewerTestUtils.pollUntil(description = { "Highlights should cover both printed words" }) {
                PdfViewerTestUtils.evaluateJs(scenario, """
                    (() => {
                        const canvas = document.querySelector('#reading .canvasWrapper canvas');
                        const marks = [...document.querySelectorAll('#reading .highlight')];
                        if (!canvas || marks.length !== 2) return false;
                        const page = canvas.getBoundingClientRect();
                        return marks.every((mark, i) => {
                            const rect = mark.getBoundingClientRect();
                            const x = (rect.left - page.left) * 400 / page.width;
                            const baseline = page.top + [210, 460][i] * page.height / 600;
                            return Math.abs(x - [96, 182][i]) < 5 &&
                                rect.top < baseline && rect.bottom >= baseline &&
                                rect.width > page.width * 0.1;
                        });
                    })()
                """.trimIndent()) == "true"
            }
        }
    }

    // Outline

    @Test
    fun documentWithOutline_outlineIsAvailable() {
        PdfViewerLauncher.launchWithTestAsset("test-multipage.pdf").use { scenario ->
            PdfViewerTestUtils.waitForDocumentFullyLoaded(scenario)
            PdfViewerTestUtils.waitForOutlineAvailable(scenario)

            scenario.onActivity {
                assertTrue("hasOutline should be true", it.viewModel.hasOutline())
                assertEquals(
                    PdfViewModel.OutlineStatus.Available,
                    it.outlineStatus
                )
            }

            robot.assertMenuItemVisible(AppMenuItem.Outline, expected = true)
        }
    }

    @Test
    fun outlineRequest_producesLoadedEntries() {
        PdfViewerLauncher.launchWithTestAsset("test-multipage.pdf").use { scenario ->
            PdfViewerTestUtils.waitForDocumentFullyLoaded(scenario)
            PdfViewerTestUtils.waitForOutlineAvailable(scenario)

            robot.requestOutline(scenario)
            PdfViewerTestUtils.waitForOutlineLoaded(scenario)

            val outlineSize = robot.getLoadedOutlineSize(scenario)
            assertEquals(
                "Outline should have 4 entries (one per section)",
                4, outlineSize
            )
        }
    }

    @Test
    fun outlineNavigation_tapEntry_navigatesAndRenders() {
        PdfViewerLauncher.launchWithTestAsset("test-multipage.pdf").use { scenario ->
            PdfViewerTestUtils.waitForDocumentFullyLoaded(scenario)
            PdfViewerTestUtils.waitForCanvasRendered(scenario)
            PdfViewerTestUtils.waitForOutlineAvailable(scenario)

            robot.openOutlineFragment()
            robot.waitForOutlineEntries()
            robot.clickOutlineEntry(1)

            PdfViewerTestUtils.assertTextLayerContent(scenario, "Page Two Content")
            robot.assertBridgePage(scenario, 2)

            scenario.onActivity {
                assertEquals(2, it.currentPage)
            }
        }
    }

    @Test
    fun outlineFragment_dismissesOnBackPress() {
        PdfViewerLauncher.launchWithTestAsset("test-multipage.pdf").use { scenario ->
            PdfViewerTestUtils.waitForDocumentFullyLoaded(scenario)
            PdfViewerTestUtils.waitForOutlineAvailable(scenario)

            robot.openOutlineFragment()
            robot.waitForOutlineEntries()

            UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).pressBack()
            robot.waitForOutlineFragmentDismissed()
        }
    }
}
