package pl.minishop.catalog.service;

import java.math.BigDecimal;
import java.time.Instant;

/** Read model returned by {@link ProductService}; JPA entities never leave the service layer. */
public record ProductView(
    long id,
    String name,
    String description,
    BigDecimal price,
    int stock,
    long version,
    Instant createdAt,
    Instant updatedAt) {}
