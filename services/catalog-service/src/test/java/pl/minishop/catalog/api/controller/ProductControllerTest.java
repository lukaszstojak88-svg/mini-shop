package pl.minishop.catalog.api.controller;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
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
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import pl.minishop.catalog.api.mapper.ProductApiMapperImpl;
import pl.minishop.catalog.config.SecurityConfig;
import pl.minishop.catalog.domain.InvalidProductDataException;
import pl.minishop.catalog.domain.Product;
import pl.minishop.catalog.domain.ProductNotFoundException;
import pl.minishop.catalog.domain.ProductVersionConflictException;
import pl.minishop.catalog.service.ProductService;
import pl.minishop.catalog.service.ProductView;

@WebMvcTest(ProductController.class)
@Import({ProductApiMapperImpl.class, SecurityConfig.class})
class ProductControllerTest {

  private static final String PRODUCTS = "/api/catalog/products";
  private static final String VALID_BODY =
      """
      {"name": "Wireless mouse", "description": "Silent click", "price": 129.00, "stock": 40}
      """;
  private static final ProductView MOUSE =
      new ProductView(
          51L,
          "Wireless mouse",
          "Silent click",
          new BigDecimal("129.00"),
          40,
          3L,
          Instant.parse("2026-11-16T10:00:00Z"),
          Instant.parse("2026-11-17T10:00:00Z"));

  @Autowired private MockMvc mockMvc;
  @MockitoBean private ProductService productService;

