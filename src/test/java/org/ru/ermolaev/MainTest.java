package org.ru.ermolaev;

import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class MainTest {

    @Test
    void configuredPort_usesDefaultWhenPortIsNotSet() throws IOException {
        assertThat(Main.configuredPort(Map.of())).isEqualTo(8081);
    }

    @Test
    void configuredPort_usesPortFromEnvironment() throws IOException {
        assertThat(Main.configuredPort(Map.of("PORT", "9090"))).isEqualTo(9090);
    }

    @Test
    void getHealth_returnsOk() throws IOException, InterruptedException {
        withServer(server -> {
            HttpResponse<String> response = sendRequest(server, "/health", "GET");

            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(response.body()).isEqualTo("Сервер работает");
        });
    }

    @Test
    void unknownPath_returnsNotFound() throws IOException, InterruptedException {
        withServer(server -> {
            HttpResponse<String> response = sendRequest(server, "/unknown", "GET");

            assertThat(response.statusCode()).isEqualTo(404);
        });
    }

    @Test
    void unsupportedMethod_returnsMethodNotAllowed() throws IOException, InterruptedException {
        withServer(server -> {
            HttpResponse<String> response = sendRequest(server, "/health", "POST");

            assertThat(response.statusCode()).isEqualTo(405);
        });
    }

    private static HttpResponse<String> sendRequest(HttpServer server, String path, String method)
            throws IOException, InterruptedException {
        URI uri = URI.create("http://localhost:" + server.getAddress().getPort() + path);
        HttpRequest request = HttpRequest.newBuilder(uri)
                .method(method, HttpRequest.BodyPublishers.noBody())
                .build();
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static void withServer(ServerTest test) throws IOException, InterruptedException {
        HttpServer server = Main.createServer(0);
        try {
            server.start();
            test.run(server);
        } finally {
            server.stop(0);
        }
    }

    @FunctionalInterface
    private interface ServerTest {
        void run(HttpServer server) throws IOException, InterruptedException;
    }
}