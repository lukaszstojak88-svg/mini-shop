package pl.minishop.catalog.config;

import static org.assertj.core.api.Assertions.assertThat;
import static pl.minishop.catalog.config.RequestIdFilter.REQUEST_ID_HEADER;
import static pl.minishop.catalog.config.RequestIdFilter.REQUEST_ID_MDC_KEY;

import jakarta.servlet.FilterChain;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestIdFilterTest {

  private static final String UUID_PATTERN =
      "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";

  private final RequestIdFilter filter = new RequestIdFilter();
  private final MockHttpServletRequest request = new MockHttpServletRequest();
  private final MockHttpServletResponse response = new MockHttpServletResponse();
  private final AtomicReference<String> requestIdSeenByChain = new AtomicReference<>();
  private final FilterChain chain =
      (servletRequest, servletResponse) -> requestIdSeenByChain.set(MDC.get(REQUEST_ID_MDC_KEY));

  @Test
  void shouldReuseRequestId_whenIncomingHeaderIsWellFormed() throws Exception {
    request.addHeader(REQUEST_ID_HEADER, "abc-123");

    filter.doFilter(request, response, chain);

    assertThat(requestIdSeenByChain.get()).isEqualTo("abc-123");
    assertThat(response.getHeader(REQUEST_ID_HEADER)).isEqualTo("abc-123");
  }

  @Test
  void shouldGenerateRequestId_whenHeaderIsMissing() throws Exception {
    filter.doFilter(request, response, chain);

    assertThat(requestIdSeenByChain.get()).matches(UUID_PATTERN);
    assertThat(response.getHeader(REQUEST_ID_HEADER)).isEqualTo(requestIdSeenByChain.get());
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "abc 123", "id\nforged-log-line", "${jndi:ldap://x}"})
  void shouldGenerateRequestId_whenIncomingHeaderIsMalformed(String malformed) throws Exception {
    request.addHeader(REQUEST_ID_HEADER, malformed);

    filter.doFilter(request, response, chain);

    assertThat(requestIdSeenByChain.get()).matches(UUID_PATTERN);
  }

  @Test
  void shouldGenerateRequestId_whenIncomingHeaderIsTooLong() throws Exception {
    request.addHeader(REQUEST_ID_HEADER, "a".repeat(65));

    filter.doFilter(request, response, chain);

    assertThat(requestIdSeenByChain.get()).matches(UUID_PATTERN);
  }

  @Test
  void shouldClearMdc_whenRequestCompletes() throws Exception {
    filter.doFilter(request, response, chain);

    assertThat(MDC.get(REQUEST_ID_MDC_KEY)).isNull();
  }
}
