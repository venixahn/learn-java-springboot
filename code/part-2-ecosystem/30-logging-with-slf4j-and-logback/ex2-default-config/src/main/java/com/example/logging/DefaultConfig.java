package com.example.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// logback-classic is on the classpath, but there is no logback.xml.
public class DefaultConfig {
    private static final Logger log = LoggerFactory.getLogger(DefaultConfig.class);

    public static void main(String[] args) {
        log.trace("level 1: TRACE, the most detailed");
        log.debug("level 2: DEBUG");
        log.info("level 3: INFO");
        log.warn("level 4: WARN");
        log.error("level 5: ERROR, the most severe");

        System.out.println("logger class:  " + log.getClass().getName());
        System.out.println("logger name:   " + log.getName());
        System.out.println("trace enabled: " + log.isTraceEnabled());
        System.out.println("debug enabled: " + log.isDebugEnabled());

        // a logger can also be named by a string; class names are the convention
        Logger other = LoggerFactory.getLogger("payments");
        other.info("a logger named by a string");
    }
}
