package org.ru.ermolaev;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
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

        String value = environment.getOrDefault("PORT", properties.getProperty("server.port", "8081"));
        try {
            int port = Integer.parseInt(value);
            if (port < 1 || port > 65535) {
                throw new NumberFormatException();
            }
            return port;
        } catch (NumberFormatException e) {
            throw new IOException("Некорректный порт: '" + value + "'. Укажите число от 1 до 65535.", e);
        }
    }

    static HttpServer createServer(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", Main::handleRequest);
        return server;
    }

    static String fahrenheit(String query) {
        if (query == null || !query.matches("celsius=-?[0-9]{1,6}([.][0-9]{1,3})?")) {
            throw new IllegalArgumentException("Expected celsius=<number>");
        }
        BigDecimal celsius = new BigDecimal(query.substring("celsius=".length()));
        return celsius.multiply(new BigDecimal("1.8")).add(BigDecimal.valueOf(32))
                .stripTrailingZeros().toPlainString();
    }

    private static void handleRequest(HttpExchange exchange) throws IOException {
        try (exchange) {
            String path = exchange.getRequestURI().getPath();
            if (!"/health".equals(path) && !"/convert".equals(path)) {
                exchange.sendResponseHeaders(404, -1);
            } else if (!"GET".equals(exchange.getRequestMethod())) {
                exchange.getResponseHeaders().set("Allow", "GET");
                exchange.sendResponseHeaders(405, -1);
            } else {
                String result;
                try {
                    result = "/health".equals(path) ? "Сервер работает"
                            : fahrenheit(exchange.getRequestURI().getRawQuery());
                } catch (IllegalArgumentException e) {
                    exchange.sendResponseHeaders(400, -1);
                    return;
                }
                byte[] response = result.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
                exchange.sendResponseHeaders(200, response.length);
                exchange.getResponseBody().write(response);
            }
        }
    }
}
