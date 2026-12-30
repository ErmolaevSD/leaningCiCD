package org.ru.ermolaev;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.BindException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Properties;

public class Main {
    public static void main(String[] args) throws IOException {
        int port = configuredPort(System.getenv());
        try {
            HttpServer server = createServer(port);
            server.start();
            System.out.println("сервер работает и доступен по адресу: http://localhost:" + server.getAddress().getPort());
        } catch (BindException e) {
            throw new IOException("Порт " + port + " уже занят. Укажите другой порт через переменную PORT.", e);
        }
    }

    static int configuredPort(Map<String, String> environment) throws IOException {
        Properties properties = new Properties();
        try (InputStream config = Main.class.getResourceAsStream("/application.properties")) {
            if (config == null) {
                throw new IOException("Не найден файл application.properties");
            }
            properties.load(config);
        }

        String configuredPort = properties.getProperty("server.port", "8080");
        if (configuredPort.startsWith("${PORT:") && configuredPort.endsWith("}")) {
            configuredPort = environment.getOrDefault(
                    "PORT",
                    configuredPort.substring(7, configuredPort.length() - 1)
            );
        }
        return Integer.parseInt(configuredPort);
    }

    static HttpServer createServer(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", Main::handleRequest);
        return server;
    }

    private static void handleRequest(HttpExchange exchange) throws IOException {
        try (exchange) {
            if (!"/health".equals(exchange.getRequestURI().getPath())) {
                exchange.sendResponseHeaders(404, -1);
            } else if (!"GET".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(405, -1);
            } else {
                byte[] response = "Сервер работает".getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
                exchange.sendResponseHeaders(200, response.length);
                exchange.getResponseBody().write(response);
            }
        }
    }
}
