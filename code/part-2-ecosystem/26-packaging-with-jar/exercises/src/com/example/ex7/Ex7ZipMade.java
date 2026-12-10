package com.example.ex7;

// Exercise 7: this class is packaged with the plain zip tool instead of jar.
// The JVM doesn't care which tool made the archive, or what its file name ends with.
public class Ex7ZipMade {
    public static void main(String[] args) throws Exception {
        String from = Ex7ZipMade.class.getProtectionDomain().getCodeSource().getLocation().getPath();
        System.out.println("running from " + from.substring(from.lastIndexOf('/') + 1));
    }
}
