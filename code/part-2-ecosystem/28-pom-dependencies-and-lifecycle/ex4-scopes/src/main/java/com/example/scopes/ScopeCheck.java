package com.example.scopes;

import com.google.gson.Gson;                  // compile scope: fine
import org.apache.commons.lang3.StringUtils;  // provided scope: fine to compile against

// import org.apache.commons.text.WordUtils;  // runtime scope: mvn compile fails with
//   [ERROR] .../ScopeCheck.java:[6,31] package org.apache.commons.text does not exist
// import org.junit.jupiter.api.Test;         // test scope: mvn compile fails in src/main with
//   [ERROR] .../ScopeCheck.java:[8,29] package org.junit.jupiter.api does not exist

public class ScopeCheck {
    public static void main(String[] args) {
        System.out.println("Gson: " + new Gson().toJson(new int[] {1, 2, 3}));
        try {
            System.out.println("StringUtils: " + StringUtils.upperCase("provided"));
        } catch (NoClassDefFoundError e) {
            System.out.println("StringUtils: NoClassDefFoundError: " + e.getMessage());
        }

        System.out.println("At run time:");
        check("compile ", "com.google.gson.Gson");
        check("provided", "org.apache.commons.lang3.StringUtils");
        check("runtime ", "org.apache.commons.text.WordUtils");
        check("test    ", "org.junit.jupiter.api.Test");
    }

    static void check(String scope, String className) {
        try {
            Class.forName(className);
            System.out.println("  " + scope + "  present  " + className);
        } catch (ClassNotFoundException e) {
            System.out.println("  " + scope + "  missing  " + className);
        }
    }
}
