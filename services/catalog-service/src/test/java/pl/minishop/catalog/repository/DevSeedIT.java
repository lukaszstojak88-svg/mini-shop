package pl.minishop.catalog.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import pl.minishop.catalog.PostgresTestcontainersConfiguration;
import pl.minishop.catalog.domain.Product;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresTestcontainersConfiguration.class)
@TestPropertySource(properties = "spring.liquibase.contexts=dev")
class DevSeedIT {

  private static final int SEEDED_PRODUCT_COUNT = 8;
  private static final int LOW_STOCK_THRESHOLD = 5;

  @Autowired private ProductRepository productRepository;

  @Test
  void shouldSeedSampleProductsCoveringStockStates_whenDevContextIsActive() {
    List<Product> products = productRepository.findAll();

    assertThat(products).hasSize(SEEDED_PRODUCT_COUNT);
    assertThat(products).anyMatch(product -> product.getStock() == 0);
    assertThat(products)
        .anyMatch(product -> product.getStock() > 0 && product.getStock() <= LOW_STOCK_THRESHOLD);
  }
}
