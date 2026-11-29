package ru.practicum.moviehub.http;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import ru.practicum.moviehub.api.ErrorResponse;
import ru.practicum.moviehub.model.Movie;

import java.io.IOException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;

@ExtendWith(MoviesServerExtension.class)
public abstract class BaseMoviesApiTest {
    protected static final String REQUEST_CONTENT_TYPE = "application/json";
    protected static final String JSON_CONTENT_TYPE = "application/json; charset=UTF-8";

    private static final Gson GSON = new Gson();

    private MoviesTestServer server;

    @BeforeEach
    void connectToServer(MoviesTestServer server) {
        this.server = server;
        server.store().clear();
    }

    protected Movie addMovie(String title, int year) {
        return server.store().add(title, year);
    }

    protected List<Movie> storedMovies() {
        return server.store().findAll();
    }

    protected HttpResponse<String> get(String path) throws IOException, InterruptedException {
        return server.send(HttpRequest.newBuilder(server.uri(path)).GET());
    }

    protected HttpResponse<String> postMovie(String body, String contentType)
            throws IOException, InterruptedException {
        HttpRequest.Builder request = HttpRequest.newBuilder(server.uri("/movies"))
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
        if (contentType != null) {
            request.header("Content-Type", contentType);
        }
        return server.send(request);
    }

    protected HttpResponse<String> delete(String path) throws IOException, InterruptedException {
        return server.send(HttpRequest.newBuilder(server.uri(path)).DELETE());
    }

    protected HttpResponse<String> send(String method, String path) throws IOException, InterruptedException {
        return server.send(HttpRequest.newBuilder(server.uri(path))
                .method(method, HttpRequest.BodyPublishers.noBody()));
    }

    protected static String movieJson(String title, int year) {
        JsonObject json = new JsonObject();
        json.addProperty("title", title);
        json.addProperty("year", year);
        return json.toString();
    }

    protected static Movie parseMovie(HttpResponse<String> response) {
        return GSON.fromJson(response.body(), Movie.class);
    }

    protected static List<Movie> parseMovies(HttpResponse<String> response) {
        return GSON.fromJson(response.body(), new ListOfMoviesTypeToken().getType());
    }

    protected static ErrorResponse parseError(HttpResponse<String> response) {
        return GSON.fromJson(response.body(), ErrorResponse.class);
    }

    protected static String header(HttpResponse<String> response, String name) {
        return response.headers().firstValue(name).orElse(null);
    }

    protected static String contentType(HttpResponse<String> response) {
        return header(response, "Content-Type");
    }

    protected static ErrorResponse error(String message) {
        return new ErrorResponse(message, null);
    }

    protected static ErrorResponse validationError(String... details) {
        return new ErrorResponse("Ошибка валидации", List.of(details));
    }
}
