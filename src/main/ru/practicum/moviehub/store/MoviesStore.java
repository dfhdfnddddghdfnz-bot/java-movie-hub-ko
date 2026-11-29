package ru.practicum.moviehub.store;

import ru.practicum.moviehub.model.Movie;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentNavigableMap;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;

public class MoviesStore {
    private final ConcurrentNavigableMap<Long, Movie> movies = new ConcurrentSkipListMap<>();
    private final AtomicLong nextId = new AtomicLong(1);

    public Movie add(String title, int year) {
        Movie movie = new Movie(nextId.getAndIncrement(), title, year);
        movies.put(movie.id(), movie);
        return movie;
    }

    public List<Movie> findAll() {
        return List.copyOf(movies.values());
    }

    public Optional<Movie> findById(long id) {
        return Optional.ofNullable(movies.get(id));
    }

    public List<Movie> findByYear(int year) {
        return movies.values().stream()
                .filter(movie -> movie.year() == year)
                .toList();
    }

    public boolean delete(long id) {
        return movies.remove(id) != null;
    }

    public void clear() {
        movies.clear();
    }
}
