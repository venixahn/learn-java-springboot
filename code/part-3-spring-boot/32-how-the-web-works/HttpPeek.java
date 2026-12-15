import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

/**
 * A tiny HTTP client that prints one request and its full response,
 * a little like `curl -v`.
 *
 * Usage: java -cp out HttpPeek [METHOD] URL [BODY]
 *   java -cp out HttpPeek http://localhost:8000/books/2.json
 *   java -cp out HttpPeek POST http://localhost:8000/books.json '{"title":"New"}'
 */
public class HttpPeek {

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            System.out.println("usage: HttpPeek [METHOD] URL [BODY]");
            return;
        }
        String method = args.length >= 2 ? args[0] : "GET";
        String url = args.length >= 2 ? args[1] : args[0];
        String body = args.length >= 3 ? args[2] : null;

        // One client can be reused for many requests.
        HttpClient client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .build();

        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .header("Accept", "application/json");
        if (body == null) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            builder.header("Content-Type", "application/json");
            builder.method(method, HttpRequest.BodyPublishers.ofString(body));
        }
        HttpRequest request = builder.build();

        // --- the request ---
        URI uri = request.uri();
        System.out.println("> " + request.method() + " " + uri.getRawPath() + " HTTP/1.1");
        System.out.println("> Host: " + uri.getHost() + ":" + uri.getPort()); // HttpClient adds Host itself
        print("> ", request.headers().map());
        if (body != null) {
            System.out.println(">");
            System.out.println("> " + body);
        }
        System.out.println();

        // --- send it and wait for the response ---
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        System.out.println("< status " + response.statusCode() + " (" + response.version() + ")");
        print("< ", response.headers().map());
        System.out.println("<");
        System.out.println(response.body().isEmpty() ? "(empty body)" : response.body().strip());
    }

    // HttpHeaders keeps names sorted; response header names arrive lower-cased.
    private static void print(String prefix, Map<String, List<String>> headers) {
        headers.forEach((name, values) ->
                System.out.println(prefix + name + ": " + String.join(", ", values)));
    }
}
