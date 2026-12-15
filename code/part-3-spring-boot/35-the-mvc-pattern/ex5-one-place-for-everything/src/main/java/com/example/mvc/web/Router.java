package com.example.mvc.web;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The route table: (method, path pattern) -> handler.
 * A pattern is split into segments; a segment like {id} matches any one segment
 * and its value is kept as a path variable.
 */
public class Router {

    /** One row of the table. */
    public record Route(String method, String pattern, Handler handler) {
    }

    /** What looking up a request gives: a handler, a 405, or a 404. */
    public sealed interface Match permits Found, MethodNotAllowed, NotFound {
    }

    public record Found(Handler handler, Map<String, String> pathVariables) implements Match {
    }

    public record MethodNotAllowed(Set<String> allowed) implements Match {
    }

    public record NotFound() implements Match {
    }

    private final List<Route> routes = new ArrayList<>();

    public Router add(String method, String pattern, Handler handler) {
        routes.add(new Route(method, pattern, handler));
        return this;                                  // so calls can be chained
    }

    public Router get(String pattern, Handler handler) {
        return add("GET", pattern, handler);
    }

    public Router post(String pattern, Handler handler) {
        return add("POST", pattern, handler);
    }

    public Router put(String pattern, Handler handler) {
        return add("PUT", pattern, handler);
    }

    public Router delete(String pattern, Handler handler) {
        return add("DELETE", pattern, handler);
    }

    public List<Route> routes() {
        return List.copyOf(routes);
    }

    /** Finds the route for this method and path. */
    public Match find(String method, String path) {
        Set<String> allowed = new LinkedHashSet<>();  // methods whose pattern fits the path
        for (Route route : routes) {
            Map<String, String> variables = matchPath(route.pattern(), path);
            if (variables == null) {
                continue;                             // path doesn't fit this pattern
            }
            if (route.method().equals(method)) {
                return new Found(route.handler(), variables);
            }
            allowed.add(route.method());
        }
        return allowed.isEmpty() ? new NotFound() : new MethodNotAllowed(allowed);
    }

    /** The path variables if the path fits the pattern, or null if it doesn't. */
    static Map<String, String> matchPath(String pattern, String path) {
        String[] want = segments(pattern);
        String[] have = segments(path);
        if (want.length != have.length) {
            return null;
        }
        Map<String, String> variables = new LinkedHashMap<>();
        for (int i = 0; i < want.length; i++) {
            if (want[i].startsWith("{") && want[i].endsWith("}")) {
                variables.put(want[i].substring(1, want[i].length() - 1), have[i]);
            } else if (!want[i].equals(have[i])) {
                return null;
            }
        }
        return variables;
    }

    /** "/books/2/" -> ["books", "2"]; empty segments are dropped. */
    private static String[] segments(String path) {
        return java.util.Arrays.stream(path.split("/"))
                .filter(s -> !s.isEmpty())
                .toArray(String[]::new);
    }
}
