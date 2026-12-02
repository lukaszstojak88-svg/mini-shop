package pl.minishop.catalog.domain;

import java.util.List;

/** At least one requested product has less stock than requested; nothing was reserved. */
public class InsufficientStockException extends RuntimeException {

  private final transient List<UnavailableItem> unavailable;

  public InsufficientStockException(List<UnavailableItem> unavailable) {
    super("Insufficient stock for " + unavailable.size() + " product(s)");
    this.unavailable = List.copyOf(unavailable);
  }

  public List<UnavailableItem> getUnavailable() {
    return unavailable;
  }
}
