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
 * Hierarchisches Top-Down-Layout.
 *
 * <ol>
 *   <li><b>SCC-Kollaps</b> (Tarjan) — Zyklen werden zu einem
 *       "Super-Knoten" zusammengefasst und auf einer Schicht
 *       angeordnet.</li>
 *   <li><b>Schicht-Zuweisung</b> — BFS von Wurzel-SCCs (keine
 *       eingehenden Kanten aus anderen SCCs).</li>
 *   <li><b>x-Verteilung</b> — innerhalb jeder Schicht werden Knoten
 *       gemäß ihrer Kinder-Aufspannung angeordnet (Median-Heuristik).</li>
 * </ol>
 *
 * <p>Komplexität: O(V + E).
 */
public final class HierarchicalLayout implements LayoutAlgorithm {

    public static final String NAME = "hierarchical";

    private static final double NODE_W   = 90;
    private static final double NODE_H   = 40;
    private static final double COL_GAP  = 60;
    private static final double ROW_GAP  = 50;
    private static final double MARGIN_X = 40;
    private static final double MARGIN_Y = 40;

    @Override
    public String name() { return NAME; }

    @Override
    public LayoutResult compute(GraphModel model) {
        List<String> ids = new ArrayList<>();
        for (var n : model.nodes()) ids.add(n.id());
        if (ids.isEmpty()) {
            return new LayoutResult(NAME, Map.of(), 200, 100);
        }

        Map<String, Integer> index = indexOf(ids);

        // 1) SCCs berechnen
        List<List<String>> sccs = tarjan(model, index);
        Map<String, Integer> nodeToScc = new HashMap<>();
        for (int i = 0; i < sccs.size(); i++) {
            for (String id : sccs.get(i)) nodeToScc.put(id, i);
        }

        // 2) SCC-DAG aufbauen
        int m = sccs.size();
        List<List<Integer>> dag = new ArrayList<>();
        int[] indeg = new int[m];
        for (int i = 0; i < m; i++) dag.add(new ArrayList<>());
        Map<Integer, Set<Integer>> seen = new HashMap<>();
        for (var e : model.edges()) {
            int sU = nodeToScc.get(e.fromId());
            int sV = nodeToScc.get(e.toId());
            if (sU == sV) continue;
            if (seen.computeIfAbsent(sU, k -> new HashSet<>()).add(sV)) {
                dag.get(sU).add(sV);
                indeg[sV]++;
            }
        }

        // 3) Schichten zuweisen (BFS, Wurzeln = indeg == 0)
        Map<Integer, Integer> sccLayer = new HashMap<>();
        Deque<Integer> queue = new ArrayDeque<>();
        for (int i = 0; i < m; i++) {
            if (indeg[i] == 0) {
                sccLayer.put(i, 0);
                queue.add(i);
            }
        }
        // Knoten ohne ausgehende Kanten (Sinks) ebenfalls auf Schicht 0
        // (verhindert, dass unverbundene Knoten unten hängen).
        for (int i = 0; i < m; i++) {
            if (!sccLayer.containsKey(i) && dag.get(i).isEmpty()) {
                sccLayer.put(i, 0);
            }
        }
        while (!queue.isEmpty()) {
            int u = queue.poll();
            int lu = sccLayer.get(u);
            for (int v : dag.get(u)) {
                int nl = lu + 1;
                Integer cur = sccLayer.get(v);
                if (cur == null || nl > cur) {
                    sccLayer.put(v, nl);
                    queue.add(v);
                }
            }
        }
        // Verbleibende SCCs (Reste bei Zyklen-im-DAG) auf maxLayer+1
        int maxLayer = 0;
        for (int l : sccLayer.values()) maxLayer = Math.max(maxLayer, l);
        for (int i = 0; i < m; i++) {
            if (!sccLayer.containsKey(i)) {
                sccLayer.put(i, maxLayer + 1);
            }
        }

        // 4) SCCs nach Schicht gruppieren
        Map<Integer, List<Integer>> layerToSccs = new LinkedHashMap<>();
        for (int i = 0; i < m; i++) {
            layerToSccs.computeIfAbsent(sccLayer.get(i), k -> new ArrayList<>()).add(i);
        }

        // 5) Innerhalb jeder Schicht: SCCs nach "Wurzigkeit" sortieren
        // (Anzahl eingehender Kanten aus derselben oder früherer Schicht)
        for (var entry : layerToSccs.entrySet()) {
            int layer = entry.getKey();
            List<Integer> sccList = entry.getValue();
            sccList.sort((a, b) -> {
                int inA = incomingSccCount(model, nodeToScc, a, layer, sccLayer);
                int inB = incomingSccCount(model, nodeToScc, b, layer, sccLayer);
                if (inA != inB) return Integer.compare(inB, inA);
                return Integer.compare(a, b);
            });
        }

        // 6) x-Positionen zuweisen
        Map<String, LayoutResult.Point> positions = new LinkedHashMap<>();
        int totalLayers = layerToSccs.size();
        int rowIndex = 0;
        double maxRowWidth = 0;
        for (var entry : layerToSccs.entrySet()) {
            List<Integer> sccList = entry.getValue();
            double x = MARGIN_X;
            double y = MARGIN_Y + rowIndex * (NODE_H + ROW_GAP);
            for (int sccId : sccList) {
                List<String> members = sccs.get(sccId);
                // Innerhalb SCC: nach Alphabet
                List<String> sortedMembers = new ArrayList<>(members);
                sortedMembers.sort(String::compareTo);
                for (String id : sortedMembers) {
                    positions.put(id, new LayoutResult.Point(x, y));
                    x += NODE_W + COL_GAP;
                }
            }
            rowIndex++;
            maxRowWidth = Math.max(maxRowWidth, x - COL_GAP + MARGIN_X);
        }

        double width  = Math.max(200, maxRowWidth);
        double height = Math.max(100, MARGIN_Y * 2 + totalLayers * (NODE_H + ROW_GAP));
        return new LayoutResult(NAME, positions, width, height);
    }

