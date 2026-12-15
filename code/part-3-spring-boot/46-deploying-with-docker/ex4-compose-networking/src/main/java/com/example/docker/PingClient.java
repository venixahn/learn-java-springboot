package com.example.docker;

import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

// Calls the server by its compose service name. Docker's DNS on the project network
// turns "server" into the server container's IP address.
public class PingClient {

    public static void main(String[] args) throws Exception {
        String target = System.getenv().getOrDefault("PING_HOST", "server");
        System.out.println("client " + InetAddress.getLocalHost().getHostName()
                + ": " + target + " resolves to " + InetAddress.getByName(target).getHostAddress());
        try (HttpClient client = HttpClient.newHttpClient()) {
            HttpRequest request = HttpRequest.newBuilder(URI.create("http://" + target + ":8000/")).build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            System.out.print(response.statusCode() + " " + response.body());
        }
    }
}
