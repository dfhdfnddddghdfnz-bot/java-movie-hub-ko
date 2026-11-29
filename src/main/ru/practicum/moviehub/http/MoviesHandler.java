package ru.practicum.moviehub.http;

import com.google.gson.JsonParseException;
import com.sun.net.httpserver.HttpExchange;
import ru.practicum.moviehub.api.ErrorResponse;
import ru.practicum.moviehub.api.MovieRequest;
import ru.practicum.moviehub.api.MovieValidator;
import ru.practicum.moviehub.model.Movie;
import ru.practicum.moviehub.store.MoviesStore;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MoviesHandler extends BaseHttpHandler {
    public static final String BASE_PATH = "/movies";

    private static final Pattern ITEM_ROUTE = Pattern.compile(BASE_PATH + "/([^/]+)");
    private static final List<String> COLLECTION_METHODS = List.of(GET, POST);
    private static final List<String> ITEM_METHODS = List.of(GET, DELETE);
    private static final String YEAR_PARAM = "year";
    private static final String MOVIE_NOT_FOUND = "Фильм не найден";

    private final MoviesStore store;

    public MoviesHandler(MoviesStore store) {
        this.store = store;
    }

    @Override
    protected void processRequest(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if (BASE_PATH.equals(path)) {
            handleCollection(exchange);
            return;
        }
        Matcher item = ITEM_ROUTE.matcher(path);
        if (item.matches()) {
            handleItem(exchange, item.group(1));
            return;
        }
        sendResourceNotFound(exchange);
    }

    private void handleCollection(HttpExchange exchange) throws IOException {
        switch (exchange.getRequestMethod()) {
            case GET -> handleGetAll(exchange);
            case POST -> handleCreate(exchange);
            default -> sendMethodNotAllowed(exchange, COLLECTION_METHODS);
        }
    }

    private void handleItem(HttpExchange exchange, String rawId) throws IOException {
        String method = exchange.getRequestMethod();
        if (!ITEM_METHODS.contains(method)) {
            sendMethodNotAllowed(exchange, ITEM_METHODS);
            return;
        }
        Long id = parseId(rawId);
        if (id == null) {
            sendError(exchange, 400, "Некорректный ID");
            return;
        }
        if (GET.equals(method)) {
            handleGetById(exchange, id);
        } else {
            handleDelete(exchange, id);
        }
    }

    private void handleGetAll(HttpExchange exchange) throws IOException {
        Map<String, String> params = queryParams(exchange);
        if (!params.containsKey(YEAR_PARAM)) {
            sendJson(exchange, 200, store.findAll());
            return;
        }
        Integer year = parseInt(params.get(YEAR_PARAM));
        if (year == null) {
            sendError(exchange, 400, "Некорректный параметр запроса — '" + YEAR_PARAM + "'");
            return;
        }
        sendJson(exchange, 200, store.findByYear(year));
    }

    private void handleCreate(HttpExchange exchange) throws IOException {
        if (!hasJsonContentType(exchange)) {
            sendError(exchange, 415, "Неподдерживаемый Content-Type");
            return;
        }
        MovieRequest request = parseMovieRequest(readBody(exchange));
        if (request == null) {
            sendError(exchange, 400, "Некорректный JSON");
            return;
        }
        List<String> errors = MovieValidator.validate(request);
        if (!errors.isEmpty()) {
            sendJson(exchange, 422, new ErrorResponse("Ошибка валидации", errors));
            return;
        }
        Movie movie = store.add(request.title(), request.year());
        sendJson(exchange, 201, movie);
    }

    private void handleGetById(HttpExchange exchange, long id) throws IOException {
        Optional<Movie> movie = store.findById(id);
        if (movie.isEmpty()) {
            sendError(exchange, 404, MOVIE_NOT_FOUND);
            return;
        }
        sendJson(exchange, 200, movie.get());
    }

    private void handleDelete(HttpExchange exchange, long id) throws IOException {
        if (!store.delete(id)) {
            sendError(exchange, 404, MOVIE_NOT_FOUND);
            return;
        }
        sendNoContent(exchange);
    }

    private MovieRequest parseMovieRequest(String body) {
        try {
            return gson.fromJson(body, MovieRequest.class);
        } catch (JsonParseException e) {
            return null;
        }
    }

    private static Long parseId(String rawId) {
        try {
            return Long.parseLong(rawId);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Integer parseInt(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
