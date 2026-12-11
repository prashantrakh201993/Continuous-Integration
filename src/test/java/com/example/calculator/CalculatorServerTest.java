package com.example.calculator;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CalculatorServerTest {
    private HttpServer server;
    private final HttpClient client = HttpClient.newHttpClient();

    @BeforeEach
    void startServer() throws Exception {
        server = CalculatorServer.createServer(new InetSocketAddress("127.0.0.1", 0), "user", "password");
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void requiresValidCredentials() throws Exception {
        assertEquals(401, request("/calculate?operation=add&a=1&b=2", null, "GET").statusCode());
        assertEquals(401, request("/calculate?operation=add&a=1&b=2", "user:wrong", "GET").statusCode());
    }

    @Test
    void calculatesAllOperations() throws Exception {
        assertEquals("{\"result\":3.5}", calculate("add", "1.5", "2").body());
        assertEquals("{\"result\":-0.5}", calculate("subtract", "1.5", "2").body());
        assertEquals("{\"result\":3}", calculate("multiply", "1.5", "2").body());
        assertEquals("{\"result\":0.3333333333}", calculate("divide", "1", "3").body());
    }

    @Test
    void rejectsInvalidRequests() throws Exception {
        assertEquals(400, calculate("divide", "1", "0").statusCode());
        assertEquals(400, calculate("unknown", "1", "2").statusCode());
        assertEquals(400, calculate("add", "NaN", "2").statusCode());
        assertEquals(400, request("/calculate?operation=add&a=1&a=2&b=3", "user:password", "GET").statusCode());
        assertEquals(405, request("/calculate", "user:password", "POST").statusCode());
        assertEquals(404, request("/calculate/other", "user:password", "GET").statusCode());
    }

    private HttpResponse<String> calculate(String operation, String a, String b) throws Exception {
        return request("/calculate?operation=" + operation + "&a=" + a + "&b=" + b, "user:password", "GET");
    }

    private HttpResponse<String> request(String path, String credentials, String method) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(
                URI.create("http://127.0.0.1:" + server.getAddress().getPort() + path))
                .method(method, HttpRequest.BodyPublishers.noBody());
        if (credentials != null) {
            request.header("Authorization", "Basic " + Base64.getEncoder()
                    .encodeToString(credentials.getBytes(StandardCharsets.UTF_8)));
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
