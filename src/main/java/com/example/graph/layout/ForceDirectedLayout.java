package com.example.graph.layout;

import com.example.graph.model.GraphModel;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Force-Directed Layout nach Fruchterman-Reingold.
 *
 * <p>Knoten stoßen sich gegenseitig ab, Kanten ziehen ihre Endpunkte
 * an. Die Simulation startet auf zufälligen Positionen und kühlt
 * schrittweise ab. Konvergiert typischerweise nach ~150 Iterationen.
 *
 * <p>Komplexität: O(iter · V²) — für die hier vorgesehenen Graphen
 * (&lt; 200 Knoten) problemlos.
 */
public final class ForceDirectedLayout implements LayoutAlgorithm {

    public static final String NAME = "force";

    private static final double NODE_W      = 90;
    private static final double NODE_H      = 40;
    private static final double MARGIN      = 40;
    private static final int    ITERATIONS  = 200;
    private static final double AREA_W      = 900;
    private static final double AREA_H      = 600;
    private static final double COOLING     = 0.95;

    private final long seed;

    public ForceDirectedLayout() {
        this(42L);
    }

    public ForceDirectedLayout(long seed) {
        this.seed = seed;
    }

    @Override
    public String name() { return NAME; }

    @Override
    public LayoutResult compute(GraphModel model) {
        if (model.nodeCount() == 0) {
            return new LayoutResult(NAME, Map.of(), 200, 100);
        }

        List<String> ids = new ArrayList<>();
        for (var n : model.nodes()) ids.add(n.id());
        int n = ids.size();

        double k = Math.sqrt((AREA_W * AREA_H) / (double) n);
        Random rng = new Random(seed);

        Map<String, LayoutResult.Point> pos = new LinkedHashMap<>();
        for (String id : ids) {
            pos.put(id, new LayoutResult.Point(
                    MARGIN + rng.nextDouble() * (AREA_W - 2 * MARGIN),
                    MARGIN + rng.nextDouble() * (AREA_H - 2 * MARGIN)));
        }
        Map<String, LayoutResult.Point> disp = new LinkedHashMap<>();
        for (String id : ids) disp.put(id, new LayoutResult.Point(0, 0));

        double t = AREA_W / 10.0;

        for (int iter = 0; iter < ITERATIONS; iter++) {
            // 1) Abstoßung
            for (String v : ids) {
                LayoutResult.Point pv = pos.get(v);
                double dx = 0, dy = 0;
                for (String u : ids) {
                    if (u.equals(v)) continue;
                    LayoutResult.Point pu = pos.get(u);
                    double deltaX = pv.x - pu.x;
                    double deltaY = pv.y - pu.y;
                    double dist = Math.max(0.01, Math.sqrt(deltaX * deltaX + deltaY * deltaY));
                    double force = (k * k) / dist;
                    dx += (deltaX / dist) * force;
                    dy += (deltaY / dist) * force;
                }
                LayoutResult.Point d = disp.get(v);
                disp.put(v, new LayoutResult.Point(d.x + dx, d.y + dy));
            }

            // 2) Anziehung (entlang Kanten)
            for (var e : model.edges()) {
                LayoutResult.Point pu = pos.get(e.fromId());
                LayoutResult.Point pv = pos.get(e.toId());
                if (pu == null || pv == null) continue;
                double deltaX = pv.x - pu.x;
                double deltaY = pv.y - pu.y;
                double dist = Math.max(0.01, Math.sqrt(deltaX * deltaX + deltaY * deltaY));
                double force = (dist * dist) / k;
                double fx = (deltaX / dist) * force;
                double fy = (deltaY / dist) * force;
                LayoutResult.Point du = disp.get(e.fromId());
                LayoutResult.Point dv = disp.get(e.toId());
                disp.put(e.fromId(), new LayoutResult.Point(du.x + fx, du.y + fy));
                disp.put(e.toId(),   new LayoutResult.Point(dv.x - fx, dv.y - fy));
            }

            // 3) Anwenden (gekappt auf t) + Kühlung
            for (String v : ids) {
                LayoutResult.Point d = disp.get(v);
                LayoutResult.Point pv = pos.get(v);
                double dist = Math.max(0.01, Math.sqrt(d.x * d.x + d.y * d.y));
                double cap = Math.min(dist, t);
                double nx = pv.x + (d.x / dist) * cap;
                double ny = pv.y + (d.y / dist) * cap;
                nx = Math.max(MARGIN, Math.min(AREA_W - MARGIN, nx));
                ny = Math.max(MARGIN, Math.min(AREA_H - MARGIN, ny));
                pos.put(v, new LayoutResult.Point(nx, ny));
                disp.put(v, new LayoutResult.Point(0, 0));
            }
            t *= COOLING;
        }

        double minX = Double.POSITIVE_INFINITY, minY = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY;
        for (var p : pos.values()) {
            minX = Math.min(minX, p.x);
            minY = Math.min(minY, p.y);
            maxX = Math.max(maxX, p.x);
            maxY = Math.max(maxY, p.y);
        }
        // Auf MARGIN normalisieren
        double shiftX = MARGIN - minX;
        double shiftY = MARGIN - minY;
        Map<String, LayoutResult.Point> normalized = new LinkedHashMap<>();
        for (var e : pos.entrySet()) {
            LayoutResult.Point p = e.getValue();
            normalized.put(e.getKey(), new LayoutResult.Point(p.x + shiftX, p.y + shiftY));
        }
        double width  = Math.max(200, maxX - minX + 2 * MARGIN + NODE_W);
        double height = Math.max(100, maxY - minY + 2 * MARGIN + NODE_H);
        return new LayoutResult(NAME, normalized, width, height);
    }

    public static double nodeWidth()  { return NODE_W; }
    public static double nodeHeight() { return NODE_H; }
}