import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/**
 * Requests a few paths, prints each status code with its class (2xx, 3xx, 4xx),
 * and shows that HttpClient does not follow redirects unless told to.
 */
public class Ex3StatusCodes {

    static String family(int status) {
        return switch (status / 100) {
            case 1 -> "1xx informational";
            case 2 -> "2xx success";
            case 3 -> "3xx redirection";
            case 4 -> "4xx client error";
            case 5 -> "5xx server error";
            default -> "not HTTP";
        };
    }

    public static void main(String[] args) throws Exception {
        String base = "http://localhost:8000";
        String[] paths = {"/books.json", "/books/3.json", "/books/99.json", "/books", "/books/"};

        HttpClient noRedirects = HttpClient.newHttpClient(); // default: Redirect.NEVER
        System.out.println("-- default client --");
        for (String path : paths) {
            HttpResponse<String> r = noRedirects.send(
                    HttpRequest.newBuilder(URI.create(base + path)).build(),
                    HttpResponse.BodyHandlers.ofString());
            String location = r.headers().firstValue("Location").map(l -> "  Location: " + l).orElse("");
            System.out.printf("GET %-15s -> %d  %s%s%n", path, r.statusCode(), family(r.statusCode()), location);
        }

        HttpClient following = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        HttpResponse<String> r = following.send(
                HttpRequest.newBuilder(URI.create(base + "/books")).build(),
                HttpResponse.BodyHandlers.ofString());
        System.out.println("-- client with Redirect.NORMAL --");
        System.out.println("GET /books -> " + r.statusCode() + " from " + r.uri()
                + ", Content-type: " + r.headers().firstValue("Content-type").orElse("?"));
    }
}
