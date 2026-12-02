package pl.minishop.catalog.api.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record StockItemRequest(
    @NotNull Long productId,
    @NotNull @Min(1) @Max(StockItemRequest.MAX_QUANTITY) Integer quantity) {

  static final int MAX_QUANTITY = 100;
}
