package com.example.graph.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * In-Memory-Modell eines gerichteten Graphen aus {@link Node}s und
 * {@link Edge}s. Bietet Lookup-Hilfen für Layout-Algorithmen und die
 * JSON-Serialisierung.
 */
public final class GraphModel {

    private final Map<String, Node> nodes = new LinkedHashMap<>();
    private final List<Edge> edges = new ArrayList<>();
    // from-id -> to-id-Liste (mehrere Kanten zwischen gleichem Paar möglich)
    private final Map<String, List<String>> outgoing = new HashMap<>();
    private final Map<String, List<String>> incoming = new HashMap<>();

    public GraphModel addNode(Node n) {
        nodes.put(n.id(), n);
        outgoing.computeIfAbsent(n.id(), k -> new ArrayList<>());
        incoming.computeIfAbsent(n.id(), k -> new ArrayList<>());
        return this;
    }

    public GraphModel addEdge(Edge e) {
        if (!nodes.containsKey(e.fromId()) || !nodes.containsKey(e.toId())) {
            throw new IllegalArgumentException(
                "edge references unknown node: " + e.fromId() + " -> " + e.toId());
        }
        edges.add(e);
        outgoing.computeIfAbsent(e.fromId(), k -> new ArrayList<>()).add(e.toId());
        incoming.computeIfAbsent(e.toId(),   k -> new ArrayList<>()).add(e.fromId());
        return this;
    }

    public List<Node> nodes() { return List.copyOf(nodes.values()); }
    public List<Edge> edges() { return Collections.unmodifiableList(edges); }

    public Node nodeById(String id) { return nodes.get(id); }
    public Edge edgeById(String id) {
        for (Edge e : edges) if (e.id().equals(id)) return e;
        return null;
    }

    public int nodeCount() { return nodes.size(); }
    public int edgeCount() { return edges.size(); }

    /** Direkt ausgehende Nachbarn (doppelte IDs möglich bei Mehrfachkanten). */
    public List<String> outgoingOf(String id) {
        List<String> l = outgoing.get(id);
        return l == null ? List.of() : List.copyOf(l);
    }

    /** Direkt eingehende Nachbarn. */
    public List<String> incomingOf(String id) {
        List<String> l = incoming.get(id);
        return l == null ? List.of() : List.copyOf(l);
    }

    /** Iteriert über alle Kanten von {@code fromId}. */
    public List<Edge> edgesFrom(String fromId) {
        List<Edge> result = new ArrayList<>();
        for (Edge e : edges) if (e.fromId().equals(fromId)) result.add(e);
        return result;
    }
}