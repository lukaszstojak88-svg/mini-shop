package pl.minishop.catalog.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pl.minishop.catalog.TestJwts.asService;
import static pl.minishop.catalog.domain.ProductTestData.aProduct;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import pl.minishop.catalog.PostgresTestcontainersConfiguration;
import pl.minishop.catalog.repository.ProductRepository;

/** Stock reservation and release on a real PostgreSQL (test-spec §2, catalog scenarios). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestcontainersConfiguration.class)
class StockApiIT {

  private static final String RESERVATIONS = "/internal/catalog/stock/reservations";
  private static final String RELEASES = "/internal/catalog/stock/releases";

  @Autowired private MockMvc mockMvc;
  @Autowired private ProductRepository productRepository;

  private long mouseId;
  private long keyboardId;

  @BeforeEach
  void seedCatalog() {
    productRepository.deleteAll();
    mouseId = saveProduct("Mouse", "129.00", 10);
    keyboardId = saveProduct("Keyboard", "299.50", 3);
  }

  @Test
  void shouldDecreaseStockAndReturnSnapshotSortedByProductId_whenReserving() throws Exception {
    send(RESERVATIONS, items(keyboardId, 2, mouseId, 4))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items", hasSize(2)))
        .andExpect(jsonPath("$.items[0].productId").value(mouseId))
        .andExpect(jsonPath("$.items[0].productName").value("Mouse"))
        .andExpect(jsonPath("$.items[0].unitPrice").value(129.00))
        .andExpect(jsonPath("$.items[0].quantity").value(4))
        .andExpect(jsonPath("$.items[1].productId").value(keyboardId))
        .andExpect(jsonPath("$.items[1].unitPrice").value(299.50));

    assertThat(stockOf(mouseId)).isEqualTo(6);
    assertThat(stockOf(keyboardId)).isEqualTo(1);
  }

  @Test
  void shouldChangeNothing_whenOneProductHasInsufficientStock() throws Exception {
    send(RESERVATIONS, items(mouseId, 4, keyboardId, 5))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"))
        .andExpect(jsonPath("$.unavailable", hasSize(1)))
        .andExpect(jsonPath("$.unavailable[0].productId").value(keyboardId))
        .andExpect(jsonPath("$.unavailable[0].requested").value(5))
        .andExpect(jsonPath("$.unavailable[0].available").value(3));

    assertThat(stockOf(mouseId)).isEqualTo(10);
    assertThat(stockOf(keyboardId)).isEqualTo(3);
  }

  @Test
  void shouldChangeNothing_whenReservedProductDoesNotExist() throws Exception {
    long missingId = Math.max(mouseId, keyboardId) + 1000;

    send(RESERVATIONS, items(mouseId, 4, missingId, 1))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));

    assertThat(stockOf(mouseId)).isEqualTo(10);
  }

  @Test
  void shouldRejectDuplicateProductsWithoutChangingStock() throws Exception {
    send(RESERVATIONS, items(mouseId, 1, mouseId, 1))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
        .andExpect(jsonPath("$.errors[0].field").value("items"));

    assertThat(stockOf(mouseId)).isEqualTo(10);
  }

  @Test
  void shouldIncreaseStock_whenReleasing() throws Exception {
    send(RELEASES, items(mouseId, 5, keyboardId, 2)).andExpect(status().isNoContent());

    assertThat(stockOf(mouseId)).isEqualTo(15);
    assertThat(stockOf(keyboardId)).isEqualTo(5);
  }

  @Test
  void shouldRollBackEverything_whenReleasedProductDoesNotExist() throws Exception {
    long missingId = Math.max(mouseId, keyboardId) + 1000;

    send(RELEASES, items(mouseId, 5, missingId, 2))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));

    assertThat(stockOf(mouseId)).isEqualTo(10);
  }

  private ResultActions send(String path, String body) throws Exception {
    return mockMvc.perform(
        post(path).with(asService()).contentType(MediaType.APPLICATION_JSON).content(body));
  }

  private long saveProduct(String name, String price, int stock) {
    return productRepository
        .saveAndFlush(aProduct().withName(name).withPrice(price).withStock(stock).build())
        .getId();
  }

  private int stockOf(long productId) {
    return productRepository.findById(productId).orElseThrow().getStock();
  }

  private static String items(long firstId, int firstQuantity, long secondId, int secondQuantity) {
    return """
    {"items": [{"productId": %d, "quantity": %d}, {"productId": %d, "quantity": %d}]}
    """
        .formatted(firstId, firstQuantity, secondId, secondQuantity);
  }
}
