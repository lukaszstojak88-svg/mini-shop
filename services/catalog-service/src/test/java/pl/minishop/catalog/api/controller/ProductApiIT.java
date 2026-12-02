package pl.minishop.catalog.api.controller;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pl.minishop.catalog.TestJwts.asAdmin;
import static pl.minishop.catalog.domain.ProductTestData.aProduct;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import pl.minishop.catalog.PostgresTestcontainersConfiguration;
import pl.minishop.catalog.domain.Product;
import pl.minishop.catalog.repository.ProductRepository;

/** End-to-end API behavior on a real PostgreSQL (test-spec §2, catalog scenarios). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestcontainersConfiguration.class)
class ProductApiIT {

  private static final String PRODUCTS = "/api/catalog/products";

  @Autowired private MockMvc mockMvc;
  @Autowired private ProductRepository productRepository;

  @BeforeEach
  void cleanCatalog() {
    productRepository.deleteAll();
  }

  @Test
  void shouldCreateReadReplaceAndDeleteProduct() throws Exception {
    mockMvc
        .perform(
            post(PRODUCTS)
                .with(asAdmin())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"name": "  Laptop stand ", "price": 99, "stock": 18}
                    """))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.name").value("Laptop stand"))
        .andExpect(jsonPath("$.price").value(99.00))
        .andExpect(jsonPath("$.version").value(0))
        .andExpect(jsonPath("$.createdAt").isNotEmpty());
    long id = productRepository.findAll().getFirst().getId();

    mockMvc
        .perform(
            put(PRODUCTS + "/" + id)
                .with(asAdmin())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"name": "Laptop stand Pro", "description": "Aluminium", "price": 119.50,
                     "stock": 10, "version": 0}
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Laptop stand Pro"))
        .andExpect(jsonPath("$.version").value(1));

    mockMvc
        .perform(get(PRODUCTS + "/" + id))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.description").value("Aluminium"))
        .andExpect(jsonPath("$.price").value(119.50));

    mockMvc.perform(delete(PRODUCTS + "/" + id).with(asAdmin())).andExpect(status().isNoContent());
    mockMvc.perform(get(PRODUCTS + "/" + id)).andExpect(status().isNotFound());
  }

  @Test
  void shouldReturnConflict_whenReplacingWithStaleVersion() throws Exception {
    Product product = productRepository.saveAndFlush(aProduct().build());
    String update =
        """
        {"name": "Renamed", "price": 10.00, "stock": 1, "version": %d}
        """;

    mockMvc
        .perform(
            put(PRODUCTS + "/" + product.getId())
                .with(asAdmin())
                .contentType(MediaType.APPLICATION_JSON)
                .content(update.formatted(0)))
        .andExpect(status().isOk());
    mockMvc
        .perform(
            put(PRODUCTS + "/" + product.getId())
                .with(asAdmin())
                .contentType(MediaType.APPLICATION_JSON)
                .content(update.formatted(0)))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("PRODUCT_VERSION_CONFLICT"));
  }

  @Test
  void shouldSearchByNameCaseInsensitively() throws Exception {
    saveProducts("Wireless MOUSE", "Gaming mouse", "Keyboard");

    mockMvc
        .perform(get(PRODUCTS).param("q", "mOuSe"))
        .andExpect(jsonPath("$.content[*].name").value(contains("Gaming mouse", "Wireless MOUSE")));
  }

  // Each special-character product has a decoy that would match only if escaping were broken.
  @ParameterizedTest
  @CsvSource({"50%, Discount 50% bundle", "usb_c, usb_c hub", "c:\\temp, C:\\temp drive"})
  void shouldTreatLikeSpecialCharactersLiterally(String query, String expectedName)
      throws Exception {
    saveProducts(
        "Discount 50% bundle",
        "50 cables", "usb_c hub", "usbxc hub", "C:\\temp drive", "C:temp drive");

    mockMvc
        .perform(get(PRODUCTS).param("q", query))
        .andExpect(jsonPath("$.content[*].name").value(contains(expectedName)));
  }

  @Test
  void shouldPaginateAndSort_whenRequested() throws Exception {
    productRepository.saveAndFlush(aProduct().withName("A").withPrice("30.00").build());
    productRepository.saveAndFlush(aProduct().withName("B").withPrice("10.00").build());
    productRepository.saveAndFlush(aProduct().withName("C").withPrice("20.00").build());

    mockMvc
        .perform(get(PRODUCTS).param("size", "2"))
        .andExpect(jsonPath("$.content[*].name").value(contains("A", "B")))
        .andExpect(jsonPath("$.totalElements").value(3))
        .andExpect(jsonPath("$.totalPages").value(2));
    mockMvc
        .perform(get(PRODUCTS).param("sort", "price,desc").param("page", "1").param("size", "2"))
        .andExpect(jsonPath("$.content", hasSize(1)))
        .andExpect(jsonPath("$.content[0].name").value("B"))
        .andExpect(jsonPath("$.page").value(1));
  }

  @Test
  void shouldDenyOpenApiDocumentAndSwaggerUi_outsideDevProfile() throws Exception {
    mockMvc.perform(get("/v3/api-docs")).andExpect(status().isUnauthorized());
    mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isUnauthorized());
  }

  private void saveProducts(String... names) {
    for (String name : names) {
      productRepository.saveAndFlush(aProduct().withName(name).build());
    }
  }
}
