package ua.education.api;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ua.education.model.Student;
import ua.education.repository.SortOrder;
import ua.education.repository.StudentRepository;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public class StudentServlet extends HttpServlet {
    private final StudentRepository repository;
    private final JsonSupport json;
    private final Map<String, Comparator<Student>> comparators = Map.of(
            "studentId", Comparator.comparing(Student::studentId),
            "name", Comparator.comparing(Student::name),
            "birthDate", Comparator.comparing(Student::birthDate)
    );

    public StudentServlet(StudentRepository repository, JsonSupport json) {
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
            json.write(response, 200, repository.countByEmailDomain());
            return;
        }

        Student student = repository.findByIdentity(RequestSupport.identity(request))
                .orElseThrow(() -> ApiException.notFound(
                        "Student not found", "Студента не знайдено"));
        json.write(response, 200, student);
    }

    private List<Student> collection(HttpServletRequest request) {
        List<Student> result = repository.findAll();
        String query = request.getParameter("q");
        if (query != null) {
            result = repository.findByName(query);
        }

        String from = request.getParameter("from");
        String to = request.getParameter("to");
        if (from != null || to != null) {
            result = filterByBirthDate(result, from, to);
        }

        String sort = request.getParameter("sort");
        if (sort == null) {
            sort = "studentId";
        }
        Comparator<Student> comparator = comparators.get(sort);
        if (comparator == null) {
            throw ApiException.badRequest(
                    "Unknown sort field: " + sort,
                    "Невідоме поле сортування: " + sort);
        }

        SortOrder order = parseOrder(request.getParameter("order"));
        if (order == SortOrder.DESC) {
            comparator = comparator.reversed();
        }

        List<Student> filtered = result;
        List<Student> sorted = repository.findAllSorted(comparator).stream()
                .filter(filtered::contains)
                .toList();
        return RequestSupport.paginate(sorted, request);
    }

    private List<Student> filterByBirthDate(List<Student> students, String from, String to) {
        if (from == null || to == null) {
            throw ApiException.badRequest(
                    "Both from and to are required",
                    "Параметри from і to потрібно передавати разом");
        }

        LocalDate start = LocalDate.parse(from);
        LocalDate end = LocalDate.parse(to);
        if (start.isAfter(end)) {
            throw ApiException.badRequest(
                    "Invalid date range", "Дата from не може бути пізнішою за to");
        }

        List<Student> inRange = repository.findByBirthDateBetween(start, end);
        return students.stream().filter(inRange::contains).toList();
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
        Student student = json.readValid(request, Student.class);
        repository.add(student);
        String location = "/api/students/" + RequestSupport.encode(repository.identityOf(student));
        response.setHeader("Location", location);
        json.write(response, 201, student);
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String path = request.getPathInfo();
        if (path == null || path.equals("/")) {
            throw ApiException.methodNotAllowed("PUT requires identity", "PUT потребує identity ресурсу");
        }

        String identity = RequestSupport.identity(request);
        Student student = json.readValid(request, Student.class);
        if (!identity.equals(repository.identityOf(student))) {
            throw ApiException.badRequest(
                    "Identity mismatch", "Identity у тілі має збігатися з identity у шляху");
        }
        if (!repository.replace(student)) {
            throw ApiException.notFound("Student not found", "Студента не знайдено");
        }
        json.write(response, 200, student);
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
            throw ApiException.notFound("Student not found", "Студента не знайдено");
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
