package pl.minishop.catalog.domain;

import java.math.BigDecimal;

/** Builder of valid {@link Product} instances; tests override only what they care about. */
public final class ProductTestData {

  private String name = "Bluetooth headphones";
  private String description = "Over-ear wireless headphones.";
  private BigDecimal price = new BigDecimal("249.00");
  private int stock = 12;

  private ProductTestData() {}

  public static ProductTestData aProduct() {
    return new ProductTestData();
  }

  public ProductTestData withName(String name) {
    this.name = name;
    return this;
  }

  public ProductTestData withDescription(String description) {
    this.description = description;
    return this;
  }

  public ProductTestData withPrice(String price) {
    this.price = price == null ? null : new BigDecimal(price);
    return this;
  }

  public ProductTestData withStock(int stock) {
    this.stock = stock;
    return this;
  }

  public Product build() {
    return new Product(name, description, price, stock);
  }
}
