package pl.minishop.catalog.api.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pl.minishop.catalog.TestJwts.asAdmin;
import static pl.minishop.catalog.TestJwts.asService;
import static pl.minishop.catalog.TestJwts.asUser;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import pl.minishop.catalog.api.mapper.StockApiMapperImpl;
import pl.minishop.catalog.config.SecurityConfig;
import pl.minishop.catalog.service.StockService;

/** Access rules of the internal stock endpoints (auth-spec §4, test-spec §4). */
@WebMvcTest(StockController.class)
@Import({StockApiMapperImpl.class, SecurityConfig.class})
class StockSecurityTest {

  private static final String RESERVATIONS = "/internal/catalog/stock/reservations";
  private static final String RELEASES = "/internal/catalog/stock/releases";
  private static final List<String> PATHS = List.of(RESERVATIONS, RELEASES);
  private static final String BODY =
      """
      {"items": [{"productId": 1, "quantity": 1}]}
      """;

  @Autowired private MockMvc mockMvc;
  @MockitoBean private StockService stockService;

  @Test
  void shouldRejectRequests_withoutToken() throws Exception {
    for (String path : PATHS) {
      expectProblem(mockMvc.perform(request(path)), 401, "UNAUTHORIZED", path);
    }
  }

  @Test
  void shouldForbidUserAndAdmin() throws Exception {
    for (String path : PATHS) {
      expectProblem(mockMvc.perform(request(path).with(asUser())), 403, "FORBIDDEN", path);
      expectProblem(mockMvc.perform(request(path).with(asAdmin())), 403, "FORBIDDEN", path);
    }
  }

  @Test
  void shouldAllowServiceRole() throws Exception {
    when(stockService.reserve(any())).thenReturn(List.of());

    mockMvc.perform(request(RESERVATIONS).with(asService())).andExpect(status().isOk());
    mockMvc.perform(request(RELEASES).with(asService())).andExpect(status().isNoContent());
  }

  private static MockHttpServletRequestBuilder request(String path) {
    return post(path).contentType(MediaType.APPLICATION_JSON).content(BODY);
  }

  private static void expectProblem(ResultActions result, int status, String code, String path)
      throws Exception {
    result
        .andExpect(status().is(status))
        .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, containsString("Bearer")))
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.code").value(code))
        .andExpect(jsonPath("$.status").value(status))
        .andExpect(jsonPath("$.instance").value(path));
  }
}
