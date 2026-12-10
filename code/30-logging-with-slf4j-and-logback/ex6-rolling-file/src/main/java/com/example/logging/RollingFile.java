package com.example.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

public class RollingFile {
    private static final Logger log = LoggerFactory.getLogger(RollingFile.class);

    public static void main(String[] args) throws IOException, InterruptedException {
        for (int i = 1; i <= 60; i++) {
            log.info("event number {} with some padding text", i);
            Thread.sleep(5);
        }

        // list what the appender wrote
        try (Stream<Path> files = Files.list(Path.of("logs"))) {
            files.sorted().forEach(p -> {
                try {
                    System.out.printf("%-26s %5d bytes%n", p.getFileName(), Files.size(p));
                } catch (IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            });
        }
    }
}
