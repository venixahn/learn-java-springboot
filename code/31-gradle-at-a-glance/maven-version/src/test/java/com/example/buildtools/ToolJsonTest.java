package com.example.buildtools;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ToolJsonTest {

    @Test
    void writesFieldsAsJson() {
        String json = ToolJson.toJson(List.of(new Tool("Maven", "pom.xml", "target")));
        assertEquals("[{\"name\":\"Maven\",\"buildFile\":\"pom.xml\",\"outputDir\":\"target\"}]", json);
    }

    @Test
    void roundTripGivesEqualRecords() {
        List<Tool> tools = List.of(new Tool("Gradle", "build.gradle.kts", "build"));
        assertEquals(tools, ToolJson.fromJson(ToolJson.toJson(tools)));
    }
}
