package com.example.resources;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/** Reads a file from src/main/resources through the classpath, not through a file path. */
public class ResourceApp {

    public static void main(String[] args) throws IOException {
        // A leading "/" means: from the root of the classpath.
        URL where = ResourceApp.class.getResource("/app.properties");
        System.out.println("found at: " + where);

        Properties props = new Properties();
        try (InputStream in = ResourceApp.class.getResourceAsStream("/app.properties");
             Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            props.load(reader);
        }
        System.out.println("app.name     = " + props.getProperty("app.name"));
        System.out.println("app.greeting = " + props.getProperty("app.greeting"));
        int max = Integer.parseInt(props.getProperty("max.items"));
        System.out.println("max.items    = " + max + " (parsed as an int)");

        // A missing resource is not an exception: the lookup just returns null.
        System.out.println("missing.txt  -> " + ResourceApp.class.getResource("/missing.txt"));
    }
}
