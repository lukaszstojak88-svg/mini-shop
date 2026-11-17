package pl.minishop.catalog.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import org.hibernate.annotations.CurrentTimestamp;
import org.hibernate.annotations.SourceType;
import org.hibernate.generator.EventType;

@Entity
@Table(name = "product")
public class Product {

  public static final int NAME_MAX_LENGTH = 120;
  public static final int DESCRIPTION_MAX_LENGTH = 2000;
  public static final int PRICE_SCALE = 2;
  public static final BigDecimal PRICE_MAX = new BigDecimal("99999.99");

  private static final String ID_GENERATOR = "product_id_generator";

  // allocationSize must equal INCREMENT BY of product_seq (001-create-product-table.sql).
  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = ID_GENERATOR)
  @SequenceGenerator(name = ID_GENERATOR, sequenceName = "product_seq", allocationSize = 50)
  private Long id;

  @Column(nullable = false, length = NAME_MAX_LENGTH)
  private String name;

  @Column(length = DESCRIPTION_MAX_LENGTH)
  private String description;

  @Column(nullable = false, precision = 12, scale = PRICE_SCALE)
  private BigDecimal price;

  @Column(nullable = false)
  private int stock;

  @Version
  @Column(nullable = false)
  private long version;

  // Timestamps come from the database clock, the same source as the native stock updates.
  @CurrentTimestamp(event = EventType.INSERT, source = SourceType.DB)
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @CurrentTimestamp(
      event = {EventType.INSERT, EventType.UPDATE},
      source = SourceType.DB)
  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  protected Product() {
    // Required by JPA.
  }

  public Product(String name, String description, BigDecimal price, int stock) {
    replaceDetails(name, description, price, stock);
  }

  /** Full replacement of the editable data (PUT); invariants are checked as on creation. */
  public final void replaceDetails(String name, String description, BigDecimal price, int stock) {
    this.name = requireValidName(name);
    this.description = requireValidDescription(description);
    this.price = requireValidPrice(price);
    this.stock = requireValidStock(stock);
  }

  private static String requireValidName(String name) {
    if (name == null) {
      throw new InvalidProductDataException("name must not be null");
    }
    String trimmed = name.trim();
    if (trimmed.isEmpty() || trimmed.length() > NAME_MAX_LENGTH) {
      throw new InvalidProductDataException(
          "name must have 1-" + NAME_MAX_LENGTH + " characters after trimming");
    }
    return trimmed;
  }

  private static String requireValidDescription(String description) {
    if (description != null && description.length() > DESCRIPTION_MAX_LENGTH) {
      throw new InvalidProductDataException(
          "description must have at most " + DESCRIPTION_MAX_LENGTH + " characters");
    }
    return description;
  }

  private static BigDecimal requireValidPrice(BigDecimal price) {
    if (price == null) {
      throw new InvalidProductDataException("price must not be null");
    }
    if (price.signum() <= 0 || price.compareTo(PRICE_MAX) > 0) {
      throw new InvalidProductDataException(
          "price must be greater than 0 and at most " + PRICE_MAX);
    }
    if (price.stripTrailingZeros().scale() > PRICE_SCALE) {
      throw new InvalidProductDataException(
          "price must have at most " + PRICE_SCALE + " decimal places");
    }
    return price.setScale(PRICE_SCALE);
  }

  private static int requireValidStock(int stock) {
    if (stock < 0) {
      throw new InvalidProductDataException("stock must not be negative");
    }
    return stock;
  }

  public Long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public String getDescription() {
    return description;
  }

  public BigDecimal getPrice() {
    return price;
  }

  public int getStock() {
    return stock;
  }

  public long getVersion() {
    return version;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }
}
