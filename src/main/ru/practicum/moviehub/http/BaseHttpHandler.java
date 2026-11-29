package ru.practicum.moviehub.http;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import ru.practicum.moviehub.api.ErrorResponse;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static java.lang.System.Logger.Level.ERROR;

public abstract class BaseHttpHandler implements HttpHandler {
    protected static final String GET = "GET";
    protected static final String POST = "POST";
    protected static final String DELETE = "DELETE";

    private static final String HEAD = "HEAD";
    private static final String CONTENT_TYPE_HEADER = "Content-Type";
    private static final String CONTENT_TYPE_JSON = "application/json; charset=UTF-8";
    private static final String MEDIA_TYPE_JSON = "application/json";
    private static final int NO_RESPONSE_BODY = -1;

    protected final Gson gson = new GsonBuilder()
            .disableHtmlEscaping()
            .create();

    private final System.Logger log = System.getLogger(getClass().getName());

    @Override
    public final void handle(HttpExchange exchange) throws IOException {
        try {
            processRequest(exchange);
        } catch (RuntimeException e) {
            handleUnexpectedError(exchange, e);
        } finally {
            exchange.close();
        }
    }

    protected abstract void processRequest(HttpExchange exchange) throws IOException;

    protected void sendJson(HttpExchange exchange, int status, Object body) throws IOException {
        exchange.getResponseHeaders().set(CONTENT_TYPE_HEADER, CONTENT_TYPE_JSON);
        if (HEAD.equals(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(status, NO_RESPONSE_BODY);
            return;
        }
        byte[] bytes = gson.toJson(body).getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    protected void sendNoContent(HttpExchange exchange) throws IOException {
        exchange.sendResponseHeaders(204, NO_RESPONSE_BODY);
    }

    protected void sendError(HttpExchange exchange, int status, String error) throws IOException {
        sendJson(exchange, status, new ErrorResponse(error, null));
    }

    protected void sendResourceNotFound(HttpExchange exchange) throws IOException {
        sendError(exchange, 404, "Ресурс не найден");
    }

    protected void sendMethodNotAllowed(HttpExchange exchange, List<String> allowedMethods) throws IOException {
        exchange.getResponseHeaders().set("Allow", String.join(", ", allowedMethods));
        sendError(exchange, 405, "Метод не поддерживается");
    }

    protected String readBody(HttpExchange exchange) throws IOException {
        return new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    protected Map<String, String> queryParams(HttpExchange exchange) {
        Map<String, String> params = new HashMap<>();
        String rawQuery = exchange.getRequestURI().getRawQuery();
        if (rawQuery == null || rawQuery.isEmpty()) {
            return params;
        }
        for (String pair : rawQuery.split("&")) {
            String[] parts = pair.split("=", 2);
            String name = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
            String value = parts.length > 1 ? URLDecoder.decode(parts[1], StandardCharsets.UTF_8) : "";
            params.putIfAbsent(name, value);
        }
        return params;
    }

    protected boolean hasJsonContentType(HttpExchange exchange) {
        String contentType = exchange.getRequestHeaders().getFirst(CONTENT_TYPE_HEADER);
        if (contentType == null) {
            return false;
        }
        String mediaType = contentType.split(";", 2)[0].trim();
        return MEDIA_TYPE_JSON.equalsIgnoreCase(mediaType);
    }

    private void handleUnexpectedError(HttpExchange exchange, RuntimeException e) throws IOException {
        log.log(ERROR,
                () -> "Ошибка при обработке " + exchange.getRequestMethod() + " " + exchange.getRequestURI(), e);
        if (!isResponseStarted(exchange)) {
            sendError(exchange, 500, "Внутренняя ошибка сервера");
        }
    }

    private static boolean isResponseStarted(HttpExchange exchange) {
        return exchange.getResponseCode() != -1;
    }
}
