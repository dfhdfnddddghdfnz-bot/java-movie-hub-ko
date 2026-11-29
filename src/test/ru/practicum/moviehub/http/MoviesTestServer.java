package ru.practicum.moviehub.http;

import org.junit.jupiter.api.extension.ExtensionContext;
import ru.practicum.moviehub.store.MoviesStore;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

public class MoviesTestServer implements ExtensionContext.Store.CloseableResource {
    private static final int PORT = 8080;
    private static final String BASE_URL = "http://localhost:" + PORT;

    private final MoviesStore store = new MoviesStore();
    private final MoviesServer server = new MoviesServer(store, PORT);
    private final HttpClient client = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .build();

    public MoviesTestServer() {
        server.start();
    }

    public MoviesStore store() {
        return store;
    }

    public URI uri(String path) {
        return URI.create(BASE_URL + path);
    }

    public HttpResponse<String> send(HttpRequest.Builder request) throws IOException, InterruptedException {
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    @Override
    public void close() {
        client.close();
        server.stop();
    }
}