  @Test
  void shouldReturnPageInApiFormat_whenListing() throws Exception {
    when(productService.findPage(eq("mouse"), any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(MOUSE), PageRequest.of(1, 5), 6));

    mockMvc
        .perform(get(PRODUCTS).param("q", "mouse").param("page", "1").param("size", "5"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content", hasSize(1)))
        .andExpect(jsonPath("$.content[0].id").value(51))
        .andExpect(jsonPath("$.content[0].price").value(129.00))
        .andExpect(jsonPath("$.content[0].createdAt").value("2026-11-16T10:00:00Z"))
        .andExpect(jsonPath("$.page").value(1))
        .andExpect(jsonPath("$.size").value(5))
        .andExpect(jsonPath("$.totalElements").value(6))
        .andExpect(jsonPath("$.totalPages").value(2));
  }

  @Test
  void shouldRejectList_whenSortIsNotAllowed() throws Exception {
    expectValidationError(mockMvc.perform(get(PRODUCTS).param("sort", "stock,desc")), "sort");
  }

  @Test
  void shouldRejectList_whenSizeIsTooLarge() throws Exception {
    expectValidationError(mockMvc.perform(get(PRODUCTS).param("size", "51")), "size");
  }

  @Test
  void shouldRejectList_whenPageIsNotANumber() throws Exception {
    expectValidationError(mockMvc.perform(get(PRODUCTS).param("page", "first")), "page");
  }

  @Test
  void shouldReturnProduct_whenItExists() throws Exception {
    when(productService.findById(51L)).thenReturn(MOUSE);

    mockMvc
        .perform(get(PRODUCTS + "/51"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Wireless mouse"))
        .andExpect(jsonPath("$.version").value(3));
  }

  @Test
  void shouldReturnNotFoundProblem_whenProductIsMissing() throws Exception {
    when(productService.findById(99L)).thenThrow(new ProductNotFoundException(99L));

    mockMvc
        .perform(get(PRODUCTS + "/99"))
        .andExpect(status().isNotFound())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"))
        .andExpect(jsonPath("$.status").value(404))
        .andExpect(jsonPath("$.instance").value(PRODUCTS + "/99"));
  }

  @Test
  void shouldRejectRequest_whenIdIsNotANumber() throws Exception {
    expectValidationError(mockMvc.perform(get(PRODUCTS + "/abc")), "id");
  }

  @Test
  void shouldCreateProductWithLocation_whenBodyIsValid() throws Exception {
    when(productService.create(any())).thenReturn(MOUSE);

    mockMvc
        .perform(
            post(PRODUCTS)
                .with(asAdmin())
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_BODY))
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", endsWith(PRODUCTS + "/51")))
        .andExpect(jsonPath("$.id").value(51));
  }

  @Test
  void shouldListAllViolations_whenCreateBodyIsInvalid() throws Exception {
    String invalid =
        """
        {"name": " ", "price": 0, "stock": -1}
        """;

    mockMvc
        .perform(
            post(PRODUCTS).with(asAdmin()).contentType(MediaType.APPLICATION_JSON).content(invalid))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
        .andExpect(jsonPath("$.errors", hasSize(3)))
        .andExpect(
            jsonPath("$.errors[*].field").value(containsInAnyOrder("name", "price", "stock")));
  }

  @Test
  void shouldRejectCreate_whenPriceHasTooManyDecimals() throws Exception {
    String invalid =
        """
        {"name": "Mouse", "price": 9.999, "stock": 1}
        """;

    expectValidationError(
        mockMvc.perform(
            post(PRODUCTS)
                .with(asAdmin())
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalid)),
        "price");
  }

  @Test
  void shouldRejectCreate_whenJsonIsMalformed() throws Exception {
    mockMvc
        .perform(
            post(PRODUCTS)
                .with(asAdmin())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
        .andExpect(jsonPath("$.instance").value(PRODUCTS));
  }

  @Test
  void shouldRejectCreate_whenDomainInvariantIsViolated() throws Exception {
    when(productService.create(any()))
        .thenThrow(new InvalidProductDataException("name must have 1-120 characters"));

    mockMvc
        .perform(
            post(PRODUCTS)
                .with(asAdmin())
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_BODY))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  @Test
  void shouldReplaceProduct_whenVersionIsGiven() throws Exception {
    when(productService.replace(eq(51L), any(), eq(3L))).thenReturn(MOUSE);

    mockMvc
        .perform(
            put(PRODUCTS + "/51")
                .with(asAdmin())
                .contentType(MediaType.APPLICATION_JSON)
                .content(withVersion(3)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(51));
  }

  @Test
  void shouldRejectReplacement_whenVersionIsMissing() throws Exception {
    expectValidationError(
        mockMvc.perform(
            put(PRODUCTS + "/51")
                .with(asAdmin())
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_BODY)),
        "version");
  }

  @Test
  void shouldReturnEnglishMessages_regardlessOfAcceptLanguage() throws Exception {
    mockMvc
        .perform(
            put(PRODUCTS + "/51")
                .with(asAdmin())
                .header("Accept-Language", "pl-PL")
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_BODY))
        .andExpect(jsonPath("$.errors[0].message").value("must not be null"));
  }

  @Test
  void shouldReturnConflict_whenVersionIsStale() throws Exception {
    when(productService.replace(eq(51L), any(), eq(2L)))
        .thenThrow(new ProductVersionConflictException(51L));

    expectConflict(
        mockMvc.perform(
            put(PRODUCTS + "/51")
                .with(asAdmin())
                .contentType(MediaType.APPLICATION_JSON)
                .content(withVersion(2))));
  }

  @Test
  void shouldReturnConflict_whenConcurrentUpdateIsDetectedAtFlush() throws Exception {
    when(productService.replace(anyLong(), any(), anyLong()))
        .thenThrow(new ObjectOptimisticLockingFailureException(Product.class, 51L));

    expectConflict(
        mockMvc.perform(
            put(PRODUCTS + "/51")
                .with(asAdmin())
                .contentType(MediaType.APPLICATION_JSON)
                .content(withVersion(3))));
  }

  @Test
  void shouldDeleteProduct_whenItExists() throws Exception {
    mockMvc.perform(delete(PRODUCTS + "/51").with(asAdmin())).andExpect(status().isNoContent());

    verify(productService).delete(51L);
  }

  @Test
  void shouldReturnNotFoundProblem_whenDeletingMissingProduct() throws Exception {
    doThrow(new ProductNotFoundException(99L)).when(productService).delete(99L);

    mockMvc
        .perform(delete(PRODUCTS + "/99").with(asAdmin()))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
  }

  @Test
  void shouldHideDetails_whenUnexpectedErrorOccurs() throws Exception {
    when(productService.findById(51L))
        .thenThrow(new IllegalStateException("connection string jdbc:secret"));

    mockMvc
        .perform(get(PRODUCTS + "/51"))
        .andExpect(status().isInternalServerError())
        .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
        .andExpect(content().string(not(containsString("jdbc:secret"))))
        .andExpect(content().string(not(containsString("IllegalStateException"))));
  }

  @Test
  void shouldReturnProblemWithCode_whenMethodIsNotAllowed() throws Exception {
    mockMvc
        .perform(post(PRODUCTS + "/51").with(asAdmin()))
        .andExpect(status().isMethodNotAllowed())
        .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
  }

  private static String withVersion(long version) {
    return """
    {"name": "Wireless mouse", "price": 129.00, "stock": 40, "version": %d}
    """
        .formatted(version);
  }

  private static void expectValidationError(ResultActions result, String field) throws Exception {
    result
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
        .andExpect(jsonPath("$.errors[0].field").value(field));
  }

  private static void expectConflict(ResultActions result) throws Exception {
    result
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("PRODUCT_VERSION_CONFLICT"));
  }
}
