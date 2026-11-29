package ru.practicum.moviehub.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

public class BaseHttpHandlerTest {

    @Test
    @DisplayName("непредвиденное исключение в обработчике превращается в 500 с JSON-ошибкой")
    void handle_whenUnexpectedException_returnsInternalServerError() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/boom", new BaseHttpHandler() {
            @Override
            protected void processRequest(HttpExchange exchange) {
                throw new IllegalStateException("секретная внутренняя деталь");
            }
        });
        server.start();
        try (HttpClient client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build()) {
            URI uri = URI.create("http://localhost:" + server.getAddress().getPort() + "/boom");

            HttpResponse<String> response = client.send(HttpRequest.newBuilder(uri).GET().build(),
                    HttpResponse.BodyHandlers.ofString());

            assertAll(
                    () -> assertEquals(500, response.statusCode()),
                    () -> assertEquals("application/json; charset=UTF-8",
                            response.headers().firstValue("Content-Type").orElse(null)),
                    () -> assertEquals("{\"error\":\"Внутренняя ошибка сервера\"}", response.body(),
                            "детали исключения не должны уходить клиенту"));
        } finally {
            server.stop(0);
        }
    }
}
