package com.example.graph.model;

import java.util.Objects;

import org.eclipse.swt.graphics.Color;

/**
 * Ein Knoten im Graphen.
 *
 * <p>Der {@code name} kann ein normaler Anzeigename oder eine URL sein
 * (erkennbar an Präfix {@code http://} / {@code https://}). In diesem
 * Fall öffnet das Widget die URL beim Klick via Java-Callback.
 */
public final class Node {

    private final String id;
    private String name;
    private String tooltip;
    private Color color;

    public Node(String id, String name, String tooltip, Color color) {
        this.id = Objects.requireNonNull(id, "id");
        this.name = name == null ? id : name;
        this.tooltip = tooltip == null ? "" : tooltip;
        this.color = color;
    }

    public String id()      { return id; }
    public String name()    { return name; }
    public String tooltip() { return tooltip; }
    public Color color()    { return color; }

    public void setName(String name)       { this.name = name == null ? id : name; }
    public void setTooltip(String tooltip) { this.tooltip = tooltip == null ? "" : tooltip; }
    public void setColor(Color color)      { this.color = color; }

    /** Liefert {@code true}, wenn {@link #name()} eine URL ist. */
    public boolean isUrl() {
        if (name == null) return false;
        String n = name.trim().toLowerCase();
        return n.startsWith("http://") || n.startsWith("https://");
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Node n)) return false;
        return id.equals(n.id);
    }

    @Override
    public int hashCode() { return id.hashCode(); }

    @Override
    public String toString() {
        return "Node[" + id + " (" + name + ")]";
    }
}