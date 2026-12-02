package pl.minishop.catalog.api.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pl.minishop.catalog.TestJwts.asService;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import pl.minishop.catalog.api.mapper.StockApiMapperImpl;
import pl.minishop.catalog.config.SecurityConfig;
import pl.minishop.catalog.domain.DuplicateProductException;
import pl.minishop.catalog.domain.InsufficientStockException;
import pl.minishop.catalog.domain.ProductNotFoundException;
import pl.minishop.catalog.domain.UnavailableItem;
import pl.minishop.catalog.service.ReservedItem;
import pl.minishop.catalog.service.StockItem;
import pl.minishop.catalog.service.StockService;

@WebMvcTest(StockController.class)
@Import({StockApiMapperImpl.class, SecurityConfig.class})
class StockControllerTest {

  private static final String RESERVATIONS = "/internal/catalog/stock/reservations";
  private static final String RELEASES = "/internal/catalog/stock/releases";
  private static final String VALID_BODY =
      """
      {"items": [{"productId": 5, "quantity": 1}, {"productId": 1, "quantity": 2}]}
      """;

  @Autowired private MockMvc mockMvc;
  @MockitoBean private StockService stockService;

  @Test
  void shouldReturnSnapshot_whenReserving() throws Exception {
    when(stockService.reserve(any()))
        .thenReturn(List.of(new ReservedItem(1L, "Mouse", new BigDecimal("129.00"), 2)));

    send(RESERVATIONS, VALID_BODY)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items", hasSize(1)))
        .andExpect(jsonPath("$.items[0].productId").value(1))
        .andExpect(jsonPath("$.items[0].productName").value("Mouse"))
        .andExpect(jsonPath("$.items[0].unitPrice").value(129.00))
        .andExpect(jsonPath("$.items[0].quantity").value(2));
    verify(stockService).reserve(List.of(new StockItem(5L, 1), new StockItem(1L, 2)));
  }

  @Test
  void shouldReturnNoContent_whenReleasing() throws Exception {
    send(RELEASES, VALID_BODY).andExpect(status().isNoContent()).andExpect(content().string(""));

    verify(stockService).release(List.of(new StockItem(5L, 1), new StockItem(1L, 2)));
  }

  @ParameterizedTest
  @ValueSource(strings = {RESERVATIONS, RELEASES})
  void shouldRejectQuantityOutsideRange(String path) throws Exception {
    expectValidationError(send(path, body(item("1", "0"))), "items[0].quantity");
    expectValidationError(send(path, body(item("1", "101"))), "items[0].quantity");
    verifyNoInteractions(stockService);
  }

  @ParameterizedTest
  @ValueSource(strings = {RESERVATIONS, RELEASES})
  void shouldRejectMissingFields(String path) throws Exception {
    expectValidationError(send(path, body(item("null", "1"))), "items[0].productId");
    expectValidationError(send(path, body("{\"productId\": 1}")), "items[0].quantity");
    verifyNoInteractions(stockService);
  }

  @ParameterizedTest
  @ValueSource(strings = {RESERVATIONS, RELEASES})
  void shouldRejectNullItem(String path) throws Exception {
    expectValidationError(send(path, body("null")), "items[0]");
    verifyNoInteractions(stockService);
  }

  @ParameterizedTest
  @ValueSource(strings = {RESERVATIONS, RELEASES})
  void shouldRejectEmptyOrMissingList(String path) throws Exception {
    expectValidationError(send(path, "{\"items\": []}"), "items");
    expectValidationError(send(path, "{}"), "items");
    verifyNoInteractions(stockService);
  }

  @ParameterizedTest
  @ValueSource(strings = {RESERVATIONS, RELEASES})
  void shouldRejectMoreThan50Items(String path) throws Exception {
    String items =
        IntStream.rangeClosed(1, 51)
            .mapToObj(id -> item(String.valueOf(id), "1"))
            .collect(Collectors.joining(","));

    expectValidationError(send(path, body(items)), "items");
    verifyNoInteractions(stockService);
  }

  @Test
  void shouldReturnConflictWithUnavailableList_whenStockIsInsufficient() throws Exception {
    when(stockService.reserve(any()))
        .thenThrow(
            new InsufficientStockException(
                List.of(new UnavailableItem(1L, 5, 2), new UnavailableItem(3L, 4, 0))));

    send(RESERVATIONS, VALID_BODY)
        .andExpect(status().isConflict())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"))
        .andExpect(jsonPath("$.unavailable", hasSize(2)))
        .andExpect(jsonPath("$.unavailable[0].productId").value(1))
        .andExpect(jsonPath("$.unavailable[0].requested").value(5))
        .andExpect(jsonPath("$.unavailable[0].available").value(2))
        .andExpect(jsonPath("$.unavailable[1].available").value(0));
  }

  @Test
  void shouldReturnNotFound_whenReservedProductDoesNotExist() throws Exception {
    when(stockService.reserve(any())).thenThrow(new ProductNotFoundException(5L));

    send(RESERVATIONS, VALID_BODY)
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
  }

  @Test
  void shouldReturnNotFound_whenReleasedProductDoesNotExist() throws Exception {
    doThrow(new ProductNotFoundException(5L)).when(stockService).release(any());

    send(RELEASES, VALID_BODY)
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
  }

  @ParameterizedTest
  @ValueSource(strings = {RESERVATIONS, RELEASES})
  void shouldReturnValidationError_whenProductsAreDuplicated(String path) throws Exception {
    when(stockService.reserve(any())).thenThrow(new DuplicateProductException(1L));
    doThrow(new DuplicateProductException(1L)).when(stockService).release(any());

    expectValidationError(send(path, VALID_BODY), "items")
        .andExpect(jsonPath("$.errors[0].message").value("must not contain duplicate productId"));
  }

  private ResultActions send(String path, String body) throws Exception {
    return mockMvc.perform(
        post(path).with(asService()).contentType(MediaType.APPLICATION_JSON).content(body));
  }

  private static ResultActions expectValidationError(ResultActions result, String field)
      throws Exception {
    return result
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
        .andExpect(jsonPath("$.errors[0].field").value(field));
  }

  private static String item(String productId, String quantity) {
    return "{\"productId\": " + productId + ", \"quantity\": " + quantity + "}";
  }

  private static String body(String items) {
    return "{\"items\": [" + items + "]}";
  }
}
