package ua.education.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.education.api.JsonSupport.ValidationApiException;
import ua.education.exception.DuplicateIdentityException;
import java.io.IOException;
import java.time.format.DateTimeParseException;
import java.util.List;

public class ErrorHandlingFilter implements Filter {
    private static final Logger log = LoggerFactory.getLogger(ErrorHandlingFilter.class);
    private final JsonSupport json;
    public ErrorHandlingFilter(JsonSupport json) { this.json = json; }
    @Override public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
        HttpServletRequest req=(HttpServletRequest)request; HttpServletResponse res=(HttpServletResponse)response;
        try { chain.doFilter(request,response); }
        catch (Exception exception) {
            Throwable cause=exception; while(cause instanceof ServletException && cause.getCause()!=null) cause=cause.getCause();
            int status=500; String error="Internal Server Error"; String message="Внутрішня помилка сервера"; List<ApiError.Violation> violations=List.of();
            if(cause instanceof ValidationApiException v){status=400;error="Bad Request";message="Тіло запиту не пройшло валідацію";violations=v.violations();}
            else if(cause instanceof ApiException a){status=a.status();error=a.error();message=a.userMessage();}
            else if(cause instanceof DuplicateIdentityException){status=409;error="Conflict";message="Об'єкт із такою identity вже існує";}
            else if(cause instanceof JsonProcessingException || cause instanceof IllegalArgumentException || cause instanceof DateTimeParseException){status=400;error="Bad Request";message="Тіло запиту або параметри містять некоректні значення";}
            else { log.error("Unexpected API exception", cause); }
            if(!res.isCommitted()){res.reset();json.write(res,status,new ApiError(status,error,message,req.getRequestURI(),violations));}
        }
    }
}
