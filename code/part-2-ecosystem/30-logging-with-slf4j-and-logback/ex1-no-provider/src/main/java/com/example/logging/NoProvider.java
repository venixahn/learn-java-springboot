package com.example.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// Only slf4j-api is on the classpath (see pom.xml): there is no provider.
public class NoProvider {
    private static final Logger log = LoggerFactory.getLogger(NoProvider.class);

    public static void main(String[] args) {
        log.error("this error goes nowhere");
        log.info("and so does this");

        System.out.println("logger class:  " + log.getClass().getName());
        System.out.println("logger name:   " + log.getName());
        System.out.println("error enabled: " + log.isErrorEnabled());
    }
}
