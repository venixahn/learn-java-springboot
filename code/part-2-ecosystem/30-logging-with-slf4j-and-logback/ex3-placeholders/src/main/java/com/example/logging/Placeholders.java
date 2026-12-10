package com.example.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class Placeholders {
    private static final Logger log = LoggerFactory.getLogger(Placeholders.class);

    // an object whose toString() is "expensive": it counts how often it runs
    static class Report {
        static int toStringCalls = 0;

        @Override
        public String toString() {
            toStringCalls++;
            return "Report[42 rows]";
        }
    }

    public static void main(String[] args) {
        Report report = new Report();

        // 1. placeholders: the message is built only if the level is enabled
        log.info("one: {}", report);
        log.info("two: {} and {}", "a", 7);
        log.info("three: {}, {}, {}", 1, 2.5, List.of("x", "y"));
        log.info("no argument for this one: {}");
        log.info("an escaped placeholder: \\{} and a real one: {}", "here");
        System.out.println("toString calls after the INFO lines: " + Report.toStringCalls);

        // 2. DEBUG is disabled, 1000 times each way
        Report.toStringCalls = 0;
        for (int i = 0; i < 1000; i++) {
            log.debug("report: " + report);    // concatenation runs every time
        }
        System.out.println("concatenation, debug off: " + Report.toStringCalls + " toString calls");

        Report.toStringCalls = 0;
        for (int i = 0; i < 1000; i++) {
            log.debug("report: {}", report);   // formatting skipped
        }
        System.out.println("placeholder,   debug off: " + Report.toStringCalls + " toString calls");

        // 3. the argument itself is still computed, so guard real work
        if (log.isDebugEnabled()) {
            log.debug("details: {}", expensiveDetails());
        }
        log.atDebug().log(() -> "details: " + expensiveDetails()); // fluent API, lazy supplier
        System.out.println("expensiveDetails calls:   " + detailCalls);
    }

    static int detailCalls = 0;

    static String expensiveDetails() {
        detailCalls++;
        return "lots of work";
    }
}
