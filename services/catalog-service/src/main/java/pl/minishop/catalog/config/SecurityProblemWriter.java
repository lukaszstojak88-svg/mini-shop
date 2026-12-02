package pl.minishop.catalog.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.http.server.ServletServerHttpResponse;
import pl.minishop.catalog.api.ErrorCode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Writes a Problem Details body for errors raised in the security filter chain, where
 * {@code @RestControllerAdvice} does not apply. The body reflects the status the Bearer-token
 * handlers already set on the response (401, 403, or 400 for a malformed token request). The {@code
 * detail} is fixed text, never derived from the exception, so neither the token nor internal
 * details leak.
 */
final class SecurityProblemWriter {

  private final JacksonJsonHttpMessageConverter converter;

  SecurityProblemWriter(JsonMapper jsonMapper) {
    this.converter = new JacksonJsonHttpMessageConverter(jsonMapper);
  }

  void write(HttpServletRequest request, HttpServletResponse response) throws IOException {
    HttpStatus status = HttpStatus.valueOf(response.getStatus());
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detailFor(status));
    problem.setProperty("code", codeFor(status).name());
    problem.setInstance(URI.create(request.getRequestURI()));
    converter.write(
        problem, MediaType.APPLICATION_PROBLEM_JSON, new ServletServerHttpResponse(response));
  }

  private static ErrorCode codeFor(HttpStatus status) {
    return switch (status) {
      case BAD_REQUEST -> ErrorCode.VALIDATION_ERROR;
      case FORBIDDEN -> ErrorCode.FORBIDDEN;
      default -> ErrorCode.UNAUTHORIZED;
    };
  }

  private static String detailFor(HttpStatus status) {
    return switch (status) {
      case BAD_REQUEST -> "The request is malformed";
      case FORBIDDEN -> "You do not have permission to access this resource";
      default -> "Authentication is required to access this resource";
    };
  }
}
