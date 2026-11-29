package ru.practicum.moviehub.api;

import java.time.Year;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

public final class MovieValidator {
    public static final int MAX_TITLE_LENGTH = 100;
    public static final int MIN_YEAR = 1888;

    private MovieValidator() {
        throw new UnsupportedOperationException("Утилитный класс");
    }

    public static List<String> validate(MovieRequest request) {
        List<String> errors = new ArrayList<>();

        String title = request.title();
        if (title == null || title.isBlank()) {
            errors.add("название не должно быть пустым");
        } else if (title.length() > MAX_TITLE_LENGTH) {
            errors.add("название не должно превышать " + MAX_TITLE_LENGTH + " символов");
        }

        Integer year = request.year();
        int maxYear = Year.now(ZoneId.systemDefault()).getValue() + 1;
        if (year == null) {
            errors.add("год должен быть указан");
        } else if (year < MIN_YEAR || year > maxYear) {
            errors.add("год должен быть между " + MIN_YEAR + " и " + maxYear);
        }

        return errors;
    }
}
