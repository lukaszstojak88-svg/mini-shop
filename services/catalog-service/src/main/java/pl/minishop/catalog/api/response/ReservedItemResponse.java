package pl.minishop.catalog.api.response;

import java.math.BigDecimal;

public record ReservedItemResponse(
    long productId, String productName, BigDecimal unitPrice, int quantity) {}
