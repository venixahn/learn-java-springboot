package com.example.ex1;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.Map;
import java.util.jar.Attributes;
import java.util.jar.JarFile;
import java.util.jar.Manifest;
import java.util.zip.ZipEntry;

// Exercise 1: a jar is a zip file. java.util.jar.JarFile (a subclass of
// java.util.zip.ZipFile) opens it like any zip and also understands the manifest.
// With an argument it inspects that jar; without one it inspects the jar (or folder)
// its own class was loaded from.
public class Ex1JarInspector {
    public static void main(String[] args) throws IOException, URISyntaxException {
        Path target = args.length > 0
                ? Path.of(args[0])
                : Path.of(Ex1JarInspector.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        Path shown = Path.of("").toAbsolutePath().relativize(target.toAbsolutePath());
        System.out.println("inspecting: " + shown);

        if (!target.toString().endsWith(".jar")) {
            System.out.println("not a jar: the class was loaded from a directory");
            return;
        }
        try (JarFile jar = new JarFile(target.toFile())) {
            System.out.println("entries (size -> compressed):");
            jar.stream().forEach(Ex1JarInspector::printEntry);

            Manifest manifest = jar.getManifest();
            System.out.println("manifest main attributes:");
            for (Map.Entry<Object, Object> e : manifest.getMainAttributes().entrySet()) {
                System.out.println("  " + e.getKey() + " = " + e.getValue());
            }
            System.out.println("Main-Class via constant: "
                    + manifest.getMainAttributes().get(Attributes.Name.MAIN_CLASS));
        }
    }

    private static void printEntry(ZipEntry e) {
        if (e.isDirectory()) {
            System.out.printf("  %-40s (directory)%n", e.getName());
        } else {
            System.out.printf("  %-40s %5d -> %5d bytes%n", e.getName(), e.getSize(), e.getCompressedSize());
        }
    }
}
