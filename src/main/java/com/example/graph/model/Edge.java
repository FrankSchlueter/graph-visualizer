package com.example.graph.model;

import java.util.Objects;

import org.eclipse.swt.graphics.Color;

/**
 * Gerichtete Kante zwischen zwei Knoten.
 *
 * <p>Konvention: {@code from -> to} heißt "from nutzt / erbt von to".
 * Eine Selbstkante ist nicht erlaubt.
 */
public final class Edge {

    private final String id;
    private final String fromId;
    private final String toId;
    private String name;
    private String tooltip;
    private Color color;

    public Edge(String id, String fromId, String toId,
                String name, String tooltip, Color color) {
        this.id = Objects.requireNonNull(id, "id");
        this.fromId = Objects.requireNonNull(fromId, "fromId");
        this.toId = Objects.requireNonNull(toId, "toId");
        if (fromId.equals(toId)) {
            throw new IllegalArgumentException("self-edge not allowed: " + fromId);
        }
        this.name = name == null ? "" : name;
        this.tooltip = tooltip == null ? "" : tooltip;
        this.color = color;
    }

    public String id()      { return id; }
    public String fromId()  { return fromId; }
    public String toId()    { return toId; }
    public String name()    { return name; }
    public String tooltip() { return tooltip; }
    public Color color()    { return color; }

    public void setName(String name)       { this.name = name == null ? "" : name; }
    public void setTooltip(String tooltip) { this.tooltip = tooltip == null ? "" : tooltip; }
    public void setColor(Color color)      { this.color = color; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Edge e)) return false;
        return id.equals(e.id);
    }

    @Override
    public int hashCode() { return id.hashCode(); }

    @Override
    public String toString() {
        return "Edge[" + fromId + " -[" + name + "]-> " + toId + "]";
    }
}