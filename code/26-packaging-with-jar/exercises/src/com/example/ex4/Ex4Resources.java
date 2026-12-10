package com.example.ex4;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

// Exercise 4: resources on the classpath. The same code runs once from out/ and once
// from a jar. getResourceAsStream works in both; turning the resource URL into a
// Path and using Files only works when the resource is a real file on disk.
public class Ex4Resources {
    public static void main(String[] args) throws Exception {
        // 1. Where is the resource? A file: URL from a folder, a jar: URL from a jar.
        URL url = Ex4Resources.class.getResource("greeting.txt");
        System.out.println("URL protocol: " + url.getProtocol());
        System.out.println("URL:          " + shorten(url.toString()));

        // 2. Relative name: resolved against the class's package (com/example/ex4/).
        System.out.println("relative:     " + read(Ex4Resources.class.getResourceAsStream("greeting.txt")));
        // 3. Absolute name: a leading slash starts at the classpath root.
        System.out.println("absolute:     " + read(Ex4Resources.class.getResourceAsStream("/com/example/ex4/greeting.txt")));
        // 4. The class loader takes names without the leading slash.
        System.out.println("class loader: " + read(Ex4Resources.class.getClassLoader()
                .getResourceAsStream("com/example/ex4/greeting.txt")));
        // 5. A missing resource is null, not an exception.
        System.out.println("missing:      " + Ex4Resources.class.getResourceAsStream("/no-such-file.txt"));

        // 6. A properties file at the classpath root.
        Properties config = new Properties();
        try (InputStream in = Ex4Resources.class.getResourceAsStream("/ex4-config.properties")) {
            config.load(in);
        }
        System.out.println("config:       " + config.getProperty("app.name") + ", " + config.getProperty("app.color"));

        // 7. The Files/Path way: fine for file: URLs, fails inside a jar.
        try {
            Path path = Path.of(url.toURI());
            System.out.println("Files.readString: " + Files.readString(path).strip());
        } catch (Exception e) {
            System.out.println("Files.readString failed: " + e);
        }
    }

    private static String read(InputStream in) throws IOException {
        try (in) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).strip();
        }
    }

    // Absolute paths differ per machine; keep the part from "exercises/" on.
    private static String shorten(String s) {
        int i = s.indexOf("exercises/");
        return i < 0 ? s : s.substring(0, s.indexOf('/')) + ".../" + s.substring(i);
    }
}
