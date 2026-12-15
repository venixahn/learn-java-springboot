package com.example.docker;

import java.io.IOException;
import java.net.InetAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;

// Appends one line per run to visits.log in DATA_DIR (default /data) and prints the count.
// Without a volume, every new container starts from the image's empty /data again.
public class VisitLog {

    public static void main(String[] args) throws IOException {
        Path dir = Path.of(System.getenv().getOrDefault("DATA_DIR", "/data"));
        Path file = dir.resolve("visits.log");
        String line = "visit by container " + InetAddress.getLocalHost().getHostName() + System.lineSeparator();
        Files.writeString(file, line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        List<String> lines = Files.readAllLines(file);
        System.out.println("visit #" + lines.size() + " (" + file + ")");
    }
}
