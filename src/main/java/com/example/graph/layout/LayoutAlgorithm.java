package com.example.graph.layout;

import com.example.graph.model.GraphModel;

/**
 * Berechnet zweidimensionale Positionen für die Knoten eines Graphen.
 *
 * <p>Implementierungen sind zustandslos und damit wiederverwendbar. Das
 * Ergebnis ({@link LayoutResult}) enthält die absoluten Positionen
 * sowie eine Bounding-Box, an die das SVG-Canvas angepasst wird.
 */
public interface LayoutAlgorithm {

    /** Eindeutiger Name (für UI-Dropdown und JSON-Statistik). */
    String name();

    /** Berechnet das Layout für das gegebene Modell. */
    LayoutResult compute(GraphModel model);
}