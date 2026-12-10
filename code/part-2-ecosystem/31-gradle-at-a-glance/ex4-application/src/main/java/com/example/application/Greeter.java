package com.example.application;

import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;

public class Greeter {

    public static void main(String[] args) {
        String greeting = System.getProperty("greeting", "Hello");
        String names = args.length == 0 ? "nobody" : String.join(" and ", args);
        System.out.println(greeting + ", " + StringUtils.capitalize(names) + "!");
        System.out.println("args: " + Arrays.toString(args));
    }
}
