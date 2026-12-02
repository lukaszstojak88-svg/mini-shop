package pl.minishop.catalog.api;

import pl.minishop.catalog.domain.UnavailableItem;

/** One entry of {@code unavailable} in the 409 INSUFFICIENT_STOCK problem. */
public record UnavailableItemResponse(long productId, int requested, int available) {

  static UnavailableItemResponse from(UnavailableItem item) {
    return new UnavailableItemResponse(item.productId(), item.requested(), item.available());
  }
}
