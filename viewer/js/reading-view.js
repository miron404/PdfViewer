import { AnnotationEditorType, AnnotationMode, PixelsPerInch } from "pdfjs-dist";
import { EventBus, FindState, PDFFindController, PDFLinkService, PDFViewer, ScrollMode } from "pdfjs-dist/web/pdf_viewer.mjs";

class CenteredFindController extends PDFFindController {
    scrollMatchIntoView({ element, pageIndex, matchIndex }) {
        if (!element) return;
        // Let PDF.js decide when to scroll, and change only the alignment.
        super.scrollMatchIntoView({
            pageIndex,
            matchIndex,
            element: {
                scrollIntoView: options => element.scrollIntoView({ ...options, block: "center" })
            }
        });
    }
}

// PDF.js manages the visible page canvases and the document-wide text index.
export class ReadingView {
    constructor(pdf, vertical) {
        this.container = document.getElementById("reading");
        this.container.hidden = false;
        this.abort = new AbortController();
        this.events = new EventBus();
        const links = new PDFLinkService({ eventBus: this.events });
        links.externalLinkEnabled = false;
        this.finder = new CenteredFindController({ eventBus: this.events, linkService: links });
        this.viewer = new PDFViewer({
            container: this.container,
            eventBus: this.events,
            linkService: links,
            findController: this.finder,
            maxCanvasPixels: channel.getMaxRenderPixels(),
            annotationEditorMode: AnnotationEditorType.DISABLE,
            annotationMode: AnnotationMode.ENABLE,
            enableAutoLinking: false,
            enableSelectionRendering: false,
            enableDetailCanvas: false,
            abortSignal: this.abort.signal
        });
        links.setViewer(this.viewer);
        links.setDocument(pdf);
        this.vertical = vertical;
        this.events.on("pagesinit", () => {
            this.ready = true;
            const initialPage = channel.getPage();
            this.setVertical(this.vertical);
            this.render(0, initialPage);
        });
        this.events.on("annotationlayerrendered", ({ source }) => {
            const layer = source.annotationLayer?.div;
            if (layer) layer.inert = true;
        });
        this.events.on("pagechanging", ({ pageNumber }) => {
            if (this.ready) channel.onReadingPageChanged(pageNumber);
        });
        this.events.on("updatefindcontrolstate", ({ state, matchesCount, rawQuery }) => {
            if (rawQuery !== this.query) return;
            if (state === FindState.PENDING) {
                this.report(0, -1);
            } else if (state === FindState.NOT_FOUND || matchesCount.total > 0) {
                this.report(matchesCount.current, matchesCount.total);
            }
        });
        this.events.on("updatefindmatchescount", ({ matchesCount }) => {
            if (matchesCount.total > 0) this.report(matchesCount.current, matchesCount.total);
        });
        this.updateInsets();
        this.viewer.setDocument(pdf);
    }

    report(current, total) {
        if (this.query) channel.onFindResult(this.query, current, total);
    }

    updateInsets() {
        const ratio = globalThis.devicePixelRatio;
        const style = this.container.style;
        style.top = channel.getReadingInsetTop() / ratio + "px";
        style.bottom = channel.getInsetBottom() / ratio + "px";
        style.left = channel.getInsetLeft() / ratio + "px";
        style.right = channel.getInsetRight() / ratio + "px";
    }

    setVertical(vertical) {
        this.vertical = vertical;
        if (this.ready) this.viewer.scrollMode = vertical ? ScrollMode.VERTICAL : ScrollMode.PAGE;
    }

    render(zoom, page) {
        if (!this.ready) return;
        const degrees = channel.getDocumentOrientationDegrees();
        if (this.viewer.pagesRotation !== degrees) this.viewer.pagesRotation = degrees;
        const scale = channel.getZoomRatio() / PixelsPerInch.PDF_TO_CSS_UNITS;
        if (!scale) {
            this.viewer.currentScaleValue = "page-width";
            channel.setZoomRatio(this.viewer.currentScale * PixelsPerInch.PDF_TO_CSS_UNITS);
        } else if (zoom === 2) {
            const ratio = globalThis.devicePixelRatio;
            this.viewer.updateScale({
                scaleFactor: scale / this.viewer.currentScale,
                drawingDelay: 200,
                origin: [channel.getZoomFocusX() / ratio, channel.getZoomFocusY() / ratio]
            });
        } else if (this.viewer.currentScale !== scale) {
            this.viewer.currentScale = scale;
        }
        if (!zoom && page !== this.viewer.currentPageNumber) this.viewer.currentPageNumber = page;
    }

    find(query, direction) {
        const hasQuery = query.trim().length > 0;
        if (hasQuery !== this.container.classList.contains("find-active")) {
            const scrollTop = this.container.scrollTop;
            const paddingTop = () => parseFloat(getComputedStyle(this.viewer.viewer).paddingTop);
            const oldPadding = paddingTop();
            this.container.classList.toggle("find-active", hasQuery);
            this.container.scrollTop = scrollTop + paddingTop() - oldPadding;
        }
        this.query = query;
        if (!hasQuery) {
            this.events.dispatch("findbarclose", { source: this });
            return;
        }
        this.events.dispatch("find", {
            source: this, query, type: direction ? "again" : "",
            findPrevious: direction < 0, highlightAll: true, caseSensitive: false,
            entireWord: false, matchDiacritics: false
        });
    }

    destroy() {
        this.ready = false;
        this.query = "";
        this.viewer.setDocument(null);
        this.abort.abort();
        this.container.classList.remove("find-active");
        this.container.hidden = true;
    }
}
