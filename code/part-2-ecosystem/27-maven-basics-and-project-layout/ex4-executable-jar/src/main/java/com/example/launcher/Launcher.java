package com.example.launcher;

import java.util.Arrays;

/** Started with java -jar: the jar's manifest names this class as Main-Class. */
public class Launcher {

    public static void main(String[] args) {
        System.out.println("started from: "
                + Launcher.class.getProtectionDomain().getCodeSource().getLocation().getPath());
        System.out.println("classpath:    " + System.getProperty("java.class.path"));
        System.out.println("arguments:    " + Arrays.toString(args));
    }
}
