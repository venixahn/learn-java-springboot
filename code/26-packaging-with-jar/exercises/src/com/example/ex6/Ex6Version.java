package com.example.ex6;

// Exercise 6: version information from the manifest. Package reads the
// Implementation-* attributes of the jar its package came from; from a plain
// folder there is no manifest, so all of them are null.
public class Ex6Version {
    public static void main(String[] args) {
        Package p = Ex6Version.class.getPackage();
        System.out.println("package: " + p.getName());
        System.out.println("Implementation-Title:   " + p.getImplementationTitle());
        System.out.println("Implementation-Version: " + p.getImplementationVersion());
        System.out.println("Implementation-Vendor:  " + p.getImplementationVendor());
    }
}
