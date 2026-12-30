package org.ru.ermolaev;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MainTest {

    @ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({"0,32", "-40,-40", "36.6,97.88", "100,212"})
    void convertsCelsius(String input, String expected) {
        assertThat(Main.fahrenheit("celsius=" + input)).isEqualTo(expected);
    }

    @Test
    void conversionApiHandlesInvalidInput() throws Exception {
        withServer(server -> {
            assertThat(sendRequest(server, "/convert?celsius=20", "GET").body()).isEqualTo("68");
            assertThat(sendRequest(server, "/convert", "GET").statusCode()).isEqualTo(400);
            assertThat(sendRequest(server, "/convert?celsius=abc", "GET").statusCode()).isEqualTo(400);
        });
    }

    @Test
    void configuredPort_usesDefaultWhenPortIsNotSet() throws IOException {
        assertThat(Main.configuredPort(Map.of())).isEqualTo(8081);
    }

    @Test
    void configuredPort_usesPortFromEnvironment() throws IOException {
        assertThat(Main.configuredPort(Map.of("PORT", "9090"))).isEqualTo(9090);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abc", "0", "-1", "65536", "999999999999"})
    void configuredPort_rejectsInvalidValues(String value) {
        assertThatThrownBy(() -> Main.configuredPort(Map.of("PORT", value)))
                .isInstanceOf(IOException.class)
                .hasMessageContaining("Укажите число от 1 до 65535");
    }

    @ParameterizedTest
    @ValueSource(strings = {"1", "65535"})
    void configuredPort_acceptsBoundaryValues(String value) throws IOException {
        assertThat(Main.configuredPort(Map.of("PORT", value))).isEqualTo(Integer.parseInt(value));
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
            assertThat(response.headers().firstValue("Allow")).contains("GET");
        });
    }

    private static HttpResponse<String> sendRequest(HttpServer server, String path, String method)
            throws IOException, InterruptedException {
        URI uri = URI.create("http://localhost:" + server.getAddress().getPort() + path);
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(5))
                .method(method, HttpRequest.BodyPublishers.noBody())
                .build();
        return HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build().send(request, HttpResponse.BodyHandlers.ofString());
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
