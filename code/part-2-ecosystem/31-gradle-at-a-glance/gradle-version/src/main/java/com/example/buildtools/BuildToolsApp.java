package com.example.buildtools;

import java.util.List;

/** The same small app is built by Maven (maven-version/) and by Gradle (gradle-version/). */
public class BuildToolsApp {

    public static void main(String[] args) {
        List<Tool> tools = List.of(
                new Tool("Maven", "pom.xml", "target"),
                new Tool("Gradle", "build.gradle.kts", "build"));

        String json = ToolJson.toJson(tools);
        System.out.println("JSON:  " + json);

        List<Tool> back = ToolJson.fromJson(json);
        System.out.println("back:  " + back.get(1));
        System.out.println("equal: " + back.equals(tools));
        System.out.println("Java " + Runtime.version().feature()
                + ", Gson from " + jarName(com.google.gson.Gson.class));
    }

    /** The file name of the jar a class was loaded from (lesson 25). */
    private static String jarName(Class<?> type) {
        String path = type.getProtectionDomain().getCodeSource().getLocation().getPath();
        return path.substring(path.lastIndexOf('/') + 1);
    }
}
