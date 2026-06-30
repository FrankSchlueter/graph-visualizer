package com.example.graph.rap;

import org.eclipse.jetty.ee10.servlet.DefaultServlet;
import org.eclipse.jetty.ee10.servlet.ServletContextHandler;
import org.eclipse.jetty.ee10.servlet.ServletHolder;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.util.resource.Resource;
import org.eclipse.jetty.util.resource.ResourceFactory;
import org.eclipse.rap.rwt.engine.RWTServlet;
import org.eclipse.rap.rwt.engine.RWTServletContextListener;

import java.io.File;

/**
 * Programmatischer Launcher für die RAP-Anwendung.
 *
 * <p>Startet einen eingebetteten Jetty-Server auf Port 8085 (per
 * Argument überschreibbar) und lädt die {@link GraphApplication} als
 * RAP-Entry-Point.
 *
 * <p>Aufruf: {@code java com.example.graph.rap.Launcher [port]}
 */
public final class Launcher {

    public static void main(String[] args) throws Exception {
        int port = 8085;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.err.println("Ungültiger Port, verwende Standard-Port 8085.");
            }
        }

        Server server = new Server(port);

        ServletContextHandler context = new ServletContextHandler(ServletContextHandler.SESSIONS);
        context.setContextPath("/");

        // RWT benötigt ein temporäres Verzeichnis auf der Festplatte, um Web-Ressourcen
        // (JS, CSS, Bilder) abzulegen. Ohne dieses Verzeichnis wirft RAP beim Starten
        // eine NullPointerException bezüglich 'contextDirectory'.
        File tempDir = new File("target/tmp/rap-rwt-context");
        if (!tempDir.exists()) tempDir.mkdirs();
        ResourceFactory resourceFactory = ResourceFactory.of(context);
        Resource baseResource = resourceFactory.newResource(tempDir.getAbsolutePath());
        context.setBaseResource(baseResource);
        context.setAttribute("resource_root_location", tempDir.getAbsolutePath());
        context.setAttribute("jakarta.servlet.context.tempdir", tempDir);

        // RAP-Listener und Anwendungskonfiguration registrieren
        context.addEventListener(new RWTServletContextListener());
        context.setInitParameter("org.eclipse.rap.applicationConfiguration",
                GraphApplication.class.getName());

        // RAP RWT Servlet unter /graph
        ServletHolder servletHolder = new ServletHolder(new RWTServlet());
        servletHolder.setName("rwtServlet");
        context.addServlet(servletHolder, "/graph");

        // Default-Servlet für statische Ressourcen
        ServletHolder defaultHolder = new ServletHolder("default", DefaultServlet.class);
        context.addServlet(defaultHolder, "/");

        server.setHandler(context);

        System.out.println("Starte eingebetteten Jetty-Server auf Port " + port + "...");
        server.start();
        System.out.println("RAP-Anwendung gestartet!");
        System.out.println("Öffne: http://localhost:" + port + "/graph");

        server.join();
    }
}