package com.example.buildtools;

/** One build tool: its name, its build file and where it writes its output. */
public record Tool(String name, String buildFile, String outputDir) {
}
