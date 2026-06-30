package com.example.graph.rap;

import com.example.graph.example.ExampleGraphGenerator;
import com.example.graph.layout.ForceDirectedLayout;
import com.example.graph.layout.HierarchicalLayout;
import com.example.graph.layout.RadialLayout;
import com.example.graph.model.GraphModel;

import org.eclipse.rap.rwt.application.AbstractEntryPoint;
import org.eclipse.rap.rwt.application.Application;
import org.eclipse.rap.rwt.application.ApplicationConfiguration;
import org.eclipse.rap.rwt.internal.application.ApplicationImpl;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Shell;

import jakarta.servlet.ServletContext;

/**
 * RAP-Entry-Point und ApplicationConfiguration für den Graph-Visualizer.
 */
public class GraphApplication implements ApplicationConfiguration {

    public GraphApplication() {
        System.out.println("GraphApplication gestartet");
    }

    @Override
    public void configure(Application application) {
        // Sicherstellen, dass das Ressourcen-Verzeichnis gesetzt ist, um 503-Fehler
        // beim Starten über den Eclipse RWT-Launcher zu verhindern.
        if (application instanceof ApplicationImpl impl) {
            ServletContext ctx = impl.getApplicationContext().getServletContext();
            if (ctx != null && ctx.getAttribute("resource_root_location") == null) {
                java.io.File tempDir = new java.io.File("target/tmp/rap-rwt-context");
                if (!tempDir.exists()) tempDir.mkdirs();
                ctx.setAttribute("resource_root_location", tempDir.getAbsolutePath());
            }
        }

        application.addEntryPoint("/graph", GraphEntryPoint.class, null);
        application.setOperationMode(Application.OperationMode.SWT_COMPATIBILITY);
    }

    /** Beispiel-Entry-Point — eigenständige RAP-Anwendung. */
    public static class GraphEntryPoint extends AbstractEntryPoint {

        @Override
        protected void createContents(Composite parent) {
            parent.setLayout(new FillLayout());
            Shell shell = parent.getShell();
            shell.setText("Graph Visualizer");

            GraphModel model = ExampleGraphGenerator.createExample();
            ExampleGraphGenerator.printSummary(model);

            final GraphWidget widget = new GraphWidget(parent, model);

            widget.setOnNodeClick((id, url) -> {
                System.out.printf("[NodeClick] id=%s url=%s%n", id, url);
                if (url != null && !url.isEmpty()) {
                    try {
                        if (java.awt.Desktop.isDesktopSupported()
                            && java.awt.Desktop.getDesktop().isSupported(java.awt.Desktop.Action.BROWSE)) {
                            java.awt.Desktop.getDesktop().browse(new java.net.URI(url));
                        } else {
                            System.out.println("Desktop.browse nicht verfügbar — URL=" + url);
                        }
                    } catch (Exception ex) {
                        System.err.println("URL konnte nicht geöffnet werden: " + ex.getMessage());
                    }
                }
            });
            widget.setOnNodeSelect((id, selected) ->
                System.out.printf("[NodeSelect] id=%s selected=%b%n", id, selected));
            widget.setOnNodeMove((id, x, y) -> {
                System.out.printf("[NodeMoved] id=%s x=%.1f y=%.1f%n", id, x, y);
                // Optional: Position im Modell persistieren
                com.example.graph.model.Node n = model.nodeById(id);
                if (n != null) {
                    // n.setX(x); n.setY(y);  // wenn Node mutable wäre
                }
            });
            widget.setOnEdgeClick(id ->
                System.out.println("[EdgeClick] id=" + id));
            widget.setOnEdgeSelect((id, selected) ->
                System.out.printf("[EdgeSelect] id=%s selected=%b%n", id, selected));
            widget.setOnLayoutChange(name -> {
                System.out.println("[LayoutChange] " + name);
                switch (name) {
                    case "hierarchical" -> widget.setLayoutAlgorithm(new HierarchicalLayout());
                    case "radial"       -> widget.setLayoutAlgorithm(new RadialLayout());
                    case "force"        -> widget.setLayoutAlgorithm(new ForceDirectedLayout());
                    default -> System.err.println("Unbekannter Algorithmus: " + name);
                }
                widget.refresh();
            });
        }
    }
}