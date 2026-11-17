package pl.minishop.catalog.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static pl.minishop.catalog.domain.ProductTestData.aProduct;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ProductTest {

  @Test
  void shouldTrimNameAndNormalizePriceScale_whenCreatedWithValidData() {
    Product product = aProduct().withName("  Wireless mouse  ").withPrice("129").build();

    assertThat(product.getName()).isEqualTo("Wireless mouse");
    assertThat(product.getPrice()).hasToString("129.00");
  }

  @Test
  void shouldAcceptBoundaryValues_whenAtLimits() {
    Product product =
        aProduct()
            .withName("x".repeat(Product.NAME_MAX_LENGTH))
            .withDescription("d".repeat(Product.DESCRIPTION_MAX_LENGTH))
            .withPrice("99999.99")
            .withStock(0)
            .build();

    assertThat(product.getPrice()).isEqualByComparingTo(Product.PRICE_MAX);
    assertThat(product.getStock()).isZero();
  }

  @Test
  void shouldAllowMissingDescription_whenDescriptionIsNull() {
    assertThat(aProduct().withDescription(null).build().getDescription()).isNull();
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "   "})
  void shouldReject_whenNameIsBlank(String name) {
    assertThatThrownBy(() -> aProduct().withName(name).build())
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void shouldReject_whenNameIsTooLong() {
    assertThatThrownBy(() -> aProduct().withName("x".repeat(Product.NAME_MAX_LENGTH + 1)).build())
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void shouldReject_whenNameIsNull() {
    assertThatThrownBy(() -> aProduct().withName(null).build())
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void shouldReject_whenDescriptionIsTooLong() {
    assertThatThrownBy(() ->
            aProduct().withDescription("d".repeat(Product.DESCRIPTION_MAX_LENGTH + 1)).build())
        .isInstanceOf(IllegalArgumentException.class);
  }

  @ParameterizedTest
  @ValueSource(strings = {"0", "-1.00", "100000.00", "9.999"})
  void shouldReject_whenPriceIsOutOfRangeOrTooPrecise(String price) {
    assertThatThrownBy(() -> aProduct().withPrice(price).build())
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void shouldReject_whenPriceIsNull() {
    assertThatThrownBy(() -> aProduct().withPrice(null).build())
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void shouldReject_whenStockIsNegative() {
    assertThatThrownBy(() -> aProduct().withStock(-1).build())
        .isInstanceOf(IllegalArgumentException.class);
  }
}
