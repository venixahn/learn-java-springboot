package com.example.stale;

import java.net.URL;

/**
 * Reports which optional classes and resources the JVM can find on the classpath.
 * The notes delete Legacy.java and old-notes.txt in a scratch copy and rebuild,
 * with and without mvn clean, to see whether their outputs linger in target/.
 */
public class WhatIsInTarget {

    public static void main(String[] args) {
        report("class    com.example.stale.Legacy", classExists("com.example.stale.Legacy"));
        report("resource old-notes.txt", resourceExists("/old-notes.txt"));
    }

    private static boolean classExists(String name) {
        try {
            Class.forName(name);
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    private static boolean resourceExists(String path) {
        URL url = WhatIsInTarget.class.getResource(path);
        return url != null;
    }

    private static void report(String what, boolean found) {
        System.out.println(what + (found ? " -> found" : " -> not found"));
    }
}
