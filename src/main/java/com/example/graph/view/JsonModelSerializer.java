package com.example.graph.view;

import com.example.graph.layout.LayoutResult;
import com.example.graph.model.Edge;
import com.example.graph.model.GraphModel;
import com.example.graph.model.Node;

import java.util.Locale;

import org.eclipse.swt.graphics.Color;

/**
 * Manuelle JSON-Serialisierung des Modells + Layouts.
 *
 * <p>Bewusst ohne externe JSON-Bibliothek, damit das Projekt mit
 * minimalem Footprint auskommt. Das Format ist auf die Erwartungen
 * des JS-Renderers zugeschnitten.
 *
 * <pre>
 * {
 *   "nodes":  [ { "id", "name", "tooltip", "color":"#RRGGBB",
 *                 "url", "x", "y", "w", "h" } ],
 *   "edges":  [ { "id", "from", "to", "name", "tooltip",
 *                 "color":"#RRGGBB" } ],
 *   "layout": { "algorithm":"...", "width":.., "height":.. },
 *   "stats":  { "nodes":.., "edges":.. }
 * }
 * </pre>
 */
public final class JsonModelSerializer {

    private JsonModelSerializer() {}

    public static String toJson(GraphModel model, LayoutResult layout) {
        StringBuilder sb = new StringBuilder(8 * 1024);
        sb.append('{');

        // ---- nodes ----
        sb.append("\"nodes\":[");
        boolean firstN = true;
        for (Node n : model.nodes()) {
            if (!firstN) sb.append(',');
            firstN = false;
            LayoutResult.Point p = layout != null ? layout.position(n.id()) : null;
            sb.append("{\"id\":");          appendString(sb, n.id());
            sb.append(",\"name\":");        appendString(sb, n.name());
            sb.append(",\"tooltip\":");     appendString(sb, n.tooltip());
            sb.append(",\"color\":");       appendHexColor(sb, n.color());
            sb.append(",\"url\":");
            appendString(sb, n.isUrl() ? n.name() : null);
            sb.append(",\"x\":");           sb.append(formatNum(p != null ? p.x : 0));
            sb.append(",\"y\":");           sb.append(formatNum(p != null ? p.y : 0));
            sb.append(",\"w\":90,\"h\":40}");
        }
        sb.append(']');

        // ---- edges ----
        sb.append(",\"edges\":[");
        boolean firstE = true;
        for (Edge e : model.edges()) {
            if (!firstE) sb.append(',');
            firstE = false;
            sb.append("{\"id\":");          appendString(sb, e.id());
            sb.append(",\"from\":");        appendString(sb, e.fromId());
            sb.append(",\"to\":");          appendString(sb, e.toId());
            sb.append(",\"name\":");        appendString(sb, e.name());
            sb.append(",\"tooltip\":");     appendString(sb, e.tooltip());
            sb.append(",\"color\":");       appendHexColor(sb, e.color());
            sb.append('}');
        }
        sb.append(']');

        // ---- layout ----
        sb.append(",\"layout\":{");
        sb.append("\"algorithm\":");       appendString(sb, layout != null ? layout.algorithm() : "");
        sb.append(",\"width\":");          sb.append(formatNum(layout != null ? layout.width()  : 0));
        sb.append(",\"height\":");         sb.append(formatNum(layout != null ? layout.height() : 0));
        sb.append('}');

        // ---- stats ----
        sb.append(",\"stats\":{");
        sb.append("\"nodes\":").append(model.nodeCount());
        sb.append(",\"edges\":").append(model.edgeCount());
        sb.append('}');

        sb.append('}');
        return sb.toString();
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static String formatNum(double d) {
        if (d == Math.floor(d) && !Double.isInfinite(d)) {
            return Long.toString((long) d);
        }
        return String.format(Locale.ROOT, "%.2f", d);
    }

    /** Liefert {@code "#RRGGBB"} oder {@code "null"} falls Farbe fehlt. */
    private static void appendHexColor(StringBuilder sb, Color color) {
        if (color == null) {
            sb.append("null");
            return;
        }
        org.eclipse.swt.graphics.RGB rgb = color.getRGB();
        sb.append('"');
        sb.append('#');
        sb.append(hex2(rgb.red));
        sb.append(hex2(rgb.green));
        sb.append(hex2(rgb.blue));
        sb.append('"');
    }

    private static String hex2(int v) {
        return String.format(Locale.ROOT, "%02x", v & 0xFF);
    }

    private static void appendString(StringBuilder sb, String s) {
        if (s == null) { sb.append("null"); return; }
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"'  -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format(Locale.ROOT, "\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
    }
}