    /** Wird vom Renderer benötigt, um die Knoten-Box zu zeichnen. */
    public static double nodeWidth()  { return NODE_W; }
    public static double nodeHeight() { return NODE_H; }

    // ------------------------------------------------------------------
    // Tarjan SCC
    // ------------------------------------------------------------------

    private List<List<String>> tarjan(GraphModel model, Map<String, Integer> index) {
        int n = index.size();
        int[] idx = new int[n];
        int[] low = new int[n];
        boolean[] onStack = new boolean[n];
        java.util.Arrays.fill(idx, -1);
        Deque<Integer> stack = new ArrayDeque<>();
        List<List<Integer>> sccsInt = new ArrayList<>();
        int[] counter = { 0 };

        // Invertierter Index: int -> id
        String[] inv = new String[n];
        for (var e : index.entrySet()) inv[e.getValue()] = e.getKey();

        for (String id : index.keySet()) {
            int v = index.get(id);
            if (idx[v] == -1) {
                tarjanDfs(v, model, index, inv, idx, low, onStack, stack, counter, sccsInt);
            }
        }
        // In Strings übersetzen
        List<List<String>> result = new ArrayList<>();
        for (List<Integer> scc : sccsInt) {
            List<String> list = new ArrayList<>();
            for (Integer v : scc) list.add(inv[v]);
            result.add(list);
        }
        return result;
    }

    private void tarjanDfs(int v,
                           GraphModel model,
                           Map<String, Integer> index,
                           String[] inv,
                           int[] idx, int[] low, boolean[] onStack,
                           Deque<Integer> stack, int[] counter,
                           List<List<Integer>> sccs) {
        idx[v] = low[v] = counter[0]++;
        stack.push(v);
        onStack[v] = true;
        String vId = inv[v];
        for (String wId : model.outgoingOf(vId)) {
            Integer w = index.get(wId);
            if (w == null) continue;
            if (idx[w] == -1) {
                tarjanDfs(w, model, index, inv, idx, low, onStack, stack, counter, sccs);
                low[v] = Math.min(low[v], low[w]);
            } else if (onStack[w]) {
                low[v] = Math.min(low[v], idx[w]);
            }
        }
        if (low[v] == idx[v]) {
            List<Integer> scc = new ArrayList<>();
            while (true) {
                int w = stack.pop();
                onStack[w] = false;
                scc.add(w);
                if (w == v) break;
            }
            sccs.add(scc);
        }
    }

    private int incomingSccCount(GraphModel model,
                                 Map<String, Integer> nodeToScc,
                                 int sccId,
                                 int layer,
                                 Map<Integer, Integer> sccLayer) {
        Set<String> members = new HashSet<>();
        for (var n : model.nodes()) {
            if (nodeToScc.get(n.id()) == sccId) members.add(n.id());
        }
        int count = 0;
        for (var e : model.edges()) {
            if (members.contains(e.toId())) {
                int sU = nodeToScc.get(e.fromId());
                if (sU != sccId) {
                    Integer lU = sccLayer.get(sU);
                    if (lU != null && lU < layer) count++;
                }
            }
        }
        return count;
    }

    private static Map<String, Integer> indexOf(List<String> ids) {
        Map<String, Integer> index = new LinkedHashMap<>();
        for (int i = 0; i < ids.size(); i++) index.put(ids.get(i), i);
        return index;
    }
}