package ua.education.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Validator;
import ua.education.storage.MapperFactory;
import java.io.IOException;
import java.util.List;

public class JsonSupport {
    private final ObjectMapper mapper;
    private final Validator validator;
    public JsonSupport(ObjectMapper mapper, Validator validator) { this.mapper = mapper; this.validator = validator; }
    public static JsonSupport create(Validator validator) { return new JsonSupport(MapperFactory.jsonMapper(), validator); }
    public <T> T readValid(HttpServletRequest request, Class<T> type) throws IOException {
        String contentType = request.getContentType();
        String mediaType = contentType == null ? "" : contentType.split(";", 2)[0].trim();
        if (!mediaType.equalsIgnoreCase("application/json"))
            throw ApiException.unsupportedMedia("Content-Type must be application/json", "Для POST і PUT потрібен Content-Type: application/json");
        T value = mapper.readValue(request.getInputStream(), type);
        if (value == null) throw ApiException.badRequest("Empty JSON body", "Тіло запиту не може бути порожнім");
        List<ApiError.Violation> violations = validator.validate(value).stream()
                .map(v -> new ApiError.Violation(v.getPropertyPath().toString().isBlank()?"object":v.getPropertyPath().toString(), v.getMessage()))
                .sorted(java.util.Comparator.comparing(ApiError.Violation::field)).toList();
        if (!violations.isEmpty()) throw new ValidationApiException(violations);
        return value;
    }
    public <T> void write(HttpServletResponse response, int status, T body) throws IOException {
        response.setStatus(status); response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json; charset=UTF-8"); mapper.writeValue(response.getOutputStream(), body);
    }
    public ObjectMapper mapper() { return mapper; }
    public static class ValidationApiException extends RuntimeException {
        private final List<ApiError.Violation> violations;
        public ValidationApiException(List<ApiError.Violation> violations) { super("Request validation failed"); this.violations = List.copyOf(violations); }
        public List<ApiError.Violation> violations() { return violations; }
    }
}
