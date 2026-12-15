import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * HTTP/1.1 is plain text over a TCP connection. This program opens a socket,
 * writes a request by hand, and prints exactly the bytes the server sends back.
 * Needs `jwebserver` serving www/ on port 8000.
 */
public class Ex1RawHttp {

    public static void main(String[] args) throws Exception {
        // Each line ends with CR LF; an empty line ends the headers.
        String request = "GET /books/1.json HTTP/1.1\r\n"
                + "Host: localhost:8000\r\n"
                + "Connection: close\r\n"
                + "\r\n";

        try (Socket socket = new Socket("localhost", 8000)) {
            OutputStream out = socket.getOutputStream();
            out.write(request.getBytes(StandardCharsets.US_ASCII));
            out.flush();

            System.out.println("--- sent " + request.length() + " characters ---");
            System.out.print(request.replace("\r\n", "\\r\\n\n"));

            InputStream in = socket.getInputStream();
            String response = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            System.out.println("--- received " + response.length() + " characters ---");
            System.out.print(response.replace("\r\n", "\\r\\n\n"));
        }
    }
}
