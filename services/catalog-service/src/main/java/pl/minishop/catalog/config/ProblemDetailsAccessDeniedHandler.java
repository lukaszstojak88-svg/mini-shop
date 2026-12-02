package pl.minishop.catalog.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.access.AccessDeniedHandler;

/**
 * Answers 403 with Problem Details. Status and the {@code WWW-Authenticate: Bearer} challenge come
 * from the standard bearer-token handler; this class only adds the body.
 */
class ProblemDetailsAccessDeniedHandler implements AccessDeniedHandler {

  private final BearerTokenAccessDeniedHandler bearerHandler = new BearerTokenAccessDeniedHandler();
  private final SecurityProblemWriter problemWriter;

  ProblemDetailsAccessDeniedHandler(SecurityProblemWriter problemWriter) {
    this.problemWriter = problemWriter;
  }

  @Override
  public void handle(
      HttpServletRequest request,
      HttpServletResponse response,
      AccessDeniedException accessDeniedException)
      throws IOException {
    bearerHandler.handle(request, response, accessDeniedException);
    problemWriter.write(request, response);
  }
}
