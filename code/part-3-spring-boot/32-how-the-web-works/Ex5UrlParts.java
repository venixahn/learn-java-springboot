import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Takes URLs apart with java.net.URI and shows percent-encoding
 * for characters that are not allowed in a URL as they are.
 * No server needed.
 */
public class Ex5UrlParts {

    public static void main(String[] args) {
        URI uri = URI.create("http://localhost:8080/books/2?fields=title&lang=en#reviews");
        System.out.println("scheme   " + uri.getScheme());
        System.out.println("host     " + uri.getHost());
        System.out.println("port     " + uri.getPort());
        System.out.println("path     " + uri.getPath());
        System.out.println("query    " + uri.getQuery());
        System.out.println("fragment " + uri.getFragment());

        URI noPort = URI.create("https://example.com/books");
        System.out.println("no port given -> getPort() = " + noPort.getPort() + " (https means 443)");

        // Path segments: what a server does to find the id in /books/2
        String[] segments = uri.getPath().split("/");
        System.out.println("segments " + String.join(" | ", segments) + "  (first is empty)");
        System.out.println("id       " + Long.parseLong(segments[2]));

        // Query values with spaces, '&' or non-ASCII must be encoded.
        String search = "Head First & Patterns";
        String encoded = URLEncoder.encode(search, StandardCharsets.UTF_8);
        System.out.println("encode   " + search + " -> " + encoded);
        System.out.println("encode   中 -> " + URLEncoder.encode("中", StandardCharsets.UTF_8));
        System.out.println("decode   " + encoded + " -> " + URLDecoder.decode(encoded, StandardCharsets.UTF_8));

        URI withQuery = URI.create("http://localhost:8080/books?q=" + encoded);
        System.out.println("raw query     " + withQuery.getRawQuery());
        System.out.println("decoded query " + withQuery.getQuery());
    }
}
