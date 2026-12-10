package com.example.exclusions;

import com.google.gson.Gson;

import java.util.List;

public class ExclusionDemo {
    record Point(int x, int y) {}

    public static void main(String[] args) {
        String json = new Gson().toJson(List.of(new Point(1, 2), new Point(3, 4)));
        System.out.println("gson works: " + json);
        check("com.google.gson.Gson");
        check("com.google.errorprone.annotations.CanIgnoreReturnValue");
    }

    static void check(String className) {
        try {
            Class.forName(className);
            System.out.println("on the classpath:     " + className);
        } catch (ClassNotFoundException e) {
            System.out.println("not on the classpath: " + className);
        }
    }
}
