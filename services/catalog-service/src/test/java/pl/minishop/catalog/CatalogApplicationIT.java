package pl.minishop.catalog;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import pl.minishop.catalog.config.RequestIdFilter;

@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestcontainersConfiguration.class)
class CatalogApplicationIT {

  @Autowired private MockMvc mockMvc;

  @Test
  void shouldReportReadinessUp_whenDatabaseIsMigrated() throws Exception {
    mockMvc
        .perform(get("/actuator/health/readiness"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("UP"));
  }

  @Test
  void shouldEchoRequestId_whenCallingAnyEndpoint() throws Exception {
    mockMvc
        .perform(get("/actuator/health/liveness").header(RequestIdFilter.REQUEST_ID_HEADER, "it-1"))
        .andExpect(status().isOk())
        .andExpect(header().string(RequestIdFilter.REQUEST_ID_HEADER, "it-1"));
  }

  @Test
  void shouldNotExposeOtherActuatorEndpoints_whenRequested() throws Exception {
    mockMvc.perform(get("/actuator/env")).andExpect(status().isNotFound());
  }
}
