package pl.minishop.catalog;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pl.minishop.catalog.TestJwts.asAdmin;
import static pl.minishop.catalog.TestJwts.asService;
import static pl.minishop.catalog.TestJwts.asUser;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

/** The full security filter chain on the real application context (auth-spec §4). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestcontainersConfiguration.class)
class SecurityIT {

  private static final String INTERNAL = "/internal/catalog/anything";

  @Autowired private MockMvc mockMvc;

  @Test
  void shouldLetServiceRolePassSecurity_onInternalEndpoints() throws Exception {
    // The path is unknown: 404 (not 401/403) proves the request got past the SERVICE rule.
    mockMvc.perform(get(INTERNAL).with(asService())).andExpect(status().isNotFound());
  }

  @Test
  void shouldForbidUserAndAdmin_onInternalEndpoints() throws Exception {
    mockMvc
        .perform(get(INTERNAL).with(asUser()))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    mockMvc.perform(get(INTERNAL).with(asAdmin())).andExpect(status().isForbidden());
  }

  @Test
  void shouldRejectInternalEndpoints_withoutToken() throws Exception {
    mockMvc
        .perform(get(INTERNAL))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
  }

  @Test
  void shouldExposeHealthProbesAndInfo_withoutToken() throws Exception {
    mockMvc.perform(get("/actuator/health/readiness")).andExpect(status().isOk());
    mockMvc.perform(get("/actuator/health/liveness")).andExpect(status().isOk());
    mockMvc.perform(get("/actuator/info")).andExpect(status().isOk());
  }

  @Test
  void shouldDenyUnknownPaths_forEveryone() throws Exception {
    mockMvc.perform(get("/no/such/path")).andExpect(status().isUnauthorized());
    mockMvc.perform(get("/no/such/path").with(asAdmin())).andExpect(status().isForbidden());
  }
}
