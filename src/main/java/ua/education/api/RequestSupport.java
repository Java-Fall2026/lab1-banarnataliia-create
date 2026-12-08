package ua.education.api;

import jakarta.servlet.http.HttpServletRequest;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Shared helpers for parsing resource paths and query parameters. */
public final class RequestSupport {
    private RequestSupport() {
    }

    public static String identity(HttpServletRequest request) {
        String path = request.getPathInfo();
        if (path == null || path.equals("/")) {
            throw ApiException.notFound("Missing identity", "Ресурс не знайдено");
        }

        String identity = path.substring(1);
        if (identity.isBlank() || identity.contains("/")) {
            throw ApiException.notFound("Invalid resource path", "Шлях не знайдено");
        }
        return identity;
    }

    public static int integer(String value, String name, int defaultValue, int minimum) {
        if (value == null) {
            return defaultValue;
        }
        if (!value.matches("[0-9]{1,10}")
                || (value.length() == 10 && value.compareTo("2147483647") > 0)) {
            throw ApiException.badRequest(
                    name + " must be a valid integer",
                    "Параметр " + name + " має бути коректним цілим числом"
            );
        }

        int number = Integer.parseInt(value);
        if (number < minimum) {
            throw ApiException.badRequest(
                    name + " below minimum",
                    "Параметр " + name + " має бути не меншим за " + minimum
            );
        }
        return number;
    }

    public static <T> List<T> paginate(List<T> items, HttpServletRequest request) {
        int offset = integer(request.getParameter("offset"), "offset", 0, 0);
        int limit = integer(request.getParameter("limit"), "limit", Integer.MAX_VALUE, 1);

        if (offset >= items.size()) {
            return List.of();
        }
        int end = (int) Math.min((long) items.size(), (long) offset + limit);
        return items.subList(offset, end);
    }

    public static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
