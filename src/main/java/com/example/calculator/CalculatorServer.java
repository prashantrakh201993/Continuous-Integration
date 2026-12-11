package com.example.calculator;

import com.sun.net.httpserver.BasicAuthenticator;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;

public final class CalculatorServer {
    private CalculatorServer() {
    }

    public static void main(String[] args) throws IOException {
        String username = System.getenv("CALCULATOR_USERNAME");
        String password = System.getenv("CALCULATOR_PASSWORD");
        if (username == null || username.isBlank() || username.contains(":")
                || password == null || password.isBlank()) {
            throw new IllegalStateException(
                    "Set CALCULATOR_USERNAME and CALCULATOR_PASSWORD; username must not contain a colon");
        }

        String bindAddress = System.getenv().getOrDefault("CALCULATOR_BIND_ADDRESS", "127.0.0.1");
        if (bindAddress.isBlank()) {
            throw new IllegalStateException("CALCULATOR_BIND_ADDRESS must not be blank");
        }
        HttpServer server = createServer(new InetSocketAddress(bindAddress, 8080), username, password);
        server.start();
        System.out.println("Calculator API listening on " + server.getAddress());
    }

    static HttpServer createServer(InetSocketAddress address, String username, String password) throws IOException {
        HttpServer server = HttpServer.create(address, 0);
        var context = server.createContext("/calculate", CalculatorServer::handle);
        context.setAuthenticator(new BasicAuthenticator("calculator", StandardCharsets.UTF_8) {
            @Override
            public boolean checkCredentials(String suppliedUsername, String suppliedPassword) {
                boolean usernameMatches = MessageDigest.isEqual(
                        username.getBytes(StandardCharsets.UTF_8), suppliedUsername.getBytes(StandardCharsets.UTF_8));
                boolean passwordMatches = MessageDigest.isEqual(
                        password.getBytes(StandardCharsets.UTF_8), suppliedPassword.getBytes(StandardCharsets.UTF_8));
                return usernameMatches && passwordMatches;
            }
        });
        return server;
    }

    private static void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            if (!exchange.getRequestURI().getPath().equals("/calculate")) {
                respond(exchange, 404, "{\"error\":\"Not found\"}");
                return;
            }
            if (!exchange.getRequestMethod().equals("GET")) {
                exchange.getResponseHeaders().set("Allow", "GET");
                respond(exchange, 405, "{\"error\":\"Method not allowed\"}");
                return;
            }
            try {
                Map<String, String> parameters = parseQuery(exchange.getRequestURI().getRawQuery());
                if (parameters.size() != 3 || !parameters.containsKey("operation")
                        || !parameters.containsKey("a") || !parameters.containsKey("b")) {
                    throw new IllegalArgumentException();
                }
                BigDecimal a = number(parameters.get("a"));
                BigDecimal b = number(parameters.get("b"));
                BigDecimal result = switch (parameters.get("operation")) {
                    case "add" -> a.add(b);
                    case "subtract" -> a.subtract(b);
                    case "multiply" -> a.multiply(b);
                    case "divide" -> a.divide(b, 10, RoundingMode.HALF_UP);
                    default -> throw new IllegalArgumentException();
                };
                respond(exchange, 200, "{\"result\":" + result.stripTrailingZeros().toPlainString() + "}");
            } catch (IllegalArgumentException | ArithmeticException e) {
                respond(exchange, 400, "{\"error\":\"Invalid operation or operands\"}");
            }
        }
    }

    private static BigDecimal number(String value) {
        if (value.length() > 100 || !value.matches("-?\\d+(\\.\\d+)?")) {
            throw new IllegalArgumentException();
        }
        return new BigDecimal(value);
    }

    private static Map<String, String> parseQuery(String query) {
        Map<String, String> parameters = new HashMap<>();
        if (query == null || query.length() > 1024) {
            throw new IllegalArgumentException();
        }
        for (String part : query.split("&", -1)) {
            String[] pair = part.split("=", 2);
            if (pair.length != 2) {
                throw new IllegalArgumentException();
            }
            String key = URLDecoder.decode(pair[0], StandardCharsets.UTF_8);
            String value = URLDecoder.decode(pair[1], StandardCharsets.UTF_8);
            if (parameters.putIfAbsent(key, value) != null) {
                throw new IllegalArgumentException();
            }
        }
        return parameters;
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }
}
