package ru.mirea.dentalclinic.filter;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Подготовка пользовательской строки для безопасного LIKE (значения всегда передаются параметрами). */
public final class LikeUtils {

    public static final int MAX_TERMS = 5;
    public static final int MAX_LENGTH = 100;

    private LikeUtils() {
    }

    /** Экранирует спецсимволы LIKE: \ % _ */
    public static String escape(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    /** Разбивает строку поиска на слова в нижнем регистре; каждое слово должно совпасть хотя бы в одном поле. */
    public static List<String> terms(String q) {
        if (q == null || q.isBlank()) {
            return List.of();
        }
        String trimmed = q.trim();
        if (trimmed.length() > MAX_LENGTH) {
            trimmed = trimmed.substring(0, MAX_LENGTH);
        }
        return Arrays.stream(trimmed.toLowerCase(Locale.ROOT).split("\\s+"))
                .filter(s -> !s.isEmpty())
                .limit(MAX_TERMS)
                .toList();
    }

    public static String contains(String term) {
        return "%" + escape(term) + "%";
    }
}
