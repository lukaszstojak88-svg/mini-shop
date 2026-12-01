package pl.minishop.catalog.service;

import java.math.BigDecimal;

/** Editable product data accepted by {@link ProductService} (create and full replacement). */
public record ProductDetails(String name, String description, BigDecimal price, int stock) {}
