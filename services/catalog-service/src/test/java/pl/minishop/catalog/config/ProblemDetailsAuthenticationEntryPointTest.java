package pl.minishop.catalog.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.server.resource.BearerTokenError;
import org.springframework.security.oauth2.server.resource.BearerTokenErrorCodes;
import tools.jackson.databind.json.JsonMapper;

class ProblemDetailsAuthenticationEntryPointTest {

  private final ProblemDetailsAuthenticationEntryPoint entryPoint =
      new ProblemDetailsAuthenticationEntryPoint(
          new SecurityProblemWriter(JsonMapper.builder().build()));

  @Test
  void shouldReportBadRequest_whenBearerTokenRequestIsMalformed() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/catalog/products");
    MockHttpServletResponse response = new MockHttpServletResponse();
    BearerTokenError error =
        new BearerTokenError(
            BearerTokenErrorCodes.INVALID_REQUEST,
            HttpStatus.BAD_REQUEST,
            "Found multiple bearer tokens in the request",
            null);

    entryPoint.commence(request, response, new OAuth2AuthenticationException(error));

    assertThat(response.getStatus()).isEqualTo(400);
    assertThat(response.getContentType()).startsWith("application/problem+json");
    assertThat(response.getContentAsString())
        .contains("\"status\":400")
        .contains("\"code\":\"VALIDATION_ERROR\"")
        .doesNotContain("multiple bearer tokens");
  }
}
