package pl.minishop.catalog.api.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Body of stock reservation and release. */
public record StockRequest(
    @NotEmpty @Size(max = StockRequest.MAX_ITEMS) List<@NotNull @Valid StockItemRequest> items) {

  static final int MAX_ITEMS = 50;
}
