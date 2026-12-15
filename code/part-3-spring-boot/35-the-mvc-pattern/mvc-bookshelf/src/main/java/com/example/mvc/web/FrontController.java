package com.example.mvc.web;

import com.example.mvc.model.ErrorMessage;
import com.example.mvc.view.View;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * The front controller: the one HttpHandler that every request goes through.
 * It does the plumbing once, for all controllers:
 * pick a view, look up the route, call the handler, turn errors into results, render, send.
 */
public class FrontController implements HttpHandler {

    private final Router router;
    private final List<View> views;                   // the first one is the default

    public FrontController(Router router, List<View> views) {
        this.router = router;
        this.views = views;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            String accept = exchange.getRequestHeaders().getFirst("Accept");
            View view = chooseView(accept);
            Result result;
            if (view == null) {
                view = views.getFirst();
                result = Result.error(406, "can't produce " + accept);
            } else {
                result = dispatch(exchange);
            }
            send(exchange, result, view);
            System.out.printf("%s %s -> %d %s%n", exchange.getRequestMethod(),
                    exchange.getRequestURI(), result.status(), view.getClass().getSimpleName());
        }
    }

    /** Route lookup, the controller call, and error handling, in one place. */
    private Result dispatch(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();
        try {
            return switch (router.find(method, path)) {
                case Router.Found found -> found.handler().handle(toRequest(exchange, found));
                case Router.MethodNotAllowed m -> new Result(405,
                        new ErrorMessage("method " + method + " not allowed"),
                        Map.of("Allow", String.join(", ", m.allowed())));
                case Router.NotFound n -> Result.error(404, "no route for " + path);
            };
        } catch (BadRequestException e) {
            return Result.error(400, e.getMessage());
        } catch (RuntimeException e) {                // a bug: answer 500, don't drop the connection
            e.printStackTrace();
            return Result.error(500, "internal server error");
        }
    }

    private static Request toRequest(HttpExchange exchange, Router.Found found) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        return new Request(exchange.getRequestMethod(), exchange.getRequestURI().getPath(),
                found.pathVariables(), exchange.getRequestHeaders().getFirst("Content-Type"), body);
    }

    /**
     * Simplified content negotiation: take the Accept entries in order and use the
     * first view that produces one of them. No header or a wildcard gives the default.
     * (Real negotiation also weighs the ;q= values.) Null means no view fits.
     */
    private View chooseView(String accept) {
        if (accept == null) {
            return views.getFirst();
        }
        for (String entry : accept.split(",")) {
            String type = entry.split(";")[0].trim();
            if (type.equals("*/*")) {
                return views.getFirst();
            }
            for (View v : views) {
                if (v.mediaType().equals(type)) {
                    return v;
                }
            }
        }
        return null;
    }

    /** Renders the model with the view and writes the response: the one place that does this. */
    private static void send(HttpExchange exchange, Result result, View view) throws IOException {
        result.headers().forEach(exchange.getResponseHeaders()::set);
        if (result.model() == null) {
            exchange.sendResponseHeaders(result.status(), -1);       // e.g. 204: no body
            return;
        }
        byte[] bytes = view.render(result.model()).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", view.mediaType() + "; charset=utf-8");
        exchange.sendResponseHeaders(result.status(), bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}
