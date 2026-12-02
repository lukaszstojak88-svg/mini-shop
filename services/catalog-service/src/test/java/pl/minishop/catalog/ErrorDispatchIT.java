package pl.minishop.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

/**
 * A request rejected by the servlet container / firewall is forwarded to {@code /error}; security
 * must not turn that into 401/403. Needs a real server: MockMvc does not perform error dispatches.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(PostgresTestcontainersConfiguration.class)
class ErrorDispatchIT {

  @LocalServerPort private int port;

  @Test
  void shouldKeepOriginalErrorStatus_whenFirewallRejectsRequest() throws Exception {
    // A path parameter (";") is rejected by StrictHttpFirewall with 400.
    URI uri = URI.create("http://localhost:" + port + "/api/catalog/products;jsessionid=1");

    HttpResponse<String> response =
        HttpClient.newHttpClient()
            .send(HttpRequest.newBuilder(uri).build(), HttpResponse.BodyHandlers.ofString());

    assertThat(response.statusCode()).isEqualTo(400);
  }
}
