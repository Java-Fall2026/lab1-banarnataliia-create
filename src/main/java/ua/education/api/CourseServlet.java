package ua.education.api;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ua.education.model.Course;
import ua.education.repository.CourseRepository;
import ua.education.repository.SortOrder;

import java.io.IOException;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public class CourseServlet extends HttpServlet {
    private final CourseRepository repository;
    private final JsonSupport json;
    private final Map<String, Comparator<Course>> comparators = Map.of(
            "courseCode", Comparator.comparing(Course::getCourseCode),
            "title", Comparator.comparing(Course::getTitle),
            "price", Comparator.comparingDouble(Course::getPrice)
    );

    public CourseServlet(CourseRepository repository, JsonSupport json) {
        this.repository = repository;
        this.json = json;
    }

    @Override
    protected void service(HttpServletRequest request, HttpServletResponse response) throws IOException {
        switch (request.getMethod()) {
            case "GET" -> doGet(request, response);
            case "POST" -> doPost(request, response);
            case "PUT" -> doPut(request, response);
            case "DELETE" -> doDelete(request, response);
            default -> throw ApiException.methodNotAllowed(
                    "Unsupported method", "Цей HTTP-метод не підтримується");
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String path = request.getPathInfo();
        if (path == null || path.isEmpty() || path.equals("/")) {
            json.write(response, 200, collection(request));
            return;
        }
        if (path.equals("/stats")) {
            json.write(response, 200, repository.countByDifficulty());
            return;
        }

        Course course = repository.findByIdentity(RequestSupport.identity(request))
                .orElseThrow(() -> ApiException.notFound("Course not found", "Курс не знайдено"));
        json.write(response, 200, course);
    }

    private List<Course> collection(HttpServletRequest request) {
        List<Course> result = repository.findAll();
        String query = request.getParameter("q");
        if (query != null) {
            result = repository.findByTitle(query);
        }

        String minText = request.getParameter("minPrice");
        String maxText = request.getParameter("maxPrice");
        if (minText != null || maxText != null) {
            double minimum = parsePrice(minText, 0, "minPrice");
            double maximum = parsePrice(maxText, Double.MAX_VALUE, "maxPrice");
            if (minimum > maximum) {
                throw ApiException.badRequest(
                        "minPrice exceeds maxPrice", "minPrice не може перевищувати maxPrice");
            }
            List<Course> inRange = repository.findByPriceBetween(minimum, maximum);
            result = result.stream().filter(inRange::contains).toList();
        }

        String sort = request.getParameter("sort");
        if (sort == null) {
            sort = "courseCode";
        }
        Comparator<Course> comparator = comparators.get(sort);
        if (comparator == null) {
            throw ApiException.badRequest(
                    "Unknown sort field: " + sort,
                    "Невідоме поле сортування: " + sort);
        }

        SortOrder order = parseOrder(request.getParameter("order"));
        if (order == SortOrder.DESC) {
            comparator = comparator.reversed();
        }

        List<Course> filtered = result;
        List<Course> sorted = repository.findAllSorted(comparator).stream()
                .filter(filtered::contains)
                .toList();
        return RequestSupport.paginate(sorted, request);
    }

    private double parsePrice(String value, double fallback, String parameterName) {
        if (value == null) {
            return fallback;
        }
        if (!value.matches("[0-9]+(?:\\.[0-9]+)?")) {
            throw ApiException.badRequest(
                    parameterName + " must be a non-negative number",
                    "Параметр " + parameterName + " має бути невід’ємним числом");
        }

        double price = Double.parseDouble(value);
        if (!Double.isFinite(price)) {
            throw ApiException.badRequest(
                    parameterName + " must be finite",
                    "Параметр " + parameterName + " має бути скінченним числом");
        }
        return price;
    }

    private SortOrder parseOrder(String value) {
        if (value == null || value.equalsIgnoreCase("ASC")) {
            return SortOrder.ASC;
        }
        if (value.equalsIgnoreCase("DESC")) {
            return SortOrder.DESC;
        }
        throw ApiException.badRequest(
                "order must be ASC or DESC", "Параметр order має бути ASC або DESC");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        ensureCollectionPath(request);
        Course course = json.readValid(request, Course.class);
        repository.add(course);
        String location = "/api/courses/" + RequestSupport.encode(repository.identityOf(course));
        response.setHeader("Location", location);
        json.write(response, 201, course);
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String path = request.getPathInfo();
        if (path == null || path.equals("/")) {
            throw ApiException.methodNotAllowed("PUT requires identity", "PUT потребує identity ресурсу");
        }

        String identity = RequestSupport.identity(request);
        Course course = json.readValid(request, Course.class);
        if (!identity.equals(repository.identityOf(course))) {
            throw ApiException.badRequest(
                    "Identity mismatch", "Identity у тілі має збігатися з identity у шляху");
        }
        if (!repository.replace(course)) {
            throw ApiException.notFound("Course not found", "Курс не знайдено");
        }
        json.write(response, 200, course);
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) {
        String path = request.getPathInfo();
        if (path == null || path.equals("/")) {
            throw ApiException.methodNotAllowed(
                    "DELETE requires identity", "DELETE потребує identity ресурсу");
        }

        String identity = RequestSupport.identity(request);
        if (!repository.removeByIdentity(identity)) {
            throw ApiException.notFound("Course not found", "Курс не знайдено");
        }
        response.setStatus(204);
    }

    private void ensureCollectionPath(HttpServletRequest request) {
        String path = request.getPathInfo();
        if (path == null || path.equals("/") || path.isEmpty()) {
            return;
        }
        if (path.substring(1).contains("/")) {
            throw ApiException.notFound("Resource path not found", "Запитаний шлях не знайдено");
        }
        throw ApiException.methodNotAllowed(
                "POST only supports collection", "POST дозволений лише для колекції");
    }
}
