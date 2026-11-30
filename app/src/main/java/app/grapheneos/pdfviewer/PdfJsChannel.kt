package app.grapheneos.pdfviewer

import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import app.grapheneos.pdfviewer.viewModel.PdfViewModel

import kotlinx.coroutines.flow.MutableStateFlow

class PdfJsChannel(private val viewModel: PdfViewModel) {

    private val main = Handler(Looper.getMainLooper())
    data class FindResult(val query: String, val current: Int, val total: Int)
    val findResult = MutableStateFlow<FindResult?>(null)

    @JavascriptInterface
    fun onFindResult(query: String, current: Int, total: Int) {
        findResult.value = FindResult(query, current, total)
    }

    @JavascriptInterface
    fun isVerticalScrolling(): Boolean = viewModel.verticalScrolling.value

    @JavascriptInterface
    fun getReadingInsetTop(): Float =
        if (viewModel.toolbarVisible.value) viewModel.insetTop else 0f

    @JavascriptInterface
    fun onReadingPageChanged(page: Int) {
        main.post {
            if (page in 1..viewModel.numPages.value && page != viewModel.page.value) {
                viewModel.setPage(page)
                viewModel.showPageIndicator()
            }
        }
    }

    companion object {
        internal const val MIN_ZOOM_RATIO = 0.2f
        internal const val MAX_ZOOM_RATIO = 10f
        private const val MAX_RENDER_PIXELS = 8_388_608
    }

    @JavascriptInterface
    fun setHasDocumentOutline(hasOutline: Boolean) {
        viewModel.setHasOutline(hasOutline)
    }

    @JavascriptInterface
    fun setDocumentOutline(outline: String) {
        viewModel.parseOutlineString(outline)
    }

    @JavascriptInterface
    fun getPage(): Int = viewModel.page.value

    @JavascriptInterface
    fun getZoomRatio(): Float = viewModel.zoomRatio.value

    @JavascriptInterface
    fun setZoomRatio(ratio: Float) {
        viewModel.setZoomRatio(ratio.coerceIn(MIN_ZOOM_RATIO, MAX_ZOOM_RATIO))
    }

    @JavascriptInterface
    fun getMaxRenderPixels(): Int = MAX_RENDER_PIXELS

    @JavascriptInterface
    fun getZoomFocusX(): Float = viewModel.zoomFocusX

    @JavascriptInterface
    fun getZoomFocusY(): Float = viewModel.zoomFocusY

    @JavascriptInterface
    fun getMinZoomRatio(): Float = MIN_ZOOM_RATIO

    @JavascriptInterface
    fun getMaxZoomRatio(): Float = MAX_ZOOM_RATIO

    @JavascriptInterface
    fun getInsetLeft(): Float = viewModel.insetLeft

    @JavascriptInterface
    fun getInsetTop(): Float = viewModel.insetTop

    @JavascriptInterface
    fun getInsetRight(): Float = viewModel.insetRight

    @JavascriptInterface
    fun getInsetBottom(): Float = viewModel.insetBottom

    @JavascriptInterface
    fun getDocumentOrientationDegrees(): Int = viewModel.documentOrientationDegrees.value

    @JavascriptInterface
    fun setNumPages(numPages: Int) {
        viewModel.setNumPages(numPages)
    }

    @JavascriptInterface
    fun setDocumentProperties(properties: String) {
        if (!viewModel.documentPropertiesLoaded.compareAndSet(false, true)) {
            throw SecurityException("setDocumentProperties already called")
        }
        val numPages = viewModel.numPages.value
        val uri = viewModel.uri.value ?: return
        viewModel.retrieveDocumentProperties(properties, numPages, uri)
    }

    @JavascriptInterface
    fun showPasswordPrompt() {
        viewModel.requestPasswordPrompt()
    }

    @JavascriptInterface
    fun invalidPassword() {
        viewModel.invalidPassword()
    }

    @JavascriptInterface
    fun onLoaded() {
        viewModel.validated()
    }

    @JavascriptInterface
    fun onLoadError() {
        viewModel.handleLoadError()
    }

    @JavascriptInterface
    fun getPassword(): String = viewModel.encryptedDocumentPassword
}
