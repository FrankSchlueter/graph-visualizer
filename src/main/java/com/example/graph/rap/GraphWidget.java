package com.example.graph.rap;

import com.example.graph.layout.HierarchicalLayout;
import com.example.graph.layout.LayoutAlgorithm;
import com.example.graph.layout.LayoutResult;
import com.example.graph.model.GraphModel;
import com.example.graph.view.JsonModelSerializer;

import org.eclipse.swt.SWT;
import org.eclipse.swt.browser.Browser;
import org.eclipse.swt.browser.BrowserFunction;
import org.eclipse.swt.browser.ProgressEvent;
import org.eclipse.swt.browser.ProgressListener;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * RAP/RWT-Widget, das einen Graphen als SVG in einem
 * {@link Browser} rendert.
 *
 * <p>Das Widget ist schlank gehalten:
 * <ul>
 *   <li>Ein {@link Browser} enthält eine Inline-HTML-Seite mit
 *       Inline-CSS/JS — so ist die Demo in sich geschlossen und
 *       unabhängig vom ServletContext.</li>
 *   <li>Java → JS: nach dem Laden wird das Modell (inkl. Layout) als
 *       JSON-Variable an JS übergeben
 *       ({@code window.__model = &lt;json&gt;; window.__render();}).</li>
 *   <li>JS → Java: fünf {@link BrowserFunction}s werden registriert
 *       (Node-Klick/Selektion, Edge-Klick/Selektion, Layout-Wechsel).</li>
 *   <li>Layout: Standard ist {@link HierarchicalLayout}; kann über
 *       {@link #setLayoutAlgorithm(LayoutAlgorithm)} ersetzt werden.
 *       {@link #refresh()} re-berechnet Layout und schickt es an JS.</li>
 * </ul>
 *
 * <p>Beispiel:
 * <pre>{@code
 * GraphModel model = ExampleGraphGenerator.createExample();
 * GraphWidget w = new GraphWidget(parent, model);
 * w.setOnNodeClick((id, url) -> System.out.println("node " + id + " url=" + url));
 * w.setOnLayoutChange(name -> {
 *     switch (name) {
 *         case "radial" -> w.setLayoutAlgorithm(new RadialLayout());
 *         case "force"  -> w.setLayoutAlgorithm(new ForceDirectedLayout());
 *     }
 *     w.refresh();
 * });
 * }</pre>
 */
public class GraphWidget {

    public interface NodeClickHandler {
        void onNodeClick(String nodeId, String urlOrNull);
    }
    public interface NodeSelectHandler {
        void onNodeSelect(String nodeId, boolean selected);
    }
    public interface NodeMoveHandler {
        void onNodeMoved(String nodeId, double x, double y);
    }
    public interface EdgeClickHandler {
        void onEdgeClick(String edgeId);
    }
    public interface EdgeSelectHandler {
        void onEdgeSelect(String edgeId, boolean selected);
    }
    public interface LayoutChangeHandler {
        void onLayoutChange(String algorithmName);
    }

    private final Browser browser;
    private final GraphModel model;
    private final BrowserFunction nodeClickFn;
    private final BrowserFunction nodeSelectFn;
    private final BrowserFunction nodeMoveFn;
    private final BrowserFunction edgeClickFn;
    private final BrowserFunction edgeSelectFn;
    private final BrowserFunction layoutChangeFn;

    private LayoutAlgorithm layoutAlgorithm = new HierarchicalLayout();

    private NodeClickHandler    onNodeClick;
    private NodeSelectHandler   onNodeSelect;
    private NodeMoveHandler     onNodeMove;
    private EdgeClickHandler    onEdgeClick;
    private EdgeSelectHandler   onEdgeSelect;
    private LayoutChangeHandler onLayoutChange;

    public GraphWidget(Composite parent, GraphModel model) {
        this.model = Objects.requireNonNull(model);

        Composite container = new Composite(parent, SWT.NONE);
        container.setLayout(new FillLayout());

        this.browser = new Browser(container, SWT.NONE);
        this.nodeClickFn    = new NodeClickFn(browser,    "javaOnNodeClick",    this);
        this.nodeSelectFn   = new NodeSelectFn(browser,   "javaOnNodeSelect",   this);
        this.nodeMoveFn     = new NodeMoveFn(browser,     "javaOnNodeMoved",    this);
        this.edgeClickFn    = new EdgeClickFn(browser,    "javaOnEdgeClick",    this);
        this.edgeSelectFn   = new EdgeSelectFn(browser,   "javaOnEdgeSelect",   this);
        this.layoutChangeFn = new LayoutChangeFn(browser, "javaOnLayoutChange", this);

        browser.addProgressListener(new ProgressListener() {
            @Override public void changed(ProgressEvent event) {}
            @Override public void completed(ProgressEvent event) { pushModel(); }
        });
        browser.setText(loadHtmlPage());
    }

    public void setLayoutAlgorithm(LayoutAlgorithm algo) {
        this.layoutAlgorithm = Objects.requireNonNull(algo);
    }

    public LayoutAlgorithm layoutAlgorithm() { return layoutAlgorithm; }

    public void setOnNodeClick(NodeClickHandler h)       { this.onNodeClick    = h; }
    public void setOnNodeSelect(NodeSelectHandler h)     { this.onNodeSelect   = h; }
    public void setOnNodeMove(NodeMoveHandler h)         { this.onNodeMove     = h; }
    public void setOnEdgeClick(EdgeClickHandler h)       { this.onEdgeClick    = h; }
    public void setOnEdgeSelect(EdgeSelectHandler h)     { this.onEdgeSelect   = h; }
    public void setOnLayoutChange(LayoutChangeHandler h) { this.onLayoutChange = h; }

    /** Re-Berechnet das Layout und schickt das Modell an die JS-Seite. */
    public void refresh() {
        pushModel();
    }

    public Browser getBrowser() { return browser; }
    public GraphModel getModel() { return model; }

    // ------------------------------------------------------------------
    // Push Java → JS
    // ------------------------------------------------------------------

    private void pushModel() {
        LayoutResult layout = layoutAlgorithm.compute(model);
        String json = JsonModelSerializer.toJson(model, layout);
        String script = "(function(){"
                + "try { window.__model = " + json + "; }"
                + "catch(e){ console.error('model push failed', e); }"
                + "if (window.__render) window.__render();"
                + "})();";
        if (script.length() > 200_000) {
            chunkedPush(json);
        } else {
            browser.execute(script);
        }
    }

    private void chunkedPush(String json) {
        int chunk = 180_000;
        for (int off = 0; off < json.length(); off += chunk) {
            int end = Math.min(json.length(), off + chunk);
            String part = json.substring(off, end)
                    .replace("\\", "\\\\")
                    .replace("'", "\\'")
                    .replace("\n", " ");
            String op = off == 0 ? "=" : "+=";
            browser.execute("window.__modelChunk " + op + " '" + part + "';");
        }
        browser.execute("try{ window.__model = JSON.parse(window.__modelChunk); }"
                + "catch(e){ console.error('chunk parse failed', e); }"
                + "if (window.__render) window.__render();");
    }

    // ------------------------------------------------------------------
    // HTML laden
    // ------------------------------------------------------------------

    private static String loadHtmlPage() {
        try (InputStream in = GraphWidget.class.getResourceAsStream(
                "/visualization/graph.html")) {
            if (in == null) return FALLBACK_HTML;
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception ex) {
            return FALLBACK_HTML;
        }
    }

    private static final String FALLBACK_HTML =
            "<!doctype html><meta charset=utf-8>"
          + "<title>Graph Visualizer</title>"
          + "<body><h1>graph.html nicht gefunden</h1></body>";

    // ------------------------------------------------------------------
    // Callback-Handler (aufgerufen von BrowserFunctions)
    // ------------------------------------------------------------------

    void handleNodeClick(Object[] args) {
        if (onNodeClick == null || args == null || args.length < 1) return;
        try {
            String id = String.valueOf(args[0]);
            String url = args.length > 1 && args[1] != null ? String.valueOf(args[1]) : null;
            onNodeClick.onNodeClick(id, url);
        } catch (RuntimeException ignored) {}
    }

    void handleNodeSelect(Object[] args) {
        if (onNodeSelect == null || args == null || args.length < 2) return;
        try {
            onNodeSelect.onNodeSelect(
                String.valueOf(args[0]),
                Boolean.parseBoolean(String.valueOf(args[1])));
        } catch (RuntimeException ignored) {}
    }

    void handleNodeMove(Object[] args) {
        if (onNodeMove == null || args == null || args.length < 3) return;
        try {
            onNodeMove.onNodeMoved(
                String.valueOf(args[0]),
                toDouble(args[1]),
                toDouble(args[2]));
        } catch (RuntimeException ignored) {}
    }

    void handleEdgeClick(Object[] args) {
        if (onEdgeClick == null || args == null || args.length < 1) return;
        try {
            onEdgeClick.onEdgeClick(String.valueOf(args[0]));
        } catch (RuntimeException ignored) {}
    }

    void handleEdgeSelect(Object[] args) {
        if (onEdgeSelect == null || args == null || args.length < 2) return;
        try {
            onEdgeSelect.onEdgeSelect(
                String.valueOf(args[0]),
                Boolean.parseBoolean(String.valueOf(args[1])));
        } catch (RuntimeException ignored) {}
    }

    void handleLayoutChange(Object[] args) {
        if (onLayoutChange == null || args == null || args.length < 1) return;
        try {
            onLayoutChange.onLayoutChange(String.valueOf(args[0]));
        } catch (RuntimeException ignored) {}
    }

    // ------------------------------------------------------------------
    // Innere Klassen — je eine pro BrowserFunction (RAP-Lifecycle)
    // ------------------------------------------------------------------

    private static double toDouble(Object o) {
        if (o instanceof Number n) return n.doubleValue();
        try { return Double.parseDouble(String.valueOf(o)); }
        catch (NumberFormatException ex) { return 0.0; }
    }

    private static final class NodeClickFn extends BrowserFunction {
        private final GraphWidget owner;
        NodeClickFn(Browser b, String name, GraphWidget owner) {
            super(b, name); this.owner = owner;
        }
        @Override public Object function(Object[] arguments) {
            owner.handleNodeClick(arguments); return null;
        }
    }
    private static final class NodeSelectFn extends BrowserFunction {
        private final GraphWidget owner;
        NodeSelectFn(Browser b, String name, GraphWidget owner) {
            super(b, name); this.owner = owner;
        }
        @Override public Object function(Object[] arguments) {
            owner.handleNodeSelect(arguments); return null;
        }
    }
    private static final class NodeMoveFn extends BrowserFunction {
        private final GraphWidget owner;
        NodeMoveFn(Browser b, String name, GraphWidget owner) {
            super(b, name); this.owner = owner;
        }
        @Override public Object function(Object[] arguments) {
            owner.handleNodeMove(arguments); return null;
        }
    }
    private static final class EdgeClickFn extends BrowserFunction {
        private final GraphWidget owner;
        EdgeClickFn(Browser b, String name, GraphWidget owner) {
            super(b, name); this.owner = owner;
        }
        @Override public Object function(Object[] arguments) {
            owner.handleEdgeClick(arguments); return null;
        }
    }
    private static final class EdgeSelectFn extends BrowserFunction {
        private final GraphWidget owner;
        EdgeSelectFn(Browser b, String name, GraphWidget owner) {
            super(b, name); this.owner = owner;
        }
        @Override public Object function(Object[] arguments) {
            owner.handleEdgeSelect(arguments); return null;
        }
    }
    private static final class LayoutChangeFn extends BrowserFunction {
        private final GraphWidget owner;
        LayoutChangeFn(Browser b, String name, GraphWidget owner) {
            super(b, name); this.owner = owner;
        }
        @Override public Object function(Object[] arguments) {
            owner.handleLayoutChange(arguments); return null;
        }
    }

    // ------------------------------------------------------------------
    // Standalone-Hilfe (für Tests / Main-Programme ohne Display)
    // ------------------------------------------------------------------

    /** Liefert das aktuelle Display oder erzeugt ein neues (für Tests). */
    static Display safeDisplay() {
        Display d = Display.getCurrent();
        return d != null ? d : new Display();
    }
}