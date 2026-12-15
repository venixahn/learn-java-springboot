package com.example.di;

import java.util.List;

/** Owns the flow of the program: start, a loop over incoming commands, stop. */
public class TinyFramework {

    public static void run(Plugin plugin, List<String> incoming) {
        System.out.println("framework: starting up");
        plugin.onStart();
        for (String command : incoming) {
            System.out.println("framework: received '" + command + "'");
            String reply = plugin.handle(command);
            System.out.println("framework: replying '" + reply + "'");
        }
        plugin.onStop();
        System.out.println("framework: shut down");
    }
}
