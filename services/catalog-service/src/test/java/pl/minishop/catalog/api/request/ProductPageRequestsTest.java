package pl.minishop.catalog.api.request;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import pl.minishop.catalog.api.InvalidRequestParameterException;

class ProductPageRequestsTest {

  @Test
  void shouldSortByNameAscending_whenSortIsMissing() {
    Pageable pageable = ProductPageRequests.of(0, 12, null);

    assertThat(pageable.getPageNumber()).isZero();
    assertThat(pageable.getPageSize()).isEqualTo(12);
    assertThat(pageable.getSort()).isEqualTo(Sort.by(Sort.Direction.ASC, "name"));
  }

  @ParameterizedTest
  @CsvSource({
    "price, price, ASC",
    "'price,desc', price, DESC",
    "'createdAt,ASC', createdAt, ASC",
    "' name , desc ', name, DESC"
  })
  void shouldParseSort_whenPropertyIsAllowed(
      String sort, String property, Sort.Direction direction) {
    Pageable pageable = ProductPageRequests.of(1, 50, sort);

    assertThat(pageable.getSort()).isEqualTo(Sort.by(direction, property));
  }

  @ParameterizedTest
  @ValueSource(strings = {"stock", "id,asc", "name,up", "name,asc,extra", ","})
  void shouldRejectSort_whenNotAllowed(String sort) {
    assertThatThrownBy(() -> ProductPageRequests.of(0, 12, sort))
        .isInstanceOf(InvalidRequestParameterException.class)
        .extracting("parameter")
        .isEqualTo("sort");
  }

  @ParameterizedTest
  @ValueSource(ints = {0, -1, ProductPageRequests.MAX_SIZE + 1})
  void shouldRejectSize_whenOutOfRange(int size) {
    assertThatThrownBy(() -> ProductPageRequests.of(0, size, null))
        .isInstanceOf(InvalidRequestParameterException.class)
        .extracting("parameter")
        .isEqualTo("size");
  }

  @Test
  void shouldRejectPage_whenNegative() {
    assertThatThrownBy(() -> ProductPageRequests.of(-1, 12, null))
        .isInstanceOf(InvalidRequestParameterException.class)
        .extracting("parameter")
        .isEqualTo("page");
  }
}
