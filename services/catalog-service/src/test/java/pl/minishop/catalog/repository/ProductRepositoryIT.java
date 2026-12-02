package pl.minishop.catalog.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static pl.minishop.catalog.domain.ProductTestData.aProduct;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import pl.minishop.catalog.PostgresTestcontainersConfiguration;
import pl.minishop.catalog.domain.Product;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresTestcontainersConfiguration.class)
class ProductRepositoryIT {

  @Autowired private ProductRepository productRepository;
  @Autowired private EntityManager entityManager;
  @Autowired private JdbcTemplate jdbcTemplate;

  @Test
  void shouldStartWithEmptyTable_whenDevContextIsNotActive() {
    assertThat(productRepository.count()).isZero();
  }

  @Test
  void shouldPersistProductWithDatabaseGeneratedValues_whenSaved() {
    Product saved = productRepository.saveAndFlush(aProduct().build());
    entityManager.clear();

    Product found = productRepository.findById(saved.getId()).orElseThrow();

    assertThat(found.getId()).isPositive();
    assertThat(found.getName()).isEqualTo("Bluetooth headphones");
    assertThat(found.getPrice()).hasToString("249.00");
    assertThat(found.getStock()).isEqualTo(12);
    assertThat(found.getVersion()).isZero();
    assertThat(found.getCreatedAt()).isNotNull();
    assertThat(found.getUpdatedAt()).isNotNull();
  }

  @ParameterizedTest
  @CsvSource({"0.00, 1", "100000.00, 1", "10.00, -1"})
  void shouldRejectRow_whenDatabaseCheckConstraintIsViolated(String price, int stock) {
    assertThatThrownBy(() ->
            jdbcTemplate.update(
                "INSERT INTO product (name, price, stock) VALUES ('Invalid', ?::numeric, ?)",
                price,
                stock))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void shouldRejectRow_whenNameIsMissing() {
    assertThatThrownBy(
            () -> jdbcTemplate.update("INSERT INTO product (price, stock) VALUES (10.00, 1)"))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void shouldGenerateIdsFromSequence_whenSavingProducts() {
    Long sequenceIncrement =
        jdbcTemplate.queryForObject(
            "SELECT increment_by FROM pg_sequences WHERE sequencename = 'product_seq'", Long.class);

    Product first = productRepository.saveAndFlush(aProduct().build());
    Product second = productRepository.saveAndFlush(aProduct().withName("Wireless mouse").build());

    assertThat(sequenceIncrement).isEqualTo(50L);
    assertThat(second.getId()).isGreaterThan(first.getId());
  }

  @Test
  void shouldAssignIdFromSequence_whenInsertingWithPlainSql() {
    jdbcTemplate.update("INSERT INTO product (name, price, stock) VALUES ('Plain SQL', 10.00, 1)");

    Long id =
        jdbcTemplate.queryForObject("SELECT id FROM product WHERE name = 'Plain SQL'", Long.class);

    assertThat(id).isPositive();
  }

  @Test
  void shouldCreateCaseInsensitiveNameIndex_whenMigrationsApplied() {
    String indexDefinition =
        jdbcTemplate.queryForObject(
            "SELECT indexdef FROM pg_indexes WHERE indexname = 'ix_product_name_lower'",
            String.class);

    assertThat(indexDefinition).contains("lower((name)::text)");
  }

  @Test
  void shouldDecreaseStockAndBumpVersionAndTimestamp_whenStockIsSufficient() {
    long id = savedProductWithStock(10);
    jdbcTemplate.update("UPDATE product SET updated_at = '2020-01-01T00:00:00Z' WHERE id = ?", id);

    int updatedRows = productRepository.decreaseStock(id, 4);

    assertThat(updatedRows).isEqualTo(1);
    Product found = productRepository.findById(id).orElseThrow();
    assertThat(found.getStock()).isEqualTo(6);
    assertThat(found.getVersion()).isEqualTo(1);
    assertThat(found.getUpdatedAt()).isAfter(Instant.parse("2020-01-01T00:00:00Z"));
  }

  @Test
  void shouldDecreaseStockToZero_whenQuantityEqualsStock() {
    long id = savedProductWithStock(3);

    assertThat(productRepository.decreaseStock(id, 3)).isEqualTo(1);
    assertThat(productRepository.findById(id).orElseThrow().getStock()).isZero();
  }

  @Test
  void shouldChangeNothing_whenStockIsInsufficient() {
    long id = savedProductWithStock(3);

    int updatedRows = productRepository.decreaseStock(id, 4);

    assertThat(updatedRows).isZero();
    Product found = productRepository.findById(id).orElseThrow();
    assertThat(found.getStock()).isEqualTo(3);
    assertThat(found.getVersion()).isZero();
  }

  @Test
  void shouldUpdateNothing_whenProductDoesNotExist() {
    assertThat(productRepository.decreaseStock(-1L, 1)).isZero();
    assertThat(productRepository.increaseStock(-1L, 1)).isZero();
  }

  @Test
  void shouldIncreaseStockAndBumpVersion() {
    long id = savedProductWithStock(3);

    int updatedRows = productRepository.increaseStock(id, 5);

    assertThat(updatedRows).isEqualTo(1);
    Product found = productRepository.findById(id).orElseThrow();
    assertThat(found.getStock()).isEqualTo(8);
    assertThat(found.getVersion()).isEqualTo(1);
  }

  private long savedProductWithStock(int stock) {
    return productRepository.saveAndFlush(aProduct().withStock(stock).build()).getId();
  }
}
