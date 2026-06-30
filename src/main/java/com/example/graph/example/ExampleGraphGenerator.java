package com.example.graph.example;

import com.example.graph.model.Edge;
import com.example.graph.model.GraphModel;
import com.example.graph.model.Node;

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.widgets.Display;

/**
 * Erzeugt das in der Spezifikation definierte Beispiel:
 *
 * <pre>
 * (A) -[Uses]-&gt; (B)
 * (C) -[Extends]-&gt; (B)
 * (D) -[Extends]-&gt; (C)
 * (E) -[Extends]-&gt; (D)
 * (C) -[Uses]-&gt; (F)
 * (F) -[Uses]-&gt; (G)
 * </pre>
 *
 * <p>Knoten-Farben: A rot, C/D/E gelb, Rest weiß.
 * Kanten-Farben: Uses schwarz, Extends blau.
 */
public final class ExampleGraphGenerator {

    private ExampleGraphGenerator() {}

    /** Erzeugt den Beispielgraphen mit System-Farben des aktuellen Displays. */
    public static GraphModel createExample() {
        Display d = Display.getCurrent();
        if (d == null) {
            throw new IllegalStateException(
                "Display.getCurrent() is null — call from UI thread.");
        }
        return createExample(
            d.getSystemColor(SWT.COLOR_RED),
            d.getSystemColor(SWT.COLOR_YELLOW),
            d.getSystemColor(SWT.COLOR_WHITE),
            d.getSystemColor(SWT.COLOR_BLACK),
            d.getSystemColor(SWT.COLOR_BLUE));
    }

    /** Erzeugt das Beispiel mit explizit übergebenen Farben (Test-freundlich). */
    public static GraphModel createExample(Color red, Color yellow, Color white,
                                           Color black, Color blue) {
        GraphModel g = new GraphModel();
        g.addNode(new Node("A", "A", "Node A", red));
        g.addNode(new Node("B", "B", "Node B", white));
        g.addNode(new Node("C", "C", "Node C", yellow));
        g.addNode(new Node("D", "D", "Node D", yellow));
        g.addNode(new Node("E", "E", "Node E", yellow));
        g.addNode(new Node("F", "F", "Node F", white));
        g.addNode(new Node("G", "G", "Node G", white));

        g.addEdge(new Edge("e1", "A", "B", "Uses",    "A uses B",       black));
        g.addEdge(new Edge("e2", "C", "B", "Extends", "C extends B",    blue));
        g.addEdge(new Edge("e3", "D", "C", "Extends", "D extends C",    blue));
        g.addEdge(new Edge("e4", "E", "D", "Extends", "E extends D",    blue));
        g.addEdge(new Edge("e5", "C", "F", "Uses",    "C uses F",       black));
        g.addEdge(new Edge("e6", "F", "G", "Uses",    "F uses G",       black));
        return g;
    }

    /** Convenience-Ausgabe für die Konsole. */
    public static void printSummary(GraphModel model) {
        System.out.printf("Beispielgraph: %d Knoten, %d Kanten%n",
            model.nodeCount(), model.edgeCount());
        for (var n : model.nodes()) {
            System.out.printf("  %s  (color=%s, tooltip='%s')%n",
                n.id(), hex(n.color()), n.tooltip());
        }
        for (var e : model.edges()) {
            System.out.printf("  %s -[%s]-> %s  (color=%s)%n",
                e.fromId(), e.name(), e.toId(), hex(e.color()));
        }
    }

    private static String hex(Color c) {
        if (c == null) return "null";
        org.eclipse.swt.graphics.RGB rgb = c.getRGB();
        return String.format("#%02x%02x%02x", rgb.red, rgb.green, rgb.blue);
    }
}