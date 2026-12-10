package com.example.buildtools;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.util.List;

/** Converts tools to JSON and back with Gson, the project's one dependency. */
public final class ToolJson {

    private static final Gson GSON = new Gson();

    private ToolJson() {
    }

    public static String toJson(List<Tool> tools) {
        return GSON.toJson(tools);
    }

    public static List<Tool> fromJson(String json) {
        return GSON.fromJson(json, new TypeToken<List<Tool>>() { }.getType());
    }
}
