package pl.minishop.catalog.api.response;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductResponse(
    long id,
    String name,
    String description,
    BigDecimal price,
    int stock,
    long version,
    Instant createdAt,
    Instant updatedAt) {}
