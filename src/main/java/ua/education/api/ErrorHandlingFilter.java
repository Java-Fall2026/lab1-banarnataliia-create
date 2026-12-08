package ua.education.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.education.api.JsonSupport.ValidationApiException;
import ua.education.exception.DuplicateIdentityException;

import java.io.IOException;
import java.time.format.DateTimeParseException;
import java.util.List;

/** Converts application failures into a consistent JSON ApiError response. */
public class ErrorHandlingFilter implements Filter {
    private static final Logger log = LoggerFactory.getLogger(ErrorHandlingFilter.class);

    private final JsonSupport json;

    public ErrorHandlingFilter(JsonSupport json) {
        this.json = json;
    }

    @Override
    public void init(FilterConfig filterConfig) {
        // No initialization is required.
    }

    @Override
    public void doFilter(
            ServletRequest request,
            ServletResponse response,
            FilterChain chain
    ) throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        try {
            chain.doFilter(request, response);
        } catch (Throwable failure) {
            Throwable cause = unwrapServletException(failure);
            ApiError apiError = createApiError(cause, httpRequest.getRequestURI());

            if (!httpResponse.isCommitted()) {
                httpResponse.reset();
                json.write(httpResponse, apiError.status(), apiError);
            } else {
                log.error("Cannot write ApiError because the response is already committed", cause);
            }
        }
    }

    private Throwable unwrapServletException(Throwable failure) {
        Throwable cause = failure;
        while (cause instanceof ServletException && cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause;
    }

    private ApiError createApiError(Throwable cause, String path) {
        int status = 500;
        String error = "Internal Server Error";
        String message = "Внутрішня помилка сервера";
        List<ApiError.Violation> violations = List.of();

        if (cause instanceof ValidationApiException validation) {
            status = 400;
            error = "Bad Request";
            message = "Тіло запиту не пройшло валідацію";
            violations = validation.violations();
        } else if (cause instanceof ApiException apiException) {
            status = apiException.status();
            error = apiException.error();
            message = apiException.userMessage();
        } else if (cause instanceof DuplicateIdentityException) {
            status = 409;
            error = "Conflict";
            message = "Об'єкт із такою identity вже існує";
        } else if (cause instanceof JsonProcessingException
                || cause instanceof IllegalArgumentException
                || cause instanceof DateTimeParseException) {
            status = 400;
            error = "Bad Request";
            message = "Тіло запиту або параметри містять некоректні значення";
        } else {
            // This branch also handles Error instances, not only Exceptions.
            log.error("Unexpected API failure", cause);
        }

        return new ApiError(status, error, message, path, violations);
    }
}
