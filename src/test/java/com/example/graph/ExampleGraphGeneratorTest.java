package com.example.graph;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.graph.example.ExampleGraphGenerator;
import com.example.graph.layout.HierarchicalLayout;
import com.example.graph.layout.LayoutResult;
import com.example.graph.model.Edge;
import com.example.graph.model.GraphModel;
import com.example.graph.model.Node;
import com.example.graph.view.JsonModelSerializer;

import org.eclipse.rap.rwt.testfixture.internal.Fixture;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.widgets.Display;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ExampleGraphGeneratorTest {

    private static Color RED, YELLOW, WHITE, BLACK, BLUE;

    @BeforeAll
    static void initColors() {
        // Fixture.setUp() initialisiert den RAP/RWT-Kontext für Tests.
        // Anschließend erzeugen wir explizit ein Display, das dann über
        // Display.getCurrent() erreichbar ist.
        Fixture.setUp();
        if (Display.getCurrent() == null) {
            new Display();
        }
        Display d = Display.getCurrent();
        RED    = d.getSystemColor(SWT.COLOR_RED);
        YELLOW = d.getSystemColor(SWT.COLOR_YELLOW);
        WHITE  = d.getSystemColor(SWT.COLOR_WHITE);
        BLACK  = d.getSystemColor(SWT.COLOR_BLACK);
        BLUE   = d.getSystemColor(SWT.COLOR_BLUE);
    }

    @AfterAll
    static void tearDown() {
        Fixture.tearDown();
    }

    private static GraphModel newModel() {
        return ExampleGraphGenerator.createExample(RED, YELLOW, WHITE, BLACK, BLUE);
    }

    @Test
    void nodeCount_isSeven() {
        assertEquals(7, newModel().nodeCount());
    }

    @Test
    void edgeCount_isSix() {
        assertEquals(6, newModel().edgeCount());
    }

    @Test
    void nodeColors_matchSpec() {
        GraphModel g = newModel();
        assertEquals(RED,    g.nodeById("A").color());
        assertEquals(YELLOW, g.nodeById("C").color());
        assertEquals(YELLOW, g.nodeById("D").color());
        assertEquals(YELLOW, g.nodeById("E").color());
        assertEquals(WHITE,  g.nodeById("B").color());
        assertEquals(WHITE,  g.nodeById("F").color());
        assertEquals(WHITE,  g.nodeById("G").color());
    }

    @Test
    void edgeColors_matchSpec() {
        GraphModel g = newModel();
        for (Edge e : g.edges()) {
            switch (e.name()) {
                case "Uses"    -> assertEquals(BLACK, e.color(), e.toString());
                case "Extends" -> assertEquals(BLUE,  e.color(), e.toString());
                default        -> throw new AssertionError("unexpected kind: " + e.name());
            }
        }
    }

    @Test
    void edges_haveExpectedFromTo() {
        GraphModel g = newModel();
        assertEquals("B", g.edgeById("e1").toId());
        assertEquals("Uses",    g.edgeById("e1").name());
        assertEquals("Extends", g.edgeById("e2").name());
        assertEquals("Extends", g.edgeById("e3").name());
        assertEquals("Extends", g.edgeById("e4").name());
        assertEquals("F", g.edgeById("e5").toId());
        assertEquals("G", g.edgeById("e6").toId());
    }

    @Test
    void jsonSerializer_containsNodesEdgesLayoutStats() {
        GraphModel g = newModel();
        LayoutResult layout = new HierarchicalLayout().compute(g);
        String json = JsonModelSerializer.toJson(g, layout);

        assertTrue(json.contains("\"nodes\":["));
        assertTrue(json.contains("\"edges\":["));
        assertTrue(json.contains("\"layout\":"));
        assertTrue(json.contains("\"stats\":"));
        assertTrue(json.contains("\"algorithm\":"));
        assertTrue(json.contains("#ff0000"), "rot hex muss vorkommen: " + json);
        assertTrue(json.contains("#ffff00"), "gelb hex muss vorkommen: " + json);
        assertTrue(json.contains("#ffffff"), "weiß hex muss vorkommen: " + json);
        assertTrue(json.contains("#000000"), "schwarz hex muss vorkommen: " + json);
        assertTrue(json.contains("#0000ff"), "blau hex muss vorkommen: " + json);
    }

    @Test
    void jsonSerializer_nodeHasPositionFromLayout() {
        GraphModel g = newModel();
        LayoutResult layout = new HierarchicalLayout().compute(g);
        for (Node n : g.nodes()) {
            LayoutResult.Point p = layout.position(n.id());
            assertNotNull(p, "Layout muss Position für " + n.id() + " liefern");
        }
    }
}