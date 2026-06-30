# Graph Visualizer

Ein Eclipse-RAP/RWT-Widget zur interaktiven Visualisierung von
Node/Edge-Graphen in einem `org.eclipse.swt.browser.Browser`.

## Überblick

* **Modell**: Java (`Node`, `Edge`, `GraphModel`)
* **Layout**: drei Algorithmen (Hierarchical, Radial, Force-Directed) — wählbar zur Laufzeit
* **Renderer**: Inline-SVG + Vanilla-JS in `src/main/resources/visualization/graph.html`
* **Interaktion**: Pan, Zoom, selektierbare Nodes/Edges, optionale URL-Öffnung
* **Callbacks**: Java-Handler für Klick/Selektion/Layout-Wechsel via `BrowserFunction`

## Aufbau

```
src/main/java/com/example/graph/
├── model/
│   ├── Node.java                       # id, name, tooltip, Color
│   ├── Edge.java                       # id, from, to, name, tooltip, Color
│   └── GraphModel.java                 # Knoten + Kanten + Lookups
├── layout/
│   ├── LayoutAlgorithm.java            # Interface
│   ├── LayoutResult.java               # Positionen + Bounding-Box
│   ├── HierarchicalLayout.java         # Default — Top-Down per BFS + Tarjan-SCC
│   ├── RadialLayout.java               # Kreisförmig, Wurzel zentriert
│   └── ForceDirectedLayout.java        # Fruchterman-Reingold
├── view/
│   └── JsonModelSerializer.java        # Modell → JSON für JS
├── example/
│   └── ExampleGraphGenerator.java      # Erzeugt das Beispiel (A-G)
└── rap/
    ├── GraphWidget.java                # RWT Browser + BrowserFunctions
    ├── GraphApplication.java           # ApplicationConfiguration + EntryPoint
    └── Launcher.java                   # Embedded Jetty 12

src/main/resources/visualization/
└── graph.html                          # SVG + CSS + JS Renderer

src/test/java/com/example/graph/
└── ExampleGraphGeneratorTest.java
```

## Beispielgraph

```
(A) -[Uses]-> (B)
(C) -[Extends]-> (B)
(D) -[Extends]-> (C)
(E) -[Extends]-> (D)
(C) -[Uses]-> (F)
(F) -[Uses]-> (G)
```

| Knoten | Farbe    | Tooltip     |
|--------|----------|-------------|
| A      | Rot      | Node A      |
| B      | Weiß     | Node B      |
| C      | Gelb     | Node C      |
| D      | Gelb     | Node D      |
| E      | Gelb     | Node E      |
| F      | Weiß     | Node F      |
| G      | Weiß     | Node G      |

| Kante | Typ     | Farbe  |
|-------|---------|--------|
| A → B | Uses    | Schwarz |
| C → B | Extends | Blau    |
| D → C | Extends | Blau    |
| E → D | Extends | Blau    |
| C → F | Uses    | Schwarz |
| F → G | Uses    | Schwarz |

## Verwendung

```java
GraphModel model = ExampleGraphGenerator.createExample();
GraphWidget widget = new GraphWidget(parent, model);
widget.setLayoutAlgorithm(new HierarchicalLayout());   // Default
widget.setOnNodeClick((id, url) -> {
    System.out.println("Node clicked: " + id + (url != null ? " → " + url : ""));
    if (url != null) java.awt.Desktop.getDesktop().browse(new java.net.URI(url));
});
widget.setOnNodeSelect((id, selected) ->
    System.out.printf("[Node] %s selected=%b%n", id, selected));
widget.setOnEdgeClick(id -> System.out.println("Edge clicked: " + id));
widget.setOnEdgeSelect((id, selected) ->
    System.out.printf("[Edge] %s selected=%b%n", id, selected));
widget.setOnLayoutChange(name -> {
    switch (name) {
        case "hierarchical" -> widget.setLayoutAlgorithm(new HierarchicalLayout());
        case "radial"       -> widget.setLayoutAlgorithm(new RadialLayout());
        case "force"        -> widget.setLayoutAlgorithm(new ForceDirectedLayout());
    }
    widget.refresh();
});
```

## Build & Run

```bash
mvn test                                     # Tests
mvn -q -DskipTests compile exec:java \
    -Dexec.mainClass=com.example.graph.rap.Launcher
# → http://localhost:8085/graph
```

Port kann als Argument übergeben werden: `java ... Launcher 9090`

## Lizenz

MIT — Beispielcode, nach Belieben anpassbar.