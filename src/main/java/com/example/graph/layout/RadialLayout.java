package com.example.graph.layout;

import com.example.graph.model.GraphModel;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Radiales Layout.
 *
 * <p>Die "Wurzel" (Knoten ohne eingehende Kanten, oder bei Zyklen
 * der Knoten mit höchster Out-Degree) liegt im Zentrum. Alle übrigen
 * Knoten werden per BFS auf konzentrische Ringe verteilt und auf
 * jedem Ring gleichmäßig angeordnet.
 *
 * <p>Komplexität: O(V + E).
 */
public final class RadialLayout implements LayoutAlgorithm {

    public static final String NAME = "radial";

    private static final double MARGIN     = 60;
    private static final double RING_SPACING = 110;
    private static final double NODE_W     = 90;
    private static final double NODE_H     = 40;

    @Override
    public String name() { return NAME; }

    @Override
    public LayoutResult compute(GraphModel model) {
        if (model.nodeCount() == 0) {
            return new LayoutResult(NAME, Map.of(), 200, 200);
        }

        // 1) Wurzel wählen: höchster Out-Degree, ohne In-Kanten aus "Hauptgraph"
        String root = pickRoot(model);

        // 2) BFS-Schichten (basierend auf outgoing-Kanten)
        Map<String, Integer> layer = bfsLayers(model, root);

        // Nicht-erreichbare Knoten bekommen "externe" Ringe
        int maxLayer = 0;
        for (int l : layer.values()) maxLayer = Math.max(maxLayer, l);
        for (var n : model.nodes()) {
            if (!layer.containsKey(n.id())) {
                layer.put(n.id(), ++maxLayer);
            }
        }

        // 3) Knoten pro Schicht gruppieren
        Map<Integer, List<String>> byLayer = new LinkedHashMap<>();
        for (var n : model.nodes()) {
            int l = layer.get(n.id());
            byLayer.computeIfAbsent(l, k -> new ArrayList<>()).add(n.id());
        }
        // Schichten sortieren, Root in Schicht 0 erzwingen
        byLayer.getOrDefault(0, List.of()).remove(root);
        byLayer.computeIfAbsent(0, k -> new ArrayList<>()).add(0, root);

        // 4) Positionen berechnen
        Map<String, LayoutResult.Point> positions = new LinkedHashMap<>();
        int totalLayers = byLayer.size();
        double radius = totalLayers <= 1 ? 0 : RING_SPACING;
        for (int l = 0; l < totalLayers; l++) {
            List<String> ring = byLayer.getOrDefault(l, List.of());
            if (l == 0) {
                for (String id : ring) {
                    positions.put(id, new LayoutResult.Point(MARGIN + radius, MARGIN + radius));
                }
            } else {
                double ringRadius = radius + (l - 1) * RING_SPACING + RING_SPACING;
                // Schichtwinkel-Slot: gleichmäßig verteilt, mit kleinem Versatz pro Schicht
                double offset = (l % 2) * (Math.PI / ring.size());
                for (int i = 0; i < ring.size(); i++) {
                    double angle = offset + (2 * Math.PI * i) / ring.size();
                    double x = MARGIN + radius + ringRadius * Math.cos(angle);
                    double y = MARGIN + radius + ringRadius * Math.sin(angle);
                    positions.put(ring.get(i), new LayoutResult.Point(x, y));
                }
            }
        }

        double diameter = 2 * (MARGIN + radius + totalLayers * RING_SPACING);
        double width  = Math.max(200, diameter + NODE_W);
        double height = Math.max(200, diameter + NODE_H);
        return new LayoutResult(NAME, positions, width, height);
    }

    public static double nodeWidth()  { return NODE_W; }
    public static double nodeHeight() { return NODE_H; }

    private String pickRoot(GraphModel model) {
        String best = null;
        int bestScore = Integer.MIN_VALUE;
        for (var n : model.nodes()) {
            int out = model.outgoingOf(n.id()).size();
            int in  = model.incomingOf(n.id()).size();
            int score = out * 2 - in;   // viele ausgehend, wenige eingehend
            if (score > bestScore) {
                bestScore = score;
                best = n.id();
            }
        }
        return best;
    }

    private Map<String, Integer> bfsLayers(GraphModel model, String root) {
        Map<String, Integer> layer = new HashMap<>();
        Deque<String> queue = new ArrayDeque<>();
        layer.put(root, 0);
        queue.add(root);
        Set<String> seen = new HashSet<>();
        seen.add(root);
        while (!queue.isEmpty()) {
            String u = queue.poll();
            int l = layer.get(u);
            for (String v : model.outgoingOf(u)) {
                if (seen.add(v)) {
                    layer.put(v, l + 1);
                    queue.add(v);
                }
            }
        }
        return layer;
    }
}