import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/**
 * Sends the same URL with six different methods.
 * jwebserver only serves files, so it accepts GET and HEAD and answers
 * everything else with 405 Method Not Allowed plus an Allow header.
 */
public class Ex2Methods {

    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        URI uri = URI.create("http://localhost:8000/books/1.json");
        String[] methods = {"GET", "HEAD", "POST", "PUT", "DELETE", "OPTIONS"};

        System.out.printf("%-8s %-6s %-10s %-14s %s%n", "method", "status", "body size", "Allow", "Content-length");
        for (String method : methods) {
            HttpRequest.BodyPublisher body = method.equals("POST") || method.equals("PUT")
                    ? HttpRequest.BodyPublishers.ofString("{\"title\":\"Refactoring\"}")
                    : HttpRequest.BodyPublishers.noBody();
            HttpRequest request = HttpRequest.newBuilder(uri).method(method, body).build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            System.out.printf("%-8s %-6d %-10d %-14s %s%n",
                    method,
                    response.statusCode(),
                    response.body().length(),
                    response.headers().firstValue("Allow").orElse("-"),
                    response.headers().firstValue("Content-length").orElse("-"));
        }
    }
}
