package pl.minishop.catalog.api.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pl.minishop.catalog.TestJwts.asAdmin;
import static pl.minishop.catalog.TestJwts.asService;
import static pl.minishop.catalog.TestJwts.asUser;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import pl.minishop.catalog.api.mapper.ProductApiMapperImpl;
import pl.minishop.catalog.config.SecurityConfig;
import pl.minishop.catalog.service.ProductService;
import pl.minishop.catalog.service.ProductView;

/** Access rules of the product endpoints (auth-spec §4, test-spec §4). */
@WebMvcTest(ProductController.class)
@Import({ProductApiMapperImpl.class, SecurityConfig.class})
class ProductSecurityTest {

  private static final String PRODUCTS = "/api/catalog/products";
  private static final String BODY =
      """
      {"name": "Wireless mouse", "price": 129.00, "stock": 40, "version": 1}
      """;
  private static final ProductView MOUSE =
      new ProductView(
          51L,
          "Wireless mouse",
          null,
          new BigDecimal("129.00"),
          40,
          1L,
          Instant.now(),
          Instant.now());

  @Autowired private MockMvc mockMvc;
  @MockitoBean private ProductService productService;

  @Test
  void shouldAllowReads_withoutToken() throws Exception {
    when(productService.findPage(any(), any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(MOUSE), PageRequest.of(0, 12), 1));
    when(productService.findById(51L)).thenReturn(MOUSE);

    mockMvc.perform(get(PRODUCTS)).andExpect(status().isOk());
    mockMvc.perform(get(PRODUCTS + "/51")).andExpect(status().isOk());
  }

  @Test
  void shouldRejectWrites_withoutToken() throws Exception {
    expectUnauthorized(mockMvc.perform(write(post(PRODUCTS))), PRODUCTS);
    expectUnauthorized(mockMvc.perform(write(put(PRODUCTS + "/51"))), PRODUCTS + "/51");
    expectUnauthorized(mockMvc.perform(delete(PRODUCTS + "/51")), PRODUCTS + "/51");
  }

  @Test
  void shouldForbidWrites_forUser() throws Exception {
    expectForbidden(mockMvc.perform(write(post(PRODUCTS)).with(asUser())), PRODUCTS);
    expectForbidden(mockMvc.perform(write(put(PRODUCTS + "/51")).with(asUser())), PRODUCTS + "/51");
    expectForbidden(mockMvc.perform(delete(PRODUCTS + "/51").with(asUser())), PRODUCTS + "/51");
  }

  @Test
  void shouldForbidWrites_forServiceRole() throws Exception {
    expectForbidden(mockMvc.perform(write(post(PRODUCTS)).with(asService())), PRODUCTS);
  }

  @Test
  void shouldAllowWrites_forAdmin() throws Exception {
    when(productService.create(any())).thenReturn(MOUSE);
    when(productService.replace(any(Long.class), any(), any(Long.class))).thenReturn(MOUSE);

    mockMvc.perform(write(post(PRODUCTS)).with(asAdmin())).andExpect(status().isCreated());
    mockMvc.perform(write(put(PRODUCTS + "/51")).with(asAdmin())).andExpect(status().isOk());
    mockMvc.perform(delete(PRODUCTS + "/51").with(asAdmin())).andExpect(status().isNoContent());
  }

  private static MockHttpServletRequestBuilder write(MockHttpServletRequestBuilder request) {
    return request.contentType(MediaType.APPLICATION_JSON).content(BODY);
  }

  private static void expectUnauthorized(ResultActions result, String instance) throws Exception {
    result
        .andExpect(status().isUnauthorized())
        .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, containsString("Bearer")))
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.instance").value(instance));
  }

  private static void expectForbidden(ResultActions result, String instance) throws Exception {
    result
        .andExpect(status().isForbidden())
        .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, containsString("Bearer")))
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.code").value("FORBIDDEN"))
        .andExpect(jsonPath("$.status").value(403))
        .andExpect(jsonPath("$.instance").value(instance));
  }
}
