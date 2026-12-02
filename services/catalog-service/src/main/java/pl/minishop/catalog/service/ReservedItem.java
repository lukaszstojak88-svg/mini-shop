package pl.minishop.catalog.service;

import java.math.BigDecimal;

/** Snapshot of a reserved product (name and price at the time of reservation). */
public record ReservedItem(
    long productId, String productName, BigDecimal unitPrice, int quantity) {}
