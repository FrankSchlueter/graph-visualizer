package com.example.graph.layout;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Unveränderliches Ergebnis eines {@link LayoutAlgorithm}.
 *
 * <p>Schlüssel sind Knoten-IDs, Werte sind die zugehörigen (x, y)-
 * Positionen in Pixel-Koordinaten. {@link #width} und {@link #height}
 * beschreiben die Bounding-Box des Layouts.
 */
public final class LayoutResult {

    public static final class Point {
        public final double x;
        public final double y;

        public Point(double x, double y) {
            this.x = x;
            this.y = y;
        }

        @Override
        public String toString() {
            return "(" + x + ", " + y + ")";
        }
    }

    private final String algorithm;
    private final Map<String, Point> positions;
    private final double width;
    private final double height;

    public LayoutResult(String algorithm,
                        Map<String, Point> positions,
                        double width,
                        double height) {
        this.algorithm = algorithm;
        this.positions = Collections.unmodifiableMap(new LinkedHashMap<>(positions));
        this.width = width;
        this.height = height;
    }

    public String algorithm() { return algorithm; }

    public Point position(String nodeId) { return positions.get(nodeId); }

    public Map<String, Point> positions() { return positions; }

    public double width()  { return width; }
    public double height() { return height; }
}