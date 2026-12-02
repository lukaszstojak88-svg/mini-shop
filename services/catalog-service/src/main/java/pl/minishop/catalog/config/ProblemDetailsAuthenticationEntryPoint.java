package pl.minishop.catalog.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.web.AuthenticationEntryPoint;

/**
 * Answers authentication failures with Problem Details. Status (usually 401, 400 for a malformed
 * token request) and the {@code WWW-Authenticate: Bearer} challenge come from the standard
 * bearer-token entry point; this class only adds the body.
 */
class ProblemDetailsAuthenticationEntryPoint implements AuthenticationEntryPoint {

  private final BearerTokenAuthenticationEntryPoint bearerEntryPoint =
      new BearerTokenAuthenticationEntryPoint();
  private final SecurityProblemWriter problemWriter;

  ProblemDetailsAuthenticationEntryPoint(SecurityProblemWriter problemWriter) {
    this.problemWriter = problemWriter;
  }

  @Override
  public void commence(
      HttpServletRequest request,
      HttpServletResponse response,
      AuthenticationException authException)
      throws IOException {
    bearerEntryPoint.commence(request, response, authException);
    problemWriter.write(request, response);
  }
}
