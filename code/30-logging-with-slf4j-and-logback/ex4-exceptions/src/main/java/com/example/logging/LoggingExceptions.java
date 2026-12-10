package com.example.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;

public class LoggingExceptions {
    private static final Logger log = LoggerFactory.getLogger(LoggingExceptions.class);

    public static void main(String[] args) {
        try {
            loadConfig("app.properties");
        } catch (UncheckedIOException e) {
            // 1. good: the exception is the last argument, after the placeholder values
            log.error("could not start {}", "shop-app", e);

            // 2. bad: only the text of the exception, no stack trace, no cause
            log.error("could not start {}: {}", "shop-app", e.getMessage());

            // 3. a spare placeholder: the last Throwable is still treated as the exception
            log.error("could not start {} because {}", "shop-app", e);

            // 4. an exception alone, with a WARN message
            log.warn("retrying later", e.getCause());
        }
    }

    static void loadConfig(String name) {
        try {
            readFile(name);
        } catch (IOException e) {
            throw new UncheckedIOException("config " + name + " unavailable", e); // keeps the cause
        }
    }

    static void readFile(String name) throws IOException {
        throw new IOException("file not found: " + name);
    }
}
