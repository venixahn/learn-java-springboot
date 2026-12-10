package com.example.groovydsl;

import com.google.gson.Gson;

import java.util.Map;

public class GroovyDslApp {

    public static void main(String[] args) {
        Map<String, String> files = Map.of("kotlin", "build.gradle.kts", "groovy", "build.gradle");
        System.out.println(new Gson().toJson(new java.util.TreeMap<>(files)));
    }
}
