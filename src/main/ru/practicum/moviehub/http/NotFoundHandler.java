package ru.practicum.moviehub.http;

import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;

public class NotFoundHandler extends BaseHttpHandler {

    @Override
    protected void processRequest(HttpExchange exchange) throws IOException {
        sendResourceNotFound(exchange);
    }
}